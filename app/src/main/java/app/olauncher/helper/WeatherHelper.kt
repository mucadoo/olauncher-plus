package app.olauncher.helper

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

object WeatherHelper {
    suspend fun fetchWeather(format: Int = 1, useFahrenheit: Boolean = false): String? =
        withContext(Dispatchers.IO) {
            var connection: HttpURLConnection? = null
            try {
                val unitParam = if (useFahrenheit) "u" else "m"
                val fmt = when (format) {
                    2 -> "%c+%t"
                    3 -> "%C+%t"
                    4 -> "%t+%h"
                    else -> "%t"
                }
                val url = URL("https://wttr.in/?${unitParam}&format=${fmt}")
                connection = (url.openConnection() as HttpURLConnection).apply {
                    connectTimeout = 5000
                    readTimeout = 5000
                    setRequestProperty("User-Agent", "curl/7.81.0")
                }
                if (connection.responseCode == HttpURLConnection.HTTP_OK) {
                    val text = connection.inputStream.bufferedReader().use { it.readText() }
                        .trim()
                        .replace("+", "")
                        .replace(Regex("\\s+"), " ")
                    if (text.isNotEmpty() && text.length <= 40) text else null
                } else null
            } catch (_: Exception) {
                null
            } finally {
                connection?.disconnect()
            }
        }
}
