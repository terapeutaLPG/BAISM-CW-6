package pl.fabiszak.baism6

import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class HttpResult(val code: Int, val body: String)

suspend fun fetchUserInfo(endpoint: String, accessToken: String): HttpResult =
    withContext(Dispatchers.IO) {
        val connection = URL(endpoint).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 5_000
            connection.readTimeout = 5_000
            connection.setRequestProperty("Authorization", "Bearer $accessToken")
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            var body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            // przy 401 keycloak opisuje blad w naglowku
            if (body.isBlank()) body = connection.getHeaderField("WWW-Authenticate").orEmpty()
            HttpResult(code, body)
        } finally {
            connection.disconnect()
        }
    }
