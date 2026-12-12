package com.flowkl.ime

import android.content.res.ColorStateList
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.inputmethodservice.InputMethodService
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.flowkl.R
import com.flowkl.ime.Layouts.Lang

class FlowKlInputService : InputMethodService() {

    private enum class KeyStyle { NORMAL, SPECIAL, ACCENT }

    private var lang = Lang.RU
    private var shift = false
    private var root: LinearLayout? = null

    override fun onCreateInputView(): View {
        val view = layoutInflater.inflate(R.layout.keyboard_view, null) as LinearLayout
        root = view
        // Отступ снизу = высота системной панели навигации, чтобы клавиатура не перекрывала её.
        ViewCompat.setOnApplyWindowInsetsListener(view) { v, insets ->
            val nav = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom
            v.setPadding(dp(4), dp(4), dp(4), dp(6) + nav)
            insets
        }
        rebuild()
        return view
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        rebuild()
        root?.let { ViewCompat.requestApplyInsets(it) }
    }

    private fun rebuild() {
        val container = root ?: return
        container.removeAllViews()
        container.addView(toolbar())

        Layouts.rows(lang).forEachIndexed { index, row ->
            val rowView = newRow()
            if (index == 2) {
                rowView.addView(keyView(
                    getString(R.string.key_shift), 1.5f,
                    if (shift) KeyStyle.ACCENT else KeyStyle.SPECIAL
                ) { toggleShift() })
            }
            row.forEach { ch ->
                rowView.addView(charKey(if (shift) ch.uppercase() else ch))
            }
            if (index == 2) {
                rowView.addView(keyView(getString(R.string.key_delete), 1.5f, KeyStyle.SPECIAL) { deleteChar() })
            }
            container.addView(rowView)
        }

        val bottom = newRow()
        bottom.addView(keyView(getString(R.string.key_symbols), 1.5f, KeyStyle.SPECIAL) { })
        bottom.addView(keyView("☺", 1f, KeyStyle.SPECIAL) { })
        bottom.addView(punctKey(","))
        bottom.addView(keyView(langLabel(), 4f, KeyStyle.NORMAL, onLongPress = { switchLang() }) {
            commit(" ")
        })
        bottom.addView(punctKey("."))
        bottom.addView(keyView(getString(R.string.key_enter), 1.5f, KeyStyle.ACCENT) { enter() })
        container.addView(bottom)
    }

    /** Верхняя панель с иконками (пока без действий). */
    private fun toolbar(): LinearLayout {
        val bar = newRow()
        bar.layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(40))
        listOf("⊞", "☺", "GIF", "📋", "⚙", "🎨").forEach { icon ->
            bar.addView(TextView(this).apply {
                text = icon
                gravity = Gravity.CENTER
                setTextColor(getColor(R.color.flow_primary))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f)
            })
        }
        return bar
    }

    private fun newRow() = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        )
    }

    private fun charKey(label: String) = keyView(label, 1f, KeyStyle.NORMAL) {
        commit(label)
        if (shift) { shift = false; rebuild() }
    }

    private fun punctKey(label: String) = keyView(label, 1f, KeyStyle.NORMAL) { commit(label) }

    private fun keyView(
        text: String,
        weight: Float,
        style: KeyStyle,
        onLongPress: (() -> Unit)? = null,
        onClick: () -> Unit
    ): TextView {
        val (fill, textColor) = when (style) {
            KeyStyle.NORMAL -> getColor(R.color.flow_key) to getColor(R.color.flow_key_text)
            KeyStyle.SPECIAL -> getColor(R.color.flow_key_special) to getColor(R.color.flow_key_text)
            KeyStyle.ACCENT -> getColor(R.color.flow_key_accent) to getColor(R.color.flow_key_accent_text)
        }
        val margin = dp(3)
        val shape = GradientDrawable().apply {
            setColor(fill)
            cornerRadius = dp(10).toFloat()
        }
        return TextView(this).apply {
            this.text = text
            gravity = Gravity.CENTER
            setTextColor(textColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
            background = RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), shape, null)
            layoutParams = LinearLayout.LayoutParams(0, dp(46), weight).apply {
                setMargins(margin, margin, margin, margin)
            }
            isClickable = true
            setOnClickListener { onClick() }
            if (onLongPress != null) {
                setOnLongClickListener { onLongPress(); true }
            }
        }
    }

    private fun langLabel() = if (lang == Lang.RU) "Русский" else "English"

    private fun commit(text: String) {
        currentInputConnection?.commitText(text, 1)
    }

    private fun deleteChar() {
        currentInputConnection?.deleteSurroundingText(1, 0)
    }

    private fun enter() {
        val ic = currentInputConnection ?: return
        val action = currentInputEditorInfo?.imeOptions?.and(EditorInfo.IME_MASK_ACTION)
        if (action != null && action != EditorInfo.IME_ACTION_NONE &&
            action != EditorInfo.IME_ACTION_UNSPECIFIED) {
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
