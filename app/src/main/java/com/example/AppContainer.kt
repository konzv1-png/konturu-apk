package com.example

import android.content.Context
import com.example.data.local.AppDatabase
import com.example.data.local.UserPreferencesRepository
import com.example.data.remote.KuramanimeScraper
import com.example.data.remote.WebViewHtmlFetcher
import com.example.data.repository.KuramanimeRepository

class AppContainer(context: Context) {
  private val appContext = context.applicationContext
  private val database = AppDatabase.getInstance(appContext)
  private val prefsRepo = UserPreferencesRepository(appContext)
  val htmlFetcher = WebViewHtmlFetcher(appContext)
  private val scraper = KuramanimeScraper(htmlFetcher)

  val repository =
    KuramanimeRepository(
      context = appContext,
      dao = database.kuramanimeDao(),
      scraper = scraper,
      fetcher = htmlFetcher,
      prefsRepo = prefsRepo,
    )
}
