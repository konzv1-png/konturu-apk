package com.example.data.remote

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONTokener
import java.io.ByteArrayInputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

class CloudflareChallengeException(val url: String, message: String) : Exception(message)

class WebViewHtmlFetcher(private val context: Context) {

  // Cache HTML captured directly from interactive WebView verification for instant reuse
  private val verifiedHtmlCache = ConcurrentHashMap<String, Pair<Long, String>>()
  private val preferWebViewHosts = ConcurrentHashMap<String, Boolean>()

  val okHttpClient: OkHttpClient =
    OkHttpClient.Builder()
      .dns(DohDns())
      .connectionPool(ConnectionPool(10, 5, TimeUnit.MINUTES))
      .connectTimeout(8, TimeUnit.SECONDS)
      .readTimeout(12, TimeUnit.SECONDS)
      .followRedirects(true)
      .followSslRedirects(true)
      .addInterceptor { chain ->
        val original = chain.request()
        val cookie =
          runCatching { CookieManager.getInstance().getCookie(original.url.toString()) }.getOrNull()
        val builder =
          original
            .newBuilder()
            .header("User-Agent", DESKTOP_USER_AGENT)
            .apply {
              if (original.header("Accept") == null) {
                header(
                  "Accept",
                  "text/html,application/xhtml+xml,application/xml;q=0.9,image/avif,image/webp,*/*;q=0.8",
                )
              }
            }
            .header("Accept-Language", "id-ID,id;q=0.9,en-US;q=0.8,en;q=0.7")
        if (!cookie.isNullOrBlank()) {
          builder.header("Cookie", cookie)
        }
        chain.proceed(builder.build())
      }
      .build()

  private val shortResolveClient: OkHttpClient =
    okHttpClient.newBuilder()
      .connectTimeout(6, TimeUnit.SECONDS)
      .readTimeout(8, TimeUnit.SECONDS)
      .callTimeout(12, TimeUnit.SECONDS)
      .build()

  fun storeVerifiedHtml(url: String, html: String) {
    if (html.isNotBlank() && !looksLikeCloudflareChallenge(html)) {
      preferWebViewHosts.remove(extractHost(url))
      verifiedHtmlCache[normalizeCacheKey(url)] = Pair(System.currentTimeMillis(), html)
    }
  }

  suspend fun fetchHtml(
    url: String,
    referer: String? = null,
    forceWebView: Boolean = false,
  ): String {
    if (!forceWebView) {
      val cached = verifiedHtmlCache[normalizeCacheKey(url)]
      if (cached != null && System.currentTimeMillis() - cached.first < 90_000L) {
        return cached.second
      }
    }

    val host = extractHost(url)
    var lastException: Throwable? = null
    var lastCode = 0
    var lastBody = ""

    // 1. Try fast OkHttp with DoH + synced cookies first unless this specific host requires WebView
    if (preferWebViewHosts[host] != true && !forceWebView) {
      withContext(Dispatchers.IO) {
        runCatching {
          val reqBuilder = Request.Builder().url(url).get()
          if (!referer.isNullOrBlank()) {
            reqBuilder.header("Referer", referer)
          }
          okHttpClient.newCall(reqBuilder.build()).execute().use { resp ->
            lastCode = resp.code
            lastBody = resp.body?.string().orEmpty()
          }
        }.onFailure { lastException = it }
      }

      if (lastCode in 200..299 && lastBody.isNotBlank() && !looksLikeCloudflareChallenge(lastBody)) {
        return lastBody
      }
      if (lastCode == 403 || lastCode == 503 || looksLikeCloudflareChallenge(lastBody)) {
        preferWebViewHosts[host] = true
      }
    }

    // 2. Fallback to offscreen WebView (waits up to 9s for Cloudflare JS challenge or SPA hydration)
    val webResult = fetchViaOffscreenWebView(url)
    if (webResult.html != null && !looksLikeCloudflareChallenge(webResult.html)) {
      preferWebViewHosts.remove(host)
      return webResult.html
    }

    if (looksLikeCloudflareChallenge(webResult.html.orEmpty()) ||
      looksLikeCloudflareChallenge(lastBody) ||
      lastCode == 403 ||
      lastCode == 503 ||
      webResult.httpStatus == 403 ||
      webResult.httpStatus == 503
    ) {
      throw CloudflareChallengeException(
        url = url,
        message =
          "Server (${extractHost(url)}) dilindungi Cloudflare. Ketuk 'Verifikasi Browser' untuk membuka akses.",
      )
    }

    val reason =
      webResult.errorMessage
        ?: lastException?.localizedMessage
        ?: if (lastCode > 0) "HTTP $lastCode" else "Koneksi timeout"
    throw IllegalStateException(
      "Gagal memuat ${extractHost(url)}: $reason. Coba 'Verifikasi Browser' atau ubah domain di tab Me.",
    )
  }

  private data class WebFetchResult(
    val html: String? = null,
    val httpStatus: Int = 0,
    val errorMessage: String? = null,
  )

  @SuppressLint("SetJavaScriptEnabled")
  private suspend fun fetchViaOffscreenWebView(targetUrl: String): WebFetchResult {
    return withTimeoutOrNull(9_000L) {
      withContext(Dispatchers.Main) {
        suspendCancellableCoroutine { cont ->
          val webView = WebView(context.applicationContext)
          val handler = Handler(Looper.getMainLooper())
          var finished = false
          var lastHttpStatus = 0
          var mainFrameError: String? = null

          fun finish(result: WebFetchResult) {
            if (!finished) {
              finished = true
              handler.removeCallbacksAndMessages(null)
              safeDestroyWebView(webView)
              if (cont.isActive) cont.resume(result)
            }
          }

          CookieManager.getInstance().setAcceptCookie(true)
          CookieManager.getInstance().setAcceptThirdPartyCookies(webView, true)
          configureOffscreenWebView(webView)

          fun pollDom(attempt: Int) {
            if (finished) return
            webView.evaluateJavascript(
              "(function(){return document.documentElement?document.documentElement.outerHTML:'';})();",
            ) { raw ->
              if (finished) return@evaluateJavascript
              val html = decodeJsString(raw).orEmpty()
              val isErrorPage =
                html.contains("ERR_NAME_NOT_RESOLVED", ignoreCase = true) ||
                  html.contains("ERR_CONNECTION", ignoreCase = true) ||
                  html.contains("Webpage not available", ignoreCase = true)
              if (isErrorPage || mainFrameError != null) {
                finish(WebFetchResult(html = null, httpStatus = lastHttpStatus, errorMessage = mainFrameError ?: "Halaman tidak dapat dijangkau"))
                return@evaluateJavascript
              }

              val isCf = looksLikeCloudflareChallenge(html)
              val hasContent = html.contains("/anime/") || html.contains("kuramanime", ignoreCase = true)
              if (!isCf && hasContent && html.length > 1500) {
                CookieManager.getInstance().flush()
                finish(WebFetchResult(html = html, httpStatus = 200))
              } else if (attempt >= 14) {
                CookieManager.getInstance().flush()
                finish(
                  WebFetchResult(
                    html = html.takeIf { it.length > 300 },
                    httpStatus = if (isCf) 403 else lastHttpStatus,
                  ),
                )
              } else {
                handler.postDelayed({ pollDom(attempt + 1) }, 400L)
              }
            }
          }

          webView.webViewClient =
            object : WebViewClient() {
              override fun shouldInterceptRequest(
                view: WebView?,
                request: WebResourceRequest?,
              ): WebResourceResponse? {
                val reqUrl = request?.url?.toString().orEmpty()
                if (isAdUrl(reqUrl)) return emptyAdResponse()
                return super.shouldInterceptRequest(view, request)
              }

              override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?,
              ) {
                if (request?.isForMainFrame == true) {
                  mainFrameError = error?.description?.toString() ?: "Kesalahan jaringan"
                }
              }

              override fun onReceivedHttpError(
                view: WebView?,
                request: WebResourceRequest?,
                errorResponse: WebResourceResponse?,
              ) {
                if (request?.isForMainFrame == true) {
                  lastHttpStatus = errorResponse?.statusCode ?: 0
                }
              }

              override fun onPageFinished(view: WebView?, url: String?) {
                if (finished) return
                handler.removeCallbacksAndMessages(null)
                handler.postDelayed({ pollDom(0) }, 180L)
              }

              override fun onRenderProcessGone(
                view: WebView?,
                detail: RenderProcessGoneDetail?,
              ): Boolean {
                finish(WebFetchResult(html = null, httpStatus = lastHttpStatus, errorMessage = "Renderer terhenti"))
                return true
              }
            }

          cont.invokeOnCancellation {
            handler.post {
              if (!finished) {
                finished = true
                handler.removeCallbacksAndMessages(null)
                safeDestroyWebView(webView)
              }
            }
          }

          webView.loadUrl(targetUrl)
        }
      }
    } ?: WebFetchResult(errorMessage = "Waktu koneksi habis (timeout)")
  }

  data class SniffedStreamResult(
    val directVideoUrls: List<Pair<String, String>> = emptyList(), // url to quality
    val embedIframeUrls: List<String> = emptyList(),
    val renderedHtml: String = "",
  )

  @SuppressLint("SetJavaScriptEnabled")
  suspend fun extractStreamsViaWebView(watchUrl: String, referer: String): SniffedStreamResult {
    return withTimeoutOrNull(9_000L) {
      withContext(Dispatchers.Main) {
        suspendCancellableCoroutine { cont ->
          val webView = WebView(context.applicationContext)
          val handler = Handler(Looper.getMainLooper())
          var finished = false
          val directFound = LinkedHashMap<String, String>()
          val iframesFound = LinkedHashSet<String>()

          fun finish(html: String = "") {
            if (!finished) {
              finished = true
              handler.removeCallbacksAndMessages(null)
              safeDestroyWebView(webView)
              if (cont.isActive) {
                cont.resume(
                  SniffedStreamResult(
                    directVideoUrls = directFound.entries.map { it.key to it.value },
                    embedIframeUrls = iframesFound.toList(),
                    renderedHtml = html,
                  ),
                )
              }
            }
          }

          CookieManager.getInstance().setAcceptCookie(true)
          CookieManager.getInstance().setAcceptThirdPartyCookies(webView, true)
          configureOffscreenWebView(webView, allowMediaPlayback = true)

          fun pollPlayer(attempt: Int) {
            if (finished) return
            if (directFound.isNotEmpty()) {
              finish()
              return
            }
            val js =
              """
              (function(){
                try {
                  var btns = document.querySelectorAll('button, a, #activateStream, .activate-stream');
                  for (var i = 0; i < btns.length; i++) {
                    var txt = (btns[i].innerText || '').toLowerCase();
                    if (txt.indexOf('tonton') !== -1 || txt.indexOf('aktifkan') !== -1 || txt.indexOf('muat player') !== -1 || btns[i].id === 'activateStream') {
                      if (!btns[i].dataset.kClicked) {
                        btns[i].dataset.kClicked = '1';
                        btns[i].click();
                      }
                    }
                  }
                } catch(e) {}
                var vids = [];
                document.querySelectorAll('video, audio').forEach(function(m) {
                  try { m.muted = true; m.volume = 0; if (!m.paused && m.pause) m.pause(); } catch(e) {}
                });
                document.querySelectorAll('video, video source').forEach(function(el) {
                  var s = el.currentSrc || el.src || el.getAttribute('src') || el.getAttribute('data-src') || '';
                  if (s && s.indexOf('http') === 0) vids.push(s + '|' + (el.getAttribute('size') || el.getAttribute('label') || 'HD'));
                });
                var frms = [];
                document.querySelectorAll('#player iframe, .anime__video__player iframe, main iframe, iframe').forEach(function(el) {
                  var s = el.src || el.getAttribute('data-src') || '';
                  if (s && s.indexOf('http') === 0) frms.push(s);
                });
                return JSON.stringify({vids: vids, frms: frms, html: document.documentElement ? document.documentElement.outerHTML : ''});
              })();
              """.trimIndent()

            webView.evaluateJavascript(js) { raw ->
              if (finished) return@evaluateJavascript
              val decoded = decodeJsString(raw)
              if (!decoded.isNullOrBlank()) {
                runCatching {
                  val obj = org.json.JSONObject(decoded)
                  val vids = obj.optJSONArray("vids")
                  if (vids != null) {
                    for (i in 0 until vids.length()) {
                      val parts = vids.optString(i).split("|")
                      val u = parts.getOrNull(0).orEmpty()
                      val q = parts.getOrNull(1).orEmpty().ifBlank { "HD" }
                      if (u.startsWith("http") && !isAdUrl(u)) {
                        directFound[u] = q
                      }
                    }
                  }
                  val frms = obj.optJSONArray("frms")
                  if (frms != null) {
                    for (i in 0 until frms.length()) {
                      val u = frms.optString(i)
                      if (u.startsWith("http") && !isAdUrl(u) && !isNonVideoIframeUrl(u)) {
                        iframesFound.add(u)
                      }
                    }
                  }
                  val html = obj.optString("html")
                  // Wait for a direct video stream first; only finish with iframes after giving JS >= ~1.8s to hydrate <video>
                  if (directFound.isNotEmpty() || (iframesFound.isNotEmpty() && attempt >= 6) || attempt >= 24) {
                    CookieManager.getInstance().flush()
                    finish(html)
                    return@evaluateJavascript
                  }
                }
              }
              if (attempt >= 24) {
                finish()
              } else {
                handler.postDelayed({ pollPlayer(attempt + 1) }, 280L)
              }
            }
          }

          webView.webViewClient =
            object : WebViewClient() {
              override fun shouldInterceptRequest(
                view: WebView?,
                request: WebResourceRequest?,
              ): WebResourceResponse? {
                val reqUrl = request?.url?.toString().orEmpty()
                if (isAdUrl(reqUrl)) return emptyAdResponse()
                val pd = extractPixeldrainDirectUrl(reqUrl)
                if (pd != null) {
                  directFound[pd] = "720p"
                  handler.post { finish() }
                } else if (isDirectMediaUrl(reqUrl)) {
                  directFound[reqUrl] = "HD"
                  handler.post { finish() }
                }
                return super.shouldInterceptRequest(view, request)
              }

              override fun onPageFinished(view: WebView?, url: String?) {
                if (finished) return
                handler.removeCallbacksAndMessages(null)
                handler.postDelayed({ pollPlayer(0) }, 120L)
              }

              override fun onRenderProcessGone(
                view: WebView?,
                detail: RenderProcessGoneDetail?,
              ): Boolean {
                finish()
                return true
              }
            }

          cont.invokeOnCancellation {
            handler.post {
              if (!finished) {
                finished = true
                handler.removeCallbacksAndMessages(null)
                safeDestroyWebView(webView)
              }
            }
          }

          webView.loadUrl(watchUrl, if (referer.isNotBlank()) mapOf("Referer" to referer) else emptyMap())
        }
      }
    } ?: SniffedStreamResult()
  }

  suspend fun resolveDirectMediaViaHttp(targetUrl: String, referer: String): Pair<String?, String> {
    extractPixeldrainDirectUrl(targetUrl)?.let { return Pair(it, "") }
    return withContext(Dispatchers.IO) {
      runCatching {
        val reqBuilder = Request.Builder().url(targetUrl).get()
        if (referer.isNotBlank()) reqBuilder.header("Referer", referer)
        shortResolveClient.newCall(reqBuilder.build()).execute().use { resp ->
          val finalUrl = resp.request.url.toString()
          extractPixeldrainDirectUrl(finalUrl)?.let { return@withContext Pair(it, "") }
          val contentType = resp.header("Content-Type").orEmpty().lowercase()
          val contentDisp = resp.header("Content-Disposition").orEmpty().lowercase()
          val contentLen = resp.header("Content-Length")?.toLongOrNull() ?: 0L
          val isBinaryVideo =
            contentType.startsWith("video/") ||
              contentType.contains("matroska") ||
              contentType.contains("mpegurl") ||
              (contentType.contains("octet-stream") && contentLen > 2_000_000L) ||
              contentDisp.contains(".mp4") ||
              contentDisp.contains(".mkv") ||
              isDirectMediaUrl(finalUrl)
          if (isBinaryVideo && !isAdUrl(finalUrl)) {
            return@withContext Pair(finalUrl, "")
          }
          val body =
            if (contentType.contains("text/html") || contentType.contains("text/plain") || contentType.isBlank()) {
              resp.body?.string().orEmpty()
            } else ""
          Pair(null, body)
        }
      }.getOrDefault(Pair(null, ""))
    }
  }

  suspend fun fetchJsonText(url: String): String? =
    withContext(Dispatchers.IO) {
      runCatching {
        val req = Request.Builder().url(url).header("Accept", "application/json").get().build()
        shortResolveClient.newCall(req).execute().use { resp ->
          if (resp.isSuccessful) resp.body?.string() else null
        }
      }.getOrNull()
    }

  suspend fun probePixeldrainDirectPlayable(apiFileUrl: String): Boolean =
    withContext(Dispatchers.IO) {
      runCatching {
        val req =
          Request.Builder()
            .url(apiFileUrl)
            .header("Range", "bytes=0-1023")
            .header("Accept", "*/*")
            .get()
            .build()
        shortResolveClient.newCall(req).execute().use { resp ->
          if (resp.code !in listOf(200, 206)) return@use false
          val ct = resp.header("Content-Type").orEmpty().lowercase()
          !ct.contains("text/html") && !ct.contains("application/json")
        }
      }.getOrDefault(false)
    }

  @SuppressLint("SetJavaScriptEnabled")
  suspend fun sniffMediaUrlFromEmbed(embedUrl: String, referer: String): String? {
    extractPixeldrainDirectUrl(embedUrl)?.let { return it }
    if (extractPixeldrainListId(embedUrl) != null) return embedUrl
    return withTimeoutOrNull(10_000L) {
      withContext(Dispatchers.Main) {
        suspendCancellableCoroutine { cont ->
          val webView = WebView(context.applicationContext)
          val handler = Handler(Looper.getMainLooper())
          var finished = false

          fun finish(mediaUrl: String?) {
            if (!finished) {
              finished = true
              handler.removeCallbacksAndMessages(null)
              safeDestroyWebView(webView)
              val normalized = mediaUrl?.let { extractPixeldrainDirectUrl(it) ?: it }
              if (cont.isActive) cont.resume(normalized)
            }
          }

          CookieManager.getInstance().setAcceptCookie(true)
          CookieManager.getInstance().setAcceptThirdPartyCookies(webView, true)
          configureOffscreenWebView(webView, allowMediaPlayback = true)

          webView.setDownloadListener { dlUrl, _, _, mime, _ ->
            if (!dlUrl.isNullOrBlank() && !isAdUrl(dlUrl) &&
              (isDirectMediaUrl(dlUrl) || extractPixeldrainDirectUrl(dlUrl) != null || mime.orEmpty().lowercase().contains("video") || mime.orEmpty().lowercase().contains("matroska"))
            ) {
              finish(dlUrl)
            }
          }

          fun pollEmbed(attempt: Int) {
            if (finished) return
            val js =
              """
              (function(){
                try {
                  window.open = function(u) { if (u) window.location.href = u; return null; };
                } catch(e) {}
                var cur = window.location.href || '';
                if (cur.toLowerCase().indexOf('pixeldrain.') !== -1) return cur;
                document.querySelectorAll('video, audio').forEach(function(m) {
                  try { m.muted = true; m.volume = 0; if (!m.paused && m.pause) m.pause(); } catch(e) {}
                });
                var v = document.querySelector('video source, video');
                if (v) {
                  var vs = v.currentSrc || v.src || v.getAttribute('src') || '';
                  if (vs && vs.indexOf('http') === 0) return vs;
                }
                var meta = document.querySelector('meta[http-equiv="refresh" i]');
                if (meta) {
                  var mc = meta.getAttribute('content') || '';
                  var mUrl = mc.match(/url\\s*=\\s*['"]?([^'";\\s]+)/i);
                  if (mUrl && mUrl[1]) return mUrl[1];
                }
                var html = document.documentElement ? document.documentElement.innerHTML : '';
                var pdMatch = html.match(/https?:\/\/[^"'\s<>\\]*pixeldrain\.[a-z0-9.-]+\/(?:api\/filesystem|api\/file|u|file|d|l)\/[^"'\s<>\\]+/i);
                if (pdMatch && pdMatch[0]) return pdMatch[0];
                var anchors = document.querySelectorAll('a[href], [data-url], [data-href], iframe[src], iframe[data-src]');
                for (var i = 0; i < anchors.length; i++) {
                  if (anchors[i].removeAttribute) anchors[i].removeAttribute('target');
                  var h = anchors[i].href || anchors[i].src || anchors[i].getAttribute('data-url') || anchors[i].getAttribute('data-href') || anchors[i].getAttribute('data-src') || '';
                  var low = h.toLowerCase();
                  if (low.indexOf('pixeldrain.') !== -1 || low.indexOf('.mp4') !== -1 || low.indexOf('.mkv') !== -1 || low.indexOf('.m3u8') !== -1 || low.indexOf('mime=video') !== -1) {
                    return h;
                  }
                }
                var btns = document.querySelectorAll('button, a, input[type="submit"], input[type="button"]');
                for (var j = 0; j < btns.length; j++) {
                  if (btns[j].closest && btns[j].closest('header, nav, footer')) continue;
                  if (btns[j].removeAttribute) btns[j].removeAttribute('target');
                  var hrefAttr = (btns[j].getAttribute && btns[j].getAttribute('href')) || '';
                  if (hrefAttr === '#' || hrefAttr.indexOf('javascript:') === 0) {
                    // still allow JS click on button-like elements
                  }
                  var txt = (btns[j].innerText || btns[j].value || '').toLowerCase();
                  if ((txt.indexOf('pixeldrain') !== -1 || txt.indexOf('extra 1') !== -1 || txt.indexOf('get link') !== -1 || txt.indexOf('lanjut') !== -1 || txt.indexOf('menuju') !== -1 || txt.indexOf('visit') !== -1 || txt.indexOf('direct') !== -1 || txt.indexOf('download') !== -1 || txt.indexOf('unduh') !== -1 || txt.indexOf('buka') !== -1 || txt.indexOf('tonton') !== -1 || txt.indexOf('play') !== -1) && !btns[j].dataset.kClicked) {
                    btns[j].dataset.kClicked = '1';
                    btns[j].click();
                    break;
                  }
                }
                return '';
              })();
              """.trimIndent()
            webView.evaluateJavascript(js) { raw ->
              if (finished) return@evaluateJavascript
              val src = decodeJsString(raw).orEmpty()
              if (src.startsWith("http") && !isAdUrl(src)) {
                val pd = extractPixeldrainDirectUrl(src)
                val pdList = extractPixeldrainListId(src)
                if (pd != null || pdList != null || isDirectMediaUrl(src)) {
                  finish(pd ?: src)
                  return@evaluateJavascript
                }
              }
              if (attempt < 24) {
                handler.postDelayed({ pollEmbed(attempt + 1) }, 350L)
              }
            }
          }

          webView.webViewClient =
            object : WebViewClient() {
              override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?,
              ): Boolean {
                val navUrl = request?.url?.toString().orEmpty()
                if (isAdUrl(navUrl)) return true
                val pd = extractPixeldrainDirectUrl(navUrl)
                if (pd != null) {
                  finish(pd)
                  return true
                }
                if (extractPixeldrainListId(navUrl) != null || isDirectMediaUrl(navUrl)) {
                  finish(navUrl)
                  return true
                }
                return false
              }

              override fun onPageStarted(
                view: WebView?,
                url: String?,
                favicon: android.graphics.Bitmap?,
              ) {
                if (finished || url.isNullOrBlank()) return
                val pd = extractPixeldrainDirectUrl(url)
                if (pd != null) {
                  finish(pd)
                  return
                }
                if (extractPixeldrainListId(url) != null || (isDirectMediaUrl(url) && !isAdUrl(url))) {
                  finish(url)
                }
              }

              override fun shouldInterceptRequest(
                view: WebView?,
                request: WebResourceRequest?,
              ): WebResourceResponse? {
                val reqUrl = request?.url?.toString().orEmpty()
                if (isAdUrl(reqUrl)) return emptyAdResponse()
                val pd = extractPixeldrainDirectUrl(reqUrl)
                if (pd != null) {
                  handler.post { finish(pd) }
                } else if (extractPixeldrainListId(reqUrl) != null || isDirectMediaUrl(reqUrl)) {
                  handler.post { finish(reqUrl) }
                }
                return super.shouldInterceptRequest(view, request)
              }

              override fun onPageFinished(view: WebView?, url: String?) {
                if (finished) return
                if (!url.isNullOrBlank()) {
                  val pd = extractPixeldrainDirectUrl(url)
                  if (pd != null) {
                    finish(pd)
                    return
                  }
                  if (extractPixeldrainListId(url) != null || (isDirectMediaUrl(url) && !isAdUrl(url))) {
                    finish(url)
                    return
                  }
                }
                handler.removeCallbacksAndMessages(null)
                handler.postDelayed({ pollEmbed(0) }, 150L)
              }

              override fun onRenderProcessGone(
                view: WebView?,
                detail: RenderProcessGoneDetail?,
              ): Boolean {
                finish(null)
                return true
              }
            }

          cont.invokeOnCancellation {
            handler.post {
              if (!finished) {
                finished = true
                handler.removeCallbacksAndMessages(null)
                safeDestroyWebView(webView)
              }
            }
          }

          webView.loadUrl(embedUrl, if (referer.isNotBlank()) mapOf("Referer" to referer) else emptyMap())
        }
      }
    }
  }

  /**
   * Opens a Pixeldrain share/viewer page (/d/<id>, /u/<id>, /l/<id>) in an offscreen WebView,
   * waits for the player / Share hotlink DOM or video network request, and returns the exact
   * Pixeldrain hotlink (e.g. https://pixeldrain.com/api/filesystem/<id> or /api/file/<id>).
   */
  @SuppressLint("SetJavaScriptEnabled")
  suspend fun extractHotlinkFromPixeldrainPage(pageUrl: String): String? {
    return withTimeoutOrNull(9_000L) {
      withContext(Dispatchers.Main) {
        suspendCancellableCoroutine { cont ->
          val webView = WebView(context.applicationContext)
          val handler = Handler(Looper.getMainLooper())
          var finished = false

          fun isPixeldrainHotlink(candidate: String): Boolean {
            val low = candidate.lowercase()
            return low.contains("pixeldrain.") &&
              (low.contains("/api/filesystem/") || low.contains("/api/file/")) &&
              !low.contains("/thumbnail") &&
              !low.contains("/info")
          }

          fun finish(hotlink: String?) {
            if (!finished) {
              finished = true
              handler.removeCallbacksAndMessages(null)
              safeDestroyWebView(webView)
              if (cont.isActive) cont.resume(hotlink)
            }
          }

          CookieManager.getInstance().setAcceptCookie(true)
          CookieManager.getInstance().setAcceptThirdPartyCookies(webView, true)
          configureOffscreenWebView(webView, allowMediaPlayback = true)

          webView.setDownloadListener { dlUrl, _, _, _, _ ->
            if (!dlUrl.isNullOrBlank() && isPixeldrainHotlink(dlUrl)) {
              finish(dlUrl)
            }
          }

          fun pollPixeldrainDom(attempt: Int) {
            if (finished) return
            val js =
              """
              (function(){
                var v = document.querySelector('video source, video');
                if (v) {
                  var vs = v.currentSrc || v.src || v.getAttribute('src') || '';
                  if (vs && vs.indexOf('/api/') !== -1) return vs;
                }
                var inputs = document.querySelectorAll('input[value*="/api/"], a[href*="/api/filesystem/"], a[href*="/api/file/"]');
                for (var i = 0; i < inputs.length; i++) {
                  var val = inputs[i].value || inputs[i].href || '';
                  if (val.indexOf('/api/filesystem/') !== -1 || val.indexOf('/api/file/') !== -1) {
                    if (val.indexOf('/thumbnail') === -1 && val.indexOf('/info') === -1) return val;
                  }
                }
                var html = document.documentElement ? document.documentElement.innerHTML : '';
                var m = html.match(/https?:\/\/[^"'\s<>\\]*pixeldrain\.[a-z0-9.-]+\/api\/(?:filesystem|file)\/[^"'\s<>\\]+/i);
                if (m && m[0] && m[0].indexOf('/thumbnail') === -1 && m[0].indexOf('/info') === -1) return m[0];
                var btns = document.querySelectorAll('button, a');
                for (var j = 0; j < btns.length; j++) {
                  var t = (btns[j].innerText || '').toLowerCase();
                  if ((t.indexOf('share') !== -1 || t.indexOf('play') !== -1) && !btns[j].dataset.pdClicked) {
                    btns[j].dataset.pdClicked = '1';
                    btns[j].click();
                    break;
                  }
                }
                return '';
              })();
              """.trimIndent()
            webView.evaluateJavascript(js) { raw ->
              if (finished) return@evaluateJavascript
              val found = decodeJsString(raw).orEmpty()
              if (found.startsWith("http") && isPixeldrainHotlink(found)) {
                finish(found)
                return@evaluateJavascript
              }
              if (attempt < 20) {
                handler.postDelayed({ pollPixeldrainDom(attempt + 1) }, 350L)
              }
            }
          }

          webView.webViewClient =
            object : WebViewClient() {
              override fun shouldInterceptRequest(
                view: WebView?,
                request: WebResourceRequest?,
              ): WebResourceResponse? {
                val reqUrl = request?.url?.toString().orEmpty()
                if (isAdUrl(reqUrl)) return emptyAdResponse()
                if (isPixeldrainHotlink(reqUrl)) {
                  handler.post { finish(reqUrl) }
                }
                return super.shouldInterceptRequest(view, request)
              }

              override fun onPageFinished(view: WebView?, url: String?) {
                if (finished) return
                handler.removeCallbacksAndMessages(null)
                handler.postDelayed({ pollPixeldrainDom(0) }, 200L)
              }

              override fun onRenderProcessGone(
                view: WebView?,
                detail: RenderProcessGoneDetail?,
              ): Boolean {
                finish(null)
                return true
              }
            }

          cont.invokeOnCancellation {
            handler.post {
              if (!finished) {
                finished = true
                handler.removeCallbacksAndMessages(null)
                safeDestroyWebView(webView)
              }
            }
          }

          webView.loadUrl(pageUrl, mapOf("Referer" to "https://pixeldrain.com/"))
        }
      }
    }
  }

  @SuppressLint("SetJavaScriptEnabled")
  private fun configureOffscreenWebView(webView: WebView, allowMediaPlayback: Boolean = false) {
    webView.setLayerType(View.LAYER_TYPE_SOFTWARE, null)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      webView.setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_BOUND, true)
    }
    webView.settings.apply {
      javaScriptEnabled = true
      domStorageEnabled = true
      javaScriptCanOpenWindowsAutomatically = false
      setSupportMultipleWindows(false)
      if (allowMediaPlayback) {
        mediaPlaybackRequiresUserGesture = false
      }
      loadsImagesAutomatically = false
      blockNetworkImage = true
      userAgentString = DESKTOP_USER_AGENT
      cacheMode = WebSettings.LOAD_DEFAULT
    }
  }

  private fun safeDestroyWebView(webView: WebView) {
    runCatching {
      (webView.parent as? ViewGroup)?.removeView(webView)
      webView.stopLoading()
      webView.webChromeClient = null
      webView.setDownloadListener(null)
      webView.loadUrl("about:blank")
      webView.onPause()
      webView.removeAllViews()
      webView.destroy()
    }
  }

  private fun emptyAdResponse(): WebResourceResponse =
    WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))

  private fun decodeJsString(raw: String?): String? {
    if (raw.isNullOrBlank() || raw == "null") return null
    return runCatching { JSONTokener(raw).nextValue()?.toString() }.getOrNull()
  }

  private fun normalizeCacheKey(url: String): String = url.trim().trimEnd('/')

  private fun extractHost(url: String): String =
    url.removePrefix("https://").removePrefix("http://").substringBefore("/")

  companion object {
    const val DESKTOP_USER_AGENT =
      "Mozilla/5.0 (Linux; Android 14; Pixel 8 Pro) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Mobile Safari/537.36"

    fun looksLikeCloudflareChallenge(html: String): Boolean {
      if (html.isBlank()) return false
      val lower = html.lowercase()
      return lower.contains("just a moment") ||
        lower.contains("cf-turnstile") ||
        lower.contains("challenge-platform") ||
        lower.contains("checking your browser") ||
        lower.contains("enable javascript and cookies to continue") ||
        lower.contains("_cf_chl_opt")
    }

    fun extractPixeldrainDirectUrl(url: String): String? {
      val candidates =
        listOf(
          url,
          runCatching { java.net.URLDecoder.decode(url, "UTF-8") }.getOrDefault(url),
        ).distinct()
      for (candidate in candidates) {
        val fsApiMatch =
          Regex("https?://[^/]*pixeldrain\\.[a-z0-9.-]+/api/filesystem/([^?#\\s\"'<>\\\\]+)", RegexOption.IGNORE_CASE)
            .find(candidate)
        if (fsApiMatch != null) {
          val path = fsApiMatch.groupValues[1].trimEnd('/')
          return "https://pixeldrain.com/api/filesystem/$path"
        }
        val dirMatch =
          Regex("https?://[^/]*pixeldrain\\.[a-z0-9.-]+/d/([^?#\\s\"'<>\\\\]+)", RegexOption.IGNORE_CASE)
            .find(candidate)
        if (dirMatch != null) {
          val path = dirMatch.groupValues[1].trimEnd('/')
          return "https://pixeldrain.com/api/filesystem/$path"
        }
        val directMatch =
          Regex("https?://[^/]*pixeldrain\\.[a-z0-9.-]+/api/file/([A-Za-z0-9_-]+)", RegexOption.IGNORE_CASE)
            .find(candidate)
        if (directMatch != null) {
          return "https://pixeldrain.com/api/file/${directMatch.groupValues[1]}"
        }
        val pageMatch =
          Regex("https?://[^/]*pixeldrain\\.[a-z0-9.-]+/(?:u|file)/([A-Za-z0-9_-]+)", RegexOption.IGNORE_CASE)
            .find(candidate)
        if (pageMatch != null) {
          return "https://pixeldrain.com/api/file/${pageMatch.groupValues[1]}"
        }
      }
      return null
    }

    fun extractPixeldrainWebPageUrl(url: String): String? {
      val decoded = runCatching { java.net.URLDecoder.decode(url, "UTF-8") }.getOrDefault(url)
      Regex("https?://[^/]*pixeldrain\\.[a-z0-9.-]+/(?:api/filesystem|d)/([^?#\\s\"'<>\\\\]+)", RegexOption.IGNORE_CASE)
        .find(decoded)
        ?.let { m ->
          val path = m.groupValues[1].trimEnd('/')
          return "https://pixeldrain.com/d/$path"
        }
      Regex("https?://[^/]*pixeldrain\\.[a-z0-9.-]+/(?:api/file|u|file)/([A-Za-z0-9_-]+)", RegexOption.IGNORE_CASE)
        .find(decoded)
        ?.let { m ->
          return "https://pixeldrain.com/u/${m.groupValues[1]}"
        }
      return null
    }

    fun extractPixeldrainListId(url: String): String? {
      val decoded = runCatching { java.net.URLDecoder.decode(url, "UTF-8") }.getOrDefault(url)
      return Regex("https?://[^/]*pixeldrain\\.[a-z0-9.-]+/l/([A-Za-z0-9_-]+)", RegexOption.IGNORE_CASE)
        .find(decoded)
        ?.groupValues
        ?.getOrNull(1)
    }

    fun isDirectMediaUrl(url: String): Boolean {
      val lower = url.lowercase()
      return lower.contains(".mp4") ||
        lower.contains(".mkv") ||
        lower.contains(".m3u8") ||
        (lower.contains("pixeldrain.") && (lower.contains("/api/file/") || lower.contains("/api/filesystem/"))) ||
        lower.contains("videoplayback") ||
        (lower.contains("kuramadrive") && (lower.contains("/stream") || lower.contains("/video") || lower.contains("/d/") || lower.contains("token="))) ||
        lower.contains("mime=video")
    }

    fun isNonVideoIframeUrl(url: String): Boolean {
      val lower = url.lowercase()
      return isAdUrl(lower) ||
        lower.contains("cbox.ws") ||
        lower.contains("chatango") ||
        lower.contains("disqus") ||
        lower.contains("/chat") ||
        lower.contains("ngobrol") ||
        lower.contains("komentar") ||
        lower.contains("comment") ||
        lower.contains("discord") ||
        lower.contains("t.me/") ||
        lower.contains("telegram") ||
        lower.contains("facebook.com") ||
        lower.contains("twitter.com") ||
        lower.contains("instagram.com") ||
        lower.contains("recaptcha") ||
        lower.contains("hcaptcha") ||
        lower.contains("challenges.cloudflare") ||
        lower.contains("turnstile") ||
        lower.contains("shortku") ||
        lower == "about:blank"
    }

    fun isAdUrl(url: String): Boolean {
      val lower = url.lowercase()
      return lower.contains("doubleclick") ||
        lower.contains("googlesyndication") ||
        lower.contains("popads") ||
        lower.contains("juicyads") ||
        lower.contains("exoclick") ||
        lower.contains("adsterra") ||
        lower.contains("histats") ||
        lower.contains("googletagmanager") ||
        lower.contains("ratu89") ||
        lower.contains("kaiko") ||
        lower.contains("gaza88") ||
        lower.contains("judi") ||
        lower.contains("slot") ||
        lower.contains("togel")
    }
  }
}
