package com.example.widgetsapp

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.widget.LinearLayout

/** Fileira de bolinhas coloridas; a selecionada ganha um contorno. */
object ColorPicker {
    fun setup(row: LinearLayout, colors: IntArray, selected: Int, onPick: (Int) -> Unit) {
        fun render(current: Int) {
            row.removeAllViews()
            for (color in colors) {
                row.addView(swatch(row.context, color, color == current) {
                    onPick(color)
                    render(color)
                })
            }
        }
        render(selected)
    }

    private fun swatch(context: Context, color: Int, selected: Boolean, onClick: () -> Unit): View {
        val density = context.resources.displayMetrics.density
        val size = (40 * density).toInt()
        val margin = (6 * density).toInt()
        val drawable = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(color)
            setStroke(
                ((if (selected) 4 else 1) * density).toInt(),
                if (selected) Color.parseColor("#1976D2") else Color.GRAY,
            )
        }
        return View(context).apply {
            background = drawable
            layoutParams = LinearLayout.LayoutParams(size, size).apply { setMargins(margin, margin, margin, margin) }
            setOnClickListener { onClick() }
        }
    }
}
