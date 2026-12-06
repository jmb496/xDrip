# Phone alarm checklist

Run this after installing any new fork build whose release notes say **"Phone check: required"**, which is
any build with alert, sound or notification changes, upstream or ours. It takes about 15 minutes, mostly
waiting. Keep the Dexcom Follow app (or another follower) running as backup while testing.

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
   sounds as before.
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
3. Swipe the notification away. It stays quiet for the snooze time (default 20 min). When it comes back,
   it starts quiet again and ramps up.
4. Turn airplane mode **off**. Readings resume and the alert stops.
5. **Put "Alert if no data received in" back to your normal value.**

✅ Pass if the alert got louder each minute, reached full volume by minute 5, and stopped when readings
resumed.

## C. Falling fast alert, ascending (watch for it during real use)
A real fast drop can't be safely faked on your phone, so:
- Settings → Alarms and Alerts → Other Alerts → BG falling fast **on** → **Ascending volume** checked.
- The next time it fires: it should repeat **every minute**, getting louder (vibrate → quiet → full by
  minute 5), until you **swipe it away** or the drop slows. After a swipe it stays quiet until the next
  separate drop.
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
Uncheck both **Ascending volume** boxes. The alerts now behave exactly like official xDrip: missed reading
plays at normal volume, falling fast sounds once per drop.
