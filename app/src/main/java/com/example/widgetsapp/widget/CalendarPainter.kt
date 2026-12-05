package com.example.widgetsapp.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import com.example.widgetsapp.data.CalendarData
import com.example.widgetsapp.data.EventKind
import com.example.widgetsapp.model.WeekStart
import com.example.widgetsapp.ui.Tk
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

/**
 * Desenha a grade do calendário num bitmap (o Glance não faz faixas contínuas nem células de 7 colunas
 * sem espaço entre elas). Regras do redesign: 7 colunas coladas; faixa do desafio arredondada só nas pontas
 * (início da semana, dia 1 ou início do desafio / fim da semana, último dia do mês ou hoje); hoje em círculo
 * de destaque; até 3 pontos por dia; feriado em laranja; domingo em cinza.
 */
object CalendarPainter {
    const val LETTERS_H = 16f   // dp: linha "D S T Q Q S S"
    const val ROW_H = 48f       // dp: faixa 36 + 3 + pontos 5 + 4 de respiro

    fun rowsOf(month: YearMonth, ws: WeekStart): Int {
        val first = col(month.atDay(1), ws)
        return (first + month.lengthOfMonth() + 6) / 7
    }

    fun gridHeightDp(rows: Int) = LETTERS_H + rows * ROW_H

    /** Coluna (0..6) do dia na semana, conforme o início da semana. */
    fun col(d: LocalDate, ws: WeekStart): Int = when (ws) {
        WeekStart.SUNDAY -> d.dayOfWeek.value % 7
        WeekStart.MONDAY -> d.dayOfWeek.value - 1
    }

    fun weekLetters(ws: WeekStart): List<String> {
        val sun = listOf("D", "S", "T", "Q", "Q", "S", "S")
        return if (ws == WeekStart.SUNDAY) sun else sun.drop(1) + sun.first()
    }

    /** Mês inteiro; [heightDp] força a altura (as linhas encolhem para caber). */
    fun month(context: Context, widthDp: Float, month: YearMonth, data: CalendarData, ws: WeekStart, pal: WPalette, heightDp: Float? = null): Bitmap {
        val first = month.atDay(1)
        val rows = rowsOf(month, ws)
        val cells = List(rows * 7) { i -> first.plusDays((i - col(first, ws)).toLong()).takeIf { it.month == month.month } }
        val h = heightDp ?: gridHeightDp(rows)
        return draw(context, widthDp, h, cells, rows, data, ws, pal, month)
    }

    /** Só a semana de [anchor] (widget M). Os dias podem ser de dois meses. */
    fun week(context: Context, widthDp: Float, anchor: LocalDate, data: CalendarData, ws: WeekStart, pal: WPalette): Bitmap {
        val start = anchor.minusDays(col(anchor, ws).toLong())
        val cells = List(7) { start.plusDays(it.toLong()) }
        return draw(context, widthDp, LETTERS_H + ROW_H, cells, 1, data, ws, pal, null)
    }

    private fun draw(
        context: Context, widthDp: Float, heightDp: Float, cells: List<LocalDate?>, rows: Int,
        data: CalendarData, ws: WeekStart, pal: WPalette, month: YearMonth?,
    ): Bitmap {
        val d = context.resources.displayMetrics.density
        var scale = d
        val area = widthDp * heightDp * scale * scale
        if (area > 1_400_000f) scale *= kotlin.math.sqrt(1_400_000f / area)
        val w = (widthDp * scale).toInt().coerceAtLeast(7)
        val h = (heightDp * scale).toInt().coerceAtLeast(8)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val cv = Canvas(bmp)
        val cellW = w / 7f
        val letters = LETTERS_H * scale
        val rowH = (h - letters) / rows
        val band = (rowH - 10f * scale).coerceIn(26f * scale, 36f * scale)   // faixa 36 (encolhe se a linha for menor)
        val circle = band - 2f * scale
        val dotR = 2.5f * scale

        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val reg = Painters.jakarta(context, 600)
        val bold = Painters.jakarta(context, 800)
        val b700 = Painters.jakarta(context, 700)

        // cabeçalho D S T Q Q S S
        p.typeface = b700; p.textSize = 11f * scale; p.textAlign = Paint.Align.CENTER; p.color = pal.sub.toArgb2()
        weekLetters(ws).forEachIndexed { i, l -> cv.drawText(l, cellW * (i + 0.5f), letters * 0.78f, p) }

        val bandColor = badgeBg(pal).toArgb2()
        cells.forEachIndexed { i, day ->
            day ?: return@forEachIndexed
            val col = i % 7
            val row = i / 7
            val top = letters + row * rowH
            val cx = cellW * (col + 0.5f)
            val cy = top + band / 2f

            if (data.inBand(day)) {
                val start = data.challenge!!.start
                val lastOfMonth = day == day.withDayOfMonth(day.lengthOfMonth())
                val l = if (col == 0 || day.dayOfMonth == 1 || day == start) band / 2f else 0f
                val r = if (col == 6 || lastOfMonth || day == data.today) band / 2f else 0f
                val path = Path().apply {
                    addRoundRect(RectF(cellW * col, top, cellW * (col + 1), top + band), floatArrayOf(l, l, r, r, r, r, l, l), Path.Direction.CW)
                }
                p.color = bandColor; p.style = Paint.Style.FILL
                cv.drawPath(path, p)
            }

            val isToday = day == data.today
            val holiday = data.isHoliday(day)
            p.style = Paint.Style.FILL
            if (isToday) { p.color = Tk.ACCENT.toInt(); cv.drawCircle(cx, cy, circle / 2f, p) }
            p.typeface = if (isToday || holiday) bold else reg
            p.textSize = 14f * scale
            p.color = when {
                isToday -> android.graphics.Color.WHITE
                holiday -> Tk.HOLIDAY_TEXT.toInt()
                col == (if (ws == WeekStart.SUNDAY) 0 else 6) -> pal.sub.toArgb2()
                else -> pal.text.toArgb2()
            }
            cv.drawText(day.dayOfMonth.toString(), cx, cy + p.textSize * 0.35f, p)

            val kinds = data.kindsOn(day)
            if (kinds.isNotEmpty()) {
                val total = kinds.size * 2 * dotR + (kinds.size - 1) * 3f * scale
                var x = cx - total / 2f + dotR
                val y = top + band + 3f * scale + dotR
                kinds.forEach { k ->
                    p.color = k.color.toInt(); cv.drawCircle(x, y, dotR, p)
                    x += 2 * dotR + 3f * scale
                }
            }
        }
        return bmp
    }

    fun dayName(d: LocalDate): String = when (d.dayOfWeek) {
        DayOfWeek.SUNDAY -> "DOM"; DayOfWeek.MONDAY -> "SEG"; DayOfWeek.TUESDAY -> "TER"; DayOfWeek.WEDNESDAY -> "QUA"
        DayOfWeek.THURSDAY -> "QUI"; DayOfWeek.FRIDAY -> "SEX"; DayOfWeek.SATURDAY -> "SÁB"
    }
}
