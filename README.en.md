# CleanYourTV for a Philips 65OLED818

**[Slovenská verzia](README.md)**

![Home: greeting, clock, name day, weather and the dock](docs/fork/home-en.jpg)

A Philips 65OLED818 (Philips Google TV TA1, board `PH1M_WW_9972`, Google TV 14, MediaTek) without its bloatware and
with a clean, Apple TV–style home screen made for a Slovak household: Slovak name days, weather with a forecast,
own wallpapers, a screensaver tile, and settings that can all be changed with the remote.

This is a fork of [Gathin23/cleanyourtv](https://github.com/Gathin23/cleanyourtv) (MIT licence). Its tools debloated the
TV; its reference launcher was extended here. Nothing was rooted, flashed or uninstalled: every change can be undone.

Wallpaper in the Home screenshots: Bing picture of the day for 27 November 2026, *Butte at sunset, Face Canyon, Lake
Powell, Utah, USA*, © Jeff Foott/Minden. The previews in the Wallpaper screen are Bing pictures of the day too, each
© its photographer.

| Name days (OK on the name day on Home) | Forecast (OK on the weather on Home) |
|---|---|
| ![Week of Slovak name days](docs/fork/namedays-en.jpg) | ![Forecast for one place](docs/fork/forecast-en.jpg) |
| **Launcher settings** (hold OK on Settings) | **Forecast places** (Launcher settings > Forecast places) |
| ![The fork's rows in Launcher settings](docs/fork/settings-en.jpg) | ![Forecast places editor](docs/fork/places-en.jpg) |

The launcher follows the TV's language or the one picked in its settings (Slovak, Czech, English); the screenshots
above are in English, [README.md](README.md) has them in Slovak.

## Home screen

| The grid under the dock | Settings menu (hold OK on Settings) |
|---|---|
| ![Wallpaper, Screensaver and app tiles under the dock](docs/fork/home-grid-en.jpg) | ![Menu with Restart / Power off](docs/fork/settings-menu-en.jpg) |
| **Wallpaper** (the Wallpaper tile) | **Bing picture of the day** (Wallpaper > + Bing picture of the day) |
| ![Wallpaper options: rotate, Bing, from the TV or a USB stick](docs/fork/wallpaper-en.jpg) | ![The last 8 Bing pictures of the day](docs/fork/wallpaper-bing-en.jpg) |

**Wallpaper slideshow screensaver** (starts after 5 minutes, at once with the Screensaver tile): the wallpapers
cross-fade every 30 s and slowly zoom in, and the time, date and weather move to another corner with every picture,
so nothing burns into the OLED panel. Shown here in Slovak.

![Screensaver: a wallpaper with the time, date, weather and feels-like temperature in a corner](docs/fork/screensaver-sk.jpg)

Wallpaper in the screensaver screenshot: Bing picture of the day for 10 August 2026, *Whytecliff Park, West Vancouver,
Canada*, © Aolin Chen/Getty Images.

- **Top**: greeting, clock and date; today's **name day** under the date; the **weather** under the clock (icon,
  temperature, condition, feels-like, max/min). Right: Inputs, Ethernet/Wi-Fi and Settings.
- **Dock**: Kodi, Netflix, YouTube (SmartTube with the YouTube look), IMPlayer, Spotify, Twitch, on a frosted glass band.
- **Grid**: Wallpaper, Screensaver, Web browser, Play Store, Steam Link, Media, then Aurora, TV guide, Mimi, Settings
  and Help last; the **App library** button under the last row lists every installed app.
- **Remote**: Up from the dock reaches the weather, Up again the name day, Right goes to the buttons. YouTube button →
  SmartTube, Prime Video button → Kodi, Apps button → App library. Holding the volume key ramps as usual.
- **Wallpapers**: own pictures, a new one every hour, or one kept for good.

## What the launcher adds

| Feature | How | Where |
|---|---|---|
| **Slovak translation** | Every launcher text, greeting included ("Dobrý večer"); Czech and English too | `res/values-sk`, `values-cs` |
| **Name days** | Today's Slovak name day under the date, offline; OK opens a **week view** (Left/Right page by week, OK back to this week). 411 names checked day by day against a public list | `Meniny.java`, `NamedayActivity.java` |
| **Weather on Home** | Under the clock, for the first forecast place. From [Open-Meteo](https://open-meteo.com/) (DWD ICON model, no account, no key). **Hidden while the TV has no working internet** or the reading is older than 2 h; read only while Home is on screen, every 30 min | `Weather.java` |
| **Forecast** | OK on the weather: places along the top, now (humidity, wind, precipitation, sunrise/sunset), next 24 h in 3 h steps, 7 days, own vector weather icons. OK on a place reloads it now | `WeatherActivity.java`, `ic_wx_*.xml` |
| **Settings on the TV** | Launcher settings (hold OK on Settings): Name days on/off, Weather on/off, Forecast places, Language (the TV's, Slovak, Czech, English) and the installed version | `LauncherSettingsActivity.java`, `ForkPrefs.java` |
| **Forecast places** | Add (search by name in Open-Meteo's public list of places), move, make first, remove; the first place is the weather on Home | `WeatherPlacesActivity.java` |
| **Wallpaper tile** | Previews of all wallpapers: pick one to keep it, or "Rotate automatically". Add **Bing's picture of the day** (one of the last 8) or a picture **from the TV or a USB stick**; hold OK on a wallpaper to remove it. New pictures are prepared like the ones from the computer (1920×1080, brightness 0.7, darker towards the bottom, JPEG 92) | `WallpaperPickerActivity.java`, `PhotoBrowserActivity.java`, `WallpaperPrep.java` |
| **Wallpaper slideshow screensaver** | For OLED: the wallpapers as a slideshow, a new picture every 30 s in a shuffled order that shows them all before any repeats, with a slow zoom and a cross-fade. The time, the date ("Nedeľa, 20.12.2026"), the weather and the feels-like temperature sit in a corner, white with a shadow, in another corner with every picture | `SlideshowDream.java`, `SlideshowOrder.java` |
| **Screensaver tile** | Starts the screensaver chosen in TV Settings at once | `DreamNowActivity.java` |
| **App library** | Every installed app; OK opens it, hold OK adds it to Home. Also on the remote's Apps button | `config.xml` (`app_library`) |
| **USB-disk apps after standby** | The TV cuts USB power in standby; apps on the USB disk (used as internal storage) come back on Home by themselves when the disk mounts again | `MainActivity.java` |
| **Philips app buttons** | Philips opens the Play Store page of a disabled app's button next to the mapped app; the launcher puts Home in between, so leaving the app lands on Home | `HomeKeyService.java` |
| **Tile order** | `grid_first` and `grid_last` place tiles right after the dock or at the end | `AppAdapter.java`, `config.xml` |
| **Borrowed banner** | `app_banners` value `pkg:<package>` uses another app's banner, even a disabled one (YouTube's for SmartTube) | `AppAdapter.java` |
| **Glass look** | Dock band and the launcher's own tiles as frosted glass, like the top buttons | `AppAdapter.GlassTile` |

Permissions: `INTERNET` (weather, place search, Bing pictures) and `READ_MEDIA_IMAGES` (pictures from the TV or a USB
stick, asked on first use); the Home button service may also read the system power dialog it opens, to press
Restart or Power off in it. The original launcher has neither, which is why this is a fork and not a pull request.

## This TV's setup

- **Debloat**: 41 packages **disabled** (never uninstalled), in four batches with a screenshot after each: TP Vision
  and Samba TV telemetry, Google ad services, auto-installs, promos, Alexa, Matter, Control4, Play-Fi, Hue wizard,
  HbbTV, teletext, EPG, CI+ and channel installers (no antenna in use). The exact list:
  [`docs/fork/debloat-65oled818.txt`](docs/fork/debloat-65oled818.txt), based on
  [`examples/philips-google-tv-ta1`](examples/philips-google-tv-ta1/).
- **Kept**: HDMI and inputs, remote and Bluetooth, Google Assistant, Chromecast, AirPlay, firmware updates, the
  USB/DLNA player, Ambilight, Mimi sound, the Vewd browser.
- **Screensaver**: the launcher's Wallpaper slideshow instead of Google Ambient, after 5 minutes idle
  (`settings put secure screensaver_components com.gathin.tvhome/.SlideshowDream`,
  `settings put system screen_off_timeout 300000`).
- **Storage**: the updates of the disabled YouTube, Prime Video, Vewd and Rakuten apps removed from internal storage,
  IMPlayer, Spotify and Twitch moved to the USB disk.
- **Launcher** installed as Home with `HomeKeyService`; Google TV's own launcher and setup wizard stay enabled (the
  wizard owns the saved Wi-Fi networks and Chromecast). The TV comes back to Home at every power-on.
- **Private DNS**: AdGuard (`dns.adguard-dns.com`), ad domains blocked.
- **Display**: the TV draws its menus and every app's interface at 1920×1080 (`ro.surface_flinger.max_graphics_*`)
  and scales them to the 4K panel; video plays at 4K on its own plane. Wallpapers are therefore made at 1920×1080.

## Build and install

Docker Desktop is enough, no JDK or Android Studio:

```powershell
git switch philips-oled818
.\tools\docker-build.ps1
$env:SKIP_BUILD = '1'; launcher\build-and-install.ps1 -TvHost <tv ip> -StockLauncher none -HomeKeyService
```

The TV needs USB debugging on (Settings > System > About > press Build 7 times, then Developer options), and the first
connection asks to allow it on the TV. The launcher's defaults (dock, tile order, remote buttons, forecast places)
are in [`launcher/app/src/main/res/values/config.xml`](launcher/app/src/main/res/values/config.xml).

Wallpapers from the computer: `tools\wallpaper_prep.py --size 1920x1080 --quality 92 --max-kb 900 --brightness 0.7
--gradient 0.45 <photos> <theme>\wallpapers`, then `tools\theme.ps1 -TvHost <tv ip> <theme>`. Pushing a theme replaces
the wallpapers on the TV and force-stops the launcher: switch its Home button service off and on again afterwards.

This TV's wallpapers: 56 Bing pictures of the day, listed with their photographers in
[`docs/fork/wallpapers.md`](docs/fork/wallpapers.md). The pictures are not in the repository (each is © its
photographer); `tools\venv\Scripts\python.exe -I docs\fork\get_wallpapers.py work\theme-bing-hq` downloads them from Bing
and prepares them as the TV has them, then `tools\theme.ps1 -TvHost <tv ip> work\theme-bing-hq`.

## Undo

- One app: TV Settings > Apps > See all apps > the app > Enable.
- Everything: `tools\restore.ps1 -TvHost <tv ip> docs\fork\debloat-65oled818.txt`, then
  `settings put global private_dns_mode opportunistic` for DNS.
- The original home screen: Launcher settings > Default home screen.

## Versions

`versionName` is `<original launcher>-oled818.<release>`; `versionCode` is major×10000 + minor×1000 + release, so it
only grows. Launcher settings shows the installed one.

| Version | Code | What changed |
|---|---|---|
| 3.6-oled818.1 | 36001 | First numbered release: Slovak launcher, name days, weather and forecast, wallpaper and screensaver tiles, tile order, Philips button fix, USB-disk apps after standby, App library |
| 3.6-oled818.2 | 36002 | Settings on the TV (name days, weather, places, language), editable forecast places, refresh now, wallpapers added and removed on the TV, weather and name-day screens in Slovak, Czech and English |
| 3.6-oled818.3 | 36003 | Restart / Power off in the Settings menu (hold OK on Settings) as a glass menu that works with the remote; the Philips power dialog could not be used with the arrows |
| 3.6-oled818.4 | 36004 | Wallpaper slideshow screensaver for OLED: a wallpaper every 30 s in a shuffled order without repeats, a slow zoom, the time, date and weather in a corner that changes with each picture |
| 3.6-oled818.5 | 36005 | Screensaver: smaller text nearer the corner, the temperature in the weather line ("11 °C Zamračené"); the focused Wallpaper and Screensaver tiles without rectangles (their shadow showed through the glass) |
| 3.6-oled818.6 | 36006 | Screensaver: the zoom runs for the picture's whole turn; the TV's animator duration scale is 0.6, so it used to end after 20 s and leave the picture still |

## Done

- [x] Debloat, launcher, Slovak translation, name days, weather and forecast
- [x] Test without internet: the weather stays hidden, everything else works, and it is back within seconds
- [x] Versioning, settings on the TV, editable forecast places, refresh now
- [x] Wallpapers added and removed on the TV, keeping the same preparation as on the computer
