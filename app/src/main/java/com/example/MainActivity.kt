package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import coil.Coil
import coil.ImageLoader
import com.example.navigation.KuramanimeNavHost
import com.example.ui.theme.KuramanimeTheme

class MainActivity : ComponentActivity() {
  private val appContainer by lazy { AppContainer(applicationContext) }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    Coil.setImageLoader(
      ImageLoader.Builder(applicationContext)
        .okHttpClient(appContainer.htmlFetcher.okHttpClient)
        .crossfade(true)
        .build(),
    )
    enableEdgeToEdge()
    setContent {
      KuramanimeTheme {
        KuramanimeNavHost(appContainer = appContainer)
      }
    }
  }
}
