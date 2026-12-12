package com.example

import android.content.Context
import com.example.data.local.AppDatabase
import com.example.data.local.UserPreferencesRepository
import com.example.data.remote.KuramanimeScraper
import com.example.data.remote.MalMetadataClient
import com.example.data.remote.MyAnimeListApi
import com.example.data.remote.PvStreamResolver
import com.example.data.remote.WebViewHtmlFetcher
import com.example.data.repository.KuramanimeRepository

class AppContainer(context: Context) {
  private val appContext = context.applicationContext
  private val database = AppDatabase.getInstance(appContext)
  private val prefsRepo = UserPreferencesRepository(appContext)
  val htmlFetcher = WebViewHtmlFetcher(appContext)
  private val scraper = KuramanimeScraper(htmlFetcher)
  private val malApi = MyAnimeListApi()
  private val malMetadataClient = MalMetadataClient()
  private val pvStreamResolver = PvStreamResolver()

  val repository =
    KuramanimeRepository(
      context = appContext,
      dao = database.kuramanimeDao(),
      scraper = scraper,
      fetcher = htmlFetcher,
      prefsRepo = prefsRepo,
      malApi = malApi,
      malMetadataClient = malMetadataClient,
      pvStreamResolver = pvStreamResolver,
    )
}
