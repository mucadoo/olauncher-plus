package app.olauncher.helper

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import app.olauncher.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.math.roundToInt

/** Current conditions and today's range from Open-Meteo. Temperatures are already in the requested unit. */
data class WeatherData(
    val code: Int,
    val isDay: Boolean,
    val temp: Int,
    val min: Int,
    val max: Int,
    val humidity: Int,
    val fahrenheit: Boolean,
) {
    fun encode(): String = JSONObject()
        .put("code", code)
        .put("day", isDay)
        .put("temp", temp)
        .put("min", min)
        .put("max", max)
        .put("hum", humidity)
        .put("f", fahrenheit)
        .toString()

    companion object {
        fun decode(raw: String): WeatherData? = try {
            val json = JSONObject(raw)
            WeatherData(
                code = json.getInt("code"),
                isDay = json.getBoolean("day"),
                temp = json.getInt("temp"),
                min = json.getInt("min"),
                max = json.getInt("max"),
                humidity = json.getInt("hum"),
                fahrenheit = json.getBoolean("f"),
            )
        } catch (_: Exception) {
            null
        }
    }
}

/**
 * Weather from Open-Meteo (https://open-meteo.com, CC BY 4.0). Uses the last known coarse location.
 *
 * Display formats (stored in Prefs.weatherFormat):
 * 1 Temp, 2 Icon + Temp, 3 Condition + Temp, 4 Temp + Humidity,
 * 5 Min / Max, 6 Icon + Min / Max, 7 Temp + Min / Max, 8 Icon + Temp + Min / Max.
 */
object WeatherHelper {
    private const val FORECAST_URL = "https://api.open-meteo.com/v1/forecast"

    suspend fun fetchWeather(context: Context, useFahrenheit: Boolean): WeatherData? =
        withContext(Dispatchers.IO) {
            val location = lastKnownLocation(context) ?: return@withContext null
            var connection: HttpURLConnection? = null
            try {
                val url = URL(
                    "$FORECAST_URL?latitude=${coordinate(location.latitude)}&longitude=${coordinate(location.longitude)}" +
                        "&current=temperature_2m,relative_humidity_2m,weather_code,is_day" +
                        "&daily=temperature_2m_max,temperature_2m_min&forecast_days=1&timezone=auto" +
                        "&temperature_unit=${if (useFahrenheit) "fahrenheit" else "celsius"}"
                )
                connection = (url.openConnection() as HttpURLConnection).apply {
                    connectTimeout = 5000
                    readTimeout = 5000
                }
                if (connection.responseCode != HttpURLConnection.HTTP_OK) return@withContext null

                val json = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
                val current = json.getJSONObject("current")
                val daily = json.getJSONObject("daily")
                WeatherData(
                    code = current.getInt("weather_code"),
                    isDay = current.getInt("is_day") == 1,
                    temp = current.getDouble("temperature_2m").roundToInt(),
                    min = daily.getJSONArray("temperature_2m_min").getDouble(0).roundToInt(),
                    max = daily.getJSONArray("temperature_2m_max").getDouble(0).roundToInt(),
                    humidity = current.getInt("relative_humidity_2m"),
                    fahrenheit = useFahrenheit,
                )
            } catch (_: Exception) {
                null
            } finally {
                connection?.disconnect()
            }
        }

    private fun coordinate(value: Double): String = String.format(Locale.US, "%.4f", value)

    @SuppressLint("MissingPermission")
    private fun lastKnownLocation(context: Context): Location? {
        val granted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) return null
        val manager = context.getSystemService(LocationManager::class.java) ?: return null
        return listOf(LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)
            .mapNotNull { provider ->
                try {
                    manager.getLastKnownLocation(provider)
                } catch (_: SecurityException) {
                    null
                }
            }
            .maxByOrNull { it.time }
    }

    fun showsIcon(format: Int): Boolean = format == 2 || format == 6 || format == 8

    /** Text part of the weather line; the icon, when shown, is rendered separately. */
    fun label(context: Context, data: WeatherData, format: Int): String {
        val unit = if (data.fahrenheit) "°F" else "°C"
        val temp = "${data.temp}$unit"
        val range = "${data.min}° / ${data.max}$unit"
        return when (format) {
            3 -> "${context.getString(conditionRes(data.code))} $temp"
            4 -> "$temp · ${data.humidity}%"
            5, 6 -> range
            7, 8 -> "$temp · $range"
            else -> temp
        }
    }

    fun icon(context: Context, data: WeatherData): Drawable? =
        ContextCompat.getDrawable(context, iconRes(data))?.mutate()?.apply {
            setTint(context.getColorFromAttr(R.attr.primaryColor))
        }

    // WMO weather codes used by Open-Meteo: https://open-meteo.com/en/docs
    private fun iconRes(data: WeatherData): Int = when (data.code) {
        0 -> if (data.isDay) R.drawable.ic_weather_sunny else R.drawable.ic_weather_clear_night
        1, 2 -> if (data.isDay) R.drawable.ic_weather_partly_cloudy_day else R.drawable.ic_weather_partly_cloudy_night
        45, 48 -> R.drawable.ic_weather_foggy
        in 51..67, in 80..82 -> R.drawable.ic_weather_rainy
        in 71..77, in 85..86 -> R.drawable.ic_weather_snowy
        in 95..99 -> R.drawable.ic_weather_thunderstorm
        else -> R.drawable.ic_weather_cloud
    }

    private fun conditionRes(code: Int): Int = when (code) {
        0 -> R.string.weather_clear
        1, 2 -> R.string.weather_partly_cloudy
        45, 48 -> R.string.weather_fog
        in 51..67, in 80..82 -> R.string.weather_rain
        in 71..77, in 85..86 -> R.string.weather_snow
        in 95..99 -> R.string.weather_storm
        else -> R.string.weather_cloudy
    }
}
