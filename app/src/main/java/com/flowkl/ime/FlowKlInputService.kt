package com.flowkl.ime

import android.content.res.ColorStateList
import android.graphics.Typeface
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
    private enum class Mode { LETTERS, SYMBOLS }

    private var lang = Lang.RU
    private var mode = Mode.LETTERS
    private var shift = false
    private var root: LinearLayout? = null

    override fun onCreateInputView(): View {
        val view = layoutInflater.inflate(R.layout.keyboard_view, null) as LinearLayout
        root = view
        view.background = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(getColor(R.color.flow_bg_top), getColor(R.color.flow_bg_bottom))
        )
        updateBottomPadding(view)
        rebuild()
        return view
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        root?.let { updateBottomPadding(it) }
        rebuild()
    }

    /**
     * Поднимает клавиатуру над системной панелью (кнопки «назад/домой» и т.п.).
     * Берём максимум из реальных insets и высоты панели навигации из системы, плюс запас.
     */
    private fun updateBottomPadding(v: View) {
        val insetBottom = ViewCompat.getRootWindowInsets(v)
            ?.getInsets(WindowInsetsCompat.Type.navigationBars())?.bottom ?: 0
        val resId = resources.getIdentifier("navigation_bar_height", "dimen", "android")
        val frameworkNav = if (resId > 0) resources.getDimensionPixelSize(resId) else 0
        v.setPadding(dp(4), dp(4), dp(4), maxOf(insetBottom, frameworkNav) + dp(14))
    }

    private fun rebuild() {
        val container = root ?: return
        container.removeAllViews()
        container.addView(toolbar())

        val rows = if (mode == Mode.SYMBOLS) Layouts.symbols else Layouts.rows(lang)
        rows.forEachIndexed { index, row ->
            val rowView = newRow()
            if (index == 2 && mode == Mode.LETTERS) {
                rowView.addView(keyView(
                    getString(R.string.key_shift), 1.5f,
                    if (shift) KeyStyle.ACCENT else KeyStyle.SPECIAL
                ) { toggleShift() })
            }
            row.forEach { ch ->
                rowView.addView(
                    if (mode == Mode.LETTERS) charKey(if (shift) ch.uppercase() else ch)
                    else punctKey(ch)
                )
            }
            if (index == 2) {
                rowView.addView(keyView(getString(R.string.key_delete), 1.5f, KeyStyle.SPECIAL) { deleteChar() })
            }
            container.addView(rowView)
        }

        val bottom = newRow()
        val modeLabel = when {
            mode == Mode.SYMBOLS && lang == Lang.RU -> "АБВ"
            mode == Mode.SYMBOLS -> "ABC"
            else -> getString(R.string.key_symbols)
        }
        bottom.addView(keyView(modeLabel, 1.5f, KeyStyle.SPECIAL) { toggleMode() })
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
        val (top, bottom, textColor) = when (style) {
            KeyStyle.NORMAL -> Triple(
                getColor(R.color.flow_key_top), getColor(R.color.flow_key_bottom), getColor(R.color.flow_key_text))
            KeyStyle.SPECIAL -> Triple(
                getColor(R.color.flow_key_special_top), getColor(R.color.flow_key_special_bottom), getColor(R.color.flow_key_text))
            KeyStyle.ACCENT -> Triple(
                getColor(R.color.flow_key_accent_top), getColor(R.color.flow_key_accent_bottom), getColor(R.color.flow_key_accent_text))
        }
        val margin = dp(3)
        val shape = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(top, bottom)).apply {
            cornerRadius = dp(14).toFloat()
        }
        return TextView(this).apply {
            this.text = text
            gravity = Gravity.CENTER
            setTextColor(textColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, if (style == KeyStyle.NORMAL) 24f else 19f)
            setTypeface(null, Typeface.BOLD)
            background = RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), shape, null)
            layoutParams = LinearLayout.LayoutParams(0, dp(50), weight).apply {
                setMargins(margin, margin, margin, margin)
            }
            elevation = dp(3).toFloat()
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

    private fun toggleMode() {
        mode = if (mode == Mode.LETTERS) Mode.SYMBOLS else Mode.LETTERS
        shift = false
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
