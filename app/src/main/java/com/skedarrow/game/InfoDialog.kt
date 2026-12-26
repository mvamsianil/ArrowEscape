package com.skedarrow.game

import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.text.util.Linkify
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.Window
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.util.regex.Pattern
import kotlin.math.min

/**
 * A page of text in the colours of the game: a title, a highlighted summary, sections and a Close button.
 * [sections] holds the headings and their texts in turn. [TIERS] in a text becomes a list of the difficulties in
 * their colours.
 */
class InfoDialog(
    activity: Activity,
    private val theme: Theme,
    private val title: String,
    private val subtitle: String,
    private val summary: String,
    private val sections: Array<String>,
    /** The label of a button below the text, and what it does. */
    private val extra: Pair<String, () -> Unit>? = null
) : Dialog(activity) {

    private companion object {
        const val TIERS = "{difficulties}"
        val LINK: Pattern = Pattern.compile("https://[\\w./-]*[\\w/]")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestWindowFeature(Window.FEATURE_NO_TITLE)
        setCanceledOnTouchOutside(true)
        setTitle(title) // read out by TalkBack

        val page = Page(context).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(theme.panel, 20f).apply { setStroke(dp(1.5f), theme.dot) }
        }
        page.addView(label(title, 22f, theme.text, bold = true).heading(), margins(24f, 22f, 24f, 0f))
        page.addView(label(subtitle, 13f, theme.muted), margins(24f, 4f, 24f, 14f))
        page.addView(line(), LinearLayout.LayoutParams(MATCH_PARENT, dp(1f)))

        val body = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24f), dp(18f), dp(24f), dp(20f))
        }
        body.addView(label(summary, 15f, theme.text, bold = true).apply {
            background = rounded(theme.bg, 12f)
            setPadding(dp(16f), dp(14f), dp(16f), dp(14f))
        }, margins(0f, 0f, 0f, 4f))
        for (i in sections.indices step 2) {
            body.addView(label(sections[i], 15f, theme.accentText, bold = true).heading(), margins(0f, 18f, 0f, 4f))
            body.addView(label(withTiers(sections[i + 1]), 14f, theme.text).apply {
                setLinkTextColor(theme.accentText)
                Linkify.addLinks(this, Linkify.EMAIL_ADDRESSES)
                Linkify.addLinks(this, LINK, "https://")
            }, margins(0f, 0f, 0f, 0f))
        }
        extra?.let { (name, action) ->
            body.addView(label(name, 15f, theme.accentText, bold = true).asButton(action).apply {
                background = rounded(theme.bg, 24f).apply { setStroke(dp(1.5f), theme.accentText) }
            }, margins(0f, 20f, 0f, 0f))
        }
        page.addView(ScrollView(context).apply { addView(body) }, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT, 1f))

        page.addView(line(), LinearLayout.LayoutParams(MATCH_PARENT, dp(1f)))
        page.addView(label(context.getString(R.string.close), 16f, Theme.GLYPH, bold = true).asButton { dismiss() }.apply {
            background = rounded(theme.accent, 24f)
        }, margins(24f, 14f, 24f, 16f))

        setContentView(page)
        window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setDimAmount(0.7f)
            setLayout(min(context.resources.displayMetrics.widthPixels - dp(32f), dp(520f)), WRAP_CONTENT)
        }
    }

    /** Leaves some of the game visible above and below, however long the text is. */
    private class Page(context: Context) : LinearLayout(context) {
        override fun onMeasure(widthSpec: Int, heightSpec: Int) {
            val limit = (resources.displayMetrics.heightPixels * 0.86f).toInt()
            val height = if (MeasureSpec.getMode(heightSpec) == MeasureSpec.UNSPECIFIED) limit else min(limit, MeasureSpec.getSize(heightSpec))
            super.onMeasure(widthSpec, MeasureSpec.makeMeasureSpec(height, MeasureSpec.AT_MOST))
        }
    }

    private fun dp(v: Float) = (v * context.resources.displayMetrics.density + 0.5f).toInt()

    private fun rounded(color: Int, radius: Float) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
    }

    private fun line() = View(context).apply { setBackgroundColor(theme.dot) }

    /** Replaces [TIERS] with one line per difficulty: a stripe like in the level list, and the name. */
    private fun withTiers(s: String): CharSequence {
        val at = s.indexOf(TIERS)
        if (at < 0) return s
        val list = SpannableStringBuilder()
        for (tier in Tier.entries) {
            if (list.isNotEmpty()) list.append("\n")
            val from = list.length
            list.append("\u258C ${tier.label}")
            list.setSpan(ForegroundColorSpan(theme.tiers[tier.ordinal]), from, list.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            list.setSpan(StyleSpan(Typeface.BOLD), from, list.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        return SpannableStringBuilder(s).replace(at, at + TIERS.length, list)
    }

    private fun label(s: CharSequence, size: Float, color: Int, bold: Boolean = false) = TextView(context).apply {
        text = s
        setTextColor(color)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, size)
        setLineSpacing(0f, 1.15f)
        if (bold) typeface = Typeface.DEFAULT_BOLD
    }

    private fun TextView.asButton(action: () -> Unit) = apply {
        gravity = Gravity.CENTER
        minHeight = dp(48f)
        accessibilityDelegate = object : View.AccessibilityDelegate() {
            override fun onInitializeAccessibilityNodeInfo(host: View, info: AccessibilityNodeInfo) {
                super.onInitializeAccessibilityNodeInfo(host, info)
                info.className = "android.widget.Button"
            }
        }
        setOnClickListener { action() }
    }

    private fun TextView.heading() = apply { if (Build.VERSION.SDK_INT >= 28) isAccessibilityHeading = true }

    private fun margins(l: Float, t: Float, r: Float, b: Float) =
        LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { setMargins(dp(l), dp(t), dp(r), dp(b)) }
}
