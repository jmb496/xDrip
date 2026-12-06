# How xDrip's alerts and snoozes work

A plain-language guide for a parent following a child through **Dexcom Share**. It is written from the
fork's code, not from forums or memory: sections 1-7 were first written at commit `b9ff3f0` (upstream
2026.11.30) and checked again for upstream 2026.12.05 (only the snooze confirmation below changed); section
8 at `76866f8`. The fork's **Delay only 1 minute** switch was added on 6 Dec 2026 (story 5.1,
[D19](DECISIONS.md)): it appears in the quick map and in sections 4, 5, 6, 7 and 8. The line numbers under
"Where this comes from" are those of the code that added this switch, not of the commits above. Menu names
are copied exactly from the app.

- Menu paths start at the main menu → **Settings** → **Alarms and Alerts**.
- Glucose numbers are in mg/dL, as the code works them out. For mmol/L divide by 18.
- "Worth knowing" notes flag behaviour that surprised us when reading the code.
- "Where this comes from" lists the files behind each section, for whoever maintains this guide. Paths are
  under `app/src/main/java/com/eveningoutpost/dexdrip/`; paths starting `res/` are under `app/src/main/`.
- Section 8 describes **your own settings**, from the export you shared on 6 Dec 2026.

## Contents

1. [Quick map](#1-quick-map)
2. [Glucose level alerts (low, high, "urgent")](#2-glucose-level-alerts-low-high-urgent)
3. [The other alerts](#3-the-other-alerts)
4. [Snoozing](#4-snoozing)
5. [Volume and sound](#5-volume-and-sound)
6. [What this fork changes](#6-what-this-fork-changes)
7. [Your two choices, explained](#7-your-two-choices-explained)
8. [Your settings](#8-your-settings)

## 1. Quick map

| You want to… | Go to |
|---|---|
| Add, change or test a low or high alert | Alarms and Alerts → **Glucose Level Alerts List** → **Create low alert** / **Create high alert**, or long-press an alert |
| Set how loud glucose alerts are, Start Snoozed, Smart Snoozing | Alarms and Alerts → **Glucose Alerts Settings** |
| Set the 3-minute delay, the fork's **Delay only 1 minute**, and "Ascend to medium" | Glucose Alerts Settings → **Ascending Volume settings** |
| Alert when high for a long time | Alarms and Alerts → **Persistent High Alert** |
| Alert before a low is reached | Alarms and Alerts → **Forecasted Low Alert** |
| Alert when readings stop arriving | Alarms and Alerts → **Missed reading Alert** |
| Falling fast / rising fast | Alarms and Alerts → **Other Alerts** → **Falling/Rising BG** |
| Snooze or switch off alerts for a while | Main menu → **Snooze Alert** (also opens when you tap a glucose alert) |

**Glucose level alerts** (low and high) are one system: they repeat every few minutes until you snooze them
or glucose returns to range. **Other alerts** (persistent high, forecasted low, missed reading, falling and
rising fast) are a second system with simpler rules. The two systems snooze and play sound differently, so
this guide keeps them apart.

xDrip checks alerts every time a reading arrives (every 5 minutes with Share) and also wakes itself up in
between when a glucose alert is due to repeat or its snooze is due to end. Everything else (other alerts'
repeats, the end of a Disable) is picked up at the next reading or check. It never waits more than 6
minutes between checks.

**Where this comes from:** `utilitymodels/Notifications.java` (check order 314-345, wake-up timer 449-531).

## 2. Glucose level alerts (low, high, "urgent")

There is **no separate "urgent" alert**. An urgent low is simply a second low alert with a lower threshold
(for example 55 next to 70). When glucose is below several low alerts, xDrip picks the **most extreme**
one that is switched on and inside its time window. Lows are checked before highs.

| | Low alert | High alert |
|---|---|---|
| **Fires when** | A reading is at or below **Threshold:** | A reading is at or above **Threshold:** |
| **Repeats** | Every **Re-raise every x minutes if unacknowledged:** minutes (new alerts: 1). Forced to every minute when **Alert Volume Profile** is **Ascending**. | Same |
| **Stops when** | You snooze it (section 4), or the next check finds glucose back above the threshold. The notification then disappears by itself. | Same, below the threshold |
| **Default snooze for new alerts** | 35 minutes | 120 minutes |
| **Menu** | Alarms and Alerts → Glucose Level Alerts List → **Create low alert**, or long-press an alert to edit | Same, **Create high alert** |

Settings on each alert (Glucose Level Alerts List → long-press):

| Label | What it does | New alert starts with |
|---|---|---|
| **Threshold:** | The level that sets it off: 40–400 mg/dL, highs above any lows whose times overlap. Two active alerts can't share a threshold if their times overlap. | — |
| **Default Snooze:** | How long a swipe silences it. Must be longer than the re-raise time. | 35 low / 120 high |
| **Re-raise every x minutes if unacknowledged:** | Gap between repeats until snoozed | 1 |
| **Alert Tone:** | The sound. **Default xDrip sound** (shown as "xDrip Default") plays xDrip's own alarm sound. | xDrip Default |
| **Select time for alert:** | **all day**, or a start and end time (can cross midnight) | all day |
| **Override phone Silent Mode:** | Sound and vibration even when the phone is on silent or vibrate (section 5) | On |
| **Force Speaker** | On: plays on the phone's **alarm** volume; off: the **media** volume. xDrip sets that volume itself to the profile level; your slider only matters at 0. | On |
| **Vibrate on alert** | Vibrates each time the alert repeats, even when no sound plays | On |
| **Disable alert** | Switches this alert off | Off |
| **Test alert** | Plays it now | — |
| **Snooze alert before it fires** (**pre-Snooze**) | Section 4 | — |

Settings shared by all glucose alerts (Alarms and Alerts → **Glucose Alerts Settings**):

| Label | What it does | Default |
|---|---|---|
| **Alert Volume Profile** | **High**, **Medium**, **Ascending**, **Vibrate only**, **Silent** (section 5) | High |
| **Smart Alerting** | Doesn't start a new alert while glucose is already heading back: for a low, the last reading rose more than 4 mg/dL, or more than 10 over the last two readings; for a high, it fell more than 1, or more than 2 over two | On |
| **Smart Snoozing** | Same test, but for repeats of an alert that is already going (including when a snooze ends) | On |
| **Don't alarm during phone calls** | No sound or vibration from any xDrip alert while a call is in progress | On |
| **Buttons silence alarms** | Volume up, down or mute snoozes the alert, only on xDrip's main screen | On |
| **Alert buttons** | Adds a **Snooze Alert** button to the alert notification | Off |
| **Start Snoozed** | Section 4 | Off |
| **Suppress Alerts if missed readings** | When on, glucose alerts don't start or repeat if the newest reading is older than the set minutes + 2 (never under 6) | Off |
| **Wake Screen**, **Use Camera Light** | Turn the screen on / pulse the torch (while charging) during alerts | Off |

> **Worth knowing**
> - Smart Alerting and Smart Snoozing look only at the last three readings (all within about 20 minutes).
>   A low that is still below threshold but rising by 5 mg/dL per reading stays **quiet**, even though you
>   haven't snoozed it. xDrip checks again every minute (or, for an alert that hasn't started yet, at the
>   next reading) and sounds once the rise slows.
> - A snooze is shared: only one glucose alert is "active" at a time (see section 4 for what breaks through).
> - Readings of 14 mg/dL or below are treated as Dexcom error codes: they never set off a low alert, and
>   they stop one that is already going.
> - **If Share data stops** while an alert is going: with **Suppress Alerts if missed readings** off, it
>   keeps repeating on the last reading, however old; with it on, the alert stops and its notification goes,
>   as if glucose had recovered. If data stops while glucose is in range, only the **Missed reading Alert**
>   notices.

**Where this comes from:** `models/AlertType.java` (choosing the alert 157-237, time window 515-534,
re-raise 556-563, below/above test 536-572); `EditAlertActivity.java` (new-alert values 228-249, re-raise
must be below snooze 519-525); `SnoozeActivity.java` (35/120 defaults 130-135);
`utilitymodels/Notifications.java` (glucose flow 190-308, notification removed when back in range
226-231); `models/BgReading.java` (Smart test 2153-2182); `utilitymodels/AlertPlayer.java` (phone calls
586-588, 667-685; notification button 631-637); `Home.java` (volume buttons 3619-3640);
`res/xml/pref_notifications.xml` (labels and defaults 20-145); `EditAlertActivity.java` (40-400 limits 111-112,
393-436; "xDrip Default" 237-238, 785-790); `models/AlertType.java` (stale filter 178-189); `xdrip.java` (the XML defaults are applied
at start-up, line 225).

## 3. The other alerts

| Alert | Fires when | Repeats | How to stop it | Menu |
|---|---|---|---|---|
| **Persistent High Alert** (off by default) | Above the threshold (default: your **High Value**, 170) for longer than **for longer than (minutes)** (60), **and the newest reading is rising** (even slightly) and under 10 minutes old, no reading since it started was below the threshold, and readings averaged at most 15 minutes apart | At most every **Repeating max every (minutes)** (20), and only on a check where glucose is rising | A reading under 10 minutes old is at or below the threshold (notification removed). A swipe only stops the current sound. **Disable High alerts** / **Disable All alerts**. | Alarms and Alerts → Persistent High Alert |
| **Forecasted Low Alert** (alarm off by default) | **Forecast Lows** (on by default) and **Raise alarm on Forecast Low** are on and xDrip's forecast reaches the low threshold (**Threshold: Low Value**, 70) within **Time threshold [min]** (40), but more than 1 minute away. Not when readings are too noisy to forecast. | Every 20 minutes while the forecast holds | Forecast clears (notification removed). A swipe only stops the sound. **Disable Low alerts** / **Disable All alerts**. | Alarms and Alerts → Forecasted Low Alert |
| **Missed reading Alert** (off by default) | No reading for **Alert if no data received in:** (30 minutes), inside its time window | Every **Wait before raising the same alert after snooze:** minutes (20). With **Reraise alerts before snooze time** on: every **Alert Reraise time:** seconds (60). | A reading arrives. A swipe stops the sound; with re-raise on it also snoozes for the "Wait before…" minutes. **Disable All alerts**. | Alarms and Alerts → Missed reading Alert |
| **BG falling fast** (off by default) | Over the last 4 readings glucose fell by at least **falling rate threshold** (default 3 mg/dL per minute) on average, and the latest step fell at least half that rate (that step check is skipped if the last two readings are over 7 minutes apart) | Stock: **once each time the test starts passing**, then again after about 6 hours if it still passes (fork option: section 6) | The first check that fails the test (notification removed). A swipe stops the sound. **Disable All alerts**. | Alarms and Alerts → Other Alerts → Falling/Rising BG |
| **BG rising fast** (off by default) | Same test upward, **rising rate threshold** (3) | Same as falling | The first check that fails the test. A swipe stops the sound. **Disable All alerts**. | Same |
| **Bad (noisy) Value Alerts** | **Not usable with a Share follower**: xDrip never has the raw data this needs | — | — | Other Alerts → Noisy Readings |
| **Calibration Alerts** | **Not usable with a Share follower**: they need calibrations, and a Share follower can't calibrate | — | — | Alarms and Alerts → Calibration Alerts |
| **Sensor Expiry Notifications** | **Not usable with a Share follower**: xDrip doesn't know a Share sensor's length | — | — | Alarms and Alerts → Sensor Expiry Notifications |

Sound, override and vibration for these alerts:

| Alert | Sound | Override silent | Vibration |
|---|---|---|---|
| Persistent high, forecasted low | Its own **Alert Sound** | Its own **Override Silent Mode** (off) | Its own **Vibrate on alert** (on) |
| Missed reading | Its own **Alert Tone:** (starts as the Other Alerts sound) | Its own **Override Silent Mode** (off) | Other Alerts → **Vibrate on alert** |
| Falling fast, rising fast | Other Alerts → **Alert Sound** | Other Alerts → **Override Silent mode on these alerts** (off) | Other Alerts → **Vibrate on alert** (on) |

> **Worth knowing**
> - **Swiping an "other" alert does not snooze it**, except missed reading with **Reraise alerts before
>   snooze time** on, and the fork's falling fast option. It only stops the sound playing right now.
> - **Missed reading** waits until the phone has been on for 15 minutes after a restart, gives up after
>   6 hours without readings, and its notification is **never removed** when readings come back. Swipe it
>   away yourself.
> - **Persistent high** stays quiet while glucose is high but flat or falling. Its timer starts at the first
>   rising reading above the threshold, not the first high reading.
> - **Persistent high goes quiet for good after 24 hours** of being continuously above the threshold (its
>   data check rejects anything longer than a day) until a reading drops to the threshold or below.
> - With **Threshold: High Value** on, persistent high reads your High Value once, when xDrip starts. If you
>   change High Value (or switch the link off and on again), persistent high keeps the old number until xDrip
>   restarts.
> - Falling and rising fast: the alert stops and the notification goes at the first check that fails the
>   test, and the next passing check alerts again, so one long fall can alert several times.
> - Choosing **Silent** (or the phone's own default sound) for any alert does **not** make it silent or use
>   the phone's sound: xDrip plays its own sound instead.
> - When you have never chosen a sound, falling fast, rising fast and noisy-reading alerts use xDrip's
>   softer *notification* sound; the others use its *alarm* sound.

**Where this comes from:** `evaluators/PersistentHigh.java` (threshold read once 33, 35-107, rising test line 59, data check
109-155, 24-hour limit 120-124); `utilitymodels/Notifications.java` (forecast 796-831, other-alert functions 919-998, shared
sound/override/vibrate lookup 1004-1011, calibration needs 2 calibrations 351-357);
`services/MissedReadingService.java` (111-154, timings 221-234); `MissedReadingActivity.java` (defaults
107-134, sound 88-90); `models/BgReading.java` (falling/rising 2011-2105, recent readings 1922-1944, noisy
2116-2124); `utils/DexCollectionType.java` (Share follower has no raw data: 101, 211-213; can't calibrate:
104); `services/SnoozeOnNotificationDismissService.java` (swipe 53-66); `utilitymodels/AscendingOtherAlerts.java`
(swipe 241-255); `g5model/SensorDays.java` (143-145, 258-260); `utils/settings/RingtonePickerPreference.java` (Silent is stored as an empty choice, 73-82);
`utilitymodels/AlertPlayer.java` (no sound or system sound → default sound 385-423); `res/xml/pref_notifications.xml`
(146-264, 325-421).

## 4. Snoozing

### The ways to snooze or silence

| What you do | Glucose alert | Other alerts |
|---|---|---|
| **Swipe the notification away** (or its **Snooze Alert** button, if **Alert buttons** is on) | Snoozed for the alert's **Default Snooze:** | Sound stops; see section 3 for which ones snooze |
| **Swipe within 2 seconds of it sounding** | **Not snoozed.** Sound stops; xDrip opens and asks **Cancel Alarm?** **Yes Cancel** snoozes for the Default Snooze; **No** lets it sound again at its next re-raise | Sound stops, not snoozed. xDrip still asks **Cancel Alarm?**; **Yes Cancel** there snoozes the active *glucose* alert, if there is one |
| **Tap the notification** | Opens the **Snooze** screen: pick 10 minutes to 12 hours, press **Snooze** | Opens xDrip |
| **Volume or mute button on xDrip's main screen** (**Buttons silence alarms**) | Snoozed for the Default Snooze, even if already snoozed (the snooze restarts from now) | Stops the sound playing now, but only while a glucose alert is active |
| Main menu → **Snooze Alert** → **Disable Low alerts** / **Disable High alerts** / **Disable All alerts** | Switches those glucose alerts off for 10 minutes to 12 hours, or **Until you re-enable** (that means 10 years; since `fork-2026.12.05` it first asks "Not recommended…" and does nothing unless you tap Yes). Disable All clears any Low/High timers. Alerts return at the next reading or check after it ends. | Disable All also stops every other alert, including missed reading. Disable Low also stops the forecasted low; Disable High also stops persistent high. |
| Edit an alert → **Snooze alert before it fires** → **pre-Snooze** | Snoozes that alert in advance (below) | — |
| **Remote Snoozing** (**Send snooze to all** / **Accept remote snoozes**) | Only for phones linked with xDrip's own sync, not Share following: a snooze on one silences the others | — |

### Minute by minute: a low alert, and you swipe it

New-alert settings (re-raise 1 minute, Default Snooze 35, override and vibration on), low alert at 70,
readings every 5 minutes, glucose falling (so Smart Alerting and Smart Snoozing let it through).

| Time | What happens | Profile **High** (default) | Profile **Ascending**, delay on |
|---|---|---|---|
| 0:00 | Reading 68. Alert starts; notification "68 *alert name*". | Full alarm volume + vibration | Vibration only |
| 0:01 | No new reading. xDrip wakes itself and repeats. | Full + vibration | Vibration only |
| 0:02 | Repeats. You swipe it 10 s later. **Snoozed until 0:37.** Sound stops, notification gone. | Full + vibration | Vibration only |
| 0:05 | Reading 66, still low. | Silent (snoozed) | Silent |
| 0:10 | Reading 75, back in range. **The snooze is kept.** | Silent | Silent |
| 0:15 | Reading 69, low again, same alert. | Silent (still snoozed) | Silent |
| 0:37 | Snooze ends. xDrip wakes itself (it doesn't wait for a reading). If the newest reading is still 70 or lower and not rising fast (Smart Snoozing): | Full + vibration, every minute | **Starts over**: vibration only 0:37-0:39, 33 % at 0:40, 67 % at 0:41, full from 0:42 |
| 0:37 | …if glucose is back in range: the alert is forgotten silently. The next low starts fresh. | — | — |

If you hadn't swiped, it would repeat every minute (skipped while Smart Snoozing sees a fast rise) until
glucose went back above 70.

With the fork's **Delay only 1 minute** on (section 6), the Ascending column is two minutes sooner:
vibration only at 0:00, 33 % at 0:01, 67 % at 0:02; and after the snooze, vibration only at 0:37, 33 % at
0:38, 67 % at 0:39, full from 0:40.

**What breaks through a snooze** (example: you snoozed the 70 alert):

| Then glucose… | Result |
|---|---|
| Goes back above 70, or drops to 70 or lower again | Silent until the snooze ends |
| Falls below a **more extreme** low alert (for example your 55) | Sounds at once. The 70 alert's snooze is thrown away. |
| Rises past a **high** alert | Sounds at once (opposite direction) |

If instead you snooze the **55** alert, readings between 55 and 70 stay silent too: a milder low never
breaks through a snooze of a more extreme one.

### Start Snoozed, explained

**Start Snoozed** (Glucose Alerts Settings, off by default) changes only the **first** moment of each new
glucose alert:

1. Glucose crosses the threshold. xDrip records the alert as **already snoozed**, with **no sound and no
   notification**.
2. At the alert's re-raise time (**Re-raise every x minutes if unacknowledged:**), xDrip checks again.
3. If the newest reading is still at or beyond the threshold, it sounds and carries on as normal. If glucose is
   back in range by then, nothing ever sounds.

Why someone uses it: the app's own description is "Alerts start out snoozed and must persist for a while to
actually trigger". It filters out a single odd reading or a brief dip.

| Re-raise time | Effect of Start Snoozed |
|---|---|
| 1 minute (new-alert value) | First sound about 1 minute late. With 5-minute Share readings the check at 1 minute usually sees the **same** reading, so it almost always sounds anyway. |
| 10 minutes | First sound 10 minutes late, and only if the reading at that moment is still low (it need not have stayed low in between) |
| Any, with **Ascending** profile | Ascending forces re-raise to 1 minute, so the delay is about 1 minute, followed by Ascending's own vibration-only minutes |

### Pre-snooze

Edit an alert → **Snooze alert before it fires** → choose a time → **pre-Snooze**. The alert is snoozed now,
before glucose gets there. Useful before exercise or a meal you expect to cause a dip. The same
break-through rules apply.

> **Worth knowing**
> - **A snooze survives recovery.** Glucose going back into range does not end it; only time does.
> - **Only one glucose alert can be snoozed at a time.** Pre-snoozing one alert, or a more extreme alert
>   breaking through, erases any other glucose snooze.
> - Start Snoozed applies to **every** new glucose alert, including a more extreme one that breaks through.
>   **Test alert** ignores it.
> - Swiping any "other" alert stops **whatever** xDrip is playing at that moment, including a glucose alarm.
>   The glucose alarm is not snoozed and sounds again at its next re-raise.
> - Pressing a volume button on xDrip's main screen while a glucose alert is snoozed restarts the snooze from
>   now, so it lasts longer than you may expect.
> - Tapping the notification opens the Snooze screen with the nearest shorter choice selected: its list has
>   no 35, so a 35-minute default shows as **30 minutes**. A swipe gives the full 35.
> - Disabling **Until you re-enable** really means 10 years. The Snooze screen shows what is disabled.

**Where this comes from:** `services/SnoozeOnNotificationDismissService.java` (swipe and 2-second guard
39-82); `ui/dialog/DidYouCancelAlarm.java` (16-34); `Home.java` (question 1086-1089, volume buttons
3619-3640); `utilitymodels/AlertPlayer.java` (start and Start Snoozed 175-191, snooze 239-285, pre-snooze
287-297, repeat 300-328); `models/ActiveBgAlert.java` (snooze 66-71, one alert 137-150, kept until time ends
160-169, ramp restarts after a snooze 174-182); `utilitymodels/Notifications.java` (snooze kept in range
226-231, break-through 262-292, wake at snooze end 449-467); `models/AlertType.java` (Ascending forces
1 minute 556-563, test alert 574-604); `SnoozeActivity.java` (snooze and disable 56-117, 206-308);
`EditAlertActivity.java` (pre-snooze 852-885); `res/xml/pref_notifications.xml` (62-72); `res/xml/xdrip_plus_prefs.xml`
(remote snoozing 959-980).

## 5. Volume and sound

### Volume profiles (Glucose Alerts Settings → Alert Volume Profile)

| Profile | Glucose alerts | Other alerts |
|---|---|---|
| **High** (default) | 100 % every time | Unchanged (see below) |
| **Medium** | 70 % every time | Unchanged |
| **Ascending** | Ramp, repeats every minute (table below) | Unchanged (fork option: section 6) |
| **Vibrate only** | Vibration only | Vibration only |
| **Silent** | Nothing: no sound, no vibration | Nothing |

Silent and Vibrate only **beat Override Silent Mode**. The app warns about this when you pick them.

**Ascending ramp** (minutes since the alert started, or since a snooze ended):

| Minute | 0 | 1 | 2 | 3 | 4 | 5+ |
|---|---|---|---|---|---|---|
| **Delay Ascending Volume** on (default) | vibrate | vibrate | vibrate | 33 % | 67 % | 100 % |
| Delay Ascending Volume on **and** the fork's **Delay only 1 minute** on (section 6) | vibrate | 33 % | 67 % | 100 % | 100 % | 100 % |
| Delay Ascending Volume off | 33 % | 50 % | 67 % | 83 % | 100 % | 100 % |

**Ascend to medium** (off) caps the ramp at 70 %. It applies only to the Ascending profile.

### What you hear, by phone state

Percentages are of the phone's maximum. Glucose alerts use the **alarm** volume when **Force Speaker** is on
(new alerts), otherwise the **media** volume. Other alerts use the **alarm** volume when their override is on,
otherwise the **media** volume.

| Phone state | Glucose alert, override **off** | Glucose alert, override **on** | Other alert, override **off** | Other alert, override **on** |
|---|---|---|---|---|
| Ringer normal, volume above 0 | Sound at the profile level, vibration | Same | Sound at your current volume, raised to at least 40 % (60 % for missed reading and persistent high), vibration | Same |
| That volume at 0 | **No sound**, vibration | xDrip raises the volume: sound at profile level | **No sound**, vibration | Raised to 40 % / 60 %: sound |
| Ringer on vibrate | **No sound**, vibration | Sound and vibration | **No sound**, vibration | Sound and vibration |
| Ringer silent | **Nothing** | Sound and vibration | **Nothing** | Sound and vibration |
| On a phone call (**Don't alarm during phone calls** on) | Nothing | Nothing | Nothing | Nothing |

Vibration happens only when the alert's **Vibrate on alert** is on. xDrip always posts the notification
(Android can still hide it if xDrip's notifications are blocked).

**Do Not Disturb:** the code never checks it. xDrip plays the sound itself on the alarm or media volume, so
whether Do Not Disturb lets it through depends on your phone's Do Not Disturb settings for alarms and media.
**Test it:** turn Do Not Disturb on and use **Test alert** on a glucose alert.

**Audio Focus** (default **Don't adjust other app sounds**) chooses whether music or videos are lowered or
paused while an alert plays.

### When two alerts overlap

Among the other alerts, a sound that is playing blocks any **lower**-ranked sound (that sounding is skipped,
not queued); an equal or higher one cuts in. A glucose alert starting or repeating always stops whatever is
playing first, so a high glucose repeat can cut off a missed reading or persistent high sound.

| Rank | Alert |
|---|---|
| 95 | Missed reading |
| 90 | Low glucose |
| 87 | Persistent high |
| 85 | High glucose |
| 80 | Forecasted low |
| 75 | Falling fast, rising fast |

> **Worth knowing**
> - xDrip **sets the phone's volume** for a glucose alert (High = maximum) and puts it back afterwards,
>   unless you changed it in the meantime. Your own volume setting doesn't make a High-profile alert quieter;
>   only 0 (with override off) silences it.
> - The default for new glucose alerts is override **on**; for the other alerts in section 3 it is **off** (calibration
>   aside). With those
>   defaults and the phone on vibrate, only the glucose alerts make a sound.
> - Each sounding plays the sound file once. It is the repeat (every re-raise) that keeps it going.
> - In the moment while a sound is still loading, a lower-ranked alert can cut it off. The fork prevents this
>   for falling fast only (DECISIONS D9).
> - With a fork **Ascending volume** switch on (section 6), **a quiet ramp step never replaces another
>   alert's sound**. If missed reading or falling fast is due to sound while another alert's sound is
>   active, and its ramp step is below the volume official xDrip would use in that moment, it plays at
>   official xDrip's volume for that sounding instead (D19 in [DECISIONS.md](DECISIONS.md)). A vibrate-only
>   step still plays nothing and leaves the other sound alone, and ramping falling fast still stays quiet
>   under a low or high alarm. This is about the ramp sounding second; a ramp tone that is already playing
>   is covered by the ranks above, as before.

**Where this comes from:** `utilitymodels/AlertPlayer.java` (profiles 553-584, ramp and profiles 590-690,
ringer check 747-763, glucose sound/vibration 661-686, volume set and restore 471-506, alarm vs media 440,
other alerts 765-815, ranks 824-843, overlap 332-347, glucose start/repeat
stops what is playing 175-191, 196-220, 300-328); `utilitymodels/Constants.java` (40 % / 60 %, 92-93);
`utilitymodels/Notifications.java` (which minimum applies, 1057; `isSoundBlockedBySystem` 760-783 is never
called); `utils/Preferences.java` (Silent / Vibrate only warning 1073-1089); `EditAlertActivity.java`
(new-alert override on 228-235); `res/xml/pref_notifications.xml` (23-36, 123-143, 412-419);
`res/values/arrays.xml` (182-196).

## 6. What this fork changes

Three switches, all **fork-only** and **off by default**. With all three off, the app behaves exactly like
official xDrip. Nothing else about alerts is changed.

| Switch (exact label) | Where | What it does |
|---|---|---|
| **Ascending volume** | Other Alerts → Falling/Rising BG, under **BG falling fast** | Falling fast repeats **every minute** and gets louder, until the drop ends or you swipe it ([D1](DECISIONS.md#d1-same-ramp-as-the-glucose-alerts-separate-switch-per-alert-2026-12-05-owner-decision-work-the-same-way), [D2](DECISIONS.md#d2-falling-fast-repeats-while-ascending-stops-on-dismiss-or-when-the-drop-ends-2026-12-05-owner-decision)) |
| **Ascending volume** (the box's text goes on "(gets louder each minute, like the glucose alerts' Ascending profile)…") | Missed reading Alert | Missed reading gets louder at each repeat ([D1](DECISIONS.md#d1-same-ramp-as-the-glucose-alerts-separate-switch-per-alert-2026-12-05-owner-decision-work-the-same-way), [D3](DECISIONS.md#d3-ascending-applies-only-with-re-raise-on-every-120-s-or-less-2026-12-05)) |
| **Delay only 1 minute** | Glucose Alerts Settings → Ascending Volume settings, under **Delay Ascending Volume** | Low and high alerts on the **Ascending** profile make sound after 1 minute instead of 3 (D19 in [DECISIONS.md](DECISIONS.md)). The two ramps above follow it. Explained [below](#delay-only-1-minute). |

**The ramp** is the same as the glucose alerts' Ascending profile and follows the same **Delay Ascending
Volume** setting:

| Minute of the episode | 0 | 1 | 2 | 3 | 4 | 5+ |
|---|---|---|---|---|---|---|
| Delay Ascending Volume on (default) | vibrate | vibrate | vibrate | 33 % | 67 % | 100 % |
| Delay Ascending Volume on and **Delay only 1 minute** on | vibrate | 33 % | 67 % | 100 % | 100 % | 100 % |
| Delay Ascending Volume off | 33 % | 50 % | 67 % | 83 % | 100 % | 100 % |

- Both use Other Alerts → **Vibrate on alert**. If it is off, the vibrate-only minutes play at 33 % instead, so it is never silent
  ([D12](DECISIONS.md#d12-bmad-code-review-findings-on-the-ramp-2026-12-05) F2).
- **Ascend to medium** caps it at 70 % only when the glucose alerts' profile is Ascending
  ([D12](DECISIONS.md#d12-bmad-code-review-findings-on-the-ramp-2026-12-05) F11). The Medium profile's flat
  70 % is not applied: the fork ramp goes to 100 %.
- 100 % means the phone's maximum alarm volume (override on) or media volume (override off), whatever your
  volume is set to.
- Missed reading sounds only at its re-raise times, so a slower re-raise skips steps: at 120 s it is
  vibrate, vibrate, 67 %, 100 % at minutes 0, 2, 4, 6 (with **Delay only 1 minute** on: vibrate, 67 %, 100 %
  at minutes 0, 2, 4).

**When does an episode end** (the next one starts quiet again)? ([D4](DECISIONS.md#d4-episode-tracking-for-the-ramp-2026-12-05))

| Missed reading | Falling fast |
|---|---|
| You swipe it; readings come back; Disable All alerts; outside its time window; more than 6 hours without readings | You swipe it; or 30 minutes pass without it being raised. It does **not** end when a drop clears: the alert stops, but the ramp remembers how loud it got for 30 minutes, so a drop that flickers on and off keeps getting louder. |

**When the switch has no effect** (stock behaviour, never quieter than stock, [D3](DECISIONS.md#d3-ascending-applies-only-with-re-raise-on-every-120-s-or-less-2026-12-05)):

| Situation | Result |
|---|---|
| Missed reading with **Reraise alerts before snooze time** off, or **Alert Reraise time:** above 120 seconds | Stock missed reading alert (no ramp) |
| The alert itself is off, or **Disable All alerts** is on | No alert at all, as stock |
| Profile **Silent** or **Vibrate only**; phone on silent or vibrate without override; volume at 0 without override | Same silence or vibration as stock (section 5) |

Falling fast also: after a swipe it stays quiet until the drop ends, as the stock one-shot alert would
([D2](DECISIONS.md#d2-falling-fast-repeats-while-ascending-stops-on-dismiss-or-when-the-drop-ends-2026-12-05-owner-decision)).
While a higher-ranked sound (a low or high glucose alarm) is actually playing or loading, that minute's
falling fast sounding is skipped, sound and vibration, so it can't interrupt the more important alarm
([D8](DECISIONS.md#d8-glucose-alarms-take-priority-over-falling-fast-2026-12-05-narrowed-by-d12-f1), as
narrowed by [D12](DECISIONS.md#d12-bmad-code-review-findings-on-the-ramp-2026-12-05) F1).

**A quiet ramp step never replaces another alert's sound** (D19 in [DECISIONS.md](DECISIONS.md)). When a
ramping missed reading or falling fast sounds, official xDrip stops whatever lower- or equal-ranked sound is
playing or loading. If the ramp step in that moment is below the volume official xDrip would use, the alert
plays at official xDrip's volume instead.

- **That volume** is official xDrip's for that moment: the alarm volume as the sounding alarm has set it
  (its own 33 %, 67 % or 100 %), raised to the alert's minimum (60 % for missed reading). It is not your
  own alarm volume. Example: a ramping missed reading at its 33 % step plays at 100 % while a low alarm is
  sounding at 100 %, and at 60 % while that low alarm is sounding at 33 %.
- **Any audible step below that volume** is raised, not only 33 % and 67 %: also the 50 % and 83 % steps
  with **Delay Ascending Volume** off, and the 70 % limit of **Ascend to medium**. So with **Ascend to
  medium** on, a sounding that overlaps another alert can be louder than 70 %, as official xDrip's would be.
- **It covers one order only:** the other alert's sound first, the ramp second. The other way round is
  official xDrip's rule, unchanged: a missed reading tone that is already playing, even at a quiet step,
  holds the speaker against a later lower-ranked alert. (Before the ramp it held it at normal volume.)

When no other alert's sound is active the ramp is as in the table above; a vibrate-only step still plays
nothing.

### Delay only 1 minute

Glucose Alerts Settings → **Ascending Volume settings** → **Delay only 1 minute**, directly under **Delay
Ascending Volume**. Off by default; greyed out while Delay Ascending Volume is off.

Official xDrip gives two choices for the Ascending profile: sound at once, or vibration for 3 minutes first.
This switch adds one in between: the same three steps, two minutes sooner.

| Minute | 0 | 1 | 2 | 3 | 4 | 5+ |
|---|---|---|---|---|---|---|
| Official xDrip (switch off) | vibrate | vibrate | vibrate | 33 % | 67 % | 100 % |
| **Delay only 1 minute** on | vibrate | 33 % | 67 % | 100 % | 100 % | 100 % |
| …and **Ascend to medium** on | vibrate | 33 % | 67 % | 70 % | 70 % | 70 % |

- It applies to low and high alerts, and to the fork's two **Ascending volume** ramps above. Those two
  ramps follow it **whatever the Alert Volume Profile is**, as they follow **Delay Ascending Volume**. They
  read the profile for two things only: **Ascend to medium** caps them at 70 % only under the Ascending
  profile, and Silent and Vibrate only still win (section 5). Low and high alerts follow the switch only on
  the Ascending profile.
- **The low or high alert itself is never quieter than in official xDrip.** At every minute it plays at the
  louder of official xDrip's volume and the new ramp.
- **In the moment the low or high alarm is making sound, another alert may be skipped or play at a
  different volume**, exactly as official xDrip already does from minute 3 (and from minute 0 with **Delay
  Ascending Volume** off). With the switch on it can happen at minutes 1 and 2 as well (details below).
- The steps go by the time since the alert started. If the phone wakes up late, the alert plays the louder
  step for the time that has passed; it does not go back to the step it missed.
- Nothing else changes: when an alert repeats, snoozes, swipes and vibration are as before. An alert that
  comes back after a snooze starts over: vibration first, sound a minute later.
- Alerts played by the **watch app** itself (xDrip on a Wear OS watch) are not changed: they keep the
  3-minute delay.

| Situation | Result |
|---|---|
| **Delay Ascending Volume** off | The switch does nothing: sound starts at once, as official xDrip |
| Profile **High**, **Medium**, **Vibrate only** or **Silent** | The switch does nothing for low and high alerts. One exception, which is official xDrip's: its old built-in low alert (only on phones that have had xDrip for years, or loaded an old database) is treated as Ascending when the profile is Vibrate only, so with the switch on it makes sound from minute 1 instead of 3. Alerts you made yourself are not that alert. |
| Phone on silent or vibrate without override; volume at 0 without override; on a phone call | Same silence or vibration as official xDrip (section 5) |

**When a low or high alert and another alert sound in the same moment.** Official xDrip ranks the sounds
(section 5, "When two alerts overlap"), and the fork leaves that rule as it is. In the moment the low or
high alarm is making sound:

- With a **lower-ranked** alert (falling fast, rising fast, forecasted low, a reminder) **you may hear
  only one of the two in that moment**. Which one depends on a fraction of a second, and both can happen
  when the two go off in the same check (falling fast is checked right after the low or high alert):
  - *The low or high tone is already playing.* It goes on, with its vibration. The other alert is
    **skipped, not put off**: its sound and vibration for that sounding are dropped and not tried again;
    its notification still shows. Official falling fast sounds once per drop, so it is not heard or felt
    for that drop.
  - *The low or high tone is still loading.* The other alert's sound plays at its normal volume, the low
    or high tone (33 % or 67 %) is not heard that minute, and nothing vibrates in that sounding. The low
    or high alarm sounds again a minute later.

  With the switch off, a low or high alert only vibrates at minutes 1 and 2, so there the other alert
  sounds at its normal volume and the phone vibrates.
- A **higher-ranked** alert (missed reading; persistent high over a high alarm) takes over. When it also
  overrides silent mode, it plays at the alarm volume the low or high alarm has just set (33 % or 67 %),
  raised to that alert's own minimum (60 % for those two), not at your own alarm volume.
- The fork's own ramps: a ramping falling fast makes no sound and no vibration that minute (D8); a ramping
  missed reading plays at official xDrip's volume for that moment when its ramp step is below it (D19).

None of this is new. It is what official xDrip does from minute 3 of a low or high alert, and from minute 0
with **Delay Ascending Volume** off. With this switch on, the low or high alert makes sound two minutes
sooner, so it can happen at minutes 1 and 2 as well. Example: the fork's ramping falling fast has been
going for a while and is at full volume when a low alert starts, and the two sound in the same moment each
minute:

| Minute of the low alert | 0 | 1 | 2 | 3 | 4 | 5+ |
|---|---|---|---|---|---|---|
| Switch off: what you hear | falling fast 100 % (low vibrates) | falling fast 100 % | falling fast 100 % | low 33 % | low 67 % | low 100 % |
| **Delay only 1 minute** on: what you hear | falling fast 100 % (low vibrates) | low 33 % | low 67 % | low 100 % | low 100 % | low 100 % |

So the quieter minutes come sooner (1 and 2 instead of 3 and 4), and the phone is back at full volume at
minute 3 instead of 5 (D8 and D19 in [DECISIONS.md](DECISIONS.md)). When the two don't sound in the same
moment, both are heard.

Two texts are official xDrip's and unchanged. The description of **Delay Ascending Volume** still says it
delays the sound "by 3 minutes"; with **Delay only 1 minute** on that is no longer right, and the new switch's
own description, directly below it, gives the 1 minute. **Test alert** says the alert "will start silent";
that stays true, because **Test alert** plays only the first, vibrate-only step with either delay.

> **Worth knowing**
> - A swipe within 2 seconds is ignored, as in stock xDrip, so a ramping falling fast alert keeps repeating:
>   swipe again. The **Cancel Alarm?** question it opens only snoozes a glucose alert, not falling fast ([D9](DECISIONS.md#d9-independent-review-findings-2026-12-05)).
> - **Swiping one "other alert" acts only on that alert** once either fork **Ascending volume** switch is on.
>   In official xDrip all other-alert notifications share one swipe action, so swiping, say, a Forecasted
>   Low during a drop could stop the falling fast ramp. The fork gives each alert its own swipe action
>   when a switch is on, from release `fork-2026.11.30-3` ([D14](DECISIONS.md)). Notifications already on
>   screen when you turn a switch on keep the old shared action until they are shown again. Swiping any
>   alert still stops whatever sound is playing at that moment, as in official xDrip; falling fast's next
>   repeat still sounds.

**Where this comes from:** `utilitymodels/AscendingOtherAlerts.java` (when it applies 92-98, repeat
46-70 and 104-106, episode 109-127 and 223-255, volume 137-214, quiet step under another sound 161-167,
priority 193-195, wake-ups 276-292);
`utilitymodels/AscendingShortDelay.java` (the **Delay only 1 minute** rule);
`utilitymodels/AlertPlayer.java` (fork hooks 648 and 800-807; other alerts read the stream volume 793-799;
the tone is created on the main thread 56-104, the alert check runs on the service's own thread,
`utilitymodels/Notifications.java` 134);
`models/JoH.java` (vibration under the sound lock 1661-1668); `utilitymodels/Notifications.java` (glucose alert,
then falling fast, in one pass 337-338; fork hooks 476,
991, 996, 1059; swipe action 1042-1046, per-type when a fork switch is on); `services/MissedReadingService.java` (150);
`services/SnoozeOnNotificationDismissService.java` (62, 66); `MissedReadingActivity.java` (41, 120-121, 156,
180); `res/layout/activity_missed_readings.xml`; `res/values/strings_fork.xml`;
`res/xml/pref_notifications.xml` (131-137, 384-390); `docs/fork/DECISIONS.md` (D1-D4, D8, D9, D12, D19);
`wear/src/main/java/com/eveningoutpost/dexdrip/utilitymodels/AlertPlayer.java` (the watch app's own ramp, 505-507, unchanged).

## 7. Your two choices, explained

You answered both on 2026-12-06 ([D17](DECISIONS.md)): **Q2: follow the glucose alerts' delay**, and
**Q1: nightly, at most once a week**. Both were already the defaults, so nothing changed. This section
explains what the options meant, in case you want to change your mind later.

### Q2: Should falling fast skip the 3-minute delay?

**Applies only** if you switch on the fork's **Ascending volume** for **BG falling fast** and leave
**Delay Ascending Volume** on (its default). If you switch the delay off, both options are the same.

`DECISIONS.md` notes that a drop is often detected on one reading and has cleared by the next, about
5 minutes later. When the drop clears, the alert stops (the fork's ramp remembers how loud it got for
30 minutes).

| Minute | 0 | 1 | 2 | 3 | 4 | ~5: next reading, drop often cleared |
|---|---|---|---|---|---|---|
| **Stock xDrip** (switch off) | one sound at your current media volume (at least 40 %; silent at 0 without override), xDrip's softer notification sound unless you chose one | — | — | — | — | — |
| **Follow the glucose alerts' delay** (your choice) | vibrate | vibrate | vibrate | 33 % | 67 % | 100 % if still dropping |
| **Skip the delay for falling fast** | 33 % | 50 % | 67 % | 83 % | 100 % | 100 % if still dropping |

With **Delay only 1 minute** on (section 6), "follow the delay" becomes vibrate, 33 %, 67 %, 100 % at minutes
0 to 3: the first sound comes at minute 1.

What each choice means:
- **Follow the delay:** falling fast behaves exactly like the glucose alerts (D1 asked for it to "work the
  same way"). The first sound comes at minute 3, later than stock's immediate sound, and a short drop may end
  before it reaches full volume. (If Other Alerts → **Vibrate on alert** is off, minutes 0-3 all play at 33 %
  and the first rise is at minute 4.)
- **Skip the delay:** falling fast sounds at once, as stock does, and is at full volume by minute 4. Its
  first sound, at 33 %, can be quieter than stock's single sound. It then
  no longer matches the glucose alerts' first three quiet minutes.

### Q1: Which upstream releases should the fork follow?

This is about **updates**, not alert behaviour: which *upstream* releases the fork is built from. It is
unrelated to the fork's own releases being marked *Latest* for Obtainium
([D13](DECISIONS.md#d13-key-backup-on-d-releases-as-latest-for-obtainium-2026-12-05-owner-decision-for-the-key)).

| Choice | What it means for you |
|---|---|
| **Nightly** (your choice, at most once a week, [D7](DECISIONS.md#d7-release-channel-defaults-to-upstream-nightlies-at-most-weekly-2026-12-05-pending-q1)) | Fixes reach your phone within about a week. More frequent updates; any that change alert, notification or sound code need the phone checklist. |
| **Latest only** | Releases the upstream team marks *Latest*. Rarer (as of 5 Dec 2026 the last was 2026.10.23, with seven nightlies since), so fewer updates and checklists, and fixes arrive later. |

**Where this comes from:** `docs/fork/DECISIONS.md` (Q1, Q2 answered in D17; D1, D7, D12 F2, D13); `docs/fork/MAINTENANCE.md` (Task 1 step 8: when a check is needed);
`utilitymodels/AscendingOtherAlerts.java` (137-214); `utilitymodels/AlertPlayer.java` (stock volume
792-799).

## 8. Your settings

From the settings you saved in official xDrip and shared on **6 Dec 2026**. When you load them into the
fork, they carry over unchanged. If you change a setting later, this section no longer matches it.
Percentages are of the phone's **maximum** volume. As section 5 says, Do Not Disturb is up to your phone:
test it with **Test alert**.

### At a glance

| Alert | Yours | In short |
|---|---|---|
| **Low Alert** | On, all day, at **85** or below | Vibrates for 3 minutes, then gets louder each minute. A swipe silences it for **10 minutes**. |
| **High Alert** | On, all day, at **175** or above | Same ramp. A swipe silences it for **60 minutes**. |
| **Missed reading Alert** | On, all day, **11 minutes** after the last reading | Loud (at least 60 %), every minute, even on silent. A swipe silences it for **11 minutes**. |
| **BG falling fast** | On, at **2 mg/dL per minute** | One sound when a drop starts, and **only when the phone's ringer is on** |
| BG rising fast, Persistent High, Forecasted Low alarm | Off | No alerts. The forecast still shows on the graph. |

### Low and High alerts

Both use **Alert Volume Profile: Ascending** with **Delay Ascending Volume** on and **Ascend to medium** off.
Both have **Override phone Silent Mode**, **Force Speaker** and **Vibrate on alert** on: they sound on the
phone's **alarm** volume even when the phone is on silent or vibrate, and xDrip sets that volume itself.
Sounds: the Android tones **Simple** (low) and **Momentum** (high).

A low, minute by minute:

| Time | What happens |
|---|---|
| 0:00 | A reading of 85 or less arrives. The phone **vibrates only**. (Not if that reading rose more than 4 mg/dL, or more than 10 over the last two readings: **Smart Alerting** then waits for the next reading.) |
| 0:01, 0:02 | Vibrates again |
| 0:03 | Sound at **33 %**, plus vibration |
| 0:04 | **67 %** |
| 0:05 onward | **100 %** every minute until you swipe it or a reading above 85 arrives. **Smart Snoozing** skips the minutes while the newest reading shows that rise (more than 4, or 10 over two); it sounds again once the rise slows, if still at 85 or less. |
| You swipe at, say, 0:06 | Silent for **10 minutes**. A swipe within 2 seconds of a sound only stops that sound and asks **Cancel Alarm?** |
| 0:16 | If still 85 or less and not rising as above, it **starts over**: vibrate for 3 minutes, sound at 0:19, full at 0:21 |

So after a swipe the low makes **sound** again about **13 minutes** later, if it's still low.

**Fork switch** (Glucose Alerts Settings → Ascending Volume settings → **Delay only 1 minute**): starts
**off**, so the table above is what you get until you turn it on. With it on: vibration at 0:00, **33 %** at
0:01, **67 %** at 0:02, **100 %** from 0:03. After a swipe at 0:06 it starts over at 0:16 with vibration,
sound at 0:17, full at 0:19, so sound returns about **11 minutes** after a swipe. The high alert changes the
same way.

A high works the same way at **175**, with a **60-minute** snooze, so sound returns about 63 minutes after a
swipe. **Its Smart test is much stricter:** a high stays quiet (doesn't start, repeat, or come back after a
snooze) whenever the newest reading **fell by more than 1 mg/dL**, or more than 2 over the last two readings.
A high that is drifting down even slowly is silent.

Your **Low Value** and **High Value** (70 and 170) colour the graph, set the statistics and the forecast
line, and are the default thresholds of **Forecasted Low** and **Persistent High** if you ever turn those
on. Your low and high alerts themselves go off at **85** and **175**.

### Missed reading

**Alert if no data received in:** 11 minutes, all day. **Reraise alerts before snooze time** on, every
**60** seconds. **Wait before raising the same alert after snooze:** 11 minutes. **Override Silent Mode** on.
Sound: **Platinum**.

| Time | What happens |
|---|---|
| 0:00 | The last reading was **taken** (the sensor's time, not when Share delivered it) |
| about 0:11 | No newer reading: the alert sounds at your **alarm** volume, at least 60 %, with vibration, even on silent. xDrip sets an exact timer for this. |
| every minute after | Sounds again |
| You swipe | Silent for 11 minutes, then every minute again if still no reading |
| A reading arrives | The sound stops. The notification can stay on screen; swipe it away. |

- Because it counts from when the reading was taken, a reading that reaches the phone late through Share
  leaves less than 11 minutes before the alert.
- It **gives up** after **6 hours** without any reading, and it isn't checked during the first 15 minutes
  after the phone restarts.
- **Fork switch** (Missed reading Alert → **Ascending volume**): your 60-second re-raise is fast enough for it
  (section 6). It starts **off** after you load your settings. If you turn it on, each episode starts quietly
  (vibrate, vibrate, vibrate, 33 %, 67 %, then full), so the first **sound** comes about 3 minutes later than
  now: at about 0:14, and about 14 minutes after a swipe. With **Delay only 1 minute** also on it is about
  1 minute later than now: at about 0:12, and about 12 minutes after a swipe.

### Falling fast

**BG falling fast** is on at **2 mg/dL per minute** (more sensitive than the default 3). It goes off when,
over the last four readings (15 minutes), glucose fell about 30 mg/dL or more, **and** the newest 5-minute
step still fell at least 5 (that step check is skipped if the last two readings are more than 7 minutes
apart). It sounds **once** when this starts. If the drop slows for a reading and then picks up again, it can
go off again.

**Sound:** your Other Alerts → **Alert Sound** is set to **Silent**, but xDrip ignores that and plays its own
soft notification sound. To choose a different sound, pick one there.

Your **Override Silent mode on these alerts** (Other Alerts) is **off**, so what you get depends on the phone:

| Phone | Falling fast |
|---|---|
| Ringer on, **media** volume above 0 | Sound at your media volume (raised to at least 40 %), plus vibration |
| Ringer on, media volume at 0 | **Vibration only** |
| Ringer on vibrate | **Vibration only** |
| Ringer on silent | **Nothing** (the notification still appears) |

To have it sound on silent or vibrate too, turn on Other Alerts → **Override Silent mode on these alerts**
(this also covers rising fast, which you have off).

**Fork switch** (Other Alerts → Falling/Rising BG → **Ascending volume**): starts **off**. With it on, falling
fast repeats every minute and gets louder until the drop ends or you swipe it, under the same phone rules as
the table. But its first **sound** then comes about 3 minutes after the drop is detected (vibration first),
where today it sounds straight away. With **Delay only 1 minute** also on, that is about 1 minute.

### Settings for your low and high alerts

Alarms and Alerts → **Glucose Alerts Settings**:

| Setting | Yours | Effect |
|---|---|---|
| **Smart Alerting**, **Smart Snoozing** | On | Explained above: a rising low or a falling high stays quiet |
| **Buttons silence alarms** | On | On xDrip's main screen, any volume button snoozes the low or high for its snooze time. That also restarts a snooze that is already running, so the next sound moves later. |
| **Start Snoozed** | Off | No extra wait. The Ascending profile's 3 vibrate-only minutes still apply (1 minute with **Delay only 1 minute** on). |
| **Suppress Alerts if missed readings** | Off | A low or high keeps repeating on the last reading even when readings stop. The missed reading alert tells you they stopped. |

### Settings for every alert

| Setting | Yours | Effect |
|---|---|---|
| **Don't alarm during phone calls** (Glucose Alerts Settings) | On | During an ordinary phone call no xDrip alert makes sound or vibration, **not even a low**. A low or missed reading sounds again at its next minute after the call. A **falling fast** alert that fires during a call is **lost** for that drop. Internet calls (for example WhatsApp) don't count as calls. |
| **Audio Focus** (Glucose Alerts Settings) | Don't adjust other app sounds | Music isn't lowered while an alert plays |
| Snooze screen timers | None active | Your settings show **Disable All alerts** used until 27 Nov and **Disable High alerts** until 29 Nov 2026. Both have ended. |

### Two things to do after switching to the fork

1. **Turn off automatic update checks.** Your settings have them on, on the **alpha** channel. Official
   updates can't install over the fork, so turn off Settings → Update settings → **Automatic update check**
   (phone checklist A2). The fork updates through Obtainium.
2. **Decide on the three fork switches** (Missed reading Alert → **Ascending volume**; Other Alerts →
   Falling/Rising BG → **Ascending volume**; Glucose Alerts Settings → Ascending Volume settings → **Delay
   only 1 minute**). All start off, so your alerts behave exactly as described above until you turn them on.

> **Worth knowing**
> - The settings most likely to surprise you: **Don't alarm during phone calls** (a low is silent during a
>   call; a falling fast alert during a call is lost), a **high that drifts down even slightly stays quiet**,
>   and falling fast's override being **off** (nothing when the phone is on silent). All are your choices to
>   keep or change, at the menu paths above. Nothing here was changed for you.
> - Your Dexcom Share login and sync key were in the export. They aren't in this guide or in the project.

**Where this comes from:** your settings export (6 Dec 2026, kept out of the project); sections 2-6 of this
guide; `models/BgReading.java` (`trendingToAlertEnd`: Smart tests; `checkForDropAllert` /
`checkForDropRiseAllert`: falling rate 2 and step check); `utilitymodels/Notifications.java` (Smart Snoozing on
every repeat; `OtherAlert`: falling fast sound, override, vibration, recorded before sounding);
`utilitymodels/AlertPlayer.java` (`ClockTick`; `triggerSoundAndVibration`: volume and phone state, phone
calls; `playFile`: Silent still plays xDrip's sound); `utils/settings/RingtonePickerPreference.java`
(Silent is stored as empty); `services/MissedReadingService.java` (exact timer from the reading's time,
6-hour limit, 15 minutes after restart); `Home.java` (`onKeyDown`: volume buttons);
`utilitymodels/Constants.java` (minimum volumes 40 % / 60 %).
