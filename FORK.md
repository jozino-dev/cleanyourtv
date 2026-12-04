# CleanYourTV – Philips 65OLED818 fork

[Slovenská verzia](FORK.sk.md)

A personal fork of [Gathin23/cleanyourtv](https://github.com/Gathin23/cleanyourtv) for a **Philips 65OLED818**
(Philips Google TV TA1, `PH1M_WW_9972`, Google TV 14, MediaTek), set up on 2026-12-03. The TV was debloated with this
repo's tools and the reference launcher was extended for a Slovak household. All changes are in the branch
`philips-oled818`; upstream `main` is untouched.

Everything upstream says still applies: [README](README.md), [PROMPT.md](PROMPT.md), [AGENTS.md](AGENTS.md).

| Name days (OK on the name day on Home) | Forecast (OK on the weather on Home) |
|---|---|
| ![Week of Slovak name days](docs/fork/namedays-en.jpg) | ![Forecast for one place](docs/fork/forecast-en.jpg) |
| **Launcher settings** (hold OK on Settings) | **Forecast places** (Launcher settings > Forecast places) |
| ![The fork's rows in Launcher settings](docs/fork/settings-en.jpg) | ![Forecast places editor](docs/fork/places-en.jpg) |

The same screens in Slovak are in [FORK.sk.md](FORK.sk.md); the launcher follows the TV's language or the one picked
in its settings (Slovak, Czech, English).

## What this fork adds to the launcher

| Feature | How | Where |
|---|---|---|
| **Slovak translation** | All launcher strings, greeting included ("Dobrý večer") | `res/values-sk/strings.xml` |
| **Name days** | Today's Slovak name day under the date, offline; OK opens a **week view** (Left/Right page by week, OK back to this week). 411 names checked day by day against a public list | `Meniny.java`, `NamedayActivity.java`, `show_nameday` |
| **Weather on Home** | Under the clock: icon, temperature, condition, feels-like, max/min. From [Open-Meteo](https://open-meteo.com/) (DWD ICON model, no account, no key). **Hidden while the TV has no validated internet** or the reading is older than 2 h; read only while Home is on screen, every 30 min | `Weather.java`, `weather_latitude`, `weather_longitude` |
| **Forecast screen** | OK on the weather: places along the top, now (humidity, wind, precipitation, sunrise/sunset), next 24 h in 3 h steps, 7 days; own vector weather icons (sun, moon, partly cloudy day/night, cloud, fog, rain, snow, storm) | `WeatherActivity.java`, `weather_places`, `ic_wx_*.xml` |
| **Header chips** | Name day and weather are focusable: Up from the dock reaches the weather, Up again the name day, Right goes to the pills | `MainActivity.java` |
| **Screensaver tile** | Starts the screensaver chosen in TV Settings at once (TV Settings' own start-screensaver action, as the Assistant uses) | `DreamNowActivity.java`, `screensaver_tile` |
| **Wallpaper tile** | A grid of previews of the theme's wallpapers: pick one to keep it, or "Rotate automatically" | `WallpaperPickerActivity.java`, `wallpaper_tile` |
| **Grid order** | `grid_first` (tiles right after the dock, by package or `package/.Activity`) and `grid_last` (tiles kept at the end) | `AppAdapter.java`, `config.xml` |
| **Borrowed banner** | `app_banners` value `pkg:<package>` uses another app's banner, even a disabled one (the YouTube look for SmartTube) | `AppAdapter.java` |
| **Philips app buttons** | Philips GlobalKey opens the Play Store page of a disabled app's button (Prime Video, YouTube) next to the mapped app; `HomeKeyService` sends Home first and the mapped app again, so leaving the app lands on Home | `HomeKeyService.java` |
| **USB-disk apps after standby** | Apps on a USB disk adopted as internal storage come back on Home when the disk mounts again after standby (`EXTERNAL_APPLICATIONS_AVAILABLE`/`UNAVAILABLE`); before, the dock stayed without them until the next install | `MainActivity.java` |
| **App library** | `app_library` on, the remote's Apps button opens it (`813:library`), OK opens an app (`library_ok_opens`), hold OK adds it to Home; the retail demo is excluded | `config.xml` |
| **Settings on the TV** | Launcher settings (hold OK on Settings): Name days on/off, Weather on/off, Forecast places, Language (the TV's, Slovenčina, Čeština, English) and the installed version | `LauncherSettingsActivity.java`, `ForkPrefs.java` |
| **Forecast places on the TV** | Add (search by name in Open-Meteo's public place list), move, make first, remove; the first place is the weather on Home. OK on a place in the forecast reloads it now | `WeatherPlacesActivity.java`, `WeatherActivity.java` |
| **Wallpapers on the TV** | In the Wallpaper tile: add Bing's picture of the day (one of the last 8) or a picture from the TV or a USB stick (own D-pad browser; needs the Photos permission), prepared like `tools/wallpaper_prep.py` (`WallpaperPrep.java`: 1920×1080, brightness 0.7, gradient 0.45, JPEG 92, ≤ 900 KB); hold OK on a wallpaper to remove it | `WallpaperPickerActivity.java`, `PhotoBrowserActivity.java` |
| **Glass look** | Dock band as frosted glass (`dock_glass`), the launcher's own tiles in the same glass with the tile corner radius | `AppAdapter.GlassTile` |

The fork adds the `INTERNET` permission (weather, place search, Bing pictures) and `READ_MEDIA_IMAGES` (pictures from the TV or a USB stick, asked on first use). The upstream launcher has none; this is why it is a fork and
not a pull request. The APK is about 620 KB, over upstream's 576 KB size gate.

## This TV's setup

- **Debloat**: 41 packages disabled (never uninstalled) in four batches with a screenshot after each: TP Vision and
  Samba TV telemetry, Google ad services, auto-installs, promos, Alexa, Matter, Control4, Play-Fi, Hue wizard,
  HbbTV/teletext/EPG/CI+ and channel installers (no antenna in use). Kept: HDMI and inputs, remote, Assistant,
  Chromecast, AirPlay, firmware updates, USB/DLNA player, Ambilight, screensaver. Based on
  [`examples/philips-google-tv-ta1`](examples/philips-google-tv-ta1/).
- **Launcher** installed with `STOCK_LAUNCHER=none` and `HOME_KEY_SERVICE=1`: Google TV's launcher and setupwraith stay
  enabled (setupwraith owns the saved Wi-Fi networks and Chromecast). `stock_home_redirect`, `home_long_press_home`,
  `power_on_home_always`.
- **Volume ramp**: `volume_pauses_filter` keeps a held volume key ramping on this Philips with key filtering on.
- **Remote**: YouTube button → SmartTube, Prime Video button → Kodi, Apps button → Home (`app_keys`).
- **Wallpapers**: own pictures through `tools/wallpaper_prep.py --size 1920x1080 --quality 92 --max-kb 900
  --brightness 0.7 --gradient 0.45` and `wallpaper_true_color`. The UI plane of this TV is 1920×1080
  (`ro.surface_flinger.max_graphics_*`); video plays at 4K on its own plane.
- **Private DNS**: AdGuard (`dns.adguard-dns.com`); undo with `settings put global private_dns_mode opportunistic`.

## Build and install

No JDK needed, only Docker Desktop:

```powershell
git switch philips-oled818
.\tools\docker-build.ps1
$env:SKIP_BUILD = '1'; launcher\build-and-install.ps1 -TvHost <tv ip> -StockLauncher none -HomeKeyService
```

After pushing a theme (`tools\theme.ps1`), switch `HomeKeyService` off and on again: the theme script force-stops the
launcher and the Home redirect stops until the service is rebound or the TV restarts.

## Roadmap

- [x] Test the launcher with no internet (weather stays hidden, everything else works; back within seconds when the cable is in again)
- [x] Launcher versioning (version name and code per release, shown in Launcher settings)
- [x] Launcher settings on the TV: name days on/off, weather on/off, launcher language
- [x] Forecast: refresh now (OK on the focused place)
- [x] Forecast places editable on the TV (add, remove, reorder; search by name)
- [x] Wallpaper management on the TV (remove a wallpaper, add one), keeping the preparation of wallpapers
      (crop, 1920×1080, brightness and gradient)

## Versions

`versionName` is `<upstream>-oled818.<fork release>`, `versionCode` is upstream major×10000 + minor×1000 + fork
release, so it only grows (also after merging a newer upstream). Launcher settings shows the installed one.

| Version | Code | What changed |
|---|---|---|
| 3.6-oled818.1 | 36001 | First numbered release: everything above up to the settings, plus USB-disk apps after standby and the App library |
| 3.6-oled818.2 | 36002 | Settings on the TV (name days, weather, places, language), editable forecast places, refresh now, wallpapers added and removed on the TV, weather and name-day screens translated (sk, cs, en) |