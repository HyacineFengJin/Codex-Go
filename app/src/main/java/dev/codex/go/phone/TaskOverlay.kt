package dev.codex.go.phone

import android.accessibilityservice.AccessibilityService
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.RippleDrawable
import android.text.TextUtils
import android.view.*
import android.widget.*
import dev.codex.go.R
import dev.codex.go.i18n.tr
import dev.codex.go.ui.GlassSurface
import dev.codex.go.ui.OverlayGlyph

/** Interactive between phone actions. During capture only the touch-through indicator is visible. */
class TaskOverlay(private val service: AccessibilityService) {
    private val manager = service.getSystemService(WindowManager::class.java)
    private var root: LinearLayout? = null
    private var label: TextView? = null
    private var pause: ImageButton? = null
    private var stopButton: ImageButton? = null
    private var hidden = 0
    private fun dp(value: Int) = (value * service.resources.displayMetrics.density).toInt()

    fun show(text: String?, paused: Boolean, toggle: () -> Unit, stop: () -> Unit, open: () -> Unit) {
        if (text == null) { close(); return }
        if (root == null) {
            val row = LinearLayout(service).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(16), 0, dp(4), 0)
                background = GlassSurface(true, 0f, pill = true)
                visibility = if (hidden > 0) View.INVISIBLE else View.VISIBLE
            }
            label = TextView(service).apply {
                setTextColor(Color.WHITE)
                textSize = 13f
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                gravity = Gravity.CENTER_VERTICAL
                setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.ic_codex_mark, 0, 0, 0)
                compoundDrawablePadding = dp(8)
            }
            row.addView(label, LinearLayout.LayoutParams(0, dp(48), 1f))
            fun button() = ImageButton(service).apply {
                setPadding(dp(13), dp(13), dp(13), dp(13))
                background = RippleDrawable(ColorStateList.valueOf(0x44ffffff), null, GlassSurface(true, 0f, true))
                row.addView(this, LinearLayout.LayoutParams(dp(48), dp(48)))
            }
            pause = button()
            stopButton = button().apply { setImageDrawable(OverlayGlyph(OverlayGlyph.Kind.Stop, 0xffff998e.toInt())) }
            val params = WindowManager.LayoutParams(dp(304), dp(48), WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL, PixelFormat.TRANSLUCENT).apply {
                gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                y = dp(8)
                title = tr(R.string.codex_go_phone_task)
                setFitInsetsTypes(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
                setFitInsetsIgnoringVisibility(true)
            }
            try { manager.addView(row, params); root = row } catch (_: RuntimeException) { close(); return }
        }
        label?.text = text
        label?.contentDescription = tr(R.string.return_to_codex_go_chat)
        label?.setOnClickListener { open() }
        val action = tr(if (paused) R.string.resume_phone_control else R.string.pause_phone_control)
        if (pause?.contentDescription != action) {
            pause?.contentDescription = action
            pause?.setImageDrawable(OverlayGlyph(if (paused) OverlayGlyph.Kind.Play else OverlayGlyph.Kind.Pause, 0xff93edcc.toInt()))
        }
        pause?.setOnClickListener { toggle() }
        stopButton?.contentDescription = tr(R.string.stop_task)
        stopButton?.setOnClickListener { stop() }
        root?.visibility = if (hidden > 0) View.INVISIBLE else View.VISIBLE
    }
    fun hideForTool() { hidden++; root?.visibility = View.INVISIBLE }
    fun restoreAfterTool() { hidden = (hidden - 1).coerceAtLeast(0); if (hidden == 0) root?.visibility = View.VISIBLE }
    fun close() { root?.let { runCatching { manager.removeView(it) } }; root = null; label = null; pause = null; stopButton = null }
}
