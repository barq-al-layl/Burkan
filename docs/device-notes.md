# Device notes

What the app has to do on the phone, command by command, and what was measured on a real device. This is the
reference for anything that runs as the `shell` user.

**Test device:** Galaxy S23 (SM-S911B), Android 16, One UI, Secure Folder set up, a live wallpaper selected.
Measured first with the macOS script from
[s23-vulkan-support](https://github.com/Ameen-Sha-Cheerangan/s23-vulkan-support), which this app replaces on the
phone itself, and then with Burkan on the phone alone, before and after a reboot.

Each statement below is marked:

- **Measured** — observed on the test device.
- **Expected** — from Android's source or documentation as remembered, or from another project's description.
  Not yet seen on the test device. Verify before relying on it, then change the mark.

When a device result comes in, update this file in the same change as the code.

---

## 1. The renderer property

| Fact | Status |
|---|---|
| `setprop debug.hwui.renderer skiavk` selects Vulkan for every process started afterwards | Measured |
| The property is empty after a reboot, so the device is back on OpenGL | Measured |
| Only the `shell` user (or root) can set it; an app cannot | Expected |
| A process keeps the renderer it started with. Setting the property changes nothing until the process restarts | Measured |
| `getprop debug.hwui.renderer` returns `skiavk` when set and an empty line when not | Measured |
| `setprop debug.hwui.renderer ''` clears the property: exit status 0, and `getprop` prints an empty line again | Measured on the Android 17 emulator only. Not yet run on the S23 |

**What a process is actually using** is reported by `dumpsys gfxinfo <package>`:

```
Pipeline=Skia (Vulkan)
Pipeline=Skia (OpenGL)
```

Take the first line containing `Pipeline=`. The property only says what *new* processes will get; this line says
what a running one has. The status screen must use this, not the property, for SystemUI, the launcher and the
keyboard. (Measured.)

**Every process at once** is `dumpsys gfxinfo` with no package. Each process is headed

```
** Graphics info for pid 13630 [com.example.app] **
```

and one that has drawn anything has a `Pipeline=` line under that heading; one that has drawn nothing has none.
The name in brackets is the process name: the package, with `:name` added for any process but the main one. Some
are not packages at all (`android.process.acore`).

Measured on the S23, with the phone in ordinary use two days after its last restart: the dump took 1.8 seconds
and was 795 KB; it listed 97 processes, of which 19 had a pipeline. 17 of those were on Vulkan and 2 still on
OpenGL, Samsung Pay and the live wallpaper, both running since before Vulkan was applied. That is the list the
app's "Open apps" row is made from.

---

## 2. Restarting processes

This is where the original scripts were wrong, so read it carefully.

| Command | What it did on the test device | Status |
|---|---|---|
| `am force-stop <package>` on an ordinary app | Process killed. It starts on Vulkan next time it is opened | Measured |
| `am force-stop com.android.systemui` | **Nothing.** Same process ID before and after; still `Skia (OpenGL)` | Measured |
| `am crash com.android.systemui` | Restarts SystemUI. On a phone with a secure lock, the lock screen appears (section 11) | Measured |
| `am crash com.android.systemui`, with the helper process `com.android.systemui:edgelighting` running | Crashed the helper, which came straight back, and left SystemUI itself running: same process ID, still `Skia (OpenGL)` | Measured |
| `am crash "$(pidof -s com.android.systemui)"` in the same state | Restarted SystemUI itself, on `Skia (Vulkan)`, and left the helper alone. On a phone with Secure Folder it also prints that the shell may not crash packages for that user, and exits with 0 | Measured |
| `am force-stop com.sec.android.app.launcher`, then launching it | Launcher restarted on `Skia (Vulkan)` | Measured |
| Leaving the keyboard alone | Samsung Keyboard stayed on `Skia (OpenGL)` | Measured |
| `am crash <keyboard package>` | Restarts Samsung Keyboard, which stayed the default input method | Measured |
| `am stop-app <package>` (`cmd activity stop-app`, from Android 13) | On an Android 14 emulator, Google's Clock with an alarm set: its process ended, and its alarms, its next alarm clock and its jobs were all still listed, and the package was not left stopped. On the S23 (Android 17, One UI 9): Samsung's Clock kept its alarm and was not left stopped; in a full apply that stopped 619 apps, the six of them that had alarms (Calendar's provider and Always On Display among them) had as many alarms afterwards as before | Measured. Whether the alarm then rings was not waited for |
| `am force-stop <package>` on the same Clock | On the emulator: every one of its alarms was gone, the next alarm clock with them, and the package was left stopped. Opening Clock again did not bring the alarm back | Measured on the emulator only |
| `am <a command it does not know>` | Prints `Unknown command: …` on standard output and exits with 255 | Measured on the emulator only |
| `am crash "$(pidof -s <package> \|\| echo <package>)"` for a package that is not running | Exits with 0 | Measured on the emulator only |
| `dumpsys gfxinfo <package>` for a package that is not running | Prints `No process found for: <package>` and exits with 0 | Measured on the emulator only |

- **SystemUI is a persistent system process and `force-stop` skips it.** It must be crashed. The status bar,
  notification shade, quick settings and lock screen stay on OpenGL otherwise.
- **Crash a process by its ID, not by its package.** `am crash <package>` takes whichever of the package's processes
  Android comes to first, and SystemUI has more than one. `pidof` matches the whole process name, and the main
  process is the one named exactly as the package. The app does this for the keyboard as well.
- **Never `force-stop` an input method.** The scripts exclude keyboards from the bulk stop to avoid resetting the
  default keyboard. Restart the current one with `am crash` instead, and verify that on the device.
- **A keyboard that is not running is not restarted.** It reports no renderer (`No process found`), and starts on
  whatever the property gives when it is next shown.
- **Force-stopping an app disables its accessibility service** and can reset auto-rotation and Edge panel
  settings. Hence section 4.
- **Stop apps with `stop-app`, not `force-stop`.** Android documents `force-stop` as cancelling an app's alarms
  and scheduled jobs, and leaving it in the stopped state, where its broadcasts and push messages are held back
  until it is next opened: a force-stopped Clock loses the alarm it was to ring. `stop-app` ends the processes and
  keeps the rest. The bulk stop falls back to `force-stop` for a package when `stop-app` fails, as it does on an
  `am` without it. Whether `stop-app` also leaves accessibility services and notifications alone is not known, so
  the restore in section 4 stays.
- After a restart, check the result with `dumpsys gfxinfo` rather than assuming it.

**The launcher is whatever home app the user chose**, not necessarily Samsung's. Ask the system:

```
cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME
```

prints a `priority=…` line and then the activity that answers, `package/class`:

```
priority=0 preferredOrder=0 match=0x108000 specificIndex=-1 isDefault=true
com.sec.android.app.launcher/com.sec.android.app.launcher.activities.LauncherActivity
```

When no home app is set as the default, that last line is the system's chooser,
`android/com.android.internal.app.ResolverActivity`, which is no home app. Then ask for the home role's holder:

```
cmd role get-role-holders android.app.role.HOME
```

which prints the package (several are separated by `;`). (Both formats Expected, from Android's source.)

Restart it by stopping it, waiting about two seconds, and starting home, if the home screen is what was in front:

```
front="$(dumpsys window displays 2>/dev/null | grep -m 1 mFocusedApp=)"
am force-stop <home package>; sleep 2
case "$front" in ''|*=null*|*" <home package>/"*) am start -a android.intent.action.MAIN -c android.intent.category.HOME;; esac
```

Starting home brings the home screen to the front, over whatever app is there. (Measured on Android 14 and 17
emulators, 30 Dec 2026: Clock and Chrome were left 9 seconds after Wi-Fi came on.) It is not needed behind another app:

| Fact | Status |
|---|---|
| Stopped behind another app, the emulators' launcher is started again by Android within a second, has drawn, on the new renderer, and the app stays in front. It is the app that shows the recent apps, which System UI keeps bound | Measured on Android 14 and 17 emulators, 30 Dec 2026. Expected of One UI Home, which is that app on a Galaxy; not yet looked at |
| A home app that does not show the recent apps starts with the next press of home | Expected |
| `mFocusedApp=ActivityRecord{… u0 package/class t50}` names the app in front, also with the screen off or locked, when nothing is resumed | Measured on the same emulators |

**Launching an app** (to bring a widget host or provider back):

```
c=$(cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.LAUNCHER <package> | tail -n 1)
case "$c" in */*) am start -n "$c" -a android.intent.action.MAIN -c android.intent.category.LAUNCHER;; esac
```

The lookup answers `package/activity`, or a sentence when the package has no launcher activity, which the `case`
passes over. Send `am`'s output to `/dev/null`: it prints a line per package.

Not `am start -a … -c … -p <package>` on the bare intent. Starting an activity that way only matches launcher
activities that also declare `android.intent.category.DEFAULT`, and most do not: on the S23 it started Settings
and Chrome but answered "unable to resolve Intent" for Clock and for this app.

Not `monkey -p <package> -c android.intent.category.LAUNCHER 1`, which the original scripts used. `monkey` unlocks
the screen's rotation as it exits, and that writes `accelerometer_rotation=1`: auto-rotate comes on for a user who
had it off. Confirmed on Android 17 and on the S23: with the setting at 0, one `monkey` launch leaves it at 1 and
a start by name leaves it at 0. The app restored the setting after its run, but a relaunch that outlived its time
limit went on running `monkey` after the restore, and a run that lost its connection never restored at all.

---

## 3. The two flows

### Light apply — the default, and what runs after boot

Right after boot almost nothing with a UI is running, so restarting three things is enough. Everything opened
later starts on Vulkan by itself.

```
setprop debug.hwui.renderer skiavk
am force-stop com.sec.android.app.launcher
am crash <current keyboard package>
am crash com.android.systemui
```

Read each surface's `dumpsys gfxinfo` first and restart only those not on Vulkan yet. System UI goes **last**:
crashing it brings up the lock screen, which restarts adbd and drops the connection (section 11). Then ask
`dumpsys gfxinfo com.android.systemui` until it answers on Vulkan, connecting again as needed. Never crash System UI
twice within 60 seconds: One UI switches off Good Lock modules when System UI crashes repeatedly. (Reported by the
owner; not measured by the app.)

After a reboot the user has just unlocked the phone, so the run leaves System UI for the next time the phone locks,
when nobody sees the lock screen appear.

**Measured:** run by the app on the phone, this left System UI, the launcher and Samsung Keyboard all on
`Skia (Vulkan)`, and Samsung Keyboard stayed the default input method. Crashing System UI showed the lock screen,
which cut the app's own connection (section 11).

Used manually on a phone that has been running for a while, the light apply leaves already-open apps on OpenGL
until each is next cold-started. The status screen must say so rather than report "all on Vulkan".

### Full apply — on demand

The port of the script's full flow, for a phone that has been running on OpenGL for a while.

1. Capture the state in section 4.
2. List packages: `pm list packages` (strip the `package:` prefix).
3. Remove from the list, **matching whole package names**:
   - every installed input method: `ime list -s`, the part before `/`,
   - the current wallpaper's package (section 5),
   - the fixed exclusions below,
   - the user's own exclusions,
   - Burkan itself.
4. Work out which packages are running (section 6), and the widget providers and hosts (section 7), and remember
   them. All of it is read before anything is changed.
5. `setprop debug.hwui.renderer skiavk`.
6. `am stop-app <package>` for each remaining package, or `am force-stop <package>` where that fails (section 2).
   The app sends 25 packages to a command. On the S23 a batch takes about a second: closing 612 packages took
   24 seconds in 25 batches, and reopening 95 took 9 seconds, in a run of 43 seconds in all with Vulkan already
   active (15 Dec 2026, One UI 9). (Measured, from the run's log.)
7. `am force-stop <home package>`, wait about two seconds, start home again if it was in front (section 2).
8. Relaunch the remembered open apps (section 6) and the widget packages with `am start`, then Burkan after two more
   seconds: an app may open a second screen by itself just after its first.
9. `am crash <current keyboard package>`.
10. Restore the state from section 4.
11. `am crash com.android.systemui`, last of all, as in the light apply.

A surface already on Vulkan is skipped: the launcher is then also kept out of the bulk stop.

**Fixed exclusions.** These keep Wi-Fi calling and connectivity working; they come from the original script:

```
com.samsung.android.bluelightfilter
com.samsung.android.wcmurlsnetworkstack
com.sec.unifiedwfc
com.samsung.android.net.wifi.wifiguider
com.sec.imsservice
com.samsung.ims.smk
com.sec.epdg
com.samsung.android.networkstack
com.samsung.android.networkdiagnostic
com.samsung.android.ConnectivityOverlay
com.netflix.mediaclient
```

and any package whose name contains `providers.media.module` (the media provider module; the script matched it
with the substring `ia.mo`).

**Measured on the full flow:** about 600 packages are force-stopped and about 110 relaunched; the run took 73
seconds over USB. Sending all the `force-stop` commands as one shell line of roughly 30 KB worked. The line now
defines a shell function once and calls it for each package (`stop_app <package>;`), which is shorter than the
line that was measured; with `stop-app` it has not been run on the S23.

**Errors that are expected.** On a phone with Secure Folder, `pm list packages` prints

```
Error: java.lang.SecurityException: Shell does not have permission to access user 150
```

on stderr and still lists user 0's packages on stdout. Treat stderr from `pm` and from individual `force-stop`
commands as noise. What matters is whether the connection survived the whole list: end the batch with `true` and
use the exit status of the batch, not of the last `force-stop`. (Measured.)

---

## 4. State to capture and restore

Read these before a full apply and write them back afterwards, **also when the run fails or is cancelled**:

| Namespace | Key | Why |
|---|---|---|
| `system` | `accelerometer_rotation` | Auto-rotation gets reset |
| `secure` | `enabled_accessibility_services` | Force-stopped apps lose their accessibility service |
| `secure` | `edge_enable` | Edge panels get reset |
| `secure` | `edge_panels_enabled` | Edge panels get reset |

```
settings get <namespace> <key>
settings put <namespace> <key> '<value>'
```

Rules, each of which was a real bug in the scripts:

- **`settings get` prints `null` for an unset key.** Writing that back stores the literal string `null`. Skip the
  restore when the captured value is `null` or empty. (Measured: the test device had `edge_panels_enabled=null`
  stored by earlier runs.)
- **The device shell re-parses the command line.** An accessibility service whose class name contains `$`
  (`com.example/com.example.Outer$Inner`) is silently truncated, and a `;` runs the rest as a command. Wrap the
  value in single quotes and escape embedded single quotes as `'\''`. (Measured with `echo`.)
- **An empty argument is dropped**, so `settings put global some_key ""` reaches the device with no value and
  fails. Use `settings delete` to clear a key. (Measured.)
- Read the value back after writing and retry a few times with a one-second pause; the scripts needed this for
  rotation and accessibility.

The accessibility value is a `:`-separated list of `package/class` components.

**When the shell is gone.** A run that loses its connection for good (Wi-Fi drops, and the system switches
wireless debugging off with it) can no longer send `settings put`, and one whose process dies never gets to. The
captured values are therefore kept in the app's own state file from before the first step, and the app writes
them back itself, through the content resolver:

| Fact | Status |
|---|---|
| An app holding `WRITE_SECURE_SETTINGS` can write `Settings.Secure` keys, `edge_enable` and `edge_panels_enabled` among them, through the content resolver | Expected — from the settings provider's source. The app writes `adb_wifi_enabled` in `Settings.Global` the same way, which is measured (section 9) |
| The same permission lets it write `Settings.System` `accelerometer_rotation` without holding `WRITE_SETTINGS` | Expected — from the settings provider's source |

This is only the way back when the shell does not answer. With a connection, the settings go back through the
shell as before, and are read back.

The light apply force-stops only the launcher, so it does not need the capture and restore.

---

## 5. Finding the current wallpaper

`dumpsys wallpaper` begins like this on the test device:

```
mDefaultWallpaperComponent=ComponentInfo{com.android.systemui/com.android.systemui.wallpapers.ImageWallpaper}
mImageWallpaper=ComponentInfo{com.android.systemui/com.android.systemui.wallpapers.ImageWallpaper}
mLastWallpaper state:
 User 0: id=485
    mInfo.component=ComponentInfo{com.samsung.android.wallpaper.live/com.samsung.android.wallpaper.live.layered.LayeredWallpaperService}
...
  mWallpaperComponent=ComponentInfo{com.samsung.android.wallpaper.live/com.samsung.android.wallpaper.live.layered.LayeredWallpaperService}
```

**Take the first line that contains `mWallpaperComponent=`**, and the package is the part between `{` and `/`.
Taking the first `ComponentInfo{` in the dump gives `mDefaultWallpaperComponent`, which is always SystemUI's
image wallpaper — that was a bug in the macOS script. (Measured.)

With the wallpaper package excluded, the live wallpaper stayed selected after a full apply. Its process still
restarted (it is killed as a dependant of something else) and came back on Vulkan. (Measured.)

---

## 6. Finding running apps

`dumpsys activity processes` is about 1 MB. A package counts as running when its full name appears in it as a
whole token. Lines look like:

```
  *APP* UID 10137 ProcessRecord{5420e3c 6845:com.sec.android.app.launcher/u0a137}
      - ConnectionRecord{99df603 u0 CR com.android.systemui/.keyguard.KeyguardService:@ac976b2 flags=0x1}
```

Split each line on anything that is not `[A-Za-z0-9_.]` and look the tokens up in the package set. A substring
search matches `com.android.settings` inside `com.android.settings.intelligence`, and needs one pass over the
dump per package instead of one in total. (Measured: 117 substring matches against 110 exact ones.)

**Which of them the user has open.** Running is much more than open: Android keeps apps running that were never opened.
Of the running packages, those are brought back that are among the recent apps, or at work in a foreground service.

- `dumpsys activity recents`: a block for each task, headed `  * Recent #1: Task{8ed5495 #50 type=standard …}`, with
  `    mActivityComponent=package/class` in it. The home app's own are `type=home`.
- `dumpsys activity processes`: the list by recent use says how each process is kept, `FGS` for a foreground service:
  `    Proc # 1: fg +50 F/S/FGS  ---NFU  t: 0 1895:package:process/u0a208 (fg-service-act)`.

Measured on emulators, 30 Dec 2026: on Android 14, of 226 apps stopped 2 were opened again where it had been 37; on
Android 17, of 258, 3 where it had been 61. Not yet run on the S23, where 95 to 106 were reopened before. Where the
recent apps cannot be read, every running app counts as open, as before.

A package with two icons, as the Google app has, answers the lookup of its launcher activity with Android's chooser,
`android/com.android.internal.app.ResolverActivity`. It is not opened, as the chooser would ask the user. (Measured on
the Android 14 emulator.)

---

## 7. Finding widget providers and hosts

`dumpsys appwidget` has top-level sections `Providers:`, `Widgets:`, `Hosts:`, `Grants:`, each starting in
column 0.

Providers in use — inside the `Widgets:` section, lines containing `provider=`:

```
Widgets:
  [0] id=190
    host=HostId{user:0, app:10137, hostId:1024, pkg:com.sec.android.app.launcher}
    provider=ProviderId{user:0, app:10231, cmp:ComponentInfo{com.google.android.googlequicksearchbox/com.google.android.googlequicksearchbox.SearchWidgetProvider}}
```

The package is between `ComponentInfo{` and `/`.

Hosts — inside the `Hosts:` section, lines containing `hostId=HostId`:

```
Hosts:
  [0] hostId=HostId{user:0, app:1000, hostId:2167, pkg:com.samsung.android.app.dressroom}
  [1] hostId=HostId{user:0, app:10137, hostId:1024, pkg:com.sec.android.app.launcher}
```

The package is between `pkg:` and `}`.

---

## 8. Input methods

`ime list -s` prints one component per line:

```
com.samsung.android.honeyboard/.service.HoneyBoardService
com.google.android.tts/com.google.android.apps.speech.tts.googletts.settings.asr.voiceime.VoiceInputMethodService
```

The package is the part before `/`. All of them are excluded from the bulk stop. The *current* one is
`settings get secure default_input_method` (Expected), again the part before `/`.

**Protecting the default keyboard.** Read `default_input_method` before restarting the keyboard and again a second
after. If it changed, put it back with `ime set '<component>'`, and if that does not take, with
`settings put secure default_input_method '<component>'`. The component can contain `$`, so it is quoted. On the
test device `am crash` left the default alone (section 2); this is the safety net.

---

## 9. Reaching the shell from the app

Partly measured: the app paired, connected and ran commands on the phone alone, and after a
reboot it switched wireless debugging on, connected and applied by itself. Which address the connection used was not
recorded.

| Fact | Status |
|---|---|
| Wireless debugging is switched off by every reboot | Measured: after the reboot the app had to switch it on |
| An app holding `WRITE_SECURE_SETTINGS` can switch it on by writing `Settings.Global` key `adb_wifi_enabled` to `1` | Measured: on a trusted Wi-Fi network, after a reboot, with no prompt; and off again after the run |
| Developer options need not stay on once setup is done: with them switched off, writing `adb_wifi_enabled` still switches wireless debugging on, and the saved pairing still connects | Measured on the S23 on 24 October 2026, with Developer options off throughout: opening the app read the status, and after a reboot the run applied Vulkan |
| The system refuses, and resets the key to `0`, when there is no Wi-Fi connection | Expected |
| On a Wi-Fi network the user has not ticked "Always allow on this network" for, the system shows a confirmation dialog instead of enabling | Expected |
| The connect port changes every time; it is advertised over mDNS as `_adb-tls-connect._tcp` | Expected |
| Pairing uses a six-digit code and a separate port advertised as `_adb-tls-pairing._tcp`, only while the system's pairing dialog is open | Measured: the app found the port and paired with the code typed into its notification |
| Once paired, the app's key stays authorised across reboots | Measured: the run after the reboot connected |
| A pairing ends `Settings.Global` `adb_allowed_connection_time` milliseconds after it was **made**, 7 days unless changed. Connecting over Wi-Fi does not start the time again; only a connection over USB does | Read in Android's source, releases 14, 16, 16 QPR2 and 17 (`AdbDebuggingManager`, `AdbKeyStore`). Measured on an Android 17 emulator (`CE4A.260930.018`), 30 Dec 2026: Burkan's entry in `/data/misc/adb/adb_temp_keys.xml` kept its time through new connections, and with the clock put 8 days on it was dropped from `adb_keys`. That emulator accepts any key, so the refusal that follows was not seen. Not yet looked for on the S23, whose limit is switched off |
| An app may read that key, and one holding `WRITE_SECURE_SETTINGS` may write it. 0 is no limit | Measured on Android 14 and 17 emulators, 30 Dec 2026: Burkan wrote 0, and 8 days on its key was still there and it connected |
| Developer options' "Disable adb authorization timeout" is the same setting. Turning Developer options off writes it back to 7 days | Read in Settings' source (`AdbAuthorizationTimeoutPreferenceController`, Android 16) |
| The daemon is reachable on `127.0.0.1` | Expected — `adb-auto-enable` connects over loopback, with the LAN address as fallback |
| `pm grant <package> android.permission.WRITE_SECURE_SETTINGS` succeeds from the shell on One UI | Measured, over the app's own connection |
| A foreground service of type `specialUse` may be started from a `BOOT_COMPLETED` receiver on Android 15 and later | Measured on Android 16. The types Android 15 forbids there are `dataSync`, `camera`, `mediaPlayback`, `phoneCall`, `mediaProjection` and `microphone` |
| adbd accepts `shell,v2,raw:<command>` on a stream opened by libadb-android, and answers with v2 packets ending in the exit code | Measured: the grant and the light apply ran through it |
| libadb-android reports a wrong pairing code as an `IOException` with the message `Could not exchange peer info.` | Measured. The library's source (3.1.1) also has `Exchanging message wasn't successful.` for a failure one step earlier; the app takes either to mean a wrong code |
| libadb-android reports a closed pairing dialog as a refused connection | Expected — read from the library's source, version 3.1.1 |
| libadb-android asks the private key to destroy itself in `AbsAdbConnectionManager.close()`, and also at the end of `disconnect()`, which closes the connection with `AdbConnection.close()` | Read from the library's bytecode, version 3.1.1. The app calls `disconnect()` after every run and connects again with the same key, which is measured to work (section 11): so the key Android makes does not let itself be destroyed, and the app depends on that |

**The pairing dialog closes when the user leaves the Settings screen**, so the code cannot be typed into the
app's own activity. (Measured: typing the code into the notification from the shade, with the dialog still open,
paired the app.) Shizuku solves this with a notification that has a text-reply action: the user opens the
pairing dialog, pulls down the shade, and types the code into the notification. Do the same.

**The app can grant itself `WRITE_SECURE_SETTINGS`** once it has a shell connection, so first-time setup needs no
computer: pair, connect, then run the `pm grant` above. (Measured.)

**Not yet known on the S23:** whether the app connected on `127.0.0.1` or fell back to the Wi-Fi address. The log now
says so for each run, under its steps. On an Android 17 emulator it was `127.0.0.1` (30 Dec 2026).

---

## 10. Things that were tried and dropped

- **`game_driver_blacklist`.** The scripts write package names to this global setting to stop certain apps
  crashing. On Android 16 the key does not exist; the live key is `updatable_driver_production_denylist`, and it
  governs the updatable game driver rather than the UI renderer. It is not part of this app. A user who has an
  app that misbehaves on Vulkan has no per-app opt-out; the remedy is a reboot. (Measured that the key is absent;
  the rest is Expected.)
- **Persisting the property.** There is no `persist.` equivalent an unrooted phone can write. Re-applying after
  boot is the only route.

---

## 11. The lock screen restarts adbd

All measured.

- **Restarting System UI shows the lock screen** on a phone with a secure lock (PIN, pattern, password or
  biometrics).
- **Every keyguard change restarts adbd**, locking and unlocking alike. `UsbDeviceManager` handles
  `MSG_UPDATE_SCREEN_LOCK` by resetting the USB functions (`setUsbConfig(none)`, then back), and that restarts the
  daemon: a new process, a new wireless debugging TLS port, and every connection dropped.
- **The daemon accepts connections again about one second later**, on the new port.
- **With a USB cable plugged in, locking did not restart adbd** (measured after a reboot, the same day). The
  restarts above were seen with wireless debugging alone. So whether the app's reconnection works on the phone is
  still open: it has to be tried with the cable unplugged.
- **With USB debugging off, adbd stops and stays down.** Switching USB debugging off (`adb_enabled` 0) sets the USB
  functions to `mtp` alone, and adbd exits at once. Every lock and unlock after that resets them again, to
  `sec_charging` or `mtp`, never with `adb`, and stops an adbd started meanwhile. Nothing starts it again but writing
  `adb_wifi_enabled`: off, then on 0.9 seconds later, started adbd within 0.1 seconds and its TLS port 0.6 seconds
  after that. All the while `adb_wifi_enabled` reads 1. (Measured on the S23, Android 17, cable unplugged, from
  logcat: `AdbService`, `UsbDeviceManager` and `adbd`.)
  So the restart "about one second later" above holds only while USB debugging is on. Before this was handled,
  Apply and Back to OpenGL failed at "Restart System UI" after 31 seconds, with System UI already on the right
  renderer (#2). The app now turns wireless debugging off and on once when a search finds nothing behind a switch
  that is on, both when it connects and when it reconnects.
- **Turning the switch off and on works under the lock screen.** In an Apply with USB debugging off, the lock from
  `am crash` stopped adbd; 7 seconds later (the 1-second pause and the 5-second search that found nothing) the app
  wrote the switch off and, a second later, on; adbd started at once, the run connected a second after that, found
  System UI on Vulkan and succeeded in 14 seconds, all before the phone was unlocked. Unlocking stopped adbd again,
  and the next run started the same way: about 7 seconds before it connected, which the user sees as the "Wireless
  debugging connected" notification coming late. (Measured on the S23, Android 17, cable unplugged.)

So `am crash com.android.systemui` cuts the connection that sent it: the lock screen appears, adbd restarts, and
anything the run still had to send fails. When the user unlocks, adbd restarts a second time. The user sees the
phone lock, and the system's "Wireless debugging connected" notification go and come back.

What follows for the app:

- System UI is restarted last, and nothing that matters may depend on the connection after it.
- A lost connection is not the end of a run: wait, find the new port, connect again.
- Every new connection raises the "Wireless debugging connected" notification, so connections are reused rather
  than opened per operation.

**The lock delay, measured on Android 17 through Shizuku.** With the screen going off by its timeout (15 seconds)
and System UI left for the lock, the app's watch caught the lock at each "Auto lock when screen turns off" tried:

| Lock delay | Screen off | Locked | Run at the lock started | Run took |
|---|---|---|---|---|
| 5 seconds | 19:16:53 | 19:16:58 | 19:16:58 | 5.1 s |
| 30 seconds | 19:22:24 | 19:22:54 | 19:22:54 | 5.0 s |
| 5 minutes | 19:24:56 | 19:29:56 | 19:29:56 | 6.4 s |

Each time, System UI restarting on the lock screen woke the screen for one to three seconds before it went dark
again; the phone stayed locked throughout. The setting is `lock_screen_lock_after_timeout` in the secure table, in
milliseconds. That the 5-minute lock was caught says One UI lets the app read it: when the app cannot, its watch
lasts 65 seconds after the screen goes off.

---

## 12. After a reboot

Measured, rebooting with the USB cable plugged in, on a Wi-Fi network marked "Always allow".

| Fact | Status |
|---|---|
| `BOOT_COMPLETED` reached the app 36 seconds after the first unlock | Measured |
| The boot receiver was allowed to start the foreground service | Measured |
| The app switched wireless debugging on with no prompt | Measured |
| The first phase (set the property, restart the launcher and the keyboard, switch wireless debugging off) took 9 seconds, and Samsung Keyboard stayed the default input method | Measured |
| System UI, left for the next lock, was restarted then; all three surfaces ended on `Skia (Vulkan)`, and wireless debugging was off afterwards | Measured |
| `BOOT_COMPLETED` is also sent, with no reboot, to an app taken out of the stopped state. Since Android 15, a force-stopped app gets it the next time the user opens the app, so that it can register again the pending intents the force-stop cancelled. Installing from Android Studio force-stops the app | Measured on Android 17: `am force-stop` in the middle of a run, then opening the app, delivered `BOOT_COMPLETED` with the boot count unchanged. A fresh install that had not yet kept a boot count took it for a restart, and with it forgot that it had switched wireless debugging on, which then stayed on. Fixed: a run that ends keeps the boot count, and a boot forgets the switch only when wireless debugging is off |
| A first `BOOT_COMPLETED` is not sent to an app installed fresh and opened by the user | Inferred on Android 17: after installing, opening and setting the app up, it had kept no boot count, which the first `BOOT_COMPLETED` would have stored |
| `Settings.Global.BOOT_COUNT` (`boot_count`) can be read by an app, and goes up by one on every boot | Expected |

**The lock can come undone before System UI restarts.** The restart at the lock took about 7 seconds from the
lock event to `am crash`, made up of:

- waiting for the keyguard, polled once a second;
- 3 seconds for adbd to settle;
- then switching wireless debugging on, with its own 2-second wait;
- then discovery, connecting, the reads and `setprop`.

The user unlocked after 3 seconds, so System UI restarted in front of them and the lock screen came back. So the
app checks that the keyguard is still locked immediately before `am crash`, and otherwise goes back to waiting for
the next lock.

**A phone with no screen lock.** With the lock set to None the keyguard never comes up, so
`KeyguardManager.isKeyguardLocked()` is never true, and a wait for it never ends. On a phone whose lock is not
secure (`isDeviceSecure()` false: None or Swipe) the app takes the screen going off as the lock, and "still locked"
as the screen still being off. (Expected, from Android's documentation; not seen on a phone. Whether adbd restarts
when the screen goes off on such a phone, as it does at a keyguard change, is not known either. Measured on an Android
14 emulator with the lock switched off, 30 Dec 2026: the run started as the screen went off, and ten seconds later
System UI had restarted on Vulkan.)

**A phone whose Vulkan crashes.** Measured on an Android 14 emulator drawing in software, 30 Dec 2026. Its System UI,
launcher and keyboard crash as soon as they draw on `skiavk`. No S23 has been seen to do this.

| Fact | Status |
|---|---|
| In 1.2.0, after Apply now, System UI did not come back and the screen stayed black. The run failed after 18 seconds with "System UI came back, but not on Vulkan", and left the property on `skiavk` | Measured |
| A restart of the phone clears the property, and the phone works. In 1.2.0 the run after the restart set it again about ten seconds after the unlock, and the crashes began again: with the launcher alone, 68 in half a minute. The same after every restart | Measured |
| When a process crashes twice, Android's core, `system_server`, draws the "keeps stopping" dialog. Its own drawing then starts on `skiavk` too, and it crashed: everything of Android started again by itself, and all notifications were gone. The property outlives that | Measured: `Fatal signal 6 … RenderThread … system_server`, 3 seconds after the launcher's fourth crash |
| Android's core starting again alone (`stop; start` as root) raises `boot_count` by one and sends `BOOT_COMPLETED`, as a restart does. System properties outlive it, and the time since the phone started goes on, which is what tells the two apart | Measured on Android 14, 30 Dec 2026 |
| `dumpsys activity exit-info <package>` lists why a package's processes ended, and needs no more than the shell. A native crash is `reason=5`, `am crash` is `reason=4`, `force-stop` is `reason=10`. It takes 10 ms for three packages | Measured on Android 14 and 17 |
| On Android 17, System UI ended by SIGABRT was listed as `reason=2 (SIGNALED)` with `status=6`, and the launcher ended the same way as `reason=5` | Measured |
| With the property on `skiavk` already, or the run cancelled during the trial, the trial still came first and the property was cleared. The launcher and System UI kept their processes | Measured |
| With the trial, only Burkan's `:probe` crashed. The property was cleared within 2 seconds, and the launcher and System UI kept their processes throughout | Measured |
| Where Vulkan works, the trial draws on it and adds half a second to the step that sets the property: 0.7 seconds in all on Android 14, 0.45 on Android 17, with the minified release build there | Measured |
| With the watch alone, before there was a trial, the property was cleared after four crashes of the launcher | Measured |

What follows for the app:

- Vulkan is tried in a process of Burkan's own before the launcher is restarted on it. Waiting for the launcher to crash
  twice is late already, as Android's core may be drawing by then (`docs/architecture.md`, "When Vulkan crashes").
- A second `BOOT_COMPLETED` in the same boot is not a restart. The app compares the boot count with the one it last
  handled. If it is the same, it applies nothing and only resumes what this boot was waiting for.
- The run at the lock is logged as its own entry, "System UI at lock", after the "After restart" run it continues.

**Waiting for Wi-Fi.** None of this has been seen on the phone yet. On Android 14 and 17 emulators restarted with Wi-Fi
off, with mobile data on in Android 14, no run failed and Vulkan was applied 8 seconds after Wi-Fi came on (30 Dec
2026).

| Fact | Status |
|---|---|
| A network callback registered with a `PendingIntent` is sent once: for the first network that satisfies it, and at once when one already does | Expected — from Android's `ConnectivityService` source (`mPendingIntentSent`), read in the Android 11 version |
| About five seconds after it is sent, the system releases the request, and with it one registered again with an equal intent inside those seconds | Expected — same source (`releasePendingNetworkRequestWithDelay`) |
| For a moment after Wi-Fi connects, and for as long as it has no internet behind it, the phone's default network is still mobile data | Expected |
| An alarm of type `ELAPSED_REALTIME` set with `AlarmManager.set` needs no permission, may be delivered late, and is not delivered to a sleeping phone until it wakes | Expected — from Android's documentation |

What follows for the app:

- A callback registered while the network just tried is still connected is used up at once, by news of that same
  network. While it waits, the app registers the callback again from an alarm, about every quarter of an hour.
- Whether the phone is on Wi-Fi is asked of the Wi-Fi network itself, not of the network the phone reaches the
  internet through.

## 13. A full pass with Vulkan already active

Measured on One UI 8.5 with a debug build, the USB cable plugged in, on a Wi-Fi network marked "Always allow", with
Vulkan already active on every surface.

| Fact | Status |
|---|---|
| A full apply of every app took 42 seconds: 605 apps stopped, 106 reopened, then the three settings put back | Measured |
| Limited to the 30 most recent, it stopped 30 apps, reopened 17 and took about 7 seconds | Measured |
| Auto-rotation, the enabled accessibility services, `edge_enable` and the default input method read the same before and after a full apply, and after one cancelled while it was stopping apps | Measured |
| Burkan's own process lived through the full apply, and Home showed the run's steps when brought back to the front | Measured |
| With System UI already on Vulkan, neither kind of apply restarts it, and the screen does not lock | Measured |
| `pm list packages` on a phone with Secure Folder prints the list, and an error that the shell may not access the Secure Folder's user, and exits with 0 | Measured |
| `settings get global boot_count` reads from the shell | Measured |
| `cmd package resolve-activity --brief` prints a line of match details, then `package/activity` on the last line, and exits with 0; `cmd role get-role-holders android.app.role.HOME` prints the launcher's package name | Measured |
| Up to Android 14 at least, System UI goes on showing a notification that is taken away while its reply field counts as open or sending, with the field, until it is swiped away. It closes the field, within half a second, when the notification is posted again with the same reply action and the same layout; one with neither leaves the field open for good. `dumpsys activity service com.android.systemui/.SystemUIService NotificationRemoteInputManager` shows both counts, `mOpen` and `mSpinning` | Measured on the Android 14 emulator, 30 Dec 2026. Not so on Android 17 |
| Settings scrolls to the row named by `:settings:fragment_args_key`. Up to Android 14 it reads that from the bundle `:settings:show_fragment_args`, later from the intent itself | Measured on Android 14 and 17 emulators, 30 Dec 2026 |
| A wrong pairing code leaves the system's pairing dialog open with the same code, and the right code typed next pairs | Measured |
| After a reinstall, the run log and the settings came back from Android's backup and setup started from its first step, as the state file that holds the pairing is excluded from backups | Observed; that it was a backup restore is inferred from what came back and what did not |
| Every new connection raises the system's "Wireless debugging connected" notification as a banner over the top of the screen for a few seconds, and tapping it opens Developer options | Measured |

## 14. What the screen can and cannot do

Not about the shell, but measured on the same phone and easy to get wrong from Android's documentation.

| Finding | Status |
|---|---|
| Android's blur behind a window (`FLAG_BLUR_BEHIND`, `blurBehindRadius`) does nothing on the S23: `ro.surface_flinger.supports_background_blur` is unset and `dumpsys window` reports `mBlurEnabled=false`. A sheet that asks for it is only dimmed | Measured |
| A blur the app draws of its own content (a render effect on its own layers) works, behind a sheet's window as well | Measured |
| One UI's Accessibility › Vision enhancements › "Reduce transparency and blur" writes `Settings.Global` `accessibility_reduce_transparency=1` when turned on; until it is first turned on the key is absent. Found by listing every setting before and after turning it on (One UI 9, Android 17). Whether an app may read it, and that the app's glass gives up its blur, is expected, not yet seen with a build on the phone | Measured (the key); expected (the app reading it) |
| A ripple is animated by the system's render thread. Drawn again into a bitmap, it is drawn from its start, so a picture taken that way of a screen being tapped shows the ripple reset. A copy of the window (`PixelCopy`) shows it as it is, a few frames late | Measured, frame by frame from a screen recording |
| `adb shell monkey … 1` writes `accelerometer_rotation=1` as it exits, whatever app it launches. `dumpsys settings` keeps the last five writes to a setting, with the time and the package that made each, which is how two such launches from other work on the phone were found | Measured |

## 15. Android 17 and the local network

Measured on One UI 9 (Android 17, `CP2A.260605.016.S911BXXUAGZIF`) with the 1.1.0 release build, and then with
the fix, on a Wi-Fi network marked "Always allow".

| Fact | Status |
|---|---|
| Android 17 adds `android.permission.ACCESS_LOCAL_NETWORK`, `dangerous`, in the Nearby devices group. Its dialog reads as the Nearby devices one: find, connect to and determine the relative position of nearby devices | Measured |
| An app that targets 37 and does not hold it gets, for an mDNS discovery (`NsdManager`, through libadb-android's `AdbMdns`), the system's `NsdPickerActivity` instead of the services: a "choose a device" dialog from `com.google.android.connectivity.resources`, started by `NsdService` | Measured: 1.1.0 brought it up on every connection, and on the reply with a pairing code |
| The picker, opening over Settings, closes the pairing dialog: `AdbDebuggingManager` unregisters `_adb-tls-pairing._tcp` in the same millisecond, so pairing with a code cannot succeed without the permission | Measured |
| Holding the permission, discovery finds `_adb-tls-pairing._tcp` and `_adb-tls-connect._tcp` with no dialog, and pairing, connecting and reading the status work as before | Measured |
| After a reboot, the run switched wireless debugging on, connected, applied Vulkan and switched it off again 14 seconds later, with no picker | Measured |
| Switching wireless debugging on through `adb_wifi_enabled` raises no prompt on a network marked "Always allow", as before | Measured |
| `pm revoke` of the permission leaves Home showing "Burkan needs nearby devices"; Allow raises the system dialog, and allowing reads the status | Measured |
| A later build (`CE4A.260930.018`, an Android 17 emulator) tells an app that `development_settings_enabled`, `adb_enabled` and `adb_wifi_enabled` are 0 when they are 1 (`settings get` in the shell prints 1), with or without `WRITE_SECURE_SETTINGS`. `adb_wifi_enabled` is read right once it has changed while the app's process runs, whoever changed it, and is hidden again from the next process | Measured on the emulator, 22 Dec 2026. Not yet looked for on the S23 |

On 21 Oct 2026 a release build of `main` with the fix (6bdcd4a, ahead of 1.1.1) was used on the same phone on One
UI 9, and the app worked as it does on Android 16. Which checks that use covered was not recorded, so it ticks
none in `testing.md` beyond the ones above.

**The switch on, and nothing behind it.** Up to Android 16 the system puts `adb_wifi_enabled` back to 0 where it does
not start wireless debugging. Android 17 has a flag (`allowAdbWifiReconnect`, read in its source) that leaves it at 1
and starts adbd when an allowed network appears. Which way the S23 behaves has not been looked at. Measured with the
flag on, on an Android 17 emulator (`CE4A.260930.018`) on 30 Dec 2026, with Burkan as it is now:

| Fact | Status |
|---|---|
| On a network not allowed yet, the switch reads 1 while the "Allow wireless debugging on this network?" dialog is still up, and no port is open | Measured |
| The switch stays 1 with Wi-Fi off, and through a restart | Measured |
| Restarted with the switch on and Wi-Fi off, Burkan starts no run and waits; 8 seconds after Wi-Fi came on Vulkan was applied, with no tap | Measured |
| Restarted on a network that was never allowed, the run ends after its 30 second search with "Wireless debugging did not start", the notification says so, and Home waits for another network | Measured |

The same day the 1.1.1 release build, with Conscrypt 2.8.0, was installed over it, with the USB cable plugged in,
and its connections counted from adbd's log, where each new one is a line `New TLS connection`:

| Fact | Status |
|---|---|
| Opening Home makes one connection; the TLS handshake succeeds with Conscrypt 2.8.0, the connection is closed about 11 seconds later and wireless debugging is switched off again | Measured |
| Home, then Settings for 40 seconds, then back: no connection, and wireless debugging is not switched on | Measured |
| Home, then Log for 35 seconds, then back: no connection | Measured |
| Leaving the app for 35 seconds and opening it again: one connection | Measured |

## 16. Shizuku as the way to a shell

The code was written from the source of Shizuku's API (13.1.5) and the README of thedjchi's fork.

The build from pull request #6 was tried on these phones by the people who reported them there. Neither was
checked by the maintainer, and which of the facts below each covered was not recorded.

| Phone | System | Shizuku | Reported |
|---|---|---|---|
| Galaxy S23 (SM-S911B) | One UI 9 | thedjchi's fork, 13.6.0.r1318-thedjchi | Works |
| Honor Magic 6 Pro | MagicOS 11 (Android 17) | Not recorded | Works. Outside the S23 family the app supports |

| Fact | Status |
|---|---|
| `Shizuku#newProcess` is private in API 13.1.x and planned to go, so a shell is a user service: a class of the app that Shizuku starts in a process of its own, as the user Shizuku runs as, and that the app calls through an AIDL interface | Read from the library's bytecode, version 13.1.5: `private static … newProcess` |
| Shizuku sends its binder to an app process when the process starts, and to every running app when it starts itself, through the app's `ShizukuProvider`. The provider has to be in the manifest for either to happen, and is created at every start of the app's process | Half of it measured on the S23 (Android 17, Shizuku 13.6.0.r1086). An app process that starts gets the binder within a second. A server started again while Burkan was running sent it to Shizuku's own app only, twice; Burkan got it when it next came to the front, or when its process started again |
| A user service cannot start after Shizuku's server was killed and started again from adb while Shizuku's app kept running: Shizuku's starter logs "server binder not received" after 5 seconds and exits, and Burkan says its shell did not start in Shizuku | Measured, twice. Restarting Shizuku's app put it right at once. Not seen when Shizuku is started from its own app, which is how a user starts it |
| Twenty applies in a row through Shizuku: each took 2.0 to 2.4 seconds, none stalled | Measured |
| `io.github.barqallayl.burkan:shell` runs as `shell` during a run and is gone about 4 seconds after it | Measured |
| Shizuku's server killed in the middle of a full apply: the stop step ends in "connection lost", each of the three settings is still put back by the app itself after a 30-second wait for a shell, and the run is logged as failed after 157 seconds | Measured. Since one failed reconnection ends the shell for the run, the same run took 37 seconds: the stop step's 30-second wait, then the three settings in 2 to 8 milliseconds |
| After a reboot, with Shizuku started from its app before `BOOT_COMPLETED` reached Burkan: Burkan's process got the binder 3 seconds after starting, its shell was up 3 seconds later, and the apply after the restart succeeded in 17 seconds. System UI, left for the lock, was restarted at the side key's lock through Shizuku in 7 seconds | Measured |
| After a reboot, with Shizuku starting after Burkan's process (by its own start on boot 4 seconds later, or over USB 10 to 45 seconds later): the binder never reached Burkan, and the apply after the restart failed after its two-minute wait with "Shizuku is not running". A later broadcast that started a new process of Burkan's got the binder at once and applied | Measured on two reboots, with Shizuku 13.6.0.r1086. Its server logged "Uid … starts" for uids that became active and nothing for Burkan's, which was active throughout: Burkan's foreground service held it |
| A process of Burkan's own, started every five seconds during that wait (a content provider in a process of its own, which ended itself), did not make Shizuku send the binder | Measured, then dropped. Shizuku's source on its master branch also sends on each new process, and to every app asking for its permission when it starts; this version did neither |
| Shizuku's app guards its provider, which holds the binder, with `INTERACT_ACROSS_USERS_FULL`, so another app cannot ask it for the binder | Read from its manifest |
| thedjchi's fork keeps Shizuku's API, so the same client works with it. Its start on boot waits for Wi-Fi, starts Shizuku over wireless debugging and has a watchdog. Burkan finds Shizuku's app as the package that defines `moe.shizuku.manager.permission.API_V23`, so the fork's package name does not matter | Expected — read from the fork's `manager/build.gradle` and README |
| `bindUserService` with `daemon(false)` ends the service with the app's process, and `unbindUserService(…, remove = true)` has Shizuku call its `destroy` (transaction 16777115, written as 16777114 in AIDL) | Read from the library's bytecode, version 13.1.5 (`UserServiceArgs.daemon`, `unbindUserService(…, boolean)`), and its source |
| A Binder transaction carries about 1 MB, which a `dumpsys` can exceed, so the shell service copies a command's output into two pipes whose write ends the app hands it, and returns only the exit code | Expected — Android's Binder limit. The 1 MB `dumpsys activity processes` check in `testing.md` is the measurement |
| `sh -c <line>` in the service's process runs the same command lines as adbd's `shell,v2` does, with the environment Shizuku's server had when it was started over adb (`BOOTCLASSPATH` and the like, which `am` and `pm` need) | Not verified for any command the app sends |
| Shizuku's server survives adbd restarting when the keyguard changes (section 11) | Expected — started over adb it is a daemon of its own. Reported working in #6, not checked here. If not, the run at the lock reconnects within 30 seconds, as long as Shizuku is back by then |
| `am force-stop` of Shizuku's own app leaves its server running, but leaves the app in the stopped state, which receives no `BOOT_COMPLETED` until opened. Shizuku's start on boot would not run | Expected — Android's stopped state. A full run never stops the app it finds while Shizuku is the way to a shell |
| Shizuku's permission dialog is shown by Shizuku's app over Burkan; after "deny and don't ask again" it is not shown again, and the permission is given in Shizuku's list of apps | Expected, not checked |
| A shell from Shizuku raises no "Wireless debugging connected" notification, and needs no Wi-Fi, mDNS or `ACCESS_LOCAL_NETWORK` of Burkan's | Expected, not checked |
| Shizuku started with root, or Sui, runs the shell as root (uid 0) instead of `shell` (uid 2000). Burkan runs the same fixed commands either way and logs the uid when the shell starts | Expected, not checked: only a Shizuku running as `shell` has been tried |

---

## 17. Secure Folder

Measured on the S23 (Android 17, One UI 9), 12 Nov 2026.

Secure Folder is user 150, of type `android.os.usertype.profile.PRIVATE`, flagged `SECURE_FOLDER`. Its app,
`com.samsung.knox.securefolder`, is installed in both users: the screen that holds Secure Folder's apps runs in user
150, and a process of its own runs in user 0.

| What | Result |
|---|---|
| The shell and user 150 | `pm` and `am crash` refuse it (sections 2 and 3), but `dumpsys gfxinfo <pid>` reads the renderer of a user-150 process by its pid |
| Secure Folder open, with My Files in it | `am get-started-user-state 150` says `RUNNING_UNLOCKED`; about 40 `u150_` processes run, Secure Folder's screen and My Files among them, all on `Skia (OpenGL)` while the phone was on OpenGL |
| An apply | Restarts no process of user 150: the shell may not stop or crash that user's apps. Whether the open apps check counts them was not checked |
| Secure Folder locked by hand (its own lock, not the phone's) | The system stops the whole user (`stopProfileRegardlessOfParent`, then `stopPackagesOfStoppedUser`): every `u150_` process ends, and user 150 is back in quiet mode, "not started" |
| Secure Folder unlocked again after an apply, and My Files opened | Both came up on `Skia (Vulkan)`: the renderer property is phone-wide, and a process started after the apply reads it |
| The user-0 process of Secure Folder's app | Not restarted by the apply here; Android ended it as idle, and it came back on `Skia (Vulkan)`. A full apply that restarts user 0's apps would restart it like any other |

So locking Secure Folder once after an apply brings it and its apps to Vulkan, and the app does not need to do it.
`am stop-user 150` would do the same as the lock, but was not tried: whether the shell may stop that user is
unknown, and the lock needs no permission.

---

## 18. How One UI's own apps change screen

Measured on the S23 (Android 17, One UI 9), 26 Dec 2026: a trace of SurfaceFlinger's layers while a page of Settings
opened, closed and was swiped back with the finger held still at each point. Clock moves the same. The names of the
framework's own animations are `samsung_activity_open_*` and `samsung_activity_close_*`.

| What | Result |
|---|---|
| Opening | The new screen comes in from the end edge over 450 ms, on `cubic-bezier(0.22, 0.5, 0, 1)` |
| Going back | It leaves the way it came over 400 ms, on `cubic-bezier(0.22, 0.25, 0, 1)` |
| The screen behind | Moves 120 dp the same way on the same curve, whatever the width. It does not fade |
| The dim | Black at 18 % over the screen behind, in the dark theme too. It comes in 150 ms from the start of opening, evenly, and goes in 150 ms from the start of going back |
| The back gesture, to the middle of the screen | The screen is wherever the finger is; the one behind has come back a quarter of its 120 dp by the middle |
| The back gesture, past the middle | The screen goes a fifth as far as the finger; the one behind gains 0.15 of its way for each width |
| The dim under the finger | Stays at 18 % |
| The finger's way up or down, and the edge it starts from | Change nothing: the screen stays level and square, and leaves by the end edge |
| Let go | The curve for going back runs on from where the finger was, and the dim lifts in 250 ms. Given up, the screen is back in about 150 ms |

A page of Settings started from a shell moves another way, with both screens shrunk side by side: open it by a tap
to see what a user sees.
