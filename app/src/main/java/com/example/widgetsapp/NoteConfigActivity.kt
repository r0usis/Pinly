package com.example.widgetsapp

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView

class NoteConfigActivity : Activity() {

    private var widgetId = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(RESULT_CANCELED)
        widgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }
        setContentView(R.layout.activity_config_note)

        val saved = WidgetStore.loadNote(this, widgetId)
        var bgColor = saved.bgColor
        var textColor = saved.textColor

        val etTitle = findViewById<EditText>(R.id.et_title).apply { setText(saved.title) }
        val etText = findViewById<EditText>(R.id.et_text).apply { setText(saved.text) }
        val tvSize = findViewById<TextView>(R.id.tv_size)
        val sbSize = findViewById<SeekBar>(R.id.sb_size)
        val tvAlpha = findViewById<TextView>(R.id.tv_alpha)
        val sbAlpha = findViewById<SeekBar>(R.id.sb_alpha)

        // Tamanho do texto: 10..30 sp; opacidade: 20..100 %
        sbSize.max = 20
        sbSize.progress = saved.textSizeSp - 10
        tvSize.text = getString(R.string.label_text_size, saved.textSizeSp)
        sbSize.setOnSeekBarChangeListener(onChange { tvSize.text = getString(R.string.label_text_size, it + 10) })

        sbAlpha.max = 80
        sbAlpha.progress = saved.bgAlphaPercent - 20
        tvAlpha.text = getString(R.string.label_opacity, saved.bgAlphaPercent)
        sbAlpha.setOnSeekBarChangeListener(onChange { tvAlpha.text = getString(R.string.label_opacity, it + 20) })

        ColorPicker.setup(findViewById<LinearLayout>(R.id.row_bg), WidgetStore.BG_COLORS, bgColor) { bgColor = it }
        ColorPicker.setup(findViewById<LinearLayout>(R.id.row_text), WidgetStore.TEXT_COLORS, textColor) { textColor = it }

        findViewById<Button>(R.id.btn_save).setOnClickListener {
            WidgetStore.saveNote(
                this, widgetId,
                NoteConfig(
                    title = etTitle.text.toString().trim(),
                    text = etText.text.toString(),
                    bgColor = bgColor,
                    textColor = textColor,
                    textSizeSp = sbSize.progress + 10,
                    bgAlphaPercent = sbAlpha.progress + 20,
                ),
            )
            NoteWidgetProvider.update(this, AppWidgetManager.getInstance(this), widgetId)
            setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId))
            finish()
        }
    }

    private fun onChange(block: (Int) -> Unit) = object : SeekBar.OnSeekBarChangeListener {
        override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) = block(progress)
        override fun onStartTrackingTouch(seekBar: SeekBar) {}
        override fun onStopTrackingTouch(seekBar: SeekBar) {}
    }
}
