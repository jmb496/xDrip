# Phone alarm checklist

Run this after installing any new fork build whose release notes say **"Phone check: required"**, which is
any build with alert, sound or notification changes, upstream or ours. Sections A to D take about 15
minutes, mostly waiting; section E (only for builds with **Delay only 1 minute**) takes about 10 more. Keep
the Dexcom Follow app (or another follower) running as backup while testing.

Tell Claude the result ("checklist passed", or what went wrong). Claude records it in `MAINTENANCE.md`.

## A. Basics (2 minutes)
1. Open xDrip. Readings are arriving and the graph is current.
2. Settings → Update settings → **Automatic update check is off**. Official updates cannot
   install over the fork.
3. The persistent notification shows the reading and, from `fork-2026.12.05` on, the time since the
   last reading, for example "xDrip • 3m" (upstream fix #4884). If you don't see the time, check
   Settings → Less common settings → Other misc. options → Collector in foreground → **Compact Persistent
   Notification** is off; the compact style never shows the time.
4. Settings → Alarms and Alerts → Glucose Level Alerts List → long-press an alert → **Test alert**. It
   behaves as before. With your settings (**Ascending** profile, **Delay Ascending Volume** on) that means
   it **only vibrates** and shows "…delayed ascending means it will start silent": Test alert plays only
   the first step of the ramp. With the High or Medium profile it makes sound. If **Vibrate on alert** is
   off for the alert you test, Test alert makes no sound and no vibration at all on your profile (only the
   message and the notification appear). That is expected.
5. From `fork-2026.12.05` on: open the main menu (☰) → **Snooze Alert**, tap **Disable low alerts**, scroll the time to the end ("Until you re-enable")
   and tap Set. It asks "Not recommended…". Tap **No**. Low alerts must **not** show as disabled.

## B. Missed reading alert, ascending (about 12 minutes)
Setup (Settings → Alarms and Alerts → Missed reading Alert):
- Alert enabled. "Alert if no data received in": note your value, then set it to **6** minutes for the test.
- "Reraise alerts before snooze time" **on**, re-raise time **60** seconds.
- **Ascending volume** checked.
- Phone volume normal, not in Do Not Disturb.

Test:
1. Turn on **airplane mode** and note the time.
2. About 6–11 minutes later the missed reading alert appears.
   - Minutes 0–2 of the alert: **vibration only** (if "Delay Ascending Volume" is on, the default).
     If vibration is turned off for this alert, these minutes play the quiet sound instead (never silent).
   - Minute 3: quiet sound. Minute 4: louder. Minute 5 onward: **full volume** every minute.
   - With **Delay only 1 minute** on (section E) it is two minutes sooner: vibration only at minute 0,
     quiet sound at minute 1, louder at 2, full volume from minute 3.
3. Swipe the notification away. It stays quiet for the snooze time (default 20 min). When it comes back,
   it starts quiet again and ramps up.
4. Turn airplane mode **off**. Readings resume and the alert stops.
5. **Put "Alert if no data received in" back to your normal value.**

✅ Pass if the alert got louder each minute, reached full volume by minute 5 (minute 3 with **Delay only
1 minute** on), and stopped when readings resumed.

## C. Falling fast alert, ascending (watch for it during real use)
A real fast drop can't be safely faked on your phone, so:
- Settings → Alarms and Alerts → Other Alerts → BG falling fast **on** → **Ascending volume** checked.
- The next time it fires: it should repeat **every minute**, getting louder (vibrate → quiet → full by
  minute 5, or by minute 3 with **Delay only 1 minute** on), until you **swipe it away** or the drop
  slows. After a swipe it stays quiet until the next separate drop.
- Two things are expected and are **not** a failure:
  - **A new drop soon after the last one starts loud.** If it last sounded less than 30 minutes ago, it
    carries on where it left off (it counts from the first drop) instead of starting with vibration again.
    More than 30 minutes later, it starts over with vibration.
  - **While a high or low alarm is actually playing its sound**, falling fast makes no sound and no
    vibration that minute, so it doesn't cut the more important alarm off (you hear the high/low alarm
    instead). Between the high/low alarm's sounds, falling fast sounds normally.
- If vibration is turned off for other alerts, the first minutes play the quiet sound instead of vibrating.
- If another alert (for example **Forecasted Low**) shows up while falling fast is repeating and you swipe
  **that one** away, falling fast should keep repeating and getting louder. Tell Claude if swiping another
  alert ever stops falling fast.
- Tell Claude if it ever repeats after you swiped it, keeps going after the drop ended, or is ever
  completely silent when it appears.

## D. Switch-off check (1 minute)
Uncheck both **Ascending volume** boxes. Missed reading and falling fast now behave exactly like official
xDrip: missed reading plays at normal volume, falling fast sounds once per drop. (If your build has **Delay
only 1 minute** and it is on, your low and high alerts still use it until you uncheck it too: section E.)

## E. Low or high alert, "Delay only 1 minute" (about 10 minutes, mostly waiting)
For any build whose **Ascending Volume settings** screen shows **Delay only 1 minute**. The switch changes
when your Low and High alerts make sound, so run this before relying on it.

Setup (Settings → Alarms and Alerts → Glucose Alerts Settings):
- **Alert Volume Profile**: **Ascending** (your setting).
- **Ascending Volume settings** → **Delay Ascending Volume** on (your setting) → **Delay only 1 minute**
  **checked**. It is greyed out while "Delay Ascending Volume" is off.
- Phone volume normal, not in Do Not Disturb, not on a call.

Test: the next real low or high will do. To test now instead, make a high alert that goes off at once. A
high alert stands in for a low: both use the same sound code, only the name on the notification differs.

**Only do this while the reading is between your low and your high alert's thresholds.** If the reading is
at or above your own high alert's threshold, your real high alert goes off instead, and it is the test; if
you have snoozed it, nothing sounds until that snooze ends, so wait for another time. Below your low
alert's threshold your real low alert is the test.

Two more times when it stays quiet, both official xDrip's own rules:
- **Your own high alert was swiped away or snoozed earlier and that snooze is still running**, even though
  the reading is back in range. Official xDrip keeps the snoozed, higher alert in charge, so the test
  alert does not start until that snooze ends. Wait for it to end, or test another time.
- **The reading is heading back toward range** (falling for a high alert, rising for a low). The alert may
  not start (Smart Alerting), or it may start and then skip its repeats (Smart Snoozing). A falling
  reading that arrives during minutes 1 to 3 stops the steps, which looks like "it never got louder".
  That is not a failure. Try again when the reading is steady or rising.
1. Glucose Level Alerts List → **Create high alert**. Set **Threshold** just **below** the current reading
   (for example 100 when the reading is 120; it must stay above your low alert's threshold). Leave the
   rest as it is and save.
2. The alert starts when the next reading arrives (up to 5 minutes), unless one of the two quiet cases
   above applies. From its first vibration:
   - Minute 0: **vibration only**, no sound.
   - About 1 minute later: **quiet sound** (33 %).
   - About 2 minutes: **louder** (67 %).
   - About 3 minutes onward: **full volume** every minute.
3. Swipe the notification away. It goes quiet for its snooze time.
4. **Delete the test alert**: Glucose Level Alerts List → long-press it → **Remove alert** → confirm.
   Your own low and high alerts are not affected by the test alert or its snooze.

✅ Pass if the first sound came about 1 minute after the first vibration and it was at full volume by about
minute 3. Tell Claude if the first sound took 3 minutes (the switch did nothing), if it was loud straight
away, or if it never got louder while the reading was steady or rising.

Not a failure: **Test alert** on an alert plays only the first minute (vibration), so it can't show this.
When a snoozed alert comes back it starts again with vibration, then sound a minute later.

If you use the fork's **Ascending volume** for missed reading (section B) or falling fast (section C), they
follow the same switch: vibration first, sound from minute 1, full by minute 3.

Switch-off check: uncheck **Delay only 1 minute**. Low and high alerts are back to official xDrip's timing:
vibration for 3 minutes, then sound.
