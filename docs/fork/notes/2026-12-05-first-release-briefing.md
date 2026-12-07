# First release briefing (2026-12-05), saved for review

**Archived 2026-12-06:** the owner's phone now runs `fork-2026.12.05`; every item below is done or tracked in
`docs/fork/STATUS.md`. Kept for history only.

Saved at the owner's request ("Please save the items in your latest message for further review").
**Update, same day:** don't install `fork-2026.11.30` mentioned below; install
[`fork-2026.11.30-2`](https://github.com/jmb496/xDrip/releases/tag/fork-2026.11.30-2) instead, which fixes what
BMAD's code review found (DECISIONS.md D12). Everything else below still applies.

This is the message Claude sent after publishing the first fork release, unchanged except for headings.
Each open item is tracked as a ticket; see `docs/fork/STATUS.md`. The owner also said the wording made
them unsure how xDrip's alerts and snoozes work; that is epic 4 (an alerts guide), next up.

---

Your fork's first release is ready to install: https://github.com/jmb496/xDrip/releases/tag/fork-2026.11.30

All 1,387 tests pass: upstream's 1,363 plus 24 for the new alerts. A separate review of the new code found
one real bug and a few smaller problems. All are fixed and covered by tests, and the full suite was rerun
before building the release.

## What's in it

- **Missed reading Alert → Ascending volume:** it vibrates first, then gets louder every minute, the same
  way your glucose alerts do. It only works with "Reraise alerts before snooze time" on, every 120 seconds
  or less (60 is best). Otherwise the alert plays exactly as it does today.
- **Other Alerts → BG falling fast → Ascending volume:** it repeats every minute and gets louder until the
  drop ends or you swipe it away. After a swipe it stays quiet until the next separate drop, as it does
  today.
- **One addition you didn't ask for:** falling fast won't make a sound while a high or low alarm is already
  going off, so it can't cut that alarm off.
- **Both switches are off** until you turn them on. With them off, the app behaves exactly like official
  xDrip.

## Your steps (tickets 1.7, 2.2, 1.8)

1. **Switch over (one time):** your build can't install over official xDrip, so you save settings,
   uninstall, install the fork, and load settings. Your glucose alerts carry over; past readings don't, but
   the follower downloads recent ones again. Step-by-step instructions are in the release notes and in
   `docs/fork/README.md`. Keep Dexcom Follow running while you do it.
2. **Run the phone checklist:** about 15 minutes, `docs/fork/PHONE-TEST-CHECKLIST.md`. Then tell Claude
   "checklist passed" or what went wrong. The falling-fast part can only be checked during a real drop, so
   just watch it the next time it fires.
3. **Back up the signing key:** copy the folder `~/.xdrip-signing/` (in Windows Explorer:
   `\\wsl.localhost\Ubuntu\home`, the one folder inside it, then `.xdrip-signing`) to a USB stick or private cloud folder. If it's
   lost, every future update means repeating step 1.

## Two questions about how the app behaves (tickets 2.4 and 1.9)

- **Falling fast and the delay setting (Q2):** if "Delay Ascending Volume" is on (the default), falling fast
  vibrates for 3 minutes before making any sound. A drop often clears within about 5 minutes, so it might
  never get loud. Today's falling fast alert sounds right away at normal volume. Should falling fast skip
  the delay, starting at 33% and reaching full volume by minute 4? Right now it follows the same setting as
  your glucose alerts, since you asked for it to work the same way.
- **Which upstream updates to follow (Q1):** "Nightly" builds come out every few days and the maintainers
  run them daily. The "Latest" releases are rarer; the last one was Oct 23. Nightlies get fixes like the
  "time since last reading" one within days. Defaulted to nightlies, merged at most once a week.

## What happens from now on

- **Update notices:** a daily check on GitHub opens an issue on your fork when upstream publishes a new
  release, so you'll get a GitHub notification. Then say "run fork maintenance" and Claude merges, tests,
  builds and publishes.
- **Records:** every task, decision and change to upstream code is written down in the project, so a new
  session can pick up where this one left off.
- **Working copy:** (superseded the same day) the project now lives in `D:\CodeProjects\xdrip`; builds run
  from a hidden Linux-side copy for speed (DECISIONS.md D10).

**Optional (ticket 1.10):** if you run `sudo usermod -aG kvm $USER` once (type `! sudo usermod -aG kvm $USER`
in Claude Code), Claude can test alarm changes on a virtual phone on your PC. That would cover the
falling-fast case, which can't be safely triggered on her real data.
