# xDrip fork (jmb496/xDrip)

A personal fork of [xDrip+](https://github.com/NightscoutFoundation/xDrip) that stays as close to
upstream as possible and adds a few alarm features. With every fork feature switched off it behaves like
the official app.

Downloads: https://github.com/jmb496/xDrip/releases (fork releases are tagged `fork-<upstream-tag>`).
The same APKs are also saved in `D:\CodeProjects\xdrip\releases\`.

## Where to look

| You want to know | Open |
|---|---|
| What's done, what's waiting on you, what's next | `docs/fork/STATUS.md` |
| Every piece of work as BMAD tickets (epics, stories, test plans) | `_bmad-output/initiative-xdrip-fork/` |
| Why something works the way it does, and open questions for you | `docs/fork/DECISIONS.md` |
| The phone test you run after alarm changes | `docs/fork/PHONE-TEST-CHECKLIST.md` |
| Recurring upkeep and its history | `docs/fork/MAINTENANCE.md` |

## Fork features

| Feature | Where to switch it on | Default |
|---|---|---|
| **Ascending volume: missed reading alert.** Gets louder each minute like the glucose alerts' "Ascending" profile. Needs "Reraise alerts before snooze time" on, every 120 s or less (60 s recommended). | Alarms and Alerts → Missed reading Alert → *Ascending volume* | Off |
| **Ascending volume: falling fast alert.** Repeats every minute and gets louder until the drop ends or you swipe it away. | Alarms and Alerts → Other Alerts → BG falling fast → *Ascending volume* | Off |

Both follow the glucose alerts' "Delay Ascending Volume" setting, and their "Ascend to medium" setting when the glucose alerts' volume profile is Ascending (as upstream applies it).

## Switching from the official app to the fork (one time)

The fork is signed with its own key, so Android won't install it over the official app.
1. Official xDrip: Settings → *Load / Save settings* → **Save all Settings to the settings file**. It is saved to
   `Download/xDrip-export/` and includes your glucose alert definitions. Reading history is not kept;
   the follower downloads recent readings again.
2. Make sure a backup follower, for example Dexcom Follow, is running.
3. Uninstall official xDrip. Install the fork APK from the releases page.
4. Fork: Settings → *Load / Save settings* → **Load all settings from the settings file**. Check that
   readings arrive and your glucose alerts are listed.
5. Settings → *Update settings* → turn **Automatic update check** off.
6. Run the phone checklist: `PHONE-TEST-CHECKLIST.md`.

## Signing key

Every fork build is signed with the key in `~/.xdrip-signing/` on the build PC (in Windows Explorer:
`\\wsl.localhost\Ubuntu\home\jared\.xdrip-signing`). It is deliberately **not** inside the project
folder, so it can never be uploaded to GitHub. **Keep a copy somewhere safe outside the PC** (for example a private cloud folder or a USB stick): `xdrip-fork.jks` and
`keystore.properties`. Without it, future builds can't update the installed app, and you would have to
repeat the switch above.

## More

- How the fork is maintained: `MAINTENANCE.md`
- Why things are the way they are: `DECISIONS.md`
- Exactly what differs from upstream: `FORK-CHANGES.md`
