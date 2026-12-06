package com.trevorturner.airqualitymonitor

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import android.graphics.Color
import org.json.JSONArray
import org.json.JSONObject
import org.osmdroid.config.Configuration
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import java.net.HttpURLConnection
import java.net.URL

class MainActivity : AppCompatActivity() {

    private lateinit var mapView: MapView
    private lateinit var cityEditText: EditText
    private lateinit var searchButton: Button

    // Card view text views
    private lateinit var locationTextView: TextView
    private lateinit var cityNameTextView: TextView
    private lateinit var aqiValueTextView: TextView
    private lateinit var aqiLevelTextView: TextView
    private lateinit var tempTextView: TextView
    private lateinit var tempFahrenheitTextView: TextView
    private lateinit var humidityTextView: TextView
    private lateinit var windSpeedTextView: TextView
    private lateinit var windSpeedMsTextView: TextView
    private lateinit var pollutantsTextView: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure OSMDroid
        Configuration.getInstance().load(
            applicationContext,
            applicationContext.getSharedPreferences("osmdroid", MODE_PRIVATE)
        )
        Configuration.getInstance().userAgentValue = packageName

        setContentView(R.layout.activity_main)

        // Initialize views
        mapView = findViewById(R.id.mapView)
        cityEditText = findViewById(R.id.cityEditText)
        searchButton = findViewById(R.id.searchButton)
        locationTextView = findViewById(R.id.locationTextView)
        cityNameTextView = findViewById(R.id.cityNameTextView)
        aqiValueTextView = findViewById(R.id.aqiValueTextView)
        aqiLevelTextView = findViewById(R.id.aqiLevelTextView)
        tempTextView = findViewById(R.id.tempTextView)
        tempFahrenheitTextView = findViewById(R.id.tempFahrenheitTextView)
        humidityTextView = findViewById(R.id.humidityTextView)
        windSpeedTextView = findViewById(R.id.windSpeedTextView)
        windSpeedMsTextView = findViewById(R.id.windSpeedMsTextView)
        pollutantsTextView = findViewById(R.id.pollutantsTextView)

        // Set up map
        val controller = mapView.controller
        controller.setZoom(3.0)
        controller.setCenter(GeoPoint(20.0, 0.0))

        // Set up search button
        searchButton.setOnClickListener {
            val city = cityEditText.text.toString().trim()
            if (city.isEmpty()) {
                Toast.makeText(this, "Please enter a city name", Toast.LENGTH_SHORT).show()
            } else {
                searchCity(city)
            }
        }
    }

    private fun searchCity(cityName: String) {
        Thread {
            try {
                val urlStr = "https://nominatim.openstreetmap.org/search" +
                    "?format=json&limit=1&accept-language=en&q=" +
                    cityName.replace(" ", "%20")
                val url = URL(urlStr)
                val conn = url.openConnection() as HttpURLConnection
                conn.requestMethod = "GET"
                conn.setRequestProperty("User-Agent", "airquality-app/1.0($packageName)")

                val responseCode = conn.responseCode
                if (responseCode == HttpURLConnection.HTTP_OK) {
                    val text = conn.inputStream.bufferedReader().use {
                        it.readText()
                    }
                    val results = JSONArray(text)
                    if (results.length() > 0) {
                        val first = results.getJSONObject(0)
                        val lat = first.getString("lat").toDouble()
                        val lon = first.getString("lon").toDouble()
                        val displayName = first.getString("display_name")
                        runOnUiThread {
                            showCityOnMap(lat, lon, displayName)
                        }
                    } else {
                        runOnUiThread {
                            Toast.makeText(
                                this,
                                "City not found. Try another name.",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                } else {
                    runOnUiThread {
                        Toast.makeText(
                            this,
                            "HTTP error: $responseCode",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
                conn.disconnect()
            } catch (e: Exception) {
                e.printStackTrace()
                runOnUiThread {
                    Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }.start()
    }

    private fun showCityOnMap(lat: Double, lon: Double, displayName: String) {
        val geoPoint = GeoPoint(lat, lon)
        val controller = mapView.controller
        controller.setZoom(10.0)
        controller.setCenter(geoPoint)

        // Update city name
        val cityShortName = displayName.split(",")[0]
        cityNameTextView.text = cityShortName

        // Show loading state
        aqiValueTextView.text = "..."
        aqiLevelTextView.text = "Loading"

        // Fetch air quality data
        fetchAirQuality(lat, lon, displayName) { markerColor ->
            runOnUiThread {
                // Clear existing markers
                mapView.overlays.clear()

                // Add new marker with color based on air quality
                val marker = Marker(mapView)
                marker.position = geoPoint
                marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                marker.title = cityShortName
                marker.icon = createColoredMarkerIcon(markerColor)

                mapView.overlays.add(marker)
                mapView.invalidate()
            }
        }
    }

    private fun createColoredMarkerIcon(color: Int): android.graphics.drawable.Drawable {
        val drawable = android.graphics.drawable.ShapeDrawable(
            android.graphics.drawable.shapes.OvalShape()
        )
        drawable.paint.color = color
        drawable.intrinsicHeight = 40
        drawable.intrinsicWidth = 40
        return drawable
    }

    private fun fetchAirQuality(lat: Double, lon: Double, displayName: String, callback: (Int) -> Unit) {
        Thread {
            try {
                // WAQI (World Air Quality Index) API. The token comes from local.properties.
                val token = BuildConfig.WAQI_TOKEN
                if (token.isEmpty()) {
                    runOnUiThread {
                        aqiValueTextView.text = "N/A"
                        aqiLevelTextView.text = "No WAQI token"
                        pollutantsTextView.text = "Add WAQI_TOKEN to local.properties (see README)"
                    }
                    callback(Color.GRAY)
                    return@Thread
                }
                val apiUrl = "https://api.waqi.info/feed/geo:$lat;$lon/?token=$token"
                val url = URL(apiUrl)
                val conn = url.openConnection() as HttpURLConnection
                conn.requestMethod = "GET"

                val responseCode = conn.responseCode
                if (responseCode == HttpURLConnection.HTTP_OK) {
                    val text = conn.inputStream.bufferedReader().use { it.readText() }
                    val json = JSONObject(text)
                    val status = json.getString("status")

                    if (status == "ok") {
                        val data = json.getJSONObject("data")
                        val aqi = data.getInt("aqi")

                        // Get individual pollutants
                        val iaqi = data.getJSONObject("iaqi")
                        val pm25 = if (iaqi.has("pm25")) iaqi.getJSONObject("pm25").getDouble("v") else -1.0
                        val pm10 = if (iaqi.has("pm10")) iaqi.getJSONObject("pm10").getDouble("v") else -1.0
                        val o3 = if (iaqi.has("o3")) iaqi.getJSONObject("o3").getDouble("v") else -1.0
                        val no2 = if (iaqi.has("no2")) iaqi.getJSONObject("no2").getDouble("v") else -1.0
                        val so2 = if (iaqi.has("so2")) iaqi.getJSONObject("so2").getDouble("v") else -1.0
                        val co = if (iaqi.has("co")) iaqi.getJSONObject("co").getDouble("v") else -1.0

                        // Get weather data
                        val temp = if (iaqi.has("t")) iaqi.getJSONObject("t").getDouble("v") else -999.0
                        val humidity = if (iaqi.has("h")) iaqi.getJSONObject("h").getDouble("v") else -1.0
                        val windSpeed = if (iaqi.has("w")) iaqi.getJSONObject("w").getDouble("v") else -1.0

                        // Get dominant pollutant (WAQI spells the field "dominentpol")
                        val dominantPol = if (data.has("dominentpol")) data.getString("dominentpol") else "unknown"

                        val (aqiLevel, markerColor, healthMsg) = getAQIInfo(aqi)

                        runOnUiThread {
                            // Update AQI card
                            aqiValueTextView.text = aqi.toString()
                            aqiLevelTextView.text = aqiLevel

                            // Update Temperature card with color based on threshold
                            if (temp > -999) {
                                val tempF = (temp * 9 / 5) + 32
                                val tempCelsius = temp.toInt()
                                val tempFahrenheit = tempF.toInt()

                                tempTextView.text = "${tempCelsius}°C"
                                tempFahrenheitTextView.text = "${tempFahrenheit}°F"

                                // Change color based on temperature (Fahrenheit)
                                val tempColor = when {
                                    tempFahrenheit <= 32 -> Color.rgb(0, 150, 255) // Freezing - Blue
                                    tempFahrenheit <= 50 -> Color.rgb(100, 200, 255) // Cold - Light Blue
                                    tempFahrenheit <= 70 -> Color.rgb(50, 200, 50) // Cool/Comfortable - Green
                                    tempFahrenheit <= 85 -> Color.rgb(255, 165, 0) // Warm - Orange
                                    else -> Color.rgb(255, 50, 50) // Hot - Red
                                }
                                tempTextView.setTextColor(tempColor)
                                tempFahrenheitTextView.setTextColor(tempColor)
                            } else {
                                tempTextView.text = "N/A"
                                tempTextView.setTextColor(Color.BLACK)
                                tempFahrenheitTextView.text = "No data"
                                tempFahrenheitTextView.setTextColor(Color.rgb(102, 102, 102))
                            }

                            // Update Humidity card
                            if (humidity >= 0) {
                                humidityTextView.text = "${humidity.toInt()}%"
                            } else {
                                humidityTextView.text = "N/A"
                            }

                            // Update Wind Speed card
                            if (windSpeed >= 0) {
                                val windMph = windSpeed * 2.237
                                windSpeedTextView.text = "${String.format("%.1f", windMph)} mph"
                                windSpeedMsTextView.text = "${String.format("%.1f", windSpeed)} m/s"
                            } else {
                                // If wind data not available from WAQI, fetch from weather API
                                fetchWindData(lat, lon)
                            }

                            // Update Pollutants card
                            val pollutantText = buildString {
                                if (dominantPol != "unknown") {
                                    append("Dominant: ${dominantPol.uppercase()}\n\n")
                                }
                                if (pm25 >= 0) append("PM2.5: ${pm25.toInt()} | ")
                                if (pm10 >= 0) append("PM10: ${pm10.toInt()}\n")
                                if (o3 >= 0) append("O₃: ${o3.toInt()} | ")
                                if (no2 >= 0) append("NO₂: ${no2.toInt()}\n")
                                if (so2 >= 0) append("SO₂: ${so2.toInt()} | ")
                                if (co >= 0) append("CO: ${String.format("%.1f", co)}")

                                if (isEmpty()) {
                                    append("No pollutant data available")
                                }
                            }
                            pollutantsTextView.text = pollutantText
                        }

                        callback(markerColor)
                    } else {
                        runOnUiThread {
                            aqiValueTextView.text = "N/A"
                            aqiLevelTextView.text = "No data"
                            pollutantsTextView.text = "Air quality data unavailable for this location"
                        }
                        callback(Color.GRAY)
                    }
                } else {
                    runOnUiThread {
                        aqiValueTextView.text = "Error"
                        aqiLevelTextView.text = "HTTP $responseCode"
                    }
                    callback(Color.GRAY)
                }
                conn.disconnect()
            } catch (e: Exception) {
                e.printStackTrace()
                runOnUiThread {
                    aqiValueTextView.text = "Error"
                    aqiLevelTextView.text = e.message ?: "Unknown error"
                }
                callback(Color.GRAY)
            }
        }.start()
    }

    private fun getAQIInfo(aqi: Int): Triple<String, Int, String> {
        return when {
            aqi == 0 -> Triple("No Data", Color.GRAY, "Air quality data not available")
            aqi <= 50 -> Triple(
                "Good",
                Color.rgb(0, 228, 0),
                "Air quality is satisfactory. Enjoy outdoor activities!"
            )
            aqi <= 100 -> Triple(
                "Moderate",
                Color.rgb(255, 255, 0),
                "Acceptable. Unusually sensitive people should consider limiting prolonged outdoor activities."
            )
            aqi <= 150 -> Triple(
                "Unhealthy for Sensitive Groups",
                Color.rgb(255, 126, 0),
                "Sensitive groups may experience health effects. General public is less likely to be affected."
            )
            aqi <= 200 -> Triple(
                "Unhealthy",
                Color.rgb(255, 0, 0),
                "Everyone may begin to experience health effects. Sensitive groups may experience more serious effects."
            )
            aqi <= 300 -> Triple(
                "Very Unhealthy",
                Color.rgb(143, 63, 151),
                "Health alert! Everyone may experience more serious health effects. Avoid outdoor activities."
            )
            else -> Triple(
                "Hazardous",
                Color.rgb(126, 0, 35),
                "Health warning of emergency conditions! Everyone is likely to be affected. Stay indoors!"
            )
        }
    }

    private fun fetchWindData(lat: Double, lon: Double) {
        Thread {
            try {
                // Open-Meteo API for wind data (free, no API key needed)
                val apiUrl = "https://api.open-meteo.com/v1/forecast" +
                    "?latitude=$lat&longitude=$lon" +
                    "&current_weather=true"

                val url = URL(apiUrl)
                val conn = url.openConnection() as HttpURLConnection
                conn.requestMethod = "GET"

                val responseCode = conn.responseCode
                if (responseCode == HttpURLConnection.HTTP_OK) {
                    val text = conn.inputStream.bufferedReader().use { it.readText() }
                    val json = JSONObject(text)
                    val currentWeather = json.getJSONObject("current_weather")
                    val windSpeedKmh = currentWeather.getDouble("windspeed") // km/h
                    val windSpeedMph = windSpeedKmh * 0.621371 // Convert to mph
                    val windSpeedMs = windSpeedKmh / 3.6 // Convert to m/s

                    runOnUiThread {
                        windSpeedTextView.text = "${String.format("%.1f", windSpeedMph)} mph"
                        windSpeedMsTextView.text = "${String.format("%.1f", windSpeedMs)} m/s"
                    }
                } else {
                    runOnUiThread {
                        windSpeedTextView.text = "N/A"
                        windSpeedMsTextView.text = "No data"
                    }
                }
                conn.disconnect()
            } catch (e: Exception) {
                e.printStackTrace()
                runOnUiThread {
                    windSpeedTextView.text = "N/A"
                    windSpeedMsTextView.text = "No data"
                }
            }
        }.start()
    }
}
