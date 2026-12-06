# Trevor Turner: Projects

Computer Science student at Rutgers University–Newark, looking for a summer 2027 internship in game development or software engineering. Everything I'm showing employers is in this one repository: each project has its own folder with the code and a README that explains how it works.

| Project | What it is | Built with | Code |
| --- | --- | --- | --- |
| **Air Quality Monitor** | Android app: search a city to see its air quality, pollutants and weather on a map | Kotlin, Android SDK, OSMDroid, REST APIs | [`air-quality-monitor/`](air-quality-monitor) |
| **Gameplay systems** | A burrowing boss, storm weather and enemy AI from the multiplayer game I'm building in Roblox Studio | Luau, Roblox Studio, Blender | [`luau-gameplay-systems/`](luau-gameplay-systems) |
| **NJ Food Trucks R Us** | Android app for food trucks in New Jersey | Kotlin | Private (in progress) |
| **Home Lab & Remote Automation** | Two PCs on a private network, plus a server and mobile web app that send tasks from my phone to my main PC | Tailscale, Windows | Private |

---

## Air Quality Monitor

Android app in Kotlin, built for a class at Rutgers University–Newark (2025).

- Type a city: the app finds it with OpenStreetMap's Nominatim geocoder and centers an OSMDroid map on it.
- Pulls the live Air Quality Index from the WAQI API and shows the level (Good to Hazardous), the main pollutant, and PM2.5, PM10, O₃, NO₂, SO₂ and CO readings.
- The map pin and cards use the standard AQI colors. Temperature is shown in °C and °F with its own color scale, along with humidity and wind.
- When a station has no wind data, the app asks the Open-Meteo API instead.
- Network calls run on background threads, parse JSON, and update the UI on the main thread. Unknown cities and API errors show a plain message instead of crashing.

→ [Code and setup](air-quality-monitor)

## Gameplay systems (Luau)

Systems from the multiplayer game I'm building in Roblox Studio. I wrote them in Luau, and the creature models and animations they drive are mine, made in Blender.

- **Burrowing boss:** swims under the terrain, hunts players, and attacks with a bite, a head smack and a tail whip. The server decides every move. Each player's device builds the 58-part body from the head position alone, and server and client share one module so hitboxes sit exactly where the body is drawn.
- **Storm weather:** sandstorm and snowstorm zones drawn on each player's device around their camera, scaled to the device's graphics level.
- **Enemy AI:** a zone-locked enemy with aggro, leashing, a roar and four weighted attacks with timed hitboxes.

Performance work, measured in playtests before and after each rebuild:

| | Before | After |
| --- | --- | --- |
| FPS in the snowstorm | 32.7 | 60.0 |
| Storm particle emitters on every client | 11,340 | 8 |
| Worst client frame while the boss attacks | 117 ms | 53 ms |
| Server time spent on ground checks | 7.3 ms per second | 0.4 ms per second |

→ [Code, diagram and full numbers](luau-gameplay-systems)

## NJ Food Trucks R Us

A food truck app for New Jersey. I work on the Android side in Kotlin and set up its backend. It's being prepared for release on the Google Play Store, so the code isn't public yet.

## Home Lab & Remote Automation

- Networked two Windows PCs over a private Tailscale network, so they can be reached securely from anywhere.
- Built a server and mobile web app that send tasks from my phone to my main PC and return the results.
- Set it up to run on its own, with automatic restarts, health checks and logs.

---

**Skills:** Kotlin · Luau · JavaScript (Node.js) · Android · Roblox Studio · Blender · Git & GitHub · Tailscale · networking

**Contact:** trevorjr04@gmail.com · [LinkedIn](https://www.linkedin.com/in/trevor-turner-dev)
