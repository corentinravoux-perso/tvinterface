# tvinterface

Clean home screen for the TCL 50CF630 (Fire TV, model AFTANNA0, Fire OS 7.7.1.7)
at `192.168.1.165` and the Freebox Pop plugged into its HDMI 1, set up over
ADB on 2026-10-31.

```bash
ADB=~/Software/tvinterface/platform-tools/adb
$ADB connect 192.168.1.165:5555
```

## Calme (own home screen, `launcher/`)

Kotlin + Jetpack Compose app. It runs on the Freebox Pop; on the TV it only
sends the picture back to the Pop.

```bash
cd launcher
./deploy.sh            # tests, release build, install on Pop + TV, TV guard on
```

The app is signed with the debug key of the PC that builds it. Since 2026-12-24 the Pop has the one of the
personal PC, the TV still that of the laptop: Android refuses an update signed by the other, the app must then be
uninstalled first (and set as home again).

Jellyfin (films and series of the NAS, `http://192.168.1.105:8096`) was installed on the Pop from the APK of its GitHub
releases, since the Play Store there has no account: updates are made by hand.

If the NAS is off, choosing Jellyfin switches it on (Wake on LAN, `Nas.kt`), shows "Le NAS démarre" for about a
minute, then opens Jellyfin. Its address and that of its network card are fixed in `Nas.kt`.

Screen: a photograph (nature, travel, wildlife; 45 Wikimedia Commons featured-quality pictures) chosen
for the light of the hour, changing every 3 min with a 6 s fade and a slow
drift; the apps as a list on the left with their own icons (taken from the
installed apps); Sources and Réglages below; clock top-right; the place
bottom-right.

Sources: Chromecast (the Pop's built-in receiver, "Freebox Player POP": how
to cast) and the TV's inputs.

Photos: Wikimedia Commons (featured pictures and others; CC BY / BY-SA /
CC0). Photographers and licences are in `photos/credits.json` (not shown on
screen). `tools/photos.py SRC CREDITS` crops them to 1920x1080 WebP in
`launcher/app/src/main/assets/photos/` and regenerates `Photos.kt`. SRC
needs the 1920 px downloads (`<slug>.jpg`).

### Freebox Pop (`192.168.1.155`, Android TV 10) — main device

Calme is the home app. Free's launcher had to be disabled, because Android
picks its higher system priority over any preferred home:

```bash
$ADB -s 192.168.1.155:5555 shell pm disable-user --user 0 net.oqee.launcher
$ADB -s 192.168.1.155:5555 shell cmd package set-home-activity fr.tvinterface.calme/.MainActivity
# undo: pm enable net.oqee.launcher
```

### TV (`192.168.1.165`, Fire OS): always on the Pop (HDMI 1)

- Power on: Fire OS reopens the last input (`settings get secure
  power_on_launch_mode` = 1, `next_input_start` = `input`).
- Home on the Fire remote: the `HomeGuard` accessibility service sees the
  Amazon home and switches to HDMI 1 at once, and checks again every 1.5 s
  while the Amazon home is in front (a second Home press gives no event).
  It also presses Home on the Pop over ADB (`showCalme` in `Pop.kt`,
  `POP_HOST` 192.168.1.155; the Pop asked once to allow the TV's key), so
  the TV lands on Calme, not on the app the Pop had open.
- The Calme icon on the TV also switches to HDMI 1.
- How: Fire OS's input service behind the remote's input keys is exported
  without permission; `inputType` 2 is HDMI 1 (3 = HDMI 2, ...):

```bash
$ADB -s 192.168.1.165:5555 shell am startservice \
  -n com.amazon.tv.inputpreference.service/.KaminoInputSwitchService --ei inputType 2
```

- Sources (in Calme on the Pop): Calme connects to the TV over ADB
  (`TvRemote.kt`, library `dev.mobile:dadb`, key in the app's files) and
  starts the same service: 3 = HDMI 2 (checked), 4 / 10 = HDMI 3 / 4 (not
  checked, nothing plugged in), 11 = AV; antenna = `com.amazon.tv.livetv/.DttIconWrapperActivity`.
  The TV asked once to allow the Pop's key. TV address fixed in `TV_HOST`
  (192.168.1.165): reserve it in the Freebox DHCP settings.

Guard off: `$ADB -s 192.168.1.165:5555 shell settings put secure enabled_accessibility_services '""'`.

Fonts: Fraunces and Karla, SIL Open Font License, from `google/fonts`.
Projectivy Launcher was tried first and removed (2026-10-31).

## Disabled packages on the Freebox Pop

Turned off on 2026-12-26 with `$ADB -s 192.168.1.155:5555 shell pm disable-user --user 0 <package>`;
turn one back on with `pm enable <package>`. Android saves the change about
10 s later: do not restart the Pop right after.

| Package | Role |
|---|---|
| `com.google.android.tvrecommendations` | suggestions and ads of the stock home; at each wake-up it made `fbxupdater` open Free TV over Calme |
| `fr.freebox.fbxstats` | Free's usage and power statistics |
| `com.google.android.partnersetup` | Google partner tracking |
| `com.google.android.feedback`, `com.google.android.tv.bugreportsender` | crash and bug reports |
| `com.google.android.katniss` | Google voice assistant and search (microphone button) |
| `com.nes.dvb.playtest` | factory test, always running |
| `com.google.android.play.games`, `com.google.android.videos` | Google games and films (no Google account on the Pop) |
| `com.apple.atve.androidtv.appletv`, `com.disney.disneyplus`, `com.canal.android.canal`, `com.cbs.ca`, `com.wbd.stream`, `com.nextinteractive.rmcbfmplay.tv.free`, `fr.francetv.pluzz`, `fr.francetv.zouzous`, `com.google.android.youtube.tvkids`, `fr.free.aktu` | Apple TV, Disney+, Canal+, Paramount+, HBO Max, RMC/BFM, France TV, Okoo, YouTube Kids, Free's news: not in Calme's list |

Keep `fr.freebox.fbx8lc.fbxupdater` on: it installs the system updates.
Window and transition animations are at 0.5 (`settings put global window_animation_scale`, `transition_animation_scale`; default 1.0).

## Disabled Amazon packages

Turn one back on with `$ADB shell pm enable <package>`.

| Package | Role |
|---|---|
| `com.amazon.shoptv.client` | shopping |
| `com.amazon.tv.acr` | on-screen content recognition (tracking) |
| `com.amazon.tv.fw.metrics` | metrics |
| `com.amazon.minitv.android.app` | miniTV |
| `com.amazon.tv.ftvambient` | ambient mode |
| `com.amazon.ftv.screensaver` | screensaver |
| `com.amazon.tv.releasenotes` | release notes |

Fire OS protects these, so they cannot be disabled: `com.amazon.tv.oobe`
(account setup), `com.amazon.ftvads.deeplinking` (ads).
The forced-update package is left on so the TV keeps receiving security updates.

## Screenshots

`screencap` output starts with a log line; strip it before the PNG header:

```bash
$ADB exec-out screencap -p | python3 -c "import sys;d=sys.stdin.buffer.read();sys.stdout.buffer.write(d[d.find(b'\x89PNG'):])" > shot.png
```
