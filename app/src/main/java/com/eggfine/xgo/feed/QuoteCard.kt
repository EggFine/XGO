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

/** An already-visible quote, detached from the parent post's action buttons. */
internal class QuoteCard @JvmOverloads constructor(
    context: Context, private val nested: Boolean = false,
) : LinearLayout(context) {
    private val face = PostImage(context)
    private val preview = PostImage(context)
    private val byline = TextView(context)
    private val summary = TextView(context)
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
        background = GradientDrawable().apply {
            setColor(if (nested) 0xff222428.toInt() else 0xff292b30.toInt())
            cornerRadius = dp(15).toFloat()
            setStroke(1, 0x28ffffff)
        }
        setPaddingRelative(dp(12), dp(8), dp(12), dp(8))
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
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            includeFontPadding = false
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f)
            ellipsize = TextUtils.TruncateAt.END
            maxLines = 1
        }
        header.addView(byline, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(7) })
        summary.apply {
            setTextColor(0xffdadce1.toInt())
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, if (nested) 13f else 14.5f)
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

    fun bind(ref: QuotedPost, images: PostImages, report: (Throwable) -> Unit) {
        byline.text = ref.author
        summary.text = ref.text.ifBlank { Label.MEDIA_POST.text(language) }
        face.bind(ref.avatar, images, report)
        preview.visibility = if (ref.photo != null) VISIBLE else GONE
        preview.bind(ref.photo?.url, images, report)
        contentDescription = listOf(Label.QUOTED.text(language), ref.author, summary.text).joinToString(", ")
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val room = MeasureSpec.getSize(heightMeasureSpec) - dp(45)
        val count = (room / summary.lineHeight.coerceAtLeast(1)).coerceIn(1, if (nested) 3 else 5)
        if (summary.maxLines != count) summary.maxLines = count
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
    }
}
