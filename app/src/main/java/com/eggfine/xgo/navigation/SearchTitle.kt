package com.eggfine.xgo.navigation

import android.annotation.SuppressLint
import android.app.Dialog
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.text.InputType
import android.view.Gravity
import android.view.KeyEvent
import android.view.Window
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import com.eggfine.xgo.XTarget

internal val Context.night: Boolean
    get() = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES

/** Direct input is local until an explicit search, with no history provider. */
@SuppressLint("AppCompatCustomView")
internal class SearchTitle(context: Context) : EditText(context) {
    private var submitted: (() -> Unit)? = null
    private val outline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = context.dp(1.6f).toFloat()
        strokeCap = Paint.Cap.ROUND
    }

    init {
        isSaveEnabled = false
        importantForAutofill = IMPORTANT_FOR_AUTOFILL_NO
        inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_FILTER or
            InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
        isSingleLine = true
        imeOptions = EditorInfo.IME_ACTION_SEARCH or EditorInfo.IME_FLAG_NO_EXTRACT_UI or
            EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING
        hint = if (resources.configuration.locales[0].language == "zh") "搜索 X" else "Search X"
        gravity = Gravity.CENTER_VERTICAL or Gravity.START
        textSize = 15f
        minWidth = 0
        minimumWidth = 0
        minHeight = 0
        minimumHeight = 0
        setPaddingRelative(context.dp(37f), 0, context.dp(12f), 0)
        tint(context.night)
        setOnEditorActionListener { _, action, key ->
            val enter = key?.keyCode == KeyEvent.KEYCODE_ENTER && key.action == KeyEvent.ACTION_DOWN
            if (action != EditorInfo.IME_ACTION_SEARCH && !enter) return@setOnEditorActionListener false
            val query = text.toString().trim()
            if (query.isNotEmpty()) {
                val uri = Uri.Builder().scheme("https").authority("x.com")
                    .appendPath("search").appendQueryParameter("q", query).build()
                val intent = Intent(Intent.ACTION_VIEW, uri)
                    .setClassName(XTarget.PACKAGE, XTarget.MAIN_ACTIVITY)
                    .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
                try {
                    context.startActivity(intent)
                    context.getSystemService(InputMethodManager::class.java)?.hideSoftInputFromWindow(windowToken, 0)
                    clearFocus()
                    text.clear()
                    submitted?.invoke()
                } catch (_: android.content.ActivityNotFoundException) {
                    error = hint
                } catch (_: SecurityException) {
                    error = hint
                }
            }
            true
        }
    }

    fun tint(dark: Boolean) {
        outline.color = if (dark) 0xFFA3ACB5.toInt() else 0xFF536471.toInt()
        setTextColor(if (dark) Color.WHITE else Color.rgb(15, 20, 25))
        setHintTextColor(outline.color)
        background = GradientDrawable().apply {
            cornerRadius = context.dp(22f).toFloat()
            setColor(if (dark) 0xFF202327.toInt() else 0xFFEFF3F4.toInt())
        }
    }

    fun setEntryAction(open: (() -> Boolean)?) {
        val direct = open == null
        isFocusable = direct
        isFocusableInTouchMode = direct
        isCursorVisible = direct
        isLongClickable = direct
        showSoftInputOnFocus = direct
        setOnClickListener(if (open == null) null else OnClickListener {
            if (!open()) unavailable(context)
        })
        isClickable = true
    }

    companion object {
        fun unavailable(context: Context) {
            val message = if (context.resources.configuration.locales[0].language == "zh") {
                "X 暂时无法打开所选搜索页，请重试"
            } else "X could not open this search page. Try again."
            android.widget.Toast.makeText(context, message, android.widget.Toast.LENGTH_SHORT).show()
        }

        /** The bottom search icon also supports a direct, empty field. */
        fun showDirectInput(context: Context) {
            val dialog = Dialog(context)
            dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
            val field = SearchTitle(context).apply { submitted = dialog::dismiss }
            val container = LinearLayout(context).apply {
                gravity = Gravity.CENTER_VERTICAL
                val padding = context.dp(12f)
                setPadding(padding, padding, padding, padding)
                background = GradientDrawable().apply {
                    cornerRadius = context.dp(24f).toFloat()
                    setColor(if (context.night) 0xFF101114.toInt() else Color.WHITE)
                }
                addView(field, LinearLayout.LayoutParams(0, context.dp(44f), 1f))
                addView(TextView(context).apply {
                    text = if (resources.configuration.locales[0].language == "zh") "搜索" else "Search"
                    setTextColor(if (context.night) Color.WHITE else Color.BLACK)
                    textSize = 15f
                    setPadding(padding, 0, padding / 2, 0)
                    gravity = Gravity.CENTER
                    setOnClickListener { field.onEditorAction(EditorInfo.IME_ACTION_SEARCH) }
                }, LinearLayout.LayoutParams(-2, context.dp(48f)))
            }
            dialog.setContentView(container)
            dialog.setCanceledOnTouchOutside(true)
            dialog.window?.apply {
                setBackgroundDrawableResource(android.R.color.transparent)
                setGravity(Gravity.TOP)
                attributes = attributes.apply { y = context.dp(24f) }
                setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE)
            }
            dialog.show()
            dialog.window?.setLayout((context.resources.displayMetrics.widthPixels * .93f).toInt(), -2)
            field.requestFocus()
            field.post { context.getSystemService(InputMethodManager::class.java)?.showSoftInput(field, 0) }
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val available = (resources.configuration.screenWidthDp - 148).coerceIn(116, 264)
        super.onMeasure(
            MeasureSpec.makeMeasureSpec(resolveSize(context.dp(available.toFloat()), widthMeasureSpec), MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(resolveSize(context.dp(36f), heightMeasureSpec), MeasureSpec.EXACTLY),
        )
    }

    @SuppressLint("UseKtx") // Keep the host view independent of the app's AndroidX runtime.
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val density = resources.displayMetrics.density
        val cx = if (layoutDirection == LAYOUT_DIRECTION_RTL) width - 20 * density else 19 * density
        val cy = height / 2f - density
        canvas.save()
        canvas.translate(scrollX + cx, scrollY + cy)
        canvas.scale(density, density)
        outline.strokeWidth = 1.65f
        canvas.drawCircle(0f, 0f, 6f, outline)
        canvas.drawLine(4.5f, 4.5f, 8f, 8f, outline)
        canvas.restore()
    }
}
