# CleanYourTV pre Philips 65OLED818

**[English version](README.en.md)**

![Domovská obrazovka: pozdrav, hodiny, meniny, počasie a dock](docs/fork/home-sk.jpg)

Televízor Philips 65OLED818 (Philips Google TV TA1, doska `PH1M_WW_9972`, Google TV 14, MediaTek) bez zbytočných
aplikácií a s čistou domovskou obrazovkou v štýle Apple TV pre slovenskú domácnosť: slovenské meniny, počasie s
predpoveďou, vlastné tapety, dlaždica šetriča a nastavenia, ktoré sa dajú zmeniť ovládačom.

Ide o fork projektu [Gathin23/cleanyourtv](https://github.com/Gathin23/cleanyourtv) (licencia MIT). Jeho nástrojmi sa TV
vyčistil a jeho referenčný launcher sa tu rozšíril. Nič nebolo rootnuté, preflashované ani odinštalované: každú zmenu
sa dá vrátiť.

Tapeta na screenshotoch Home: obrázok dňa Bing z 27. 11. 2026, *Butte at sunset, Face Canyon, Lake Powell, Utah,
USA*, © Jeff Foott/Minden. Náhľady v okne Pozadie sú tiež obrázky dňa Bing, autorské práva majú ich autori.

| Meniny (OK na meninách na Home) | Predpoveď (OK na počasí na Home) |
|---|---|
| ![Týždeň slovenských menín](docs/fork/namedays-sk.jpg) | ![Predpoveď pre jedno miesto](docs/fork/forecast-sk.jpg) |
| **Nastavenia launchera** (podržať OK na Nastavenia) | **Lokality počasia** (Nastavenia launchera > Lokality počasia) |
| ![Riadky forku v nastaveniach launchera](docs/fork/settings-sk.jpg) | ![Úprava lokalít počasia](docs/fork/places-sk.jpg) |

Launcher sa riadi jazykom TV alebo tým, ktorý zvolíte v jeho nastaveniach (slovenčina, čeština, angličtina); v
[README.en.md](README.en.md) sú tie isté obrazovky v angličtine.

## Domovská obrazovka

| Mriežka pod dockom | Menu Nastavení (podržať OK na Nastavenia) |
|---|---|
| ![Dlaždice Pozadie, Šetrič a aplikácie pod dockom](docs/fork/home-grid-sk.jpg) | ![Menu s položkou Reštartovať / Vypnúť](docs/fork/settings-menu-sk.jpg) |
| **Pozadie** (dlaždica Pozadie) | **Obrázok dňa Bing** (Pozadie > + Obrázok dňa Bing) |
| ![Voľby tapety: striedať, Bing, z TV alebo USB kľúča](docs/fork/wallpaper-sk.jpg) | ![Posledných 8 obrázkov dňa Bing](docs/fork/wallpaper-bing-sk.jpg) |

**Šetrič Prezentácia tapiet** (spustí sa po 5 minútach, hneď dlaždicou Šetrič obrazovky): tapety sa každých 30 s
prelínajú a pomaly približujú, čas, dátum a počasie sa s každým obrázkom presunú do iného rohu, aby sa OLED panel
nevypaľoval.

![Šetrič: tapeta, v rohu čas, dátum, počasie a pocitová teplota](docs/fork/screensaver-sk.jpg)

Tapeta na screenshote šetriča: obrázok dňa Bing z 10. 8. 2026, *Whytecliff Park, West Vancouver, Canada*, © Aolin
Chen/Getty Images.

- **Hore**: pozdrav, hodiny a dátum; pod dátumom dnešné **meniny**; pod hodinami **počasie** (ikona, teplota, stav,
  pocitová teplota, max/min). Vpravo Vstupy, Ethernet/Wi-Fi a Nastavenia.
- **Dock**: Kodi, Netflix, YouTube (SmartTube so vzhľadom YouTube), IMPlayer, Spotify, Twitch, na pruhu z matného skla.
- **Mriežka**: Pozadie, Šetrič obrazovky, prehliadač, Obchod Play, Steam Link, Médiá, potom Aurora, TV program, Mimi,
  Nastavenia a Pomocník na konci; tlačidlo **Knižnica aplikácií** pod posledným riadkom ukáže všetky nainštalované
  aplikácie.
- **Ovládač**: šípka hore z docku vedie na počasie, ďalšia hore na meniny, doprava na tlačidlá. Tlačidlo YouTube →
  SmartTube, Prime Video → Kodi, Aplikácie → Knižnica aplikácií. Podržaná hlasitosť pridáva plynule ako predtým.
- **Tapety**: vlastné obrázky, každú hodinu iný, alebo jeden natrvalo.

## Čo launcher pridáva

| Funkcia | Ako | Kde |
|---|---|---|
| **Slovenčina** | Všetky texty launchera vrátane pozdravu („Dobrý večer“); aj čeština a angličtina | `res/values-sk`, `values-cs` |
| **Meniny** | Dnešné meniny pod dátumom, offline; OK otvorí **týždeň** (doľava/doprava po týždňoch, OK späť na tento týždeň). 411 mien overených deň po dni proti verejnému zoznamu | `Meniny.java`, `NamedayActivity.java` |
| **Počasie na Home** | Pod hodinami, pre prvú lokalitu. Z [Open-Meteo](https://open-meteo.com/) (model ICON nemeckej DWD, bez účtu a kľúča). **Bez funkčného internetu sa neukáže**, ani keď je údaj starší ako 2 h; číta len keď je Home na obrazovke, každých 30 min | `Weather.java` |
| **Predpoveď** | OK na počasí: lokality hore, aktuálny stav (vlhkosť, vietor, zrážky, východ a západ slnka), 24 h po 3 h, 7 dní, vlastné vektorové ikony. OK na lokalite ju načíta znova | `WeatherActivity.java`, `ic_wx_*.xml` |
| **Nastavenia na TV** | Nastavenia launchera (podržať OK na Nastavenia): Meniny zap/vyp, Počasie zap/vyp, Lokality počasia, Jazyk (podľa TV, slovenčina, čeština, angličtina) a nainštalovaná verzia | `LauncherSettingsActivity.java`, `ForkPrefs.java` |
| **Lokality počasia** | Pridať (hľadanie podľa názvu vo verejnom zozname miest Open-Meteo), posunúť, dať na prvé miesto, odstrániť; prvá lokalita je počasie na Home | `WeatherPlacesActivity.java` |
| **Dlaždica Pozadie** | Náhľady všetkých tapiet: vybraná ostane natrvalo, alebo „Striedať automaticky“. Pridať **obrázok dňa Bing** (z posledných 8) alebo obrázok **z TV či USB kľúča**; podržaním OK tapetu odstránite. Nové obrázky sa spracujú rovnako ako tie z počítača (1920×1080, jas 0,7, dole tmavšie, JPEG 92) | `WallpaperPickerActivity.java`, `PhotoBrowserActivity.java`, `WallpaperPrep.java` |
| **Šetrič Prezentácia tapiet** | Pre OLED: tapety ako prezentácia, nový obrázok každých 30 s v náhodnom poradí bez opakovania, kým sa neukážu všetky, s pomalým priblížením a prelínaním. V rohu čas, dátum („Nedeľa, 20.12.2026“), počasie a pocitová teplota, bielo s tieňom; s každým obrázkom v inom rohu | `SlideshowDream.java`, `SlideshowOrder.java` |
| **Dlaždica Šetrič** | Hneď spustí šetrič zvolený v Nastaveniach TV | `DreamNowActivity.java` |
| **Knižnica aplikácií** | Všetky nainštalované aplikácie; OK otvorí, podržanie OK pridá na Home. Aj na tlačidle Aplikácie na ovládači | `config.xml` (`app_library`) |
| **Aplikácie z USB disku po prebudení** | TV v pohotovosti vypína napájanie USB; aplikácie z USB disku (používaného ako interná pamäť) sa na Home vrátia samé, keď sa disk znova pripojí | `MainActivity.java` |
| **Tlačidlá Philips** | Philips pri tlačidle zakázanej aplikácie otvorí aj Obchod Play; launcher medzi ne vloží Home, takže po odchode z aplikácie skončíte na Home | `HomeKeyService.java` |
| **Poradie dlaždíc** | `grid_first` a `grid_last` dajú dlaždice hneď za dock alebo na koniec | `AppAdapter.java`, `config.xml` |
| **Požičaný obrázok** | `app_banners` s hodnotou `pkg:<balíček>` použije obrázok inej aplikácie, aj zakázanej (YouTube pre SmartTube) | `AppAdapter.java` |
| **Sklenený vzhľad** | Pruh docku a vlastné dlaždice launchera ako matné sklo, rovnako ako horné tlačidlá | `AppAdapter.GlassTile` |

Povolenia: `INTERNET` (počasie, hľadanie lokalít, obrázky Bing) a `READ_MEDIA_IMAGES` (obrázky z TV alebo USB kľúča,
vypýta sa pri prvom použití); služba tlačidla Domov smie čítať aj systémové okno vypnutia, ktoré otvorí, aby v ňom
stlačila Reštartovať alebo Vypnúť. Pôvodný launcher nemá ani jedno, preto ide o fork a nie o pull request.

## Nastavenie tohto TV

- **Debloat**: 41 balíčkov **zakázaných** (nič neodinštalované), v štyroch dávkach so screenshotom po každej:
  telemetria TP Vision a Samba TV, reklamné služby Google, auto-inštalácie, promo, Alexa, Matter, Control4, Play-Fi,
  sprievodca Hue, HbbTV, teletext, EPG, CI+ a inštalátory kanálov (anténa sa nepoužíva). Presný zoznam:
  [`docs/fork/debloat-65oled818.txt`](docs/fork/debloat-65oled818.txt), vychádza z
  [`examples/philips-google-tv-ta1`](examples/philips-google-tv-ta1/).
- **Ponechané**: HDMI a vstupy, ovládač a Bluetooth, Google Asistent, Chromecast, AirPlay, aktualizácie firmvéru,
  USB/DLNA prehrávač, Ambilight, zvuk Mimi, prehliadač Vewd.
- **Šetrič**: Prezentácia tapiet z launchera namiesto Google Ambient, spustí sa po 5 minútach nečinnosti
  (`settings put secure screensaver_components com.gathin.tvhome/.SlideshowDream`,
  `settings put system screen_off_timeout 300000`).
- **Pamäť**: aktualizácie zakázaných aplikácií YouTube, Prime Video, Vewd a Rakuten odstránené z internej pamäte,
  IMPlayer, Spotify a Twitch presunuté na USB disk.
- **Launcher** nainštalovaný ako Home so službou `HomeKeyService`; pôvodný launcher Google TV a sprievodca nastavením
  ostali zapnuté (sprievodca vlastní uložené Wi-Fi siete a Chromecast). Pri každom zapnutí TV sa ukáže Home.
- **Private DNS**: AdGuard (`dns.adguard-dns.com`), reklamné domény sú blokované.
- **Obraz**: TV kreslí menu a rozhranie aplikácií v 1920×1080 (`ro.surface_flinger.max_graphics_*`) a zväčšuje ho na
  4K panel; video ide v 4K na vlastnej vrstve. Preto sú tapety v 1920×1080.

## Zostavenie a inštalácia

Stačí Docker Desktop, netreba JDK ani Android Studio:

```powershell
git switch philips-oled818
.\tools\docker-build.ps1
$env:SKIP_BUILD = '1'; launcher\build-and-install.ps1 -TvHost <ip televízora> -StockLauncher none -HomeKeyService
```

TV musí mať zapnuté ladenie USB (Nastavenia > Systém > Informácie > 7× stlačiť Zostava, potom Pre vývojárov) a pri
prvom pripojení ho treba na TV povoliť. Predvolené hodnoty launchera (dock, poradie dlaždíc, tlačidlá ovládača,
lokality počasia) sú v [`launcher/app/src/main/res/values/config.xml`](launcher/app/src/main/res/values/config.xml).

Tapety z počítača: `tools\wallpaper_prep.py --size 1920x1080 --quality 92 --max-kb 900 --brightness 0.7 --gradient
0.45 <fotky> <téma>\wallpapers`, potom `tools\theme.ps1 -TvHost <ip televízora> <téma>`. Nahratie témy nahradí tapety
na TV a launcher vynútene zastaví: službu tlačidla Domov potom vypnite a znova zapnite.

Tapety tohto TV: 56 obrázkov dňa Bing, zoznam s autormi je v [`docs/fork/wallpapers.md`](docs/fork/wallpapers.md).
Obrázky v repozitári nie sú (autorské práva fotografov); `tools\venv\Scripts\python.exe -I docs\fork\get_wallpapers.py
work\theme-bing-hq` ich stiahne z Bing a pripraví rovnako ako v TV, potom `tools\theme.ps1 -TvHost <ip televízora>
work\theme-bing-hq`.

## Vrátenie späť

- Jedna aplikácia: Nastavenia TV > Aplikácie > Zobraziť všetky aplikácie > aplikácia > Zapnúť.
- Všetko: `tools\restore.ps1 -TvHost <ip televízora> docs\fork\debloat-65oled818.txt`, a pre DNS
  `settings put global private_dns_mode opportunistic`.
- Pôvodná domovská obrazovka: Nastavenia launchera > Predvolená domovská obrazovka.

## Verzie

`versionName` je `<pôvodný launcher>-oled818.<vydanie>`; `versionCode` je hlavná×10000 + vedľajšia×1000 + vydanie,
takže vždy rastie. Nastavenia launchera ukazujú nainštalovanú.

| Verzia | Kód | Čo sa zmenilo |
|---|---|---|
| 3.6-oled818.1 | 36001 | Prvé číslované vydanie: slovenský launcher, meniny, počasie a predpoveď, dlaždice Pozadie a Šetrič, poradie dlaždíc, oprava tlačidiel Philips, aplikácie z USB disku po prebudení, Knižnica aplikácií |
| 3.6-oled818.2 | 36002 | Nastavenia na TV (meniny, počasie, lokality, jazyk), úprava lokalít, aktualizovať teraz, pridávanie a mazanie tapiet na TV, obrazovky počasia a menín v slovenčine, češtine a angličtine |
| 3.6-oled818.3 | 36003 | Reštartovať / Vypnúť v menu Nastavení (podržať OK na Nastavenia) ako sklenené menu ovládateľné ovládačom; systémové okno Philips sa šípkami ovládať nedalo |
| 3.6-oled818.4 | 36004 | Šetrič Prezentácia tapiet pre OLED: tapety každých 30 s v náhodnom poradí bez opakovania, pomalé priblíženie, čas, dátum a počasie v rohu, ktorý sa mení s obrázkom |
| 3.6-oled818.5 | 36005 | Šetrič: menší text bližšie k rohu, teplota v riadku počasia („11 °C Zamračené“); zvýraznené dlaždice Pozadie a Šetrič bez obdĺžnikov (tieň cez sklo) |
| 3.6-oled818.6 | 36006 | Šetrič: priblíženie beží celý čas obrázka; TV má rýchlosť animácií 0,6, preto doteraz skončilo po 20 s a obraz potom stál |

## Hotovo

- [x] Debloat, launcher, slovenčina, meniny, počasie a predpoveď
- [x] Test bez internetu: počasie sa neukáže, všetko ostatné funguje a po pripojení sa do pár sekúnd vráti
- [x] Verzie, nastavenia na TV, úprava lokalít počasia, aktualizovať teraz
- [x] Pridávanie a mazanie tapiet na TV s rovnakým spracovaním ako na počítači
