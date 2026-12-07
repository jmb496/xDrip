# Virtual phone (Android emulator)

Claude's own extra check for alarm changes (story 1.10, D22). It is a virtual Android 14 phone that runs on
the build PC, with the real fork app installed on it. Claude feeds it made-up glucose readings and reads
what the app and Android do. **It never replaces the owner's phone checklist** (`PHONE-TEST-CHECKLIST.md`).
So far it covers the **falling fast** alert only.

## What it can show

- The **released, signed APK** installs and starts on a clean Android phone.
- Falling fast **fires** for the readings it is given, and **replays** on the right schedule.
- **Android's alarm volume during each sounding**, read from the phone itself (steps 1 to 7 on this virtual
  phone), that the sound is started, and that the volume is put back afterwards.
- With the fork switch **off**, falling fast plays as official xDrip plays it.

## What it cannot show

- **Nobody hears it.** It runs without a speaker, so the alarms never sound on the PC. A volume here is a
  number Android reports, not something a person judged loud enough.
- **Nothing about the owner's phone:** its speaker, Do Not Disturb, battery saving, Bluetooth, or what the
  phone maker's Android does to background apps.
- **No Dexcom Share.** Readings are made up and go only to the virtual phone. Every command names the
  virtual phone, so a real phone plugged into the PC is never touched.
- **Vibration.** There is no motor, and nothing was checked about it.
- The owner's own settings and alert list. `install` gives a fresh app with default settings.

## How Claude uses it

Run it after `build-release.sh` and before asking the owner for the phone check, when a change touches
falling fast or the shared ramp. It is optional and not a release step.

```bash
tools/fork/emulator.sh start     # about 30 seconds
tools/fork/emulator.sh install   # fresh install of the newest xdrip-fork-*.apk in releases/ (or name one)
tools/fork/emulator.sh prefs dex_collection_method:string:NSEmulator falling_alert:boolean:true \
    other_alerts_override_silent:boolean:true fork_ascending_bg_fall_alert:boolean:true
tools/fork/emulator.sh falling   # four readings that drop fast enough to alert; says whether it fired
tools/fork/emulator.sh watch 400 # Android's alarm volume, printed each time it changes
tools/fork/emulator.sh log       # the app's own alarm lines
tools/fork/emulator.sh stop
```

- Add `fork_delay_ascending_1min:boolean:true` to `prefs` for the **Delay only 1 minute** run.
- Leave out `fork_ascending_bg_fall_alert:boolean:true` for the **switch off** run.
- Run `install` before every run. `stop` and `start` alone keep the old readings and settings.
- A new PC needs `tools/fork/emulator.sh setup` once, and the owner's one-time `kvm` command
  (`sudo usermod -aG kvm $USER` in an Ubuntu window). Without `kvm` the virtual phone is too slow to use.

The lines to read in `log`: `bg_fall_alert ascending minute N volume V` (the fork's ramp step),
`playFile: called` (sound started), `before playing volumeBeforeAlert A volumeForThisAlert B` (the alarm
volume before, and the one the app is about to set).

How it works, for the next session:

- **Readings** go in through xDrip's own `NS_EMULATOR` broadcast, with the data source set to `NSEmulator`.
  Readings can be back-dated, so a 15-minute drop takes seconds to feed.
- xDrip's own rules that look like bugs but are not: alerts are checked **at most once every 10 seconds**;
  a reading **within 4 minutes** of one the app already has is dropped; falling fast needs **four readings,
  the oldest under 26 minutes old**. `falling` allows for all three and fails with a message if a reading
  is dropped or the alert does not fire.
- **Settings** are written straight into the app's settings file and read back (the virtual phone allows
  that; a real phone does not). The settings screens are not exercised. The low and high alerts live in the
  app's database, not in that file, so they are not covered yet.

## What the runs showed (2026-12-07, `fork-2026.12.05-2`)

Falling fast, forced with readings 220, 190, 160, 130 mg/dl five minutes apart. The phone's alarm volume was
step 6 of 7 before each run.

| Settings | Minute 0 | 1 | 2 | 3 | 4 | 5 | Matches |
|---|---|---|---|---|---|---|---|
| Falling fast **Ascending volume** on, stock 3-minute delay | no sound | no sound | no sound | step 2 | step 4 | step 7 (also at minute 6) | Story 2.1 |
| The same, plus **Delay only 1 minute** | no sound | step 2 | step 4 | step 7 | step 7 | not watched | Story 5.1 |
| **Ascending volume** off | one sound at the phone's own volume (step 6; step 3 when the phone was set to 3) | no replay in the 150 seconds watched | | | | | Official xDrip |

- Each replay came 60 seconds after the last, and the alarm volume went back to step 6 about 3 seconds
  after each sound started.
- The "Delay only 1 minute" row was also read from Android itself (`watch`): 2, 4, 7, 7, back to 6 between.
  The other two rows rest on the app's log.
- **Something the unit tests do not show:** the ramp's 33% and 67% are rounded down to whole steps. On 7
  steps that is step 2 (29%) and step 4 (57%). This is official xDrip's own rounding, the same one its
  Ascending glucose alerts use; the fork did not add it. Full volume is step 7.

## Not done yet

- **Low and high alerts** (the ones "Delay only 1 minute" was made for) and **missed reading**. They need an
  alert list in the app's database or taps on the screen. Listed in `deferred-work.md`.
- **Seeing or hearing it.** The virtual phone could open as a window on the owner's PC, with sound. It stays
  hidden and silent, so an alarm never plays on the PC by surprise: the owner does not need to see it
  (their choice, 2026-12-07, D22).
- It is **not** part of the release steps. A release is still: full tests, review, then the owner's checklist.
