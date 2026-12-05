package com.example.widgetsapp.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import java.time.LocalDate
import java.time.ZoneId

object CalendarEvents {
    fun hasPermission(context: Context) =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED

    /** Dias do mês atual que têm pelo menos um evento. */
    fun daysWithEvents(context: Context): Set<Int> {
        if (!hasPermission(context)) return emptySet()
        val zone = ZoneId.systemDefault()
        val first = LocalDate.now().withDayOfMonth(1)
        val start = first.atStartOfDay(zone).toInstant().toEpochMilli()
        val end = first.plusMonths(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val days = mutableSetOf<Int>()
        runCatching {
            val uri = CalendarContract.Instances.CONTENT_URI.buildUpon().also {
                android.content.ContentUris.appendId(it, start)
                android.content.ContentUris.appendId(it, end)
            }.build()
            context.contentResolver.query(uri, arrayOf(CalendarContract.Instances.BEGIN, CalendarContract.Instances.ALL_DAY), null, null, null)
                ?.use { c ->
                    while (c.moveToNext()) {
                        val begin = c.getLong(0)
                        val allDay = c.getInt(1) == 1
                        // eventos "dia inteiro" vêm em UTC
                        val date = java.time.Instant.ofEpochMilli(begin).atZone(if (allDay) ZoneId.of("UTC") else zone).toLocalDate()
                        if (date.month == first.month) days += date.dayOfMonth
                    }
                }
        }
        return days
    }

    /** Eventos do calendário do aparelho entre duas datas (título + dia). Vazio sem permissão. */
    fun eventsBetween(context: Context, from: LocalDate, to: LocalDate): List<Pair<LocalDate, String>> {
        if (!hasPermission(context)) return emptyList()
        val zone = ZoneId.systemDefault()
        val start = from.atStartOfDay(zone).toInstant().toEpochMilli()
        val end = to.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val out = mutableListOf<Pair<LocalDate, String>>()
        runCatching {
            val uri = CalendarContract.Instances.CONTENT_URI.buildUpon().also {
                android.content.ContentUris.appendId(it, start)
                android.content.ContentUris.appendId(it, end)
            }.build()
            context.contentResolver.query(
                uri, arrayOf(CalendarContract.Instances.BEGIN, CalendarContract.Instances.ALL_DAY, CalendarContract.Instances.TITLE), null, null, null,
            )?.use { c ->
                while (c.moveToNext()) {
                    val allDay = c.getInt(1) == 1
                    val date = java.time.Instant.ofEpochMilli(c.getLong(0)).atZone(if (allDay) ZoneId.of("UTC") else zone).toLocalDate()
                    out += date to (c.getString(2)?.takeIf { it.isNotBlank() } ?: "Evento")
                }
            }
        }
        return out
    }
}
