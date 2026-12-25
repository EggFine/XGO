package com.eggfine.xgo

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.eggfine.shadow.ui.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val BINANCE_ID = "541486885"

private enum class Channel(val app: String, val open: Int, val missing: Int) {
    WECHAT("com.tencent.mm", R.string.open_wechat, R.string.wechat_isnt_installed),
    ALIPAY("com.eg.android.AlipayGphone", R.string.open_alipay, R.string.alipay_isnt_installed),
    USDT("com.binance.dev", R.string.open_binance, R.string.binance_isnt_installed),
}

@Composable
internal fun SupportSheet(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var channel by rememberSaveable { mutableStateOf(Channel.WECHAT) }
    var saving by remember { mutableStateOf(false) }
    var saved by remember { mutableStateOf<Channel?>(null) }
    val wechat = channel == Channel.WECHAT
    val drawable = if (wechat) R.drawable.qr_sponsor_wechat else R.drawable.qr_sponsor_alipay
    fun notify(message: Int) = Toast.makeText(context, message, Toast.LENGTH_SHORT).show()

    ShadowSheet(stringResource(R.string.support_xgo), stringResource(R.string.close), onDismiss) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            ShadowSegments(
                listOf(stringResource(R.string.wechat_pay), stringResource(R.string.alipay), "USDT"),
                channel.ordinal,
                onSelected = { channel = Channel.entries[it] },
            )
            if (channel == Channel.USDT) {
                ShadowText(stringResource(R.string.binance_id), style = Shadow.type.label, color = Shadow.colors.muted)
                SelectionContainer {
                    ShadowText(
                        BINANCE_ID, style = Shadow.type.display.copy(
                            fontSize = 34.sp, fontWeight = FontWeight.SemiBold, textDirection = TextDirection.Ltr,
                        ),
                    )
                }
                ShadowText(
                    stringResource(R.string.binance_steps),
                    style = Shadow.type.label.copy(textAlign = TextAlign.Center), color = Shadow.colors.muted,
                )
            } else {
                Image(
                    painter = painterResource(drawable),
                    contentDescription = stringResource(if (wechat) R.string.wechat_pay_qr_code else R.string.alipay_qr_code),
                    modifier = Modifier.sizeIn(maxWidth = 285.dp, maxHeight = 312.dp).fillMaxWidth().background(Color.White),
                )
                if (saved == channel) {
                    ShadowText(stringResource(savedMessage(wechat)), style = Shadow.type.caption, color = Shadow.colors.muted)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (channel == Channel.USDT) {
                    ShadowButton(stringResource(R.string.copy_binance_id), Modifier.weight(1f), primary = true) {
                        context.getSystemService(ClipboardManager::class.java)
                            .setPrimaryClip(ClipData.newPlainText("Binance ID", BINANCE_ID))
                        notify(R.string.binance_id_copied)
                    }
                } else {
                    ShadowButton(
                        stringResource(R.string.save_qr_code_gallery), Modifier.weight(1f),
                        enabled = !saving, primary = true,
                    ) {
                        val source = channel
                        val resource = drawable
                        saving = true
                        scope.launch {
                            try {
                                val done = withContext(Dispatchers.IO) {
                                    saveQr(context, resource, source == Channel.WECHAT)
                                }
                                if (done) saved = source
                                notify(if (done) savedMessage(source == Channel.WECHAT) else R.string.couldnt_save_qr_code_try_again)
                            } finally {
                                saving = false
                            }
                        }
                    }
                }
                ShadowButton(stringResource(channel.open), Modifier.weight(1f)) {
                    if (!launch(context, channel)) notify(channel.missing)
                }
            }
        }
    }
}

private fun savedMessage(wechat: Boolean) =
    if (wechat) R.string.wechat_pay_qr_code_saved else R.string.alipay_qr_code_saved_your_gallery

/** Copy the original file as-is. Publish only after the write succeeds. */
private fun saveQr(context: Context, resource: Int, wechat: Boolean): Boolean {
    val resolver = context.contentResolver
    val prefix = if (wechat) "WeChat" else "Alipay"
    val suffix = if (wechat) "png" else "jpg"
    val values = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, "XGO_${prefix}_${System.currentTimeMillis()}.$suffix")
        put(MediaStore.Images.Media.MIME_TYPE, if (wechat) "image/png" else "image/jpeg")
        put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/XGO")
        put(MediaStore.Images.Media.IS_PENDING, 1)
    }
    val uri = runCatching { resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) }.getOrNull()
        ?: return false
    return runCatching {
        context.resources.openRawResource(resource).use { input ->
            checkNotNull(resolver.openOutputStream(uri)).use { output -> check(input.copyTo(output) > 0) }
        }
        val done = ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }
        check(resolver.update(uri, done, null, null) == 1)
        true
    }.onFailure { runCatching { resolver.delete(uri, null, null) } }.getOrDefault(false)
}

private fun launch(context: Context, channel: Channel): Boolean {
    val intents = buildList {
        context.packageManager.getLaunchIntentForPackage(channel.app)?.let { add(it) }
        when (channel) {
            Channel.WECHAT -> {
                add(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                    .setClassName(channel.app, "com.tencent.mm.ui.LauncherUI"))
                add(Intent(Intent.ACTION_VIEW, "weixin://".toUri()).setPackage(channel.app))
            }
            Channel.ALIPAY -> {
                add(Intent(Intent.ACTION_VIEW, "alipays://platformapi/startapp?saId=10000007".toUri()).setPackage(channel.app))
                add(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                    .setClassName(channel.app, "com.eg.android.AlipayGphone.AlipayLogin"))
                add(Intent(Intent.ACTION_VIEW, "alipays://".toUri()).setPackage(channel.app))
            }
            Channel.USDT -> Unit
        }
    }
    return intents.any { intent -> runCatching { context.startActivity(intent) }.isSuccess }
}
