package com.srautoclick.overlay

import android.app.AlertDialog
import android.content.Context
import android.text.InputType
import android.view.ContextThemeWrapper
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import com.srautoclick.R
import com.srautoclick.engine.ClickTarget
import com.srautoclick.engine.SwipeTarget
import com.srautoclick.settings.AppLocaleManager

object TargetSettingsDialog {
    fun show(
        context: Context,
        overlayType: Int,
        target: ClickTarget,
        onSaved: () -> Unit
    ) {
        val localized = AppLocaleManager.wrapBaseContext(context)
        val themed = ContextThemeWrapper(localized, android.R.style.Theme_DeviceDefault_Dialog_Alert)
        val pad = (18 * localized.resources.displayMetrics.density).toInt()

        val root = LinearLayout(themed).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad / 2, pad, 0)
        }

        val delayLabel = TextView(themed).apply {
            text = localized.getString(R.string.delay)
        }
        val delayRow = LinearLayout(themed).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        val delayInput = EditText(themed).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            setText(target.delayValue.toString())
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val units = arrayOf(
            localized.getString(R.string.unit_ms),
            localized.getString(R.string.unit_sec),
            localized.getString(R.string.unit_min)
        )
        val unitSpinner = Spinner(themed).apply {
            adapter = ArrayAdapter(themed, android.R.layout.simple_spinner_dropdown_item, units)
            setSelection(target.delayUnit.coerceIn(0, 2))
        }
        delayRow.addView(delayInput)
        delayRow.addView(unitSpinner)
        root.addView(delayLabel)
        root.addView(delayRow)

        var durationInput: EditText? = null
        if (target is SwipeTarget) {
            val durLabel = TextView(themed).apply {
                text = localized.getString(R.string.swipe_duration)
                setPadding(0, pad / 2, 0, 0)
            }
            durationInput = EditText(themed).apply {
                inputType = InputType.TYPE_CLASS_NUMBER
                setText(target.duration.toString())
            }
            root.addView(durLabel)
            root.addView(durationInput)
        }

        val dialog = AlertDialog.Builder(themed)
            .setTitle(localized.getString(R.string.target_settings_title))
            .setView(root)
            .setPositiveButton(localized.getString(R.string.save)) { _, _ ->
                val valInt = delayInput.text.toString().toIntOrNull()?.coerceAtLeast(1) ?: target.delayValue
                val unitInt = unitSpinner.selectedItemPosition.coerceIn(0, 2)
                target.setDelay(valInt, unitInt)
                if (target is SwipeTarget && durationInput != null) {
                    val dur = durationInput.text.toString().toIntOrNull() ?: target.duration
                    target.duration = dur
                }
                onSaved()
            }
            .setNegativeButton(localized.getString(R.string.cancel), null)
            .create()

        dialog.window?.setType(overlayType)
        dialog.show()
    }
}
