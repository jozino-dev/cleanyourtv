# CleanYourTV – fork pre Philips 65OLED818

[English version](FORK.md)

Osobný fork projektu [Gathin23/cleanyourtv](https://github.com/Gathin23/cleanyourtv) pre televízor **Philips
65OLED818** (Philips Google TV TA1, `PH1M_WW_9972`, Google TV 14, MediaTek), nastavený 3. 12. 2026. TV bol vyčistený
nástrojmi tohto repa a referenčný launcher bol rozšírený pre slovenskú domácnosť. Všetky zmeny sú vo vetve
`philips-oled818`; pôvodná vetva `main` je nezmenená.

Všetko z pôvodného projektu stále platí: [README](README.md), [PROMPT.md](PROMPT.md), [AGENTS.md](AGENTS.md).

| Meniny (OK na meninách na Home) | Predpoveď (OK na počasí na Home) |
|---|---|
| ![Týždeň slovenských menín](docs/fork/namedays-sk.jpg) | ![Predpoveď pre jedno miesto](docs/fork/forecast-sk.jpg) |
| **Nastavenia launchera** (podržať OK na Nastavenia) | **Lokality počasia** (Nastavenia launchera > Lokality počasia) |
| ![Riadky forku v nastaveniach launchera](docs/fork/settings-sk.jpg) | ![Úprava lokalít počasia](docs/fork/places-sk.jpg) |

Tie isté obrazovky v angličtine sú vo [FORK.md](FORK.md); launcher sa riadi jazykom TV alebo tým, ktorý zvolíte v jeho
nastaveniach (slovenčina, čeština, angličtina).

## Čo fork pridáva do launchera

| Funkcia | Ako | Kde |
|---|---|---|
| **Slovenčina** | Všetky texty launchera vrátane pozdravu („Dobrý večer“) | `res/values-sk/strings.xml` |
| **Meniny** | Dnešné meniny pod dátumom, offline; OK otvorí **týždeň** (doľava/doprava po týždňoch, OK späť na tento týždeň). 411 mien overených deň po dni proti verejnému zoznamu | `Meniny.java`, `NamedayActivity.java`, `show_nameday` |
| **Počasie na Home** | Pod hodinami: ikona, teplota, stav, pocitová teplota, max/min. Z [Open-Meteo](https://open-meteo.com/) (model ICON nemeckej DWD, bez účtu a kľúča). **Bez overeného internetu sa nezobrazí**, ani keď je údaj starší ako 2 h; číta len keď je Home na obrazovke, každých 30 min | `Weather.java`, `weather_latitude`, `weather_longitude` |
| **Predpoveď** | OK na počasí: lokality hore, aktuálny stav (vlhkosť, vietor, zrážky, východ a západ slnka), 24 h po 3 h, 7 dní; vlastné vektorové ikony (slnko, mesiac, polojasno vo dne aj v noci, oblak, hmla, dážď, sneh, búrka) | `WeatherActivity.java`, `weather_places`, `ic_wx_*.xml` |
| **Klikateľná hlavička** | Meniny a počasie sa dajú vybrať: šípka hore z docku na počasie, ďalšia hore na meniny, doprava na tlačidlá | `MainActivity.java` |
| **Dlaždica Šetrič** | Hneď spustí šetrič zvolený v Nastaveniach TV (vlastná akcia Nastavení TV, ako pri Asistentovi) | `DreamNowActivity.java`, `screensaver_tile` |
| **Dlaždica Pozadie** | Mriežka náhľadov tapiet témy: vybraná ostane natrvalo, alebo „Striedať automaticky“ | `WallpaperPickerActivity.java`, `wallpaper_tile` |
| **Poradie dlaždíc** | `grid_first` (dlaždice hneď za dockom, podľa balíčka alebo `balíček/.Activity`) a `grid_last` (dlaždice vždy na konci) | `AppAdapter.java`, `config.xml` |
| **Požičaný obrázok** | `app_banners` s hodnotou `pkg:<balíček>` použije obrázok inej aplikácie, aj zakázanej (vzhľad YouTube pre SmartTube) | `AppAdapter.java` |
| **Tlačidlá Philips** | Philips GlobalKey pri tlačidle zakázanej aplikácie (Prime Video, YouTube) otvorí Obchod Play popri namapovanej aplikácii; `HomeKeyService` otvorí najprv Home a potom znova aplikáciu, takže po jej ukončení skončíte na Home | `HomeKeyService.java` |
| **Aplikácie z USB disku po prebudení** | Aplikácie na USB disku naformátovanom ako interná pamäť sa vrátia na Home, keď sa disk po pohotovostnom režime znova pripojí (`EXTERNAL_APPLICATIONS_AVAILABLE`/`UNAVAILABLE`); predtým dock ostal bez nich až do ďalšej inštalácie | `MainActivity.java` |
| **Knižnica aplikácií** | `app_library` zapnutá, tlačidlo Aplikácie na ovládači ju otvorí (`813:library`), OK aplikáciu otvorí (`library_ok_opens`), podržanie OK ju pridá na Home; predajné demo je vyradené | `config.xml` |
| **Nastavenia na TV** | Nastavenia domovskej obrazovky (podržať OK na Nastavenia): Meniny zap/vyp, Počasie zap/vyp, Lokality počasia, Jazyk (podľa TV, slovenčina, čeština, angličtina) a nainštalovaná verzia | `LauncherSettingsActivity.java`, `ForkPrefs.java` |
| **Lokality počasia na TV** | Pridať (hľadanie podľa názvu vo verejnom zozname miest Open-Meteo), posunúť, dať na prvé miesto, odstrániť; prvá lokalita je počasie na Home. OK na lokalite v predpovedi ju načíta znova | `WeatherPlacesActivity.java`, `WeatherActivity.java` |
| **Tapety na TV** | V dlaždici Pozadie: pridať obrázok dňa Bing (z posledných 8) alebo obrázok z TV či USB kľúča (vlastný prehliadač na ovládač; potrebuje povolenie Fotky), spracovaný ako `tools/wallpaper_prep.py` (`WallpaperPrep.java`: 1920×1080, jas 0,7, prechod 0,45, JPEG 92, ≤ 900 kB); podržaním OK na tapete ju odstránite | `WallpaperPickerActivity.java`, `PhotoBrowserActivity.java` |
| **Sklenený vzhľad** | Pruh docku ako matné sklo (`dock_glass`), vlastné dlaždice launchera v rovnakom skle so zaoblením dlaždíc | `AppAdapter.GlassTile` |

Fork pridáva povolenie `INTERNET` (počasie, hľadanie lokalít, obrázky Bing) a `READ_MEDIA_IMAGES` (obrázky z TV alebo USB kľúča, vypýta sa pri prvom použití). Pôvodný launcher žiadne nemá, preto ide o fork a nie o pull
request. APK má asi 620 kB, viac ako limit pôvodného repa (576 kB).

## Nastavenie tohto TV

- **Debloat**: 41 balíčkov zakázaných (nič neodinštalované) v štyroch dávkach so screenshotom po každej: telemetria
  TP Vision a Samba TV, reklamné služby Google, auto-inštalácie, promo, Alexa, Matter, Control4, Play-Fi, sprievodca
  Hue, HbbTV/teletext/EPG/CI+ a inštalátory kanálov (anténa sa nepoužíva). Ponechané: HDMI a vstupy, ovládač,
  Asistent, Chromecast, AirPlay, aktualizácie firmvéru, USB/DLNA prehrávač, Ambilight, šetrič. Vychádza z
  [`examples/philips-google-tv-ta1`](examples/philips-google-tv-ta1/).
- **Launcher** nainštalovaný s `STOCK_LAUNCHER=none` a `HOME_KEY_SERVICE=1`: Google TV launcher a setupwraith ostali
  zapnuté (setupwraith vlastní uložené Wi-Fi siete a Chromecast). `stock_home_redirect`, `home_long_press_home`,
  `power_on_home_always`.
- **Hlasitosť**: `volume_pauses_filter` zachová plynulé pridávanie hlasitosti pri podržaní aj s filtrovaním tlačidiel.
- **Ovládač**: tlačidlo YouTube → SmartTube, Prime Video → Kodi, Aplikácie → Home (`app_keys`).
- **Tapety**: vlastné obrázky cez `tools/wallpaper_prep.py --size 1920x1080 --quality 92 --max-kb 900
  --brightness 0.7 --gradient 0.45` a `wallpaper_true_color`. Grafická vrstva tohto TV má 1920×1080
  (`ro.surface_flinger.max_graphics_*`); video ide v 4K na vlastnej vrstve.
- **Private DNS**: AdGuard (`dns.adguard-dns.com`); späť cez `settings put global private_dns_mode opportunistic`.

## Zostavenie a inštalácia

Netreba JDK, stačí Docker Desktop:

```powershell
git switch philips-oled818
.\tools\docker-build.ps1
$env:SKIP_BUILD = '1'; launcher\build-and-install.ps1 -TvHost <ip televízora> -StockLauncher none -HomeKeyService
```

Po nahraní témy (`tools\theme.ps1`) treba službu `HomeKeyService` vypnúť a zapnúť: skript témy launcher vynútene
zastaví a presmerovanie Home nefunguje, kým sa služba znova nepripojí alebo kým sa TV nereštartuje.

## Plán

- [x] Otestovať launcher bez internetu (počasie sa neukáže, všetko ostatné funguje; po zapojení kábla sa do pár sekúnd vráti)
- [x] Verzie launchera (číslo a kód verzie pri každom vydaní, zobrazené v nastaveniach launchera)
- [x] Nastavenia launchera na TV: meniny zap/vyp, počasie zap/vyp, jazyk launchera
- [x] Predpoveď: aktualizovať teraz (OK na vybranej lokalite)
- [x] Úprava lokalít počasia na TV (pridať, odobrať, zoradiť; hľadanie podľa názvu)
- [x] Správa tapiet na TV (vymazať tapetu, pridať tapetu) so zachovaním prípravy tapiet
      (orez, 1920×1080, jas a prechod)

## Verzie

`versionName` je `<upstream>-oled818.<vydanie forku>`, `versionCode` je hlavná verzia upstreamu×10000 + vedľajšia×1000 +
vydanie forku, takže vždy rastie (aj po zlúčení novšieho upstreamu). Nastavenia launchera ukazujú nainštalovanú.

| Verzia | Kód | Čo sa zmenilo |
|---|---|---|
| 3.6-oled818.1 | 36001 | Prvé číslované vydanie: všetko vyššie až po nastavenia, plus aplikácie z USB disku po prebudení a Knižnica aplikácií |
| 3.6-oled818.2 | 36002 | Nastavenia na TV (meniny, počasie, lokality, jazyk), úprava lokalít, aktualizovať teraz, pridávanie a mazanie tapiet na TV, obrazovky počasia a menín preložené (sk, cs, en) |