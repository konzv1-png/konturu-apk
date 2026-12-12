package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.Coil
import coil.ImageLoader
import com.example.navigation.KuramanimeNavHost
import com.example.ui.theme.KuramanimeTheme
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {
  private val appContainer by lazy { AppContainer(applicationContext) }
  private val pendingMalRedirectUri = MutableStateFlow<Uri?>(null)

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    extractMalRedirectUri(intent)
    Coil.setImageLoader(
      ImageLoader.Builder(applicationContext)
        .okHttpClient(appContainer.htmlFetcher.okHttpClient)
        .crossfade(true)
        .build(),
    )
    enableEdgeToEdge()
    setContent {
      KuramanimeTheme {
        val malRedirectUri by pendingMalRedirectUri.collectAsStateWithLifecycle()
        KuramanimeNavHost(
          appContainer = appContainer,
          malRedirectUri = malRedirectUri,
          onConsumedMalRedirectUri = { pendingMalRedirectUri.value = null },
        )
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    extractMalRedirectUri(intent)
  }

  private fun extractMalRedirectUri(intent: Intent?) {
    val data = intent?.data ?: return
    if (data.scheme == "kuramanime" && data.host == "mal") {
      pendingMalRedirectUri.value = data
    }
  }
}
