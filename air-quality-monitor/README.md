# Air Quality Monitor

An Android app in Kotlin that shows the air quality and weather for any city. Type a city, and the app finds it on a map, pins it, and fills in cards for the air quality index, pollutants, temperature, wind and humidity.

Built for a class at Rutgers University–Newark (2025).

## What it does

- **City search.** Looks the city up with OpenStreetMap's Nominatim geocoder and moves the map to it.
- **Air quality.** Pulls the live Air Quality Index (AQI) for that spot from the World Air Quality Index (WAQI) API. It shows the AQI level (Good to Hazardous), the main pollutant, and readings for PM2.5, PM10, O₃, NO₂, SO₂ and CO.
- **Color-coded pin.** The map pin uses the standard AQI color for the level: green, yellow, orange, red, purple or maroon.
- **Weather cards.** Temperature in °C and °F, colored from freezing blue to hot red. Humidity, and wind in mph and m/s.
- **Fallback for missing data.** Some stations don't report wind. When WAQI has none, the app asks the Open-Meteo API instead.
- **Clear errors.** Unknown cities, HTTP errors and stations with no data each show a plain message instead of crashing.

## How it works

| Step | Source | Code |
| --- | --- | --- |
| City name → latitude/longitude | Nominatim (OpenStreetMap) | `searchCity()` |
| Map and pin | OSMDroid `MapView` + `Marker` | `showCityOnMap()` |
| AQI, pollutants, temperature, humidity, wind | WAQI `feed/geo:lat;lon` | `fetchAirQuality()` |
| Wind when WAQI has none | Open-Meteo `current_weather` | `fetchWindData()` |
| AQI level, color, health message | US EPA AQI ranges | `getAQIInfo()` |

Network calls run on background threads, parse JSON with `org.json`, and update the screen with `runOnUiThread`.

## Built with

Kotlin · Android SDK (min 24, target 36) · OSMDroid · CardView and GridLayout · HttpURLConnection

## Run it

1. Get a free API token at https://aqicn.org/data-platform/token/
2. Add it to `local.properties` in the `air-quality-monitor` folder (this file isn't uploaded to GitHub):
   ```
   WAQI_TOKEN=your_token_here
   ```
3. Open the `air-quality-monitor` folder in Android Studio and run the `app` configuration on a phone or emulator.

## Project layout

```
app/src/main/
├── java/com/trevorturner/airqualitymonitor/MainActivity.kt   search, map, API calls, cards
├── res/layout/activity_main.xml                             search bar, map, info cards
├── res/drawable/edittext_border.xml                         search box style
└── AndroidManifest.xml                                      internet permission
```
