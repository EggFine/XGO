package com.eggfine.xgo.feed

import android.app.AlertDialog
import android.app.DownloadManager
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import androidx.core.net.toUri
import android.os.Environment
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import com.eggfine.xgo.Label
import com.eggfine.xgo.Metric
import com.eggfine.xgo.SessionReport
import com.eggfine.xgo.navigation.dp
import java.net.URI
import java.util.concurrent.Executors

internal data class ClipVariant(val url: String, val mime: String, val rate: Int)

internal data class SaveFile(val url: String, val suffix: String, val index: Int) {
    val movie get() = suffix == "mp4"
}

internal object MediaSource {
    private fun trusted(url: String, host: String): URI? {
        if (url.length > 4096) return null
        val uri = runCatching { URI(url) }.getOrNull() ?: return null
        return uri.takeIf {
            it.scheme == "https" && host.equals(it.host, ignoreCase = true) &&
                it.rawUserInfo == null && it.port == -1 && it.rawFragment == null &&
                it.rawPath.isNotBlank() && ".." !in it.path && '\\' !in it.path
        }
    }

    fun photo(url: String, original: Boolean, index: Int): SaveFile? {
        val uri = trusted(url, "pbs.twimg.com") ?: return null
        if (!uri.rawPath.startsWith("/media/") || uri.path.substringAfter("/media/").isBlank()) return null
        val query = uri.rawQuery.orEmpty().split('&').filter { it.isNotBlank() }
        val ext = (query.firstOrNull { it.startsWith("format=") }?.substringAfter('=')
            ?: uri.path.substringAfterLast('.', "jpg")).lowercase()
        if (ext !in setOf("jpg", "jpeg", "png", "webp", "gif")) return null
        val address = if (original) {
            val parts = query.filterNot { it.startsWith("name=") } + "name=orig"
            url.substringBefore('?') + "?" + parts.joinToString("&")
        } else url
        return SaveFile(address, ext, index)
    }

    fun movie(variants: List<ClipVariant>, index: Int): SaveFile? {
        val file = variants.filter { it.mime.equals("video/mp4", true) && it.rate >= 0 &&
            trusted(it.url, "video.twimg.com")?.path?.endsWith(".mp4", true) == true }
            .maxByOrNull { it.rate } ?: return null
        return SaveFile(file.url, "mp4", index)
    }
}

/** Runs in X, after a deliberate user selection. No cookies, storage permission or background scraping. */
internal class SaveMenu(
    private val files: List<SaveFile>, private val batch: Boolean, private val stats: SessionReport?,
) {
    private val names = listOf(Label.SAVE_PHOTO, Label.SAVE_MOVIE)

    fun show(view: View, current: Int?) {
        val ctx = view.context
        val language = ctx.resources.configuration.locales[0].language
        val photos = files.filterNot { it.movie }
        val ordered = files.sortedByDescending { it.index == current }
        val choices = ordered.map { listOf(it) }.toMutableList()
        if (batch && photos.size > 1) choices += photos
        val labels = choices.map { list ->
            val first = list.first()
            if (list.size > 1) Label.SAVE_ALL.text(language) + " (" + list.size + ")"
            else names[if (first.movie) 1 else 0].text(language) +
                if (files.size > 1) "  " + (first.index + 1) else ""
        }
        runCatching {
            AlertDialog.Builder(ctx).setTitle(Label.MEDIA.text(language))
                .setItems(labels.toTypedArray()) { _, which -> queue(ctx.applicationContext, choices[which], language) }
                .setNegativeButton(android.R.string.cancel, null).show()
        }.onFailure { Toast.makeText(ctx, Label.UNAVAILABLE.text(language), Toast.LENGTH_SHORT).show() }
    }

    private fun queue(context: Context, selected: List<SaveFile>, language: String) {
        executor.execute {
            val count = selected.count { file ->
                runCatching {
                    val name = "XGO_${System.currentTimeMillis()}_${file.index + 1}.${file.suffix}"
                    val request = DownloadManager.Request(file.url.toUri())
                        .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "XGO/$name")
                        .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                        .setTitle(name)
                    check(context.getSystemService(DownloadManager::class.java).enqueue(request) > 0L)
                    stats?.hit(Metric.SAVED)
                }.isSuccess
            }
            context.mainExecutor.execute {
                val message = (if (count > 0) Label.QUEUED else Label.QUEUE_FAIL).text(language)
                Toast.makeText(context, "$message  $count/${selected.size}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    companion object {
        private val executor by lazy { Executors.newSingleThreadExecutor() }
    }
}

internal class SaveButton(context: Context) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val path = Path()
    private val d = resources.displayMetrics.density

    init {
        contentDescription = Label.MEDIA.text(resources.configuration.locales[0].language)
        isFocusable = true
        layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val size = context.dp(46f)
        setMeasuredDimension(resolveSize(size, widthMeasureSpec), resolveSize(size, heightMeasureSpec))
    }

    override fun onDraw(canvas: Canvas) {
        val x = width / 2f
        val y = height / 2f
        paint.color = if (isPressed) 0xbb000000.toInt() else 0x83000000.toInt()
        paint.style = Paint.Style.FILL
        canvas.drawCircle(x, y, d * 15, paint)
        paint.color = 0xffffffff.toInt()
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = d * 1.7f
        path.rewind()
        path.moveTo(x, y - 7*d); path.lineTo(x, y + 2*d)
        path.moveTo(x - 4*d, y - 1*d); path.lineTo(x, y + 3*d); path.lineTo(x + 4*d, y - 1*d)
        path.moveTo(x - 6*d, y + 4*d); path.lineTo(x - 6*d, y + 7*d)
        path.lineTo(x + 6*d, y + 7*d); path.lineTo(x + 6*d, y + 4*d)
        canvas.drawPath(path, paint)
    }
}
