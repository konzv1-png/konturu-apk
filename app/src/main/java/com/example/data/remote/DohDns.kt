package com.example.data.remote

import okhttp3.Dns
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.InetAddress
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * Lightweight DNS-over-HTTPS (DoH) resolver with system DNS fallback.
 * Helps bypass ISP DNS blocking on Kuramanime domains without requiring VPN or extra permissions.
 */
class DohDns : Dns {
  private val cache = ConcurrentHashMap<String, Pair<Long, List<InetAddress>>>()

  private val dohClient =
    OkHttpClient.Builder()
      .connectTimeout(2500, TimeUnit.MILLISECONDS)
      .readTimeout(2500, TimeUnit.MILLISECONDS)
      .callTimeout(3000, TimeUnit.MILLISECONDS)
      .build()

  override fun lookup(hostname: String): List<InetAddress> {
    val cached = cache[hostname]
    if (cached != null && System.currentTimeMillis() - cached.first < 5 * 60_000L) {
      return cached.second
    }

    val systemAddresses = runCatching { Dns.SYSTEM.lookup(hostname) }.getOrDefault(emptyList())

    // Query Cloudflare / Google DoH JSON API for fresh unblocked A records
    val dohAddresses = queryDoh("https://1.1.1.1/dns-query?name=$hostname&type=A")
      .ifEmpty { queryDoh("https://dns.google/resolve?name=$hostname&type=A") }

    val resolved = dohAddresses.ifEmpty { systemAddresses }
    if (resolved.isEmpty()) {
      throw java.net.UnknownHostException("Unable to resolve host $hostname")
    }
    cache[hostname] = Pair(System.currentTimeMillis(), resolved)
    return resolved
  }

  private fun queryDoh(url: String): List<InetAddress> {
    return runCatching {
      val req =
        Request.Builder()
          .url(url)
          .header("Accept", "application/dns-json")
          .get()
          .build()
      dohClient.newCall(req).execute().use { resp ->
        if (!resp.isSuccessful) return emptyList()
        val body = resp.body?.string().orEmpty()
        val json = JSONObject(body)
        val answers = json.optJSONArray("Answer") ?: return emptyList()
        val list = mutableListOf<InetAddress>()
        for (i in 0 until answers.length()) {
          val obj = answers.optJSONObject(i) ?: continue
          if (obj.optInt("type") == 1) { // A record
            val ip = obj.optString("data")
            if (ip.isNotBlank()) {
              list += InetAddress.getByName(ip)
            }
          }
        }
        list
      }
    }.getOrDefault(emptyList())
  }
}
