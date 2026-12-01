package com.example.ui.components

import android.annotation.SuppressLint
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.remote.WebViewHtmlFetcher
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.KuramaGreen
import com.example.ui.theme.TextSecondary
import org.json.JSONTokener

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun CloudflareVerifyDialog(
  targetUrl: String,
  onDismiss: () -> Unit,
  onVerified: (loadedUrl: String, capturedHtml: String?) -> Unit,
) {
  var webViewRef by remember { mutableStateOf<WebView?>(null) }
  var currentLoadedUrl by remember { mutableStateOf(targetUrl) }
  var pageReady by remember { mutableStateOf(false) }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier = Modifier.fillMaxSize().padding(12.dp),
      shape = RoundedCornerShape(16.dp),
      color = DarkSurface,
    ) {
      Column(modifier = Modifier.fillMaxSize()) {
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .background(DarkBackground)
              .padding(horizontal = 12.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = if (pageReady) "Halaman Siap!" else "Verifikasi Browser",
              style = MaterialTheme.typography.titleMedium,
              color = if (pageReady) KuramaGreen else Color.White,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text =
                if (pageReady) "Ketuk Selesai untuk memuat ke UI aplikasi."
                else "Selesaikan verifikasi Cloudflare jika muncul, lalu ketuk Selesai.",
              style = MaterialTheme.typography.bodyMedium,
              color = TextSecondary,
            )
          }
          Spacer(modifier = Modifier.width(8.dp))
          Button(
            onClick = {
              CookieManager.getInstance().flush()
              val wv = webViewRef
              if (wv != null) {
                wv.evaluateJavascript(
                  "(function(){return document.documentElement?document.documentElement.outerHTML:'';})();",
                ) { raw ->
                  val html =
                    runCatching {
                      if (raw.isNullOrBlank() || raw == "null") null
                      else JSONTokener(raw).nextValue()?.toString()
                    }.getOrNull()
                  onVerified(wv.url ?: currentLoadedUrl, html)
                }
              } else {
                onVerified(currentLoadedUrl, null)
              }
            },
            colors = ButtonDefaults.buttonColors(containerColor = KuramaGreen, contentColor = Color.Black),
            modifier = Modifier.testTag("cloudflare_done_button"),
          ) {
            Icon(Icons.Rounded.Check, contentDescription = null)
            Spacer(modifier = Modifier.width(4.dp))
            Text("Selesai", fontWeight = FontWeight.Bold)
          }
          IconButton(onClick = onDismiss) {
            Icon(Icons.Rounded.Close, contentDescription = "Tutup", tint = Color.White)
          }
        }

        DisposableEffect(Unit) {
          onDispose {
            webViewRef?.let { wv ->
              runCatching {
                (wv.parent as? ViewGroup)?.removeView(wv)
                wv.stopLoading()
                wv.loadUrl("about:blank")
                wv.onPause()
                wv.removeAllViews()
                wv.destroy()
              }
            }
            webViewRef = null
          }
        }

        AndroidView(
          factory = { ctx ->
            WebView(ctx).apply {
              CookieManager.getInstance().setAcceptCookie(true)
              CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
              settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                javaScriptCanOpenWindowsAutomatically = false
                setSupportMultipleWindows(false)
                userAgentString = WebViewHtmlFetcher.DESKTOP_USER_AGENT
                cacheMode = WebSettings.LOAD_DEFAULT
              }
              webViewClient =
                object : WebViewClient() {
                  override fun onPageFinished(view: WebView?, url: String?) {
                    if (!url.isNullOrBlank()) currentLoadedUrl = url
                    view?.evaluateJavascript(
                      "(function(){return document.body?document.body.innerHTML.indexOf('/anime/')!==-1:false;})();",
                    ) { result ->
                      if (result == "true") {
                        pageReady = true
                      }
                    }
                  }

                  override fun onRenderProcessGone(
                    view: WebView?,
                    detail: RenderProcessGoneDetail?,
                  ): Boolean {
                    webViewRef = null
                    runCatching {
                      (view?.parent as? ViewGroup)?.removeView(view)
                      view?.destroy()
                    }
                    onDismiss()
                    return true
                  }
                }
              webViewRef = this
              loadUrl(targetUrl)
            }
          },
          modifier = Modifier.fillMaxWidth().weight(1f),
        )
        Spacer(modifier = Modifier.height(4.dp))
      }
    }
  }
}
