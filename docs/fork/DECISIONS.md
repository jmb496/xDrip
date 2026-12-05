# Decisions and open questions

Newest first. "Owner" = the person using the app; anything marked *Owner decision* came from them.
Technical decisions were made by Claude under the working agreement in `CLAUDE.md`.

## Open questions for the owner

| # | Question | Default used until answered |
|---|---|---|
| Q2 | **Falling fast and the 3-minute delay:** a drop is usually detected on one reading and clears at the next, 5 minutes later. With "Delay Ascending Volume" on (the default), a falling fast alert vibrates for 3 minutes, then sounds at 33% and 67%, and may clear before reaching full volume. Stock xDrip plays it once at normal volume straight away. Should falling fast skip the delay (sound at 33% immediately, full by minute 4) even when the glucose alerts use it? | Follows the glucose alerts' setting (what was asked: "work the same way") |
| Q1 | **Release channel:** sync the fork to every upstream *Nightly* (the maintainers run these daily, and fixes such as the notification "time since" arrive within days), or only to releases upstream marks *Latest* (rarer: the last one was 2026.10.23, with seven nightlies since)? | Nightly, starting from 2026.11.30, at most once a week |

## Decisions

### D9: Independent review findings (2026-12-05)
A fresh-context review of the diff found these issues. All are fixed and covered by tests:
- A stale falling fast replay could wake the phone every second while readings were "unclear". Overdue
  replays now re-check after 60 s.
- A falling fast replay could cut off a low or high alarm whose sound was still loading. Falling fast
  now vibrates only while a glucose alarm is active (D8).
- A vibrate-only ramp step released the audio lock of a glucose alarm that was playing. It no longer does.
- The missed reading ramp switched on with a short snooze even when re-raise was off. Re-raise is now
  required, as the label says.
- With the alert stream muted, the ramp tried to play. It now stays silent like stock.
- A replay landing a few ms early counted as the previous minute. Minutes are now rounded.

Known upstream behaviour, left as is:
- Swiping an alert within 2 s of it appearing is ignored (stock safety feature), so the falling fast
  alert keeps repeating. Swipe again.
- All "other alert" notifications share one dismiss intent. If falling fast and missed reading are both
  on screen, swiping one can act as the other. Rare, because the two conditions almost never overlap.

### D8: Glucose alarms take priority over falling fast (2026-12-05)
While a glucose (high/low) alarm is sounding or holds the speaker, a falling fast replay vibrates but
plays no sound, so it can't interrupt the more important alarm.

### D7: Release channel defaults to upstream nightlies, at most weekly (2026-12-05, pending Q1)
The owner wants updates quickly and was already prompted toward nightlies by the official in-app updater.
Weekly at most keeps the phone-test burden reasonable.

### D6: Build location and signing (2026-12-05)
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
ends when the user dismisses the alert, after 30 minutes with no sounding, or, for missed reading only,
when readings resume. A falling fast episode survives the drop clearing: drops often flicker on and off
between readings, and restarting quiet each time would keep the alert from ever getting loud. The next
episode starts quiet, as glucose alerts do after a snooze.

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
