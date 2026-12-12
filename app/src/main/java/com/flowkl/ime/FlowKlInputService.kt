package com.flowkl.ime

import android.inputmethodservice.InputMethodService
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import com.flowkl.R
import com.flowkl.ime.Layouts.Lang

class FlowKlInputService : InputMethodService() {

    private var lang = Lang.RU
    private var shift = false
    private var root: LinearLayout? = null

    override fun onCreateInputView(): View {
        val view = layoutInflater.inflate(R.layout.keyboard_view, null) as LinearLayout
        root = view
        rebuild()
        return view
    }

    override fun onStartInputView(info: android.view.inputmethod.EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        rebuild()
    }

    private fun rebuild() {
        val container = root ?: return
        container.removeAllViews()

        Layouts.rows(lang).forEachIndexed { index, row ->
            val rowView = newRow()
            if (index == 2) rowView.addView(keyView(R.string.key_shift, weight = 1.5f) { toggleShift() })
            row.forEach { ch ->
                val label = if (shift) ch.uppercase() else ch
                rowView.addView(charKey(label))
            }
            if (index == 2) rowView.addView(keyView(R.string.key_delete, weight = 1.5f) { deleteChar() })
            container.addView(rowView)
        }

        val bottom = newRow()
        bottom.addView(keyView(R.string.key_symbols, weight = 1.5f) { })
        bottom.addView(keyView(R.string.key_lang, weight = 1f) { switchLang() })
        bottom.addView(keyView(R.string.key_space, weight = 4f) { commit(" ") })
        bottom.addView(keyView(R.string.key_enter, weight = 1.5f) { enter() })
        container.addView(bottom)
    }

    private fun newRow() = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        )
    }

    private fun charKey(label: String) = keyView(label, weight = 1f) {
        commit(label)
        if (shift) { shift = false; rebuild() }
    }

    private fun keyView(textRes: Int, weight: Float, onClick: () -> Unit) =
        keyView(getString(textRes), weight, onClick)

    private fun keyView(text: String, weight: Float, onClick: () -> Unit): TextView {
        val margin = dp(3)
        return TextView(this).apply {
            this.text = text
            gravity = Gravity.CENTER
            setTextColor(getColor(R.color.flow_key_text))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
            setBackgroundResource(R.drawable.bg_key)
            layoutParams = LinearLayout.LayoutParams(0, dp(52), weight).apply {
                setMargins(margin, margin, margin, margin)
            }
            isClickable = true
            setOnClickListener { onClick() }
        }
    }

    private fun commit(text: String) {
        currentInputConnection?.commitText(text, 1)
    }

    private fun deleteChar() {
        currentInputConnection?.deleteSurroundingText(1, 0)
    }

    private fun enter() {
        val ic = currentInputConnection ?: return
        val action = currentInputEditorInfo?.imeOptions?.and(android.view.inputmethod.EditorInfo.IME_MASK_ACTION)
        if (action != null && action != android.view.inputmethod.EditorInfo.IME_ACTION_NONE &&
            action != android.view.inputmethod.EditorInfo.IME_ACTION_UNSPECIFIED) {
            ic.performEditorAction(action)
        } else {
            commit("\n")
        }
    }

    private fun toggleShift() {
        shift = !shift
        rebuild()
    }

    private fun switchLang() {
        lang = if (lang == Lang.RU) Lang.EN else Lang.RU
        shift = false
        rebuild()
    }

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value.toFloat(), resources.displayMetrics).toInt()
}
