# Decisions and open questions

Newest first. "Owner" = the person using the app; anything marked *Owner decision* came from them.
Technical decisions were made by Claude under the working agreement in `CLAUDE.md`.

## Open questions for the owner

| # | Question | Default used until answered |
|---|---|---|
| Q1 | **Release channel:** sync the fork to every upstream *Nightly* (the maintainers run these daily, and fixes such as the notification "time since" arrive within days), or only to releases upstream marks *Latest* (rarer: the last one was 2026.10.23, with seven nightlies since)? | Nightly, starting from 2026.11.30, at most once a week |

## Decisions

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
ends when the condition clears (readings resume / drop ends), when the user dismisses the alert, or
after 30 minutes with no sounding. The next episode starts quiet again, which matches what glucose
alerts do after a snooze.

### D3: Ascending applies only when the alert repeats at least every 5 minutes (2026-12-05)
The glucose ramp reaches full volume at minute 5. The missed reading alert repeats every 20 minutes
unless "re-raise" is on; ramping it would make the first sounding vibrate-only and leave the owner
without sound for 20 minutes. So when re-raise is off or slower than 300 s, the switch has no effect
and the alert plays exactly as stock (safety rule 2). The setting's label says so.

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
