package com.example.widgetsapp

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.DatePicker
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import java.time.LocalDate

class CountdownConfigActivity : Activity() {

    private var widgetId = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(RESULT_CANCELED)
        widgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }
        setContentView(R.layout.activity_config_countdown)

        val saved = WidgetStore.loadCountdown(this, widgetId)
        var bgColor = saved.bgColor
        var textColor = saved.textColor

        val etTitle = findViewById<EditText>(R.id.et_title).apply { setText(saved.title) }
        val datePicker = findViewById<DatePicker>(R.id.dp_date)
        // DatePicker conta meses de 0 a 11
        datePicker.updateDate(saved.targetDate.year, saved.targetDate.monthValue - 1, saved.targetDate.dayOfMonth)
        val tvAlpha = findViewById<TextView>(R.id.tv_alpha)
        val sbAlpha = findViewById<SeekBar>(R.id.sb_alpha)

        sbAlpha.max = 80
        sbAlpha.progress = saved.bgAlphaPercent - 20
        tvAlpha.text = getString(R.string.label_opacity, saved.bgAlphaPercent)
        sbAlpha.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) {
                tvAlpha.text = getString(R.string.label_opacity, progress + 20)
            }
            override fun onStartTrackingTouch(seekBar: SeekBar) {}
            override fun onStopTrackingTouch(seekBar: SeekBar) {}
        })

        ColorPicker.setup(findViewById<LinearLayout>(R.id.row_bg), WidgetStore.BG_COLORS, bgColor) { bgColor = it }
        ColorPicker.setup(findViewById<LinearLayout>(R.id.row_text), WidgetStore.TEXT_COLORS, textColor) { textColor = it }

        findViewById<Button>(R.id.btn_save).setOnClickListener {
            WidgetStore.saveCountdown(
                this, widgetId,
                CountdownConfig(
                    title = etTitle.text.toString().trim().ifEmpty { getString(R.string.default_countdown_title) },
                    targetDate = LocalDate.of(datePicker.year, datePicker.month + 1, datePicker.dayOfMonth),
                    bgColor = bgColor,
                    textColor = textColor,
                    bgAlphaPercent = sbAlpha.progress + 20,
                ),
            )
            CountdownWidgetProvider.update(this, AppWidgetManager.getInstance(this), widgetId)
            setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId))
            finish()
        }
    }
}
