# Testing on a phone

Unit tests and screenshot tests run on any machine (see `CONTRIBUTING.md`). What follows cannot: it needs a real
Galaxy S23, and an emulator does not stand in for it. A ticked item was observed on an S23 (SM-S911B, Android 16);
the results are recorded in [`device-notes.md`](device-notes.md). A tick marked "(reported in #…)" was reported by
a contributor in that pull request instead, and has not been observed by the maintainer. An open item has not been
checked yet. The last full pass was on One UI 8.5, with a debug build and the USB cable plugged in. The 1.0.0
release build was then tried on an S23 (SM-S911) and an S23 Ultra (SM-S918).

When you check one, tick it here and record what you saw in the device notes.

## Setup and connection

- [x] A fresh install opens on Welcome, and the phone in it redraws once, top to bottom, then rests. With Shizuku's
      app installed, Get started offers the choice of connection, and Back goes from it to Welcome. (Android 17,
      One UI, dark, 11 Nov 2026.)
- [x] Notifications and Finishing setup show their tick and move on by themselves; Developer options and Wireless
      debugging wait for Done. Pairing's two actions lead through pairing from the notification. Setup ends on
      First apply, and Apply now opens Home on the run. (Same pass.)
- [ ] Setup, one step to a page: each step, once done, shows its tick and the next page slides in, with no Done;
      Finishing setup shows on pairing's page as connecting. The bar of progress fills as steps are done, and
      TalkBack reads "Step N of M" for it. (Seen on the Android 14 emulator, recorded, 5 Dec 2026: from Allow on
      notifications to Pair with no tap between, each page leaving as it was when ticked; then pairing through
      the notification, Finishing in the background and Battery, with Allow and with Skip, in light and in dark
      at font scale 1.5. TalkBack not tried.) On the S23 with a release build, 5 Dec 2026: from a fresh install
      through pairing in the notification, Finishing and Battery to the end, in Material and again in One UI at
      font scale 1.3; the steps already done ticked and moved on, and Finishing ran while Settings was in front.
      (Seen on the Android 17 emulator, 22 Dec 2026, in light: all five steps ticked and moved on with no tap. The
      Next button that showed for a moment as Pair's page left is gone, and so is the "Paired" notification once the
      app is back in front.)
- [ ] Setup on a phone whose Developer options and wireless debugging are already on moves past both steps, by itself
      or with "Already on", and connects. (Seen on the Android 17 emulator, build CE4A.260930.018, 22 Dec 2026, which
      tells the app both are off when they are on, device notes section 15: each step passed with "Already on", pairing
      connected and Home read the status, with wireless debugging left on. Whether the S23 hides them is not known.)
- [ ] On a phone that hides them, wireless debugging the user had on before Burkan started stays on after it. (Not so on
      the same emulator: a new start of the app wrote the switch, took it for its own and switched it off again.)
- [ ] After Cancel, Home reads the status again without "Cannot connect". (Seen on the Android 17 emulator, 22 Dec 2026,
      four times in a row; once Android went on answering with the old port for 8 seconds, and Home waited.)
- [ ] Back and the bar's arrow go to the page before. Its tick, result and Next fit without scrolling, with no
      instructions to repeat the step. Next comes back to the step being done. (Seen on the Pixel 8 emulator,
      Android 14, 27 Dec 2026, from Pair back to Developer options at 320 × 640 dp and 200% text.)
- [ ] Pair says where to type the code and to keep the dialog open. The Settings path and extra help are
      reachable at 200% text. (Scrolled to both and opened help on the same emulator. Returning from Settings
      showed the wait for the code. No code entered.)
- [x] Open About phone and Open Settings (Open Developer options until 22 Dec 2026) put the step's instructions in a notification while Settings is
      open; coming back to Burkan takes it away. (Seen on an S23 with Open Developer options, 5 Dec 2026: tapping
      the notification opened Burkan, and the notification was gone.)
- [ ] The back gesture draws the page before in as the finger moves; let go early, the page slides back; let go
      past the point, it lands on the page before, with Next. In Material both pages shrink and follow the
      finger, the page before dimmed behind; the back button and the arrow slide and fade. In Material and in One UI.
      (Material seen on the Android 14 emulator, 27 Dec 2026, in light: held, let go, and a second swipe given up; One UI
      in dark: held and let go. Not tried on an S23.) (What follows was the earlier motion in Material, which pulled the page away whole. Seen on the Android 14 emulator,
      5 Dec 2026, dark and light: held half way from Pair, the Pair page covered the page before, which sat shaded;
      let go early it went back to Pair, and let go past the point it played out to Wireless debugging with Next.
      Not yet on a phone. Before the pull-away, seen in Material on the Android 14 emulator, 5 Dec 2026, in a build
      that opted in to predictive back before the app did: held half way it showed Wireless debugging's page with
      its tick and Next coming in, let go early it went back to Pair, and a full gesture landed on Wireless
      debugging. Held again with the app's own opt-in, from Developer options to Allow notifications. One UI and
      Android 16 not tried.) (Seen on the Android 17 emulator, 22 Dec 2026, in Material in light and in One UI: let
      go early the page went back, let go late it landed on the page before, with Next.)
- [ ] Each row of the Settings path opens the same screen as the page's button, on Developer options, Wireless
      debugging and Pair. (Seen on Pair on the Android 14 emulator, 5 Dec 2026: Wireless debugging opened, and the
      page was waiting for the code on the way back.) (Seen on the Android 17 emulator, 22 Dec 2026, on Developer
      options and Wireless debugging. On Pair the first tap asked for the Nearby devices permission, so its rows
      were not compared there.)
- [ ] While pairing waits for the code, its line has a still bell, not a spinner; once the code is in, "Pairing…"
      spins and the Settings path goes away. (The bell seen on the Android 14 emulator, 5 Dec 2026; the rest on the
      Android 17 emulator, 22 Dec 2026, where the button went away too.)
- [ ] Finishing keeps the link mark while it connects, turns it red if it fails, and shows the tick only once
      connected. (Seen on the Android 17 emulator, 22 Dec 2026, the failure too, with its message and Try again.)
- [ ] Battery's Skip is a text button at the start, beside a wider Allow. (Seen on the Android 17 emulator, 22 Dec
      2026.)
- [ ] "Can't find it?" opens and closes its help on Developer options, Wireless debugging and Pair. (Seen on the
      Android 17 emulator, 22 Dec 2026: it opened on all three; closing was looked at on Developer options and
      Pair.)
- [ ] The bar's menu switches to Shizuku and back, and the pages follow. (Seen on the Android 17 emulator, 22 Dec
      2026.)
- [ ] Setup ends on "Burkan is set up", with Later and Apply now docked. (Seen on the Android 14 emulator, where
      Later opened Home, 5 Dec 2026, and on the S23 in both styles. Apply now opened Home on the run on the Android
      17 emulator, 22 Dec 2026.)
- [ ] Redo setup straight after a pairing offers to pair again, not "Pairing…" with nothing to press. (On the S23,
      5 Dec 2026, Redo setup a minute after pairing showed "Pairing…" and no button, as the page before the redesign
      would have; the fix is covered by a test and not yet seen on the phone.) (Seen on the Android 17 emulator, 22
      Dec 2026: Pair's page came up with Open Wireless debugging, and pairing again worked.)
- [ ] Allowing the battery exemption in its dialog shows the tick and moves on, with no Done. (Seen on the Android
      17 emulator, 22 Dec 2026.)
- [ ] Settings › Notifications opens Burkan's notification settings, and back returns to Settings. (Seen on the
      Android 17 emulator, 22 Dec 2026.)
- [ ] Refusing notifications twice, then tapping Allow, opens Burkan's notification settings; switching them on
      there and coming back moves the step on.
- [ ] On a phone without Shizuku's app, Welcome's Wi-Fi line comes and goes as Wi-Fi is switched from the
      notification shade, without leaving the app.
- [ ] With Shizuku's app installed, backing out of the choice of connection, closing the app and opening it again
      opens on Welcome; Continue on the choice leaves Welcome for good.
- [ ] Setup's back arrow goes back to the choice of connection or to Welcome while getting started, and is not
      there after "Redo setup".
- [ ] A first setup closed part way, by swiping the app out of the recent apps, opens again on the same step, and Back
      still goes from its first page to Welcome; Get started returns to that step. (Seen on the Android 14 emulator,
      27 Dec 2026, with none and with one step done; not yet on a phone.)
- [ ] Once the last step is done, the First apply has no back arrow, and Back from it does not reach the choice of
      connection or Welcome.
- [ ] After "Redo setup", Finishing setup connects again rather than passing at once, and the step from home to
      Setup and back to Home animates as a change of screen.
- [ ] With the pairing dialog closed while waiting for the code, Open Wireless debugging under the first action
      opens it again.
- [ ] First apply with System UI on OpenGL: the screen locks once, and Home shows System UI on Vulkan after the
      unlock. Later opens Home with nothing applied.
- [ ] Welcome with Android's animations removed: the phone opens in its final colours and stays still.
      (Seen on the Pixel 8 emulator, Android 14, 28 Dec 2026. Turning animations back on did not replay it.)
- [ ] Choosing Shizuku on the choice of connection leads to Shizuku's steps.
- [ ] An update from a version with Connect and Permission, part way through setup, lands on the right step.
- [ ] On a phone outside the S23 family, Setup shows the invitation, and Report a problem opens the issue form.
- [x] A fresh install on a Samsung phone opens in the Material style, in blue. (Seen on an S23 with a release
      build, 5 Dec 2026, on the first setup screen. Until then a fresh install opened in One UI.)
- [ ] An update over an install that never chose a style, on a Samsung phone, stays in One UI. (Tests only.)
- [x] A step is looked at only once it is the current one: notifications already allowed, Developer options
      already on and wireless debugging already on each showed their tick in turn. (Then they waited for Done,
      which is gone: they now move on by themselves.)
- [x] Allow raises the system's notification prompt, and the battery step raises "Stop optimising battery usage?".
- [x] Pairing succeeds from the notification, on the phone alone.
- [ ] The app connects on `127.0.0.1`. If only the Wi-Fi address works, record it in the device notes. (It
      connected; which address it used was not recorded.)
- [ ] `echo ok` returns through `ShellExecutor` with exit code 0, and a failing command returns its real code.
- [x] `pm grant … WRITE_SECURE_SETTINGS` succeeds on One UI.
- [x] With the permission, the app switches wireless debugging on and off.
- [ ] What happens on a Wi-Fi network not marked "Always allow", and with Wi-Fi off. Record both.
- [x] After a reboot, the earlier pairing still authorises the app.
- [ ] Pairing works on `127.0.0.1`. If only the Wi-Fi address works, record it.
- [ ] A wrong code shows the wrong-code message. (In the last pass it showed "Pairing failed" instead: the library
      words the failure differently on this phone. The app now knows that wording too; that fix has not been
      seen on the phone yet. Device notes, section 13.)
- [x] After a wrong code the pairing dialog stays open, and the right code typed next pairs.
- [ ] Pairing with the dialog closed shows the dialog-closed message.
- [x] The code can be typed into the notification from the shade while the pairing dialog stays open.
- [ ] `dumpsys activity processes` (about 1 MB) comes back whole through `shell,v2` within its 20 seconds.
- [x] The Developer options button opens Developer options.
- [ ] The About phone button opens About phone on One UI.
- [x] Connect starts by itself when its step is reached, and so does Permission.
- [x] Reinstalled over a restored backup, the app starts setup from its first step, while the log and the
      settings come back: the pairing is not claimed on the strength of a backup.
- [ ] With setup complete, forget Burkan under Wireless debugging's paired devices, then open the app: it leaves
      Home for Setup at the Pair step, and pairing again leads through Connect, Permission and Battery back to
      Home. (Covered by tests only.)
- [ ] Type a code that is not six digits into the notification twice in a row: the reply field stops waiting both
      times. (It used to go on waiting the second time. Seen on an emulator with Android 17; not on a phone.)
- [ ] With wireless debugging off, tap Apply now and then Cancel within two seconds: wireless debugging is off
      again afterwards. (It used to stay on. Covered by a test only.)
- [ ] With wireless debugging off, open Home and force-stop Burkan from Settings within ten seconds, while the
      connection is still kept: wireless debugging stays on until Burkan is opened again, and is off once that
      connection has closed. (It used to stay on until the next restart. Covered by tests only.)
      On Android 17, force-stopped with `am force-stop` in the middle of Restart all apps instead: wireless
      debugging was off about five seconds after Burkan was opened again (device notes, section 12).
- [ ] Android's limit on pairings, on the S23. Turn Developer options' "Disable adb authorization timeout" off: Home
      says "Burkan's pairing will end", and Turn off the limit takes the notice away and leaves that switch on in
      Developer options. Then turn Developer options off and open Burkan: the notice is back. (Seen on the Android 17
      emulator, 30 Dec 2026, with the setting written over adb in place of the switch.)
- [ ] With the limit left on, 7 days after pairing the next run says the phone no longer accepts Burkan's pairing, and
      Setup opens at Pair, however often Burkan connected in between. (The key was dropped on the emulator with its
      clock put 8 days on; it accepts any key, so the refusal was not seen. Device notes, section 9.)
- [ ] Setup's Keep Burkan paired, after pairing: Turn off the limit shows its tick and moves on to Battery; Skip leaves
      the limit as it is; on a phone whose limit is off already it only shows its tick. (The first two seen on the
      Android 14 and Android 17 emulators, 30 Dec 2026. Not on the S23.)
- [x] On Android 17, Start pairing asks for the nearby devices permission first, and allowing it goes on to
      Developer options. Pairing, Connect and Home then bring up no "choose a device" picker. (Device notes,
      section 15.)
- [x] On Android 17, with the permission revoked, Home says Burkan needs nearby devices and its Allow button
      raises the system dialog; allowing it reads the status.
- [ ] On Android 17, refuse the nearby devices permission twice: the third Allow opens Burkan's page in Settings.
- [x] On Android 17, after a restart, the run applies Vulkan with no picker, and switches wireless debugging off
      again at its end.
- [ ] On Wi-Fi that has no internet behind it, with mobile data on: the status reads and Apply now works, and
      neither says the phone is not on Wi-Fi.

## Shizuku as the way to a shell

The code is covered by unit tests with fakes, and none of the items below has been checked on the maintainer's S23
yet. A tick marked "(reported in #6)" was reported working by the contributor of pull request #6 on a Galaxy S23
(SM-S911B, One UI 9) with Shizuku 13.6.0.r1318-thedjchi; device notes, section 16, records it with what is
expected. Use a Shizuku that starts itself after a restart (a fork such as thedjchi's, or Sui) for the restart
checks.

- [x] Settings › Use Shizuku asks first; confirming goes to Setup, with notifications still done and the steps
      Allow Shizuku, Connect, Permission and Battery after it. Wireless debugging's own steps are not listed.
      (reported in #6)
- [x] With Shizuku stopped, the Allow Shizuku step offers Open Shizuku, which opens its app. With it running, the
      step offers Allow, which raises Shizuku's dialog; allowing it ticks the step when Burkan is next in front.
      (reported in #6)
- [ ] After a "deny and don't ask again", the step's own text says where to allow Burkan, and allowing it there
      ticks the step.
- [x] Connect returns from `echo ok` through Shizuku, and Permission grants `WRITE_SECURE_SETTINGS` through it.
      (reported in #6)
- [x] A light and a full apply run end to end through Shizuku, and leave Shizuku's own app running: it is not in
      the list of stopped apps. `dumpsys activity processes` (about 1 MB) comes back whole, through the pipes.
      (reported in #6)
- [x] `ps -A` shows `io.github.barqallayl.burkan:shell` as `shell` while a run is on and for about ten seconds
      after it, and not once it is over. (reported in #6)
      On Android 17 it was gone about four seconds after the run.
- [ ] A command that outlives its timeout is killed in Shizuku's process and the run reports it timed out.
- [ ] A command Shizuku cannot run fails at once with "Shizuku could not run a command", with no 30-second wait
      for a new shell.
- [ ] After a restart, with Shizuku starting itself: the run waits for it (up to two minutes), applies Vulkan, and
      needs no Wi-Fi of its own. Record how long Shizuku took to be there after the first unlock.
      On Android 17, with Shizuku started from its app right after the unlock, it was there 30 seconds before
      `BOOT_COMPLETED` reached Burkan, and the run went through it (device notes, section 16). Shizuku started
      while the run already waits fails: on two reboots the run waited its two minutes and failed with "Shizuku
      is not running". This is now documented as a limit rather than fixed (README, architecture).
- [x] After a restart with Shizuku not starting: the run fails with "Shizuku is not running" after two minutes,
      and the notification opens the app. (reported in #6)
- [x] Shizuku survives System UI's restart and the lock that follows (adbd restarts on every keyguard change,
      device notes, section 11); the run at the lock finishes through Shizuku, or reconnects within 30 seconds.
      (reported in #6)
- [x] Switching back to wireless debugging brings Setup back with the pairing still counted, and the next run goes
      through wireless debugging as before. (reported in #6)
- [x] A release build: R8 keeps `ShellService` and its stub, and the shell starts. (reported in #6)
- [x] With wireless debugging chosen, which is the default, nothing about Shizuku shows anywhere but the Settings
      row, and an app with Shizuku not installed behaves as before. (reported in #6)
- [ ] A full apply with a Shizuku fork under another package name, or with Sui, keeps the right app running:
      `dumpsys package <app> | grep stopped` shows `stopped=false` afterwards, and with Sui nothing extra is kept.
- [ ] `adb logcat` shows "Burkan's shell in Shizuku is up, as uid …" when the shell starts: 2000 when Shizuku
      was started over adb, 0 with root.
      2000 seen on Android 17, with Shizuku started over adb; root not tried.

## Applying and status

- [ ] In both styles, check a failure and a run left for the next lock against the Log. Fold the failed run
      in Material. Its reason should stay visible. Check Choose keyboard and Open settings before Done.
      (Pixel 8 emulator, Android 14, 27 Dec 2026, with sample runs. The reason stayed in the folded heading
      at 360 dp and after resizing to 600 dp. The expanded steps stayed open at 900 × 420 dp.)
- [ ] Check both styles at twice the usual text size. At 320 dp, read each surface and Open apps, then check
      that the primary action stays reachable in Setup, Home and sheets. (Same emulator. Checked the pairing
      page, tap and hold on the Material cells, the Open apps value and One UI's two stacked restart actions.
      The Log and licence error messages scrolled in a short window.)

- [x] Light apply: SystemUI, launcher and keyboard all report `Skia (Vulkan)` afterwards.
- [x] Apply now with everything already on Vulkan starts at once, without the question about the lock, lists
      its two steps and ends "Already applied".
- [x] `am crash` on Samsung Keyboard leaves it as the default keyboard.
- [ ] Typing still works after the keyboard restart.
- [x] Full apply: auto-rotation, accessibility services, the Edge panel setting and the default keyboard are
      unchanged afterwards. (42 seconds for 605 apps stopped and 106 reopened.)
- [ ] Full apply: the live wallpaper is still selected, and Wi-Fi calling is still registered.
- [x] Restart all apps limited to the 30 most recent stops 30 apps and takes about 7 seconds.
- [x] Cancelling a full apply midway restores the settings: cancelled while stopping apps, the three "put back"
      steps still ran and the settings read as before.
- [x] Burkan itself survives the full apply and reports the result.
- [x] After Restart all apps, Burkan is the app left in front, with one copy of its screen and the whole list of
      the run's steps.
- [x] The question before Restart all apps mentions the lock only when System UI is to be restarted.
- [ ] Home-screen widgets work after a full apply. The app reads the widget providers and hosts before stopping
      anything, where the script read them after; check that nothing is missed.
- [ ] What `am crash` exits with for a package that is not running. (0 on an Android 14 emulator, which also
      answers `dumpsys gfxinfo` for it with "No process found". A keyboard that reports nothing is no longer
      restarted at all; check that a keyboard not yet shown after a restart comes up on Vulkan.)
- [ ] Restart all apps sent 25 apps to a command: the whole run takes no longer than in one command (about a minute
      for some 600 apps), Home's bar moves every second or two through closing and reopening, and Cancel stops the
      run within a batch. TalkBack reads the share on the step's row. (The time is seen: 43 seconds on the S23,
      closing 612 apps in 24 and reopening 95 in 9, so the confirmation's "about a minute" holds. The bar, Cancel
      and TalkBack are not yet seen.) (Seen on the Android 17 emulator, 22 Dec 2026, with 258 apps in 11 seconds:
      the step's row counted up, and Cancel stopped the run 2 seconds in and put auto-rotate back. Home
      marked "Close 258 apps" as cancelled, and kept the step under way in view above the button. TalkBack not
      tried.)
- [ ] The run's notification, on the S23 under One UI 9: one segment for each step, the bar moving through closing
      and reopening apps, the text "Closing 612 apps · 125 of 612", and Cancel. (Checked only in Robolectric at
      Android 16, which builds the platform's ProgressStyle with the segments.) (Seen on the Android 17 emulator,
      22 Dec 2026: four segments, "Closing 258 apps · 200 of 258", "Opening 63 apps again · 25 of 63", and Cancel.
      One UI not looked at.)
- [ ] A run started from Home shows as a Live Update on the S23 under One UI 9: at the top of the shade, as a chip in
      the status bar while Restart all apps opens other apps over Burkan, and wherever One UI puts Live Updates on the
      lock screen. Apply restarts System UI part way: the Live Update comes back with it. The run after a restart, the
      run at the lock, and runs from the tile, the shortcut and Tasker stay plain notifications. With Live Updates
      turned off for Burkan in its notification settings, the run's notification is the plain one. (Checked only in
      Robolectric at Android 16: the notification asks for promotion and has every characteristic Android requires for
      a run from the app's screens, and asks for none otherwise. Whether the system promotes it is not seen there, and
      Robolectric's preview build of Android 16 still has an early `hasPromotableCharacteristics()` that wants a
      colourised notification, so the test checks the released rules one by one.) (Seen on the Android 17 emulator,
      22 Dec 2026: Android marked it as promoted and it sat at the top of the shade. The chip, the lock screen and
      One UI not looked at.)
- [ ] Full apply with `am stop-app`: every app it stops is reopened on Vulkan, and an alarm set in Clock beforehand
      is still listed by `dumpsys alarm` afterwards, and rings. (Seen on an Android 14 emulator only: `stop-app`
      kept Clock's alarm where `force-stop` lost it. Device notes, section 2.) Also whether the apps it stops keep
      their notifications, and whether accessibility services still need putting back.
      On Android 17: Clock, stopped on its own with `stop-app`, kept its alarm, and so did every app with alarms
      that a full apply stopped; all open apps but the live wallpaper and `system` ended on Vulkan. Whether the
      alarm rings, and the notifications, are still to check.
- [ ] Restart all apps warns about unsaved work. Try all eligible apps and both recent limits. Check the
      usage access notice stays visible when selecting a limit with large text.
- [x] What `pm list packages` exits with on a phone with Secure Folder. (0, with an error about the other user
      printed besides the list. Device notes, section 13.)
- [x] After an apply, locking Secure Folder and unlocking it again brings its screen and its apps up on Vulkan.
      (Android 17, 12 Nov 2026, My Files. Device notes, section 17.)
- [x] During a full apply, with other apps relaunched over Burkan, the run carries on to the restore steps and
      the log records it.
- [x] Cancel from Home stops the run and the settings are put back.
- [ ] Cancel from the notification does the same.
- [ ] Switch Wi-Fi off in the middle of Restart all apps: auto-rotation, the accessibility services and the Edge
      panel setting are still put back, by the app itself, and the log shows their steps as done. Check
      `edge_enable` in particular: it is Samsung's own key, and whether the app may write it is expected, not
      measured (device notes, section 4).
- [ ] A run that cannot put a setting back names it, and Home's Open settings (or the notification's) lands where it
      is set: Accessibility for the services, and on the S23 Display for Edge panels. Auto-rotate offers no button.
      Not seen: no run has failed this way on a phone. (Tests only.)
- [ ] Force-stop Burkan from Settings in the middle of Restart all apps, then open it again: the same settings
      are put back as Home opens.
      On Android 17 the kept settings were put back and cleared, but none had been changed on that phone, so
      the values themselves showed nothing.
- [ ] Opening Home with wireless debugging off refreshes the status, and wireless debugging is off again after.
- [x] In One UI, a run shows as a list of steps in place of the surfaces, each ticked as it ends, and Done puts
      the surfaces back.
- [ ] In One UI, Apply after restart is visible under the summary, stays there during a run, and opens Settings.
      When the four readings agree, a tap on their row shows them all, and its mark is green for Vulkan and orange
      for OpenGL. When they differ, the exceptions come first. Open apps leads the list. From a cold start nothing
      moves as the readings arrive, and the card grows and shrinks smoothly with a run. (Seen on the Pixel 8 emulator,
      Android 14, 28 Dec 2026, in dark.) (Tried the expandable row on a Pixel 8 emulator at
      360 × 780 dp, Android 14, 27 Dec 2026.)
- [ ] After a run that locked the screen, Home is back at its top, on the answer. Android can rebuild the screen
      as System UI restarts. (Seen on the same emulator, 28 Dec 2026, in One UI, with the theme changed behind the
      lock to force it.)
- [ ] In Material, Cancel, Done and the recovery actions each take the full width in place of the split button.
      Done restores the split button, the strip, Last run and Apply after restart. A double tap on Apply now
      or Done cannot cancel a run or start another. (Tried double taps, a quick success, a long run, failure
      and cancellation with sample runs on the same emulator, with animations on and off.)
- [ ] In Material, a wavy ring fills round the phone. The count of apps sits beside the operation. A tap on
      "Step 4 of 7" opens the checklist. It keeps the current step above Cancel until you scroll by hand.
      Turning the phone sideways keeps the checklist open. (Tried with a sample run on the same emulator.)
- [ ] When a Material run succeeds the ring closes and the circle grows into the shape of the result, even
      when the screen was locked or another app was in front. Reopening Home does not replay the animation.
      A cancelled run says at which step. (Seen in the foreground on the Android 14 emulator, 27 Dec 2026,
      with Apply now in light and dark and Restart all apps cancelled part way.)
- [ ] A run that fails marks the step that failed. (Seen only on an emulator.)

- [ ] With Vulkan active and apps left behind, the docked button and One UI's first button read "Review apps"
      and open the checklist. "Apply again" appears only once every reading and the open apps check agree.
- [ ] With wireless debugging off, or no Wi-Fi, the status card says why and has Try again. One UI hides the
      readings and Material gives one line about what is unknown. Apply now and Restart all apps are unavailable.
      In Material the menu opens with both its actions disabled and the reason under each. No other card repeats
      the reason. (Seen on the Android 17 emulator, 22 Dec 2026, without Wi-Fi, in Material, from a cold start.)
- [ ] After a restart that left System UI for the next lock, the headline reads "Waiting for the lock" with a lock
      symbol, the notice about the next lock is not shown, and locking then unlocking turns it into "Vulkan is
      active".
- [ ] During Restart all apps, One UI and the notification name the number of apps being closed or reopened.
      Material shows the count as it changes, for example "Closing apps · 125 of 612".
- [ ] TalkBack reads a change of status once, headline and note together.

## After a restart

- [x] Reboot on a trusted Wi-Fi network: Vulkan is applied with no interaction, and wireless debugging is off
      again afterwards.
- [x] Turn Developer options off after setup: opening the app reads the status, and a reboot applies Vulkan.
      (S23, 24 Oct 2026; device notes, section 9.)
- [ ] Reboot with Wi-Fi off, then switch Wi-Fi on later: it applies then.
- [ ] The same with mobile data on: it applies as Wi-Fi connects, and does not fail with "not on Wi-Fi" in the
      moment before Wi-Fi becomes the phone's way to the internet.
- [ ] Reboot on an untrusted network: the app explains instead of failing silently. (Seen on the Android 17 emulator,
      30 Dec 2026: "Wireless debugging did not start", and Home says the network is not allowed.)
- [ ] On Android 17, turn wireless debugging on by hand, turn Wi-Fi off and look at `settings get global
      adb_wifi_enabled`: 1 means the switch stays on with nothing behind it (device notes, section 15). Restart like
      that: nothing fails, Home waits for Wi-Fi, and Vulkan is applied once it is on. (Seen on the emulator, 30 Dec
      2026: 8 seconds after Wi-Fi came on.)
- [ ] After a restart, before the first lock, the Quick Settings tile says "Waiting for lock", and "Applied" once the
      phone has locked; cancelling the wait from its notification turns it to "Applied" as well. (The first two seen on
      the Android 17 emulator, 30 Dec 2026. The third is covered by a test only.)
- [ ] The log says under a run's steps how the phone was reached. Record in the device notes, section 9, which it is on
      the S23. (`127.0.0.1` on the Android 17 emulator.)
- [ ] An apply after a restart that fails leaves "Vulkan was not applied" with what went wrong and a Try again
      action, which starts the apply again. The message itself no longer says to try again, on the notification or
      on Home's status card, where its button does. (Seen on the Android 17 emulator, 22 Dec 2026, with the Nearby
      devices permission withdrawn before the restart: the notice named the permission, and Try again applied
      Vulkan once it was back.)
- [x] How long after unlock it finishes. Record it. (`BOOT_COMPLETED` 36 seconds after the first unlock, then
      9 seconds for the first phase; System UI at the next lock. Device notes, section 12.)
- [ ] Battery optimisation left on: does the boot run still happen?
- [ ] Wi-Fi connecting after boot: does the network callback start the foreground service from the background, or
      does it fall back to the "Wi-Fi is connected" notification? Record which, with and without the battery
      exemption.
- [ ] On a refused network, the notification explains and the Home card shows; connecting to a trusted network
      afterwards applies by itself: at once when the phone was off Wi-Fi in between, and otherwise within about a
      quarter of an hour of the phone being awake. Record how long it took. (The wait used to end with the first
      network it was told of. Expected from Android's source, device notes section 12; not seen on a phone.)
- [ ] While it waits, `dumpsys alarm` lists one alarm of Burkan's that does not wake the phone, and none once it
      has applied or the automatic apply is switched off.
- [ ] An automatic run when Vulkan is already active logs "Already applied" and restarts nothing.
- [ ] After a restart, with System UI left for the lock, confirm a restart of the apps on Home's checklist. System UI is still
      restarted at the next lock. (It used not to be. Covered by tests only.)
- [ ] With the screen lock set to None: the run after a restart restarts System UI once the screen goes off, and
      the "waiting for the lock" notification goes. A tile, shortcut or Tasker run with the screen on leaves
      System UI for the screen going off. (It used to wait for ever. Expected from Android's documentation.)
- [ ] With the battery exemption refused, a Tasker broadcast or the tile shows "Burkan could not start", and its
      Start action starts the run. Its Remove restriction action raises "Stop optimising battery usage?", and is
      not there once the exemption is held, when the message no longer speaks of the restriction. (Seen on the
      Android 17 emulator, 22 Dec 2026, with the broadcast: Start ran the apply, Remove restriction raised the
      dialog, and with the exemption held no notice came. The notice stays up while the run Start began goes on.
      The tile not tried.)
- [ ] A shortcut on the app's icon starts its run with nothing shown, now that its activity's window is
      translucent rather than `Theme.NoDisplay`.
- [x] The exclusions picker lists the installed apps, with their icons.
- [ ] An app ticked there survives Restart all apps.
- [x] Redo setup returns to Setup at its first step, and pairing again works.

## Release build and appearance

- [x] A minified release build installs, pairs, connects and applies: R8 has removed nothing that libadb,
      Conscrypt or spake2 look up at run time. (The 1.0.0 release APK, on an S23 and an S23 Ultra.)
- [ ] The launcher icon looks right on the One UI home screen, and as a themed icon. (Seen so far only in the
      system's App info, where it sits correctly inside Samsung's icon shape.)
- [x] Every screen in the dark theme on the phone itself, in the One UI style.
- [ ] Every screen at the largest text size, and in the light theme.
- [ ] In the Material style at font scales 1.3 and 1.5, the dark theme bar keeps "System", "Light" and "Dark" whole:
      the icons go first, then the labels get smaller. (On an S23 at both scales, 5 Dec 2026, the labels shrank
      with their icons kept and "System" was cut to "Syst…". With the icons going first, all three were whole at
      full size at both scales on the Android 14 emulator set to the S23's 360 dp width, 5 Dec 2026.) (Seen on the
      Android 17 emulator, 22 Dec 2026, the same, at 360 dp.)
- [x] Changing the style in Settings changes it in place. (It used to throw the user back to Home; fixed and
      seen working since.)
- [ ] In the Material style, each colour and Wallpaper chosen from the Color sheet, in light, dark and pure black:
      the new look spreads from the tapped swatch, the swatch turns into a cookie with a tick only once it has, and
      the sheet stays open. With Wallpaper, a new wallpaper set on the phone changes the app's colours, and Palette
      style reads "Set by the phone" and does not open. TalkBack reads each swatch as a radio button with its name.
      (Seen on the Android 17 emulator, 22 Dec 2026, all nine swatches in all three. For Wallpaper the system
      palette was changed by command. TalkBack not tried.)
- [ ] A phone that had chosen a colour and palette style in version 1.2.0 shows them again after the update.
- [x] Tapping a dark theme button in the Material style: the button draws no ripple and stays as it was, the new
      look spreads from the tap in a circle, and the button turns on as the circle reaches it. (Seen frame by frame
      on an S23 with a release build, 5 Dec 2026, covering the screen in about half a second.)
- [x] Changing the style wipes the new look down the screen, top to bottom. (Seen frame by frame on an S23, both
      ways between Material and One UI, 5 Dec 2026. The cards just above the line take about a tenth of a second
      to reach their new colour: Material's segmented list items fade their own container.)
- [ ] A theme in the One UI style, chosen in its sheet: the screen and the sheet change in the same circle from the
      tap. (The circle was seen so on an S23 with the 1.1.0 release build, 11 Oct 2026; not since the wipe was
      added for the style.) (Seen on the Android 17 emulator, 22 Dec 2026, after the wipe was added.)
- [ ] The row already chosen still ripples.
- [ ] With no font of its own, the Material style is in the phone's font, whichever the user has chosen in the
      phone's settings, and the log's steps and the crash report are in the phone's fixed-width font, with their
      columns still in line. (The build installs and Home opens in the One UI style on an S23, 12 Oct 2026; the
      Material style and the fixed-width text were not looked at.)
- [ ] Home's "Open apps" row on a phone with apps still on OpenGL: the count, the sheet that names them, and
      "Restart N apps" restarting only the ticked apps, with the settings put back after. (The dump it is read from was
      taken from an S23 by hand, 12 Oct 2026, and showed two such apps. The row, the sheet and the run were
      seen in previews and tests only.)
- [ ] "Back to OpenGL": the confirmation, the screen locking once, then Home reading "Vulkan is not applied"
      with every surface on OpenGL, and "Open apps" counting what is still on Vulkan. Then "Apply now" bringing
      Vulkan back. (Clearing the property was tried on the Android 17 emulator only. Nothing of this has run
      on a phone.)
- [ ] The two shortcuts, "Apply now" and "Restart all apps", from a long press on the app's icon: each run starts, with System UI left for
      the next lock if the phone is in use. And whether Samsung's Modes and Routines offers them as actions
      of the app, which is how a restart of every app each night is meant to be set up. ("Apply now" was registered on the Android 17 emulator, and the shell is refused when it tries to
      start the shortcut's activity directly. It was not started from a launcher anywhere.)
- [x] A broadcast starts a run with the app not running: `am broadcast -a
      io.github.barqallayl.burkan.action.APPLY -n io.github.barqallayl.burkan/.feature.apply.TriggerReceiver`
      from a computer started the app's process, Android allowed the foreground service from the background, the
      run lasted under three seconds and wireless debugging was off again after. (S23, 12 Oct 2026, with Vulkan
      already active and another app on the screen, which was not disturbed.)
- [ ] The same from Tasker or another automation app on the phone itself.
- [ ] `RUN_FINISHED` reaching a listener, with its four extras. (The run above should have sent one; nothing was
      listening, and a broadcast nobody receives leaves no trace to check.)
- [ ] The "Apply Vulkan" tile shows "Not applied" after a restart, "Applied" after success or "Waiting for lock" if deferred,
      "Applying…" during a run, and a long press opening the app. (On the Android 17 emulator the tile binds,
      draws dimmed as "Finish setup first", and a tap does nothing, as it should there.)
- [ ] After a restart of the phone: the notification "Vulkan is active" once the apply is done, after the run
      at the lock when System UI was left for it, and not before. (Tests only.)
- [ ] The log after a run on the phone: each step with its time, the line for connecting, the surfaces before
      and after, and the open apps left behind; a run that was "Already applied" opens to show what it found;
      runs logged before the update still show. And the shared file carrying the same. (Previews and tests only.
      A step under half a second reads "0 s".)
- [ ] One UI's floating buttons in the light theme, barely scrolled and well scrolled: a light disc with a soft
      shadow around it, and nothing grey behind the icon. (Seen on an S23, 11 Oct 2026, which makes this one
      done for the light theme; the dark theme was not looked at again after the shadow was moved outside.)
- [ ] Tapping one theme and then another during its circle: the first circle runs on to the edge while the second
      grows from the tap over it, with no jump back. (Seen frame by frame on the Android 14 emulator, three taps
      300 ms apart, 5 Dec 2026; there each new circle stalled the screen for 50 to 100 ms as it began. Not yet seen
      on an S23, where the circle used to stop half way and freeze. The order of events is covered by
      `ThemeRevealTest`.) (Seen on the Android 17 emulator as well, 22 Dec 2026.)
- [x] Going from Home to Settings in the Material style: the old screen fades out, then the new one fades in
      while it slides a short way. (Seen frame by frame on an S23.)
- [ ] The same in a right-to-left language: the slide runs the other way, in both styles. (Not seen on a device.)
- [ ] With TalkBack on: each screen's title, each group's title and each sheet's title is a heading; Home's
      status is read out when it changes, and a notice when it comes. (Not seen on a device.)
- [ ] At the largest text size the buttons at the bottom of Home, the crash screen and a sheet grow with their
      labels. (Not seen on a device.)
- [ ] In a window 600 dp wide or more, Material's side margins are 24 dp. (Not seen on a device; the previews
      draw 16 dp.)
- [x] Settings › Report a problem opens the issue form. (Seen on an S23, 11 Oct 2026: with the GitHub app
      installed the form opens there and not in a browser.)
- [x] The 1.1.0 release build, minified and for 64-bit ARM only, installs over 1.0.0 and keeps its pairing and
      settings. Home reads the status, Apply now runs and switches wireless debugging off again, and Settings,
      the exclusions list, the licences and the log open. Its APK is 7.7 MB and declares none of the phone or
      storage permissions. (S23, 11 Oct 2026. Restart all apps, the crash screen, a restart of the phone and
      pairing were not tried with this build.)
- [x] A release builds four APKs, one for each processor and a universal one, each signed with the release key
      and carrying only its own native code, with version codes 31, 32, 33 and 30 at version code 3. The four
      built on a Mac and by `release.yml` are identical byte for byte. (Commit `7d3ae74`, 12 Nov 2026.)
- [x] The `arm64-v8a` APK installs over the 1.1.1 release on an S23 and the app works as before. (12 Nov 2026.)
- [x] After a restart of the phone, with the build of 10 October that first carried the fixes to the wait for
      Wi-Fi: the automatic apply succeeded, and System UI was restarted at the next lock. (From the app's own
      log on an S23: 10 Oct 2026, 10:49 and 10:50.)
- [ ] With no browser on the phone, or every browser disabled, the links in Settings and on a library's screen do
      nothing and the app goes on. (It used to stop.) (Seen on the Android 17 emulator, 22 Dec 2026 with Chrome
      disabled, for the links in Settings; a library's Website not tried.)
- [ ] The question before Restart all apps says that Burkan gives itself usage access. (Seen in previews only.)
- [x] A crash with the app in front shows the crash screen with the report; Share opens the share sheet and
      Report a problem the browser. (On an emulator, with `am crash`; not yet on a phone, nor in a minified
      release build.)
- [x] A crash with the app in the background shows nothing and is left to Android; the report is still written.
      (On an emulator.)
- [ ] The crash screen on a Galaxy, where it is drawn in the One UI style.
- [ ] In the Material style: buttons turn squarer while pressed, and Restart all apps turns a progress ring where
      Apply now turns the loading shape.
- [x] In the Material style the top bar is frosted glass: content scrolling under it shows through blurred. (On
      an emulator, on Setup and the crash screen.)
- [x] The bar of buttons at the bottom is frosted too, the frost coming in over its upper edge. (On an emulator,
      on the crash screen only.)
- [ ] The same on Home, Log, Settings and the two lists, on a phone: the bars stay readable over every card and
      the notice's amber, in both themes, and scrolling stays smooth with the blur on.
- [ ] Home in the Material style: the surfaces as a list, Restart all apps as its last row, and Apply now alone
      at the bottom, turning into Cancel during a run. A second tap on Apply now does not cancel the run it
      started. (Seen in previews only.)
- [ ] The phone held sideways: every screen's content is centred at a readable width, and the bars span the
      screen. (Seen in one preview of Home only.)
- [x] Home held sideways in the Material style: both panes scroll under the frosted bar, the answer with no fade
      at its edge, Apply now docked at the foot of its pane, and nothing in the camera cutout's strip on either
      side. (Seen on an S23 with a release build, 5 Dec 2026.)
- [ ] In the Material style, going from one screen to the next slides a fifth of the width and fades, and the back
      gesture shrinks both screens, which follow the finger; a notice, a step and a run's steps open and close on Material's
      spring without the content jumping. (Seen on the Android 17 emulator, 22 Dec 2026,
      between Home and Settings and with the back gesture, before the change of screen was Material's newer one.)
- [ ] In battery saver, and with Accessibility › Vision enhancements › Reduce transparency and blur on, the bars,
      the floating pieces and the screens behind a sheet are the all but solid wash, in both styles and both
      themes; turning either off brings the blur back without leaving the screen. (The switch's key was read on the
      S23, device notes section 14.) (Seen on the Android 17 emulator, 22 Dec 2026: battery saver in Material in
      light, and reduced transparency in One UI in dark, each back without leaving the screen. The other pairings
      not tried.)
- [x] The screens behind a sheet and behind a confirmation are blurred as well as dimmed. (On an S23, in the One
      UI style. Android's own blur behind a window was tried first and does nothing there:
      `ro.surface_flinger.supports_background_blur` is unset, so the app blurs its own screens.)
- [ ] The same in the Material style, behind its sheet and its dialog.
- [x] In One UI the bar's round buttons and the floating search are glass: what scrolls under them shows through
      blurred. (On an S23, on Home and the exclusions list.)
- [ ] In the Material style: a bottom sheet is as wide as the screen and docked to its bottom edge, its content
      clear of the navigation bar, and it still changes in the same circle as the screen. (Seen on the
      Android 17 emulator, 22 Dec 2026.)
- [ ] Tap the handle on Style, Restart all apps and Still on OpenGL. The sheet closes without making a
      choice. Back during closing cannot change a choice already made. After the sheet changes height during
      a drag, the next tap still works. (Pixel 8 emulator, Android 14, 27 Dec 2026, with sample data. Tried
      the handle on Style and Still on OpenGL, checked that Undo stayed visible, and tried Back after
      Not now on Restart all apps. An automated test covers resizing during a drag.)

- [ ] Settings shows four groups (Applying, Connection, Appearance, About); at the largest text size, Connection's
      value and the Appearance values sit under their names, uncut.
- [ ] With Shizuku, Redo setup reads "Starts setup again", and its confirmation says nothing about a pairing.
- [ ] A library's screen under Open-source licences shows its licence text with no connection, scrolls to its end
      under the bar, offers Website only, and goes back to the list with the back gesture, where the list is as it
      was left. (Seen on the Android 17 emulator, 22 Dec 2026, with Wi-Fi and mobile data off.)
- [ ] TalkBack on Never restart these apps reads "Chat, checked", not its package name; an app with no name is
      read by its package name.

- [ ] The Log groups runs under Today, Yesterday and dates in the phone's own format, and each row shows only the
      time; a failed run says why on its row, in the past tense, without being opened.
- [ ] An opened run's steps read in the body font, with the durations lined up; a step under a second says
      "Under 1 s".
- [ ] Open a failed run in each style. The failure and any observed changes come first. Details shows and
      hides the original readings without closing the run. Check an undrawn keyboard and a missing reading.
      (Tried Details in Material with a sample run on the Pixel 8 emulator, Android 14.)
- [ ] With a filter on, the Log's count reads "2 of 5 runs"; "Not finished" holds cancelled runs and those left for
      the lock.

- [ ] Home's drawn phone: each part in the accent or grey as the rows below say, outlines with a slow repeating
      line while the status is read or a run is under way, and one redraw when a watched run ends, not when Home
      only opens; with Android's animations removed, nothing moves. (Scan and redraw seen in both styles
      with a sample run on the Pixel 8 emulator, Android 14, 28 Dec 2026.)
- [ ] After a restart that left System UI for the lock, the drawn phone's status bar carries the padlock.
      (Both styles with sample data on the same emulator. No actual restart.)
- [ ] On Welcome the status bar changes first, then the icons and keys row by row. One reflection
      crosses the glass and the phone rests. (Material on the same emulator, 28 Dec 2026.)
- [ ] In Material, Welcome's phone sits on Home's shape, which turns from grey to green as the line reaches the
      keyboard. (Seen on the Android 14 emulator, 27 Dec 2026, in light and dark.)
- [ ] In both styles, setup prompts play three times and rest. The tick on the volcano appears once on
      "Burkan is set up". Turning animations off and on leaves the last frame in place. (Android 14 emulator,
      28 Dec 2026, Material pairing and One UI setup with sample data. No real pairing.)
- [ ] Check empty and failed lists, including search with the keyboard open. On a short screen the drawing
      gives way to the search result message. Retry stays reachable with large text. (Android 14 emulator,
      28 Dec 2026, empty Material log and One UI licence search at 320 × 640 dp with 150% text. The message
      fits with the keyboard open. The count under the two-line licences heading is clipped.)

- [ ] On the "Still on OpenGL" sheet, every app starts ticked; unticking one leaves it as it is after "Restart N
      apps", and the menu's "Never restart this app" takes it off the list. A list longer than the sheet scrolls
      under the buttons.
- [ ] The Restart all apps sheet mentions usage access only while 30 or 70 is chosen, and the row about the apps you
      chose opens Never restart these apps.
- [ ] The revert confirmation's button reads "Use OpenGL", and the Apply confirmation no longer mentions wireless
      debugging.

## The lock screen, the launcher and the screens

- [ ] Apply now with System UI on OpenGL: the warning shows, the screen locks, and after unlocking the run has
      finished and Home shows System UI on Vulkan.
- [x] With the USB cable unplugged (with it, locking does not restart adbd), the run reconnects after the lock
      screen restarted adbd: the log shows the System UI step as succeeded. (Android 17, 12 Nov 2026)
- [x] mDNS reports the new port after adbd restarts, rather than the old one, within the 30 seconds. (Android 17,
      12 Nov 2026: about a second after the restart)
- [x] With USB debugging off and wireless debugging on, Apply connects, and reconnects under the lock screen, by
      turning wireless debugging off and on; the log shows it as succeeded. (Android 17, 12 Nov 2026, #2)
- [ ] Apply now twice within a minute: the second run leaves System UI alone and says why.
- [x] Reboot: the launcher and keyboard switch at once, and the phone is not locked.
- [ ] After the reboot, Home says System UI switches at the next lock.
- [x] Lock the phone: System UI is on Vulkan when it is unlocked, and wireless debugging is off again.
- [x] The same with System UI's edge lighting helper process running. (The restart used to take the helper and
      leave System UI on OpenGL, and the run failed with "System UI came back, but not on Vulkan". The command
      now names the main process: after a reboot, with the helper running, the run at the lock restarted System
      UI itself and all three surfaces ended on Vulkan.)
- [ ] Locking with the screen-off timeout rather than the power button, and with a lock delay set: does the wait
      still catch the lock?
      On Android 17, through Shizuku, with the screen timing out after 15 seconds: with "Auto lock when screen
      turns off" at 5 seconds, 30 seconds and 5 minutes, the run at the lock started within a second of the phone
      locking and restarted System UI each time (device notes, section 11). Through wireless debugging, the
      power button and the lock set to None are still to try.
- [ ] The foreground notification while waiting for the lock, and its Cancel.
- [ ] Lock, then unlock within a few seconds: System UI is not restarted in front of the user, the log shows
      "System UI at lock · Left for the next lock", wireless debugging is off again, and the next lock restarts it.
- [x] The time from the lock to `am crash` at the lock. (5 seconds.)
- [ ] With "keep wireless debugging on" set, the run at the lock connects after the 3-second settle without failing.
- [ ] The log shows the run after a restart as "After restart", then the run at the lock as "System UI at lock".
- [ ] The run at the lock lists only "Restart System UI": the property, set by the first part, is not set again.
- [x] Install with no reboot: no run starts, and the log gains no "After restart" entry.
- [x] `Settings.Global.BOOT_COUNT` reads on the phone.
- [x] It goes up by one across a reboot.
- [ ] Opening Home twice within 30 seconds raises "Wireless debugging connected" once.
- [x] Home, then Log or Settings for more than 30 seconds, then back: Home does not connect again and no "Wireless
      debugging connected" notification drops. Leaving the app for as long and coming back does connect. (The
      1.1.1 release build on One UI 9, counted from adbd's log; device notes, section 15.)
- [ ] After a run, Home shows the result without a new "Wireless debugging connected" notification.
- [x] `cmd package resolve-activity --brief` and `cmd role get-role-holders` print the formats in the device notes,
      section 2.
- [ ] Their real output is recorded as fixtures.
- [ ] With another home app set as the default, Home reports that app's renderer and the apply restarts it.
- [ ] Restarting the launcher with `am start … HOME` brings it back on Vulkan, and the home screen comes to the
      front.
- [ ] If restarting the keyboard ever changes the default keyboard, `ime set` puts it back.
- [ ] Apply now, force-stop Burkan, open it and Apply now again within a minute: System UI is left alone.
- [ ] In the "Still on" sheet, an app's restart button restarts that app alone, and its keep button adds it to
      "Never restart these apps" and takes it off the list; keeping the last one closes the sheet.
- [ ] Keeping an app in the "Still on" sheet shows "… stays running from now on" with Undo inside the sheet, above
      its buttons; Undo puts the app back in the list and out of "Never restart these apps". Keeping the last app
      shows the snackbar on Home instead, and Undo there brings the "still on" count back. With TalkBack the
      snackbar is read and stays long enough to reach Undo. (Seen on the Android 17 emulator, 22 Dec 2026. At 360
      dp the sheet's buttons drop their icons so that "Restart 5 apps" fits. TalkBack not tried.)
- [ ] After a restart, tap "Review apps" in the "Vulkan is active" notice. The list should be current and
      nothing should restart until confirmed. Open another app after reviewing and check it stays running.
- [ ] Android System (`system`) is no longer listed as behind.
- [x] Settings opens at the row the user is sent for, scrolled to and marked out: Wireless debugging in Developer
      options, and Software information in About phone, which is where Samsung keeps the build number. Tried on
      the S23 by sending Settings the same request from a computer, not by tapping setup's own buttons, since setup
      was already done there.
- [x] In a minified release build, Settings › Open-source licences lists the libraries, and opening one shows its
      licence. (The 1.0.0 release APK, on an S23 and an S23 Ultra.)
- [ ] App icons and labels in the exclusions picker, including for the fixed exclusions; scrolling the list stays
      smooth with every app's icon.
- [ ] On a phone at 360 × 780 dp, Material Home shows all four readings in one strip and the latest run above
      Apply now. Open apps stays in place as checking gives way to a result, including “Not drawn yet”.
      At 130% text the readings use two columns. At 200% the last setting scrolls above the fixed button.
      (Seen with sample readings on a Pixel 8 emulator running Android 14, 29 Dec 2026. Still to try on an S23.)
- [ ] In the Material style, tapping or touching and holding each renderer cell on Home shows what it is in a bubble
      above it, which stays until the next touch elsewhere; with TalkBack, the cell reads its name and renderer and
      offers "double-tap to show what this is", and the bubble is read. (Seen on the Android 17 emulator, 22 Dec
      2026, by tap and by long press. TalkBack not tried.)
- [ ] Opening Never restart these apps for the first time after the app starts, on a phone with many apps, shows
      the search, the filter bar and app-shaped rows breathing until the apps arrive in their place, with nothing
      moving; TalkBack reads "Listing installed apps…" once. The licences open the same way, if their read is slow
      enough to see.
- [ ] In the Material style, Never restart these apps and the licences: the search is the top bar, glass over the
      list; typing filters the list as it is typed, with the keyboard up; the bar goes as the list is scrolled on
      and comes back on the first scroll up, the glass over the status bar staying; the title heads the list and
      is a heading for TalkBack. In light, dark and pure black. (Seen on the Android 17 emulator,
      22 Dec 2026: the licences in light, the apps in dark and pure black, by typing and by scrolling. TalkBack not
      tried.)
- [ ] In both styles, typing and updated counts keep the keyboard up. Dragging the results dismisses it.
      The selected filter stays visible as counts grow. Return from a licence with the search and list
      position intact. (Tried with sample lists on the Pixel 8 emulator, Android 14, including large text,
      gesture navigation and three buttons. Also checked that the last app clears the floating search.)
- [x] A search that leaves the list only a little longer than the screen, with the keyboard put away: scrolling on
      hides the bar and the list stays where it was scrolled to, and a scroll up brings both back. (Seen frame by
      frame on an S23 with a release build, searching "Po", 5 Dec 2026. Before, the bar came back by itself and
      pulled the list down with it, over and over.)
- [ ] In the Material style, moving between screens slides both a fifth of the width and swaps them in one short fade,
      with no flash of the background. Under the back gesture the screen in hand shrinks to 85 % with the display's round
      corners and leans the way it will leave, the one before is smaller behind it under a scrim, and both go up and
      down with the finger. Let go early, both go back with no dark frame; let go late, the one before grows into
      place. Compare with Android's own Settings on a phone with Android 17. (Seen on the Android 14
      emulator, 27 Dec 2026, between Home and Settings in light and dark: held at two places, moved down, given up and
      let go, and by the icon and the arrow in light. On an S23, Android 17, release build, in dark, the same day,
      recorded at 120 fps from Settings to Home: under the finger as it should be, but let go it went on at an even
      speed and stopped dead, and the screen was nearly black half way, Settings having faded while Home was still
      under its scrim. Both put right since, and measured on the emulator: it slows to its place, and never goes
      darker than under the finger, now that Navigation 3 is 1.3. The fix not seen on an S23 yet, and the right-hand edge
      not tried.)
      (What follows were earlier motions. The one that shared the tap's fade, seen on an S23, Android 17, release build, Material in dark, 5 Dec 2026,
      recorded at 120 fps: Home to Settings and Log, Settings to Never restart these apps, and back by the arrow,
      each about a quarter of a second, the old screen fading as the new one fades in with a short slide, no blank
      frame. The back gesture follows the finger, settles back when let go early and finishes when let go late,
      but the screen being left stays still and is gone by about a third of the swipe, so what the finger moves is
      mostly the screen behind fading in. Light and One UI not tried.) (The pull-away seen on the Android 17
      emulator, 22 Dec 2026, from a library's screen in light: early it slid back, late it went, with no dark
      frame.)
- [ ] In the One UI style, screens change as the phone's own apps do: the new one slides in over the old, which gives
      way and dims. Under the back gesture the screen stays with the finger to the middle and goes on slower, the one
      behind stays dim, and let go it leaves by the edge with no jump. Compare with a page of the phone's Settings,
      opened by a tap. (Seen on the Android 14 emulator, 27 Dec 2026, in light and dark: held at two places, given up
      and let go, between Home and Settings. Let go, it slows to the edge as going back does. Not tried on an S23.)
- [ ] With Android's three navigation buttons: in the Material style a strip of glass is behind them on Home, Settings,
      Log, Never restart these apps, the licences and the crash screen; in One UI the list is gone above them; a sheet
      runs down behind them in its own colour, with no white band. With gestures nothing has changed. (Seen on the
      Android 14 emulator, 27 Dec 2026, in both styles, light and dark: Home, Settings and the Style sheet, and in
      Material the list of apps, with the keyboard up too. The Log, the licences and the crash screen not tried.)
- [ ] In the One UI style, nothing of a scrolled list or of the title is read through the status bar's clock. (The list
      seen on the Android 14 emulator, 27 Dec 2026, in Settings.)
- [ ] A button in a sheet tapped two or three times quickly does its work once, after the sheet has gone. (Seen on the
      Android 14 emulator, 27 Dec 2026, choosing a style.)
- [ ] Android's "Remove animations" turned on in Settings with Burkan left open: back in the app, the drawn phone and
      the loading rows hold still without the app being started again. During a run the current count stays
      visible. Turning motion back on after success leaves the phone as it finished. (Changed the animation
      scale during sample runs in both styles on the Pixel 8 emulator, Android 14.)
- [ ] On Android 13 to 15, the back gesture previews the screen it goes back to, now that the app opts in; on
      Android 16 and later nothing changes.

## Seen on the phone and still open

These are not checks to tick but things the last pass turned up and left as they are.

- The system's "Wireless debugging connected" notification drops over Home's top bar each time Burkan connects,
  and for a few seconds a tap meant for Log or Settings lands on it and opens Developer options. The notification
  is the system's own, raised for every new wireless debugging connection, so the app cannot withhold it; it can
  only connect less often. It no longer connects on the way back from Log or Settings (see the check above); it
  still does when the app is opened.
- In One UI, Apply after restart needed a scroll on Home. On the revised Home it was visible under the
  summary at 360 × 780 dp on the Pixel 8 emulator. Recheck on the S23.
- Not covered at all in this pass, because each needs a system setting changed or the phone unlocked by hand:
  Wi-Fi off, a network not marked "Always allow", a reboot, and anything that restarts System UI.
