package com.eggfine.xgo.feed

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.eggfine.xgo.Label
import com.eggfine.xgo.navigation.dp
import androidx.core.view.isVisible
import kotlin.math.min

/** An already-visible quote, detached from the parent post's action buttons. */
internal class QuoteCard @JvmOverloads constructor(
    context: Context, private val nested: Boolean = false,
) : LinearLayout(context) {
    private val face = PostImage(context)
    private val preview = PostImage(context)
    private val byline = TextView(context)
    private val summary = TextView(context)
    private var author = ""
    private val language = resources.configuration.locales[0].language
    private fun dp(value: Int) = context.dp(value.toFloat())
    private fun rounded(radius: Int) = GradientDrawable().apply {
        setColor(0x18ffffff)
        cornerRadius = dp(radius).toFloat()
    }

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        isFocusable = true
        setPaddingRelative(dp(12), dp(10), dp(12), dp(10))
        val main = LinearLayout(context).apply {
            orientation = VERTICAL
            gravity = Gravity.CENTER_VERTICAL
        }
        addView(main, LayoutParams(0, LayoutParams.MATCH_PARENT, 1f))
        val header = LinearLayout(context).apply { gravity = Gravity.CENTER_VERTICAL }
        main.addView(header, LayoutParams(LayoutParams.MATCH_PARENT, dp(23)))
        face.apply {
            background = rounded(20)
            clipToOutline = true
            scaleType = ImageView.ScaleType.CENTER_CROP
        }
        header.addView(face, LayoutParams(dp(21), dp(21)))
        byline.apply {
            typeface = Typeface.DEFAULT_BOLD
            includeFontPadding = false
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f * fontScale())
            ellipsize = TextUtils.TruncateAt.END
            maxLines = 1
        }
        header.addView(byline, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(7) })
        summary.apply {
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, (if (nested) 14f else 15f) * fontScale())
            includeFontPadding = false
            setLineSpacing(0f, 1.16f)
            ellipsize = TextUtils.TruncateAt.END
        }
        main.addView(summary, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
            .apply { topMargin = dp(6) })
        preview.apply {
            background = rounded(9)
            clipToOutline = true
            scaleType = ImageView.ScaleType.CENTER_CROP
        }
        addView(preview, LayoutParams(dp(55), dp(55)).apply { marginStart = dp(9) })
    }

    private fun fontScale() = resources.configuration.fontScale.coerceIn(.9f, 1.16f)

    private fun fit(width: Int, available: Int): Int {
        val extra = if (preview.isVisible) dp(64) else 0
        val textWidth = width - paddingLeft - paddingRight - extra
        if (available <= 0 || textWidth <= 0) return 0
        val spec = MeasureSpec.makeMeasureSpec(textWidth, MeasureSpec.EXACTLY)
        // A font's nominal line height can be shorter than the actual CJK glyphs.
        var count = min(if (nested) 3 else 5, available / summary.lineHeight.coerceAtLeast(1) + 1)
        while (count > 0) {
            if (summary.maxLines != count) summary.maxLines = count
            summary.measure(spec, MeasureSpec.UNSPECIFIED)
            if (summary.measuredHeight <= available) return summary.measuredHeight
            count = min(count - 1, summary.lineCount - 1)
        }
        return 0
    }

    fun preferredHeight(width: Int): Int {
        val text = fit(width, dp(if (nested) 76 else 108))
        return maxOf(dp(48), dp(51) + text, if (preview.isVisible) dp(78) else 0)
    }

    fun bind(ref: QuotedPost, images: PostImages, report: (Throwable) -> Unit, dark: Boolean) {
        byline.setTextColor(if (dark) Color.WHITE else 0xff15181d.toInt())
        summary.setTextColor(if (dark) 0xffdadce1.toInt() else 0xff3c444f.toInt())
        background = android.graphics.drawable.RippleDrawable(
            android.content.res.ColorStateList.valueOf(if (dark) 0x20ffffff else 0x15000000),
            GradientDrawable().apply {
                setColor(when {
                    !dark -> 0xfff3f5f7.toInt()
                    nested -> 0xff1c1e22.toInt()
                    else -> 0xff26282c.toInt()
                })
                cornerRadius = dp(14).toFloat()
                setStroke(1, if (dark) 0x30ffffff else 0x1a000000)
            }, null,
        )
        author = ref.author
        byline.text = author
        summary.text = ref.text.ifBlank { Label.MEDIA_POST.text(language) }
        face.bind(ref.avatar, images, report)
        preview.visibility = if (ref.photo != null) VISIBLE else GONE
        preview.bind(ref.photo?.url, images, report)
        contentDescription = listOf(Label.QUOTED.text(language), ref.author, summary.text).joinToString(", ")
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val h = MeasureSpec.getSize(heightMeasureSpec)
        val inset = min(dp(10), ((h - dp(29) - summary.lineHeight - dp(3)) / 2).coerceAtLeast(0))
        if (paddingTop != inset) setPaddingRelative(dp(12), inset, dp(12), inset)
        val room = h - dp(29) - 2 * inset
        val separate = fit(MeasureSpec.getSize(widthMeasureSpec), room) > 0
        summary.isVisible = separate
        val name = if (separate) author else "$author   ${summary.text}"
        if (byline.text.toString() != name) byline.text = name
        val thumb = min(dp(55), (h - paddingTop - paddingBottom).coerceAtLeast(0))
        preview.layoutParams.apply { width = thumb; height = thumb }
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
    }
}
