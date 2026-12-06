# Decisions and open questions

Newest first. "Owner" = the person using the app; anything marked *Owner decision* came from them.
Technical decisions were made by Claude under the working agreement in `CLAUDE.md`.

## Open questions for the owner

| # | Question | Default used until answered |
|---|---|---|
| Q3 | **Report an upstream bug?** The official xDrip's companion-app reader (not used by your Dexcom Share setup) can ignore very high mmol readings. Claude recommends opening an issue on the official xDrip GitHub under your account. OK to post? | Not posted |
| Q2 | **Falling fast and the 3-minute delay:** a drop is usually detected on one reading and clears at the next, 5 minutes later. With "Delay Ascending Volume" on (the default), a falling fast alert vibrates for 3 minutes, then sounds at 33% and 67%, and may clear before reaching full volume. Stock xDrip plays it once at normal volume straight away. Should falling fast skip the delay (sound at 33% immediately, full by minute 4) even when the glucose alerts use it? | Follows the glucose alerts' setting (what was asked: "work the same way") |
| Q1 | **Release channel:** sync the fork to every upstream *Nightly* (the maintainers run these daily, and fixes such as the notification "time since" arrive within days), or only to releases upstream marks *Latest* (rarer: the last one was 2026.10.23, with seven nightlies since)? | Nightly, starting from 2026.11.30, at most once a week |

## Decisions

### D16: Upstream syncs get a BMAD code review too; findings on the 2026.12.05 sync (2026-12-06)
The 3.1 sync was first released without a review because no fork code changed. The owner asked whether
BMAD reviews were done, and an upstream merge does change alarm-adjacent code, so every sync now gets a
thorough `bmad-code-review` of the merged diff before release (MAINTENANCE.md Task 1). Review of
`fork-2026.12.05`: nothing makes an alarm quieter or later. Two upstream changes had no test, so the fork
now guards them with fork-only tests (`XdripNotificationTimeTest`, `SnoozeActivityIndefiniteConfirmTest`).
The phone checklist says compact persistent notifications never show the time. One real upstream defect
is outside the owner's setup: `UiBasedCollector` (companion-app collector, not used with Dexcom Share)
can drop an unlabelled mmol reading of 29 or more. Not patched in the fork (multi-line upstream logic,
INV-3); recommended to report upstream, which needs the owner's OK to post (Q3). Upstream test-only and
translation issues rejected; two pre-existing xDrip Sync gaps deferred
(`_bmad-output/initiative-xdrip-fork/deferred-work.md`). The tests change no app code, so
`fork-2026.12.05` stays the release.

### D15: Sync to upstream nightly 2026.12.05 now, ahead of the weekly limit (2026-12-06, *Owner request*)
Upstream's `2026.12.05` nightly contains the "time since last reading" fix (#4884, discussion #4880). The
owner asked for it, so story 3.1 syncs to it now, five days after the last sync, instead of waiting out D7's
"at most once a week". No file with a FORK hook changed upstream between the two tags.

### D14: Each other alert's swipe must act only on that alert when a fork switch is on (2026-12-05)
The alerts-guide review (story 4.1) found that the shared swipe action listed in D9 as "rare" is not rare
with the falling fast ramp on: falling fast re-posts its notification every minute, so the shared swipe
carries "falling fast" most of the time. Swiping a forecasted low (likely during a fast drop) then stops the
falling fast ramp, possibly before it ever made a sound, which is quieter than stock (safety rule 2); and a
missed reading swipe may not snooze missed reading. Fix in story 2.6. Until it ships, the owner keeps the
falling fast "Ascending volume" switch off.

Outcome (story 2.6): with either fork "Ascending volume" switch on, each other alert gets its own swipe
action (its own PendingIntent request code, from `AscendingOtherAlerts.deleteRequestCode`), so a swipe carries
the swiped alert's own type and raise time and acts only on that alert: swiping a forecasted low, persistent
high, rising fast or missed reading leaves the falling fast ramp running, a missed reading swipe gets its
stock snooze, and a falling fast swipe no longer snoozes missed reading. "Clear all" now gives each alert the
handling it gets when swiped alone. With both switches off the swipe action is upstream's shared one
(request code 0), unchanged. Notifications already on screen when a switch is turned on keep the shared
swipe action and behave as stock until they are posted again; each re-post gets its own swipe action.
One modified upstream line in `Notifications.OtherAlert`, listed in FORK-CHANGES.md.

### D13: Key backup on D:, releases as "Latest" for Obtainium (2026-12-05, *Owner decision* for the key)
Owner: "please put the copy of the signing key in the suggested folder." The keystore and its properties
file (with the password) are copied to `D:\CodeProjects\xdrip-signing-backup\`, outside the project and any
git repo, so the owner's online backup of D: includes them. The owner also plans to update with Obtainium
pointed at the fork repo, so fork releases are now published as GitHub's *Latest* release (Obtainium skips
pre-releases by default), and the release script builds from an annotated fork tag so the app's version
name starts with the release name (for example `fork-2026.11.30-2-2026.12.05`) and Obtainium can match it.
The `fork-2026.11.30-2` APK was rebuilt from the same commit for this; only the version text changed.

### D12: BMAD code review findings on the ramp (2026-12-05)
BMAD's code review (story 2.3, report `_bmad-output/initiative-xdrip-fork/tickets/epic-ascending-other-alerts/tickets/review-2026-12-05-bmad-code-review.md`)
found no high-severity issue and confirmed that with both switches off the app behaves like upstream. It
found four places where Claude's own earlier choices made an alarm quieter than stock in some situation.
Safety rule 2 says that needs the owner's choice, so each is changed to the safe (louder / stock) side:
- **F1 (replaces D8):** falling fast is muted only while a higher-priority sound is actually playing or
  loading (upstream's own priority lock). It no longer stays vibrate-only for the whole time a high/low
  alert is merely active between its soundings; stock would sound there.
- **F2:** when "Vibrate on alert" is off for that alert, the ramp skips its vibrate-only minutes and starts
  at the first audible step (33%), so the alert is never completely silent.
- **F11:** "Ascend to medium" caps the fork ramp only when the glucose alerts' profile is Ascending, exactly
  as upstream applies it, so a forgotten setting can't cap it at 70%.
- **F12:** the 30-minute idle reset applies to falling fast only. Missed reading has real end events
  (readings resume, swipe, snooze-all), so a long delayed wake-up (reboot, deep Doze) continues loud.
Also fixed (story 2.5): backward clock jumps (F3), endless overdue wake-ups while readings are unclear (F15),
missing tests (F4–F10, F18), one-line hook rule (F17), checkbox greying (F16), docs (F13, F14).

### D11: BMAD ticket tree is the source of truth for work status (2026-12-05, owner request)
Owner: "I also need some way to track project status, what we've accomplished and future todos so that
we can resume on clear context without losing anything", and asked whether BMAD had been used for stories,
testing and validation. Honest answer recorded: until now BMAD was installed and used only for one plan
file; stories, review and validation were done by Claude without BMAD's workflows. From now on all work
lives in BMAD's ticket tree `_bmad-output/initiative-xdrip-fork/` (initiative → epics → stories, status in
plan files, checked with `tickets.py next/status/trace`), every change follows the BMAD workflow in
`CLAUDE.md`, and `docs/fork/STATUS.md` is the owner's plain-language view of the same tree. Work done on
day one was entered as done tickets, and BMAD's own multi-reviewer code review was run over the shipped
ramp change (story 2.3).

### D10: Project lives on D:, builds run in a Linux-side mirror (2026-12-05, owner request; replaces D6's location)
Owner keeps every project in `D:\CodeProjects` and backs that drive up online. The git repo moved to
`D:\CodeProjects\xdrip`. Building on `/mnt/d` is several times slower, so `tools/fork/mirror.sh` copies the
working tree to `~/xdrip-build` (the old `~/xdrip`, push disabled) and `tools/fork/gradle.sh` runs Gradle
there. Release builds check out the exact commit in the mirror and clean it first, which is stricter than
before (INV-5). APKs are saved to `releases/` in the project. The signing key stays in WSL, outside the
project, so it can't be committed.

### D9: Independent review findings (2026-12-05)
A fresh-context review of the diff found these issues. All are fixed. When this was written, the
AlertPlayer audio-lock fix and the dismiss/readings-resume hooks were not reached by any test (BMAD
review F4, F7); story 2.5 added those tests, so all are now covered:
- A stale falling fast replay could wake the phone every second while readings were "unclear". Overdue
  replays now re-check after 60 s (and stop adding wake-ups once 10 minutes overdue, D12 F15).
- A falling fast replay could cut off a low or high alarm whose sound was still loading. Falling fast
  now makes no sound and no vibration while a higher-priority sound is playing or loading (D8, as
  narrowed by D12 F1); that louder alarm is already sounding.
- A vibrate-only ramp step released the audio lock of a glucose alarm that was playing. It no longer does.
- The missed reading ramp switched on with a short snooze even when re-raise was off. Re-raise is now
  required, as the label says.
- With the alert stream muted, the ramp tried to play. It now stays silent like stock.
- A replay landing a few ms early counted as the previous minute. Minutes are now rounded.

Known upstream behaviour, left as is:
- Swiping an alert within 2 s of it appearing is ignored (stock safety feature), so the falling fast
  alert keeps repeating. Swipe again.
- All "other alert" notifications share one dismiss intent. If falling fast and missed reading are both
  on screen, swiping one can act as the other. Rare, because the two conditions almost never overlap. **Not rare
  with the falling fast ramp on (D14); fixed when either fork switch is on (story 2.6). With both switches
  off it stays as upstream.**

### D8: Glucose alarms take priority over falling fast (2026-12-05; narrowed by D12 F1)
While a higher-priority sound (a glucose high/low alarm) is actually playing or still loading, a falling
fast replay makes no sound and no vibration that minute, so it can't interrupt the more important alarm.
The phone is not silent: that louder alarm is sounding.
A glucose alert that is merely active between its own soundings no longer mutes falling fast (D12 F1):
stock xDrip would sound there too.

### D7: Release channel defaults to upstream nightlies, at most weekly (2026-12-05, pending Q1)
The owner wants updates quickly and was already prompted toward nightlies by the official in-app updater.
Weekly at most keeps the phone-test burden reasonable.

### D6: Build location and signing (2026-12-05; location superseded by D10)
Repo in WSL `~/xdrip` (builds from `/mnt/d` are several times slower). Release APKs are built by upstream's
own `assembleProdRelease` (unsigned) then signed with `apksigner` using a fork key in
`~/.xdrip-signing/`, so no upstream Gradle file is edited. Consequence: the fork cannot install over the
official app, so the owner switches once (export settings → uninstall official → install fork → import).
The official in-app update check must be turned **off** in the fork (Settings → xDrip+ Update Settings),
because it would offer official APKs that cannot install over the fork.

### D5: Upstream-change discipline (2026-12-05)
Fork logic in fork-only files; upstream files get single-line `FORK:` hooks listed in `FORK-CHANGES.md`.
Strings in `strings_fork.xml` (English only) so upstream translation updates never conflict.

### D4: Episode tracking for the ramp (2026-12-05)
The ramp is based on time since the alert episode began (as glucose alerts are), not on a count of
soundings, so if Android delays a wake-up the next sounding is **louder**, never quieter. An episode
ends:
- **Missed reading:** when the user swipes it away (re-raise on), or whenever the missed reading check
  finds no alert due: readings resumed, all alerts snoozed ("snooze all"), outside the alert's time
  window, or more than 6 hours without a reading. No idle reset (D12 F12): a sounding delayed by a reboot
  or deep Doze continues at the elapsed-time volume.
- **Falling fast:** when the user swipes it away, or after 30 minutes with no sounding. It survives the
  drop clearing: drops often flicker on and off between readings, and restarting quiet each time would
  keep the alert from ever getting loud.

The next episode starts quiet, as glucose alerts do after a snooze. If the phone's clock moves back, the
episode is shifted back with it, never restarted (D12 F3).

Known and accepted (louder, never quieter): a few paths leave a missed reading episode open, so the next
missed reading alert continues at the elapsed-time volume instead of starting quiet. They are a snooze
from a watch or companion app (`BroadcastService` snoozes the alert directly, with no fork hook); the
missed reading alert switched off, or the sensor stopped while not following (the missed reading check
returns before it reaches the hook); and the fork switch or re-raise turned off (the ramp does not apply,
so nothing records the end).

### D3: Ascending applies only with re-raise on, every 120 s or less (2026-12-05)
The ramp changes every minute. The missed reading alert repeats every 20 minutes unless "re-raise" is
on; ramping it would make the first sounding vibrate-only and leave the owner without sound for 20
minutes. With slow re-raise the first audible sounding would also come later than stock. So when
re-raise is off or slower than 120 s, the switch has no effect and the alert plays exactly as stock
(safety rule 2). The setting's label says so.

### D2: Falling fast repeats while ascending; stops on dismiss or when the drop ends (2026-12-05, *Owner decision*)
Owner: "whichever comes first, but we shouldn't be changing this functionality that already exists,
just the volume profile." So: detection, threshold, notification text and dismiss behaviour are
untouched. A ramp needs repeated soundings, so **only when the new switch is on**, the alert replays
every minute until the drop ends or the owner swipes it away. After a swipe it stays quiet until the
drop ends, exactly as the stock one-shot alert. Switch off = stock behaviour.

### D1: Same ramp as the glucose alerts, separate switch per alert (2026-12-05, *Owner decision*: "work the same way")
Reuses the glucose alerts' formula and their existing "delay 3 minutes" and "ascend to medium"
settings. Each alert gets its own "Ascending volume" switch (off by default) so the owner can turn it on
per alert and the glucose alerts' profile setting is not changed. Global profiles *Silent* and
*Vibrate only* still silence these alerts as before.

Ramp (delay on, the default): vibrate only for minutes 0–2, 33 % at minute 3, 67 % at 4, full from 5.
Delay off: 33 % at minute 0, 50 %, 67 %, 83 %, full from minute 4.
