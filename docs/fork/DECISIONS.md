# Decisions and open questions

Newest first. "Owner" = the person using the app; anything marked *Owner decision* came from them.
Technical decisions were made by Claude under the working agreement in `CLAUDE.md`.

## Open questions for the owner

Nothing is blocked. Q1, Q2 and Q3 were answered on 2026-12-06 (D17). Three optional questions are open;
Claude's recommendation stands until the owner says otherwise, and no ticket waits on them.

- **Q4 (D20, asked 2026-12-06).** Should the note at the top of the GitHub front page also say that the
  download link and QR code just below it are official xDrip's, not the fork's? Recommended: leave the
  wording as approved.
- **Q5 (D21, asked 2026-12-07).** The working pages (`CLAUDE.md`, `MAINTENANCE.md`, `STATUS.md`, this page,
  the ticket files, the build scripts) still name the project, build, key and backup folders. Move those
  names into a private file that is not uploaded? Recommended: leave them; the key and its password are
  never in the repository.
- **Q6 (D22, asked 2026-12-07).** Should the virtual phone open as a window on the PC, with sound, so the
  owner can watch and hear a test alarm? It runs hidden and silent now. Recommended: leave it hidden; it is
  Claude's check, and the phone checklist is where the owner hears the alarms.

## Decisions

### D22: A virtual phone is Claude's extra alarm check, never a replacement for the owner's (2026-12-07)
The owner ran the one-time `kvm` command (story 1.10), so an Android emulator now runs on the build PC.

- **What it is for.** Claude installs the released APK on a virtual Android 14 phone, feeds it made-up
  readings through xDrip's own `NS_EMULATOR` input and reads the alarm volume during each sounding, from the
  app's log and from Android itself. So far it covers falling fast only. Runs on `fork-2026.12.05-2`: the
  ramp, the "Delay only 1 minute" ramp and the switch-off case all matched the unit tests. Details and
  limits: `docs/fork/EMULATOR.md`.
- **What it is not.** Nobody hears it, it has no vibration, no Dexcom and none of the owner's settings. So
  it does not replace `PHONE-TEST-CHECKLIST.md`, does not move any ticket that waits on the owner to done,
  and is not a release step. Making it one would be a later story.
- **The ticket said "ramps up audibly".** That was not met as written, by choice: the virtual phone runs
  without sound so that an alarm never plays on the owner's PC by surprise. Accepted instead: Android's own
  alarm volume, read from the virtual phone, rose step 2, 4, 7 (of 7) minute by minute and went back
  after each sound. Opening it as a window with sound is the owner's choice (Q6, optional).
- **Something the unit tests do not show.** The ramp's 33% and 67% are rounded down to whole volume steps:
  on a 7-step alarm volume that is step 2 (29%) and step 4 (57%). This is official xDrip's own rounding
  (`AlertPlayer.adjustCurrentVolumeForAlert`), the same one its Ascending glucose alerts use; the fork did
  not add it and does not change it. With the fork switch off, falling fast plays once at the phone's own
  alarm volume, as official xDrip does.
- **Safety.** No app code changed. Every command of `tools/fork/emulator.sh` names the virtual phone and
  refuses anything else, so a real phone plugged into the PC is never touched. The review found that the
  first version did not do this: its "fresh install" step would have uninstalled xDrip from a real phone
  connected to the PC. Fixed before anything was committed; no real phone was connected.
- **Not covered yet.** Low and high alerts and missed reading (they need an alert list in the app's
  database or screen taps). Recorded in `deferred-work.md`.
- **Review.** BMAD code review, four reviewers, 63 raw findings, 27 after merging duplicates: one
  high (the real-phone risk above), the rest medium or low, all in the new script or the write-up. Fixed:
  the script now reports what really happened (dropped readings, an alert that did not fire, settings read
  back), skips withdrawn builds, and `setup` no longer stops half way. Details in the plan's Review Triage Log.

### D21: Public pages: no PC folders in the READMEs, the PC's user name nowhere (2026-12-07, *Owner decision*)
The review of D20 noted that the fork README, now linked from the GitHub front page, showed where things are
kept on the owner's PC. Owner: "probably don't want to mention things on my pc in the readme".

- **How Claude read it.** The two pages written for visitors, `docs/fork/README.md` and the note at the top
  of the root `README.md`, name no folder on the owner's PC. Beyond the owner's words, Claude also removed
  the PC's user name from every file, because nothing needs it.
- **Removed from `docs/fork/README.md`:** the sentence about the local `releases/` copy, the signing key
  folder (its Windows path contained the PC's user name), the backup folder and the pointers to where they
  are listed. The page now says a private key is kept on the build PC outside the project with a backup kept
  separately, and that Claude can say where. The advice to keep a copy outside the PC is unchanged.
- **User name removed from:** `STATUS.md` and the emulator ticket (the command now uses `$USER`), the archived
  first-release briefing in `docs/fork/notes/`, and one old review file. `MAINTENANCE.md` Task 5 tells the
  owner how to reach the key folder in Windows Explorer without the name.
- **Still there (Claude, technical).** `CLAUDE.md`, `MAINTENANCE.md`, `STATUS.md`, this file, `docs/fork/notes/`,
  the scripts in `tools/fork/` and the ticket tree still name the project, build, key and backup folders,
  because every Claude session needs them to build, sign and check the key backup. They are in the same public
  repository, and the fork README links to several of them. No file contains the key or its password (INV-6).
  Older versions of the changed pages, with the paths and the user name, stay in the repository's history;
  rewriting history was not done (it would break the release tags and the installed build's link to its
  commit). **Open for the owner:** whether to move those folder names into a private file that is not
  uploaded. Claude recommends leaving them: they are ordinary folder names, and the key itself is never there.
- **Rule from now on.** No folder of the owner's PC in the two visitor pages or in release notes; the PC's
  user name in no tracked file. `tools/fork/check-public-pages.sh` checks this (and that the front-page note
  is still on line 1); `sync-upstream.sh` runs it, and it must pass at workflow step 5.
- **Review.** BMAD code review, four reviewers, 32 raw findings, none high. The main one: the first version
  only cleaned the README while the user name and the full key path stayed one click away; fixed as above.

### D20: A note at the top of the GitHub front page says what the fork changes (2026-12-06, *Owner decision*)
The owner asked: "Should we add something to the top of the github page to indicate the changes in the fork
for anyone wondering what's different?" Claude recommended yes and showed the wording; owner: "yes that's good".

- **Before.** The front page was upstream's README unchanged: nothing said this is a fork, the download link
  near the top goes to official xDrip, and the About line read "Nightscout version of xDrip+".
- **Now.** A short quoted note sits above upstream's README text: personal fork, the three optional switches
  (all off by default), a link to `docs/fork/README.md` and to the Releases page, and "not supported by the
  xDrip team; most people should use official xDrip". The About line reads "Personal fork of xDrip+ with
  extra ascending-volume alert options" and links to `docs/fork/README.md`.
- **Wording.** Exactly what the owner approved. It is a summary: the conditions for "Delay only 1 minute"
  (Ascending profile, "Delay Ascending Volume" on) and its effect on the fork's missed reading and falling
  fast ramps are in `docs/fork/README.md`, which the note links to. Any later change to the note's wording is
  shown to the owner first.
- **Technical (Claude).** This is the first fork edit to upstream's `README.md`. It is more than one line, so
  it is an accepted exception to the one-line hook rule (INV-3), listed in `FORK-CHANGES.md`: it only adds
  lines above upstream's first line. Upstream's own text and links below it are left as they are. The note
  lists the fork's features, so it must be updated whenever a feature is added, removed, renamed or changed
  in what it does or its default (CLAUDE.md workflow step 5; MAINTENANCE.md Task 2). `tools/fork/sync-upstream.sh`
  reports whether the note is still on line 1 after a merge. No app change, so no new build.
- **Considered and not chosen.** GitHub shows a `.github/README.md` in preference to the root one, so a
  fork-only file there would leave upstream's `README.md` untouched. Then the front page would show only the
  fork's page and hide official xDrip's description of the app; the owner approved a note *above* that text.
  Upstream rarely changes the top of its README, so the conflict risk of adding lines above it is small. If
  it ever becomes a nuisance, switch to `.github/README.md` (ask the owner: the page would look different).
- **Review.** BMAD code review, four reviewers, 32 raw findings: none high. The main one: Claude had added a
  clause to the approved wording, with a wrong reason; removed. Left open for the owner: whether the note
  should also say that the download link and QR code just below it are official xDrip's (Claude recommends
  leaving the wording as approved). Noted for later: the linked fork README names folder locations on the
  owner's PC (no key material; public since 2026-12-05).

### D19: "Delay only 1 minute" switch for the Ascending profile (2026-12-06, *Owner decision*)
After testing the fork the owner asked for the Low/High alert to make sound sooner: "changes at 1 minute
intervals starting at 1 minute instead of 3 but otherwise the same". Claude also assessed a 30-second
version (it needs a new timer, so more risk; not chosen) and recommended the 1-minute version. Owner:
"Please proceed with this recommendation."
- **What it does.** A new switch, **Delay only 1 minute**, under "Delay Ascending Volume" (Glucose Alerts
  Settings → Ascending Volume settings), off by default. With both on, an Ascending alert vibrates at
  minute 0, then plays 33 % at minute 1, 67 % at 2 and full volume from 3. Official xDrip plays those same
  steps at minutes 3, 4 and 5.
- **Missed reading and falling fast follow it** when their fork "Ascending volume" switch is on, as D1
  ("work the same way") and D17 (falling fast keeps the glucose alerts' quiet start) already say. With
  "Vibrate on alert" off they start at 33 %, never silent (D12 F2). They follow it whatever the glucose
  alerts' volume profile is, as they already follow "Delay Ascending Volume".
- **The low/high alert itself is never quieter than official xDrip, by construction.** The code takes the
  larger of official xDrip's volume and the new ramp, so the switch can only raise that alert's volume. A
  test checks every minute against official xDrip's volume for every mix of settings and profile.
- **Other alerts in the same moment follow official xDrip's priority rule, and that now starts at minute
  1.** In the moment the low/high alarm is making sound, another alert may be skipped or play at a
  different volume. Official xDrip already does exactly this from minute 3 (and from minute 0 with "Delay
  Ascending Volume" off); with the switch on it can happen at minutes 1 and 2 as well, because the alarm
  makes sound there where it only vibrated before. A skipped sounding is dropped, not put off: nothing
  retries it. In the code (a low/high sounding takes the sound lock, `AlertPlayer.activeTag`, in
  `playFile`):
  - *A lower-ranked alert while the low/high tone is playing.* `playFile` Case 1 (AlertPlayer.java:336-339)
    drops its sound and `JoH.vibrateInternal` (JoH.java:1661-1668) drops its vibration. So an alert that
    sounds once (official falling fast or rising fast, a reminder) or seldom (forecasted low) is not heard
    or felt at all in that sounding. Its notification still shows.
  - *A lower-ranked alert while the low/high tone is still loading.* Case 1 needs `isPlaying()`, which is
    false until the tone has been prepared. `JoH.vibrateInternal` still drops the other alert's vibration
    (the lock is held). Then `playFile` Case 2 (AlertPlayer.java:342-348) stops the loading low/high tone,
    cancels the low/high alarm's vibration, and plays the other alert's sound at its normal volume.
  - *A higher-ranked alert* (official missed reading; persistent high over a high alarm) takes over through
    Case 2. When it uses the same stream (it overrides silent mode, so the alarm stream) and the low/high
    tone has been prepared, it reads the alarm volume as the low/high alarm has set it, 33 % or 67 %, and
    raises that to its own minimum (AlertPlayer.java:793-799; 60 % for those two).
  - *The fork's own ramps.* A ramping falling fast replay is fully quiet, no sound and no vibration (D8,
    D12 F1). A ramping missed reading plays at official xDrip's normal volume ("A quiet ramp step" below).

  Example, the fork's ramping falling fast already at full volume when a low starts and the two sound in
  the same moment: the phone goes from full volume to the low alarm's 33 % at minute 1 and 67 % at minute
  2, and is back at full at minute 3. With the switch off the same dip comes at minutes 3 and 4, and full
  returns at minute 5. Decision: keep official xDrip's priority rule (D8). Nothing is added that ties the
  low/high alarm's volume to another alert. Tests cover it through the real player.
- **The owner's setup: official falling fast in the same pass as the low alarm's minute 1 or 2.** Official
  falling fast (the fork's ramp off) sounds once per drop and is checked in the same pass, right after the
  glucose alert (Notifications.java:337-338: `FileBasedNotifications`, then `BgReading.checkForDropAllert`).
  The pass runs on the Notifications service's own thread (`onHandleIntent`, Notifications.java:134). The
  low alarm's tone is created on the main thread (`MediaPlayerCreaterHelper`, AlertPlayer.java:56-104), so
  the callback that starts it runs there, while the pass goes on to falling fast's check, which first
  reads the last readings from the database (BgReading.java:2071). Either can come first. With the switch
  on there are therefore two possible outcomes, and neither is the rule:
  - *(a) The tone is still loading* (the "still loading" case above). Falling fast's sound plays at its
    normal volume, the low alarm's 33 % or 67 % tone is not heard that minute, and there is no vibration
    in that sounding (falling fast's is dropped, the low alarm's is cancelled). The low alarm sounds again
    a minute later.
  - *(b) The tone is already playing* (the "playing" case above). The low alarm's 33 % or 67 % tone and
    its vibration go on. Falling fast is not heard or felt for that drop; its notification still shows.

  With the switch off at minutes 1 and 2 the low alarm only vibrates and holds no lock: falling fast
  sounds at its normal volume and the phone vibrates. The same two outcomes exist from minute 3 today; it
  is upstream's rule. Two tests pin outcome (a) and its switch-off twin through the real player. Outcome
  (b) is the "while the tone is playing" case, already tested for the fork's ramping falling fast (there
  the fork's own check drops the sounding; upstream's Case 1 for an official alert is upstream's code).
- **A quiet ramp step never replaces another alert's sound** (decision; found by the follow-up review of
  this change). When the fork's missed reading or falling fast ramp sounds while another alert holds the
  sound lock (`AlertPlayer.activeTag`), and its ramp step is below the volume official xDrip would use in
  that moment, it plays at official xDrip's volume. Why: official xDrip stops the other sound for it, so a
  quiet step would have taken the place of, say, a low alarm at full volume. This was already possible at
  ramp minutes 3 and 4 (minutes 0 to 3 with "Delay Ascending Volume" off) since the ramp was added (D1);
  the new switch would have moved it to minutes 1 and 2. Fixed here. Safe direction: louder, and never
  below official xDrip's volume.
  - *Which volume.* Official xDrip's for that moment: the alarm volume as the sounding alarm has set it
    (its own 33 %, 67 % or 100 %), raised to the alert's minimum (60 % for missed reading), as described
    for the official alert above. It is not the owner's own alarm volume.
  - *Which steps.* Any audible step below that volume: 33 % and 67 %, the 50 % and 83 % steps with "Delay
    Ascending Volume" off, and the 70 % limit of "Ascend to medium". With "Ascend to medium" on, an
    overlapping sounding can therefore exceed 70 %, as official xDrip's would.
  - *One order only.* The other alert's sound first, the ramp second. A quiet ramp tone of missed reading
    that is already playing still holds the speaker against a later lower-ranked alert. That is official
    xDrip's rule for missed reading; before the ramp it held the speaker at normal volume.
  - *Unchanged.* A vibrate-only step still plays nothing and leaves the other alarm's lock alone (D9);
    falling fast under a higher-ranked sound is still fully quiet (D8; that check comes first); the
    alert's own earlier tone still playing does not count; unless another alert holds the sound lock the
    ramp is as before.
  - *Known gap, left as is.* The lock can have been cleared by a soundless notification of a third alert
    while the first alarm's tone still plays (AlertPlayer.java:806 and 810, upstream's code). The rule
    then does not see the tone, and the step plays at its ramp volume, as before this change. It needs
    three alerts in the same few seconds. Recorded in `deferred-work.md`.

  It writes one debug line (tag `AscendingOtherAlerts`). Tests: the rule itself and one through the real
  player.
- **Where the hook sits.** One line in the glucose volume code, before official xDrip's own limits, so
  "Ascend to medium" and the Medium profile still stop at 70 %. The High, Medium, Vibrate only and Silent
  profiles are unchanged, with one exception that is official xDrip's own: for its old built-in low alert
  (internal id `LOW_ALERT_55`, found only on old installs and imported databases) official xDrip treats
  the Vibrate only profile as Ascending. The switch follows the profile official xDrip applies, so with
  the switch on that one alert makes sound from minute 1 under Vibrate only too (official xDrip: from
  minute 3). Kept: it is louder and sooner, never quieter. The owner's alerts are not that alert.
- **The watch app is not changed.** The watch app (`wear` module) has its own copy of the ramp. Alerts
  played by the watch app itself keep the 3-minute delay.
- **A trace when it acts.** When the switch raises the ramp value of a low/high sounding it writes one
  debug log line: the minute, official xDrip's ramp value and the raised one. That is the value the switch
  asked for, before official xDrip's "Ascend to medium", silent-mode and phone-call rules, so it is not
  always the volume that was played. To see it: Settings → Less common settings → Extra Logging Settings →
  Extra tags for logging → add `AscendingShortDelay:d`. The lines then appear as low-priority entries in
  the event log (main menu → View Events Log), so "the switch did nothing" can be checked there.
- **Needs "Delay Ascending Volume" on.** With that off, sound already starts at once and the new switch
  does nothing; the screen greys it out.
- **Nothing else changes.** No new timer or wake-up; repeats, snooze, swipe and vibration are as before. An
  alert that returns after a snooze starts its ramp over (vibrate first), as official xDrip does.
- **Left as official xDrip's text:** the "Delay Ascending Volume" description still says it delays the
  sound "by 3 minutes". With the new switch on that is not true at any minute; the new switch's own
  description, directly below it, gives the 1 minute. **Test alert** still says the alert "will start
  silent"; that stays true, because Test alert plays only the first, vibrate-only step.
- **Risk: high**, because this is the first fork change to the Low/High alarm volume. The owner runs the
  new phone checklist section before relying on it.

### D18: The owner's settings stay out of the project; section 8 of the guide describes them (2026-12-06)
The owner shared their settings export (story 4.2). It holds their Dexcom Share login, password and sync
key, and the repo is public, so the file is never copied into the project and the guide never names the
account, the password, the key or the child. Reviewers got a redacted copy outside the project.
Section 8 of `ALERTS-GUIDE.md` describes what those settings do, checked against the code. Nothing was changed
on the phone or in the app. The review found four places where the first draft could have made the owner
expect an alarm that wouldn't sound (Smart Snoozing during a low; a high that drifts down stays quiet; falling
fast lost during a call; missed reading gives up after 6 hours). All are fixed and called out in the guide.

### D17: Owner answers Q1, Q2, Q3 (2026-12-06, *Owner decision*)
Owner's words: "1) A is ok. 2) A. 3) no. maybe at some point in the future if I'm confident they want AI
driven bug reports".
- **Q2 → keep the delay.** Falling fast with Ascending volume follows the glucose alerts' "Delay Ascending
  Volume" setting: vibrate for minutes 0–2, 33 % at 3, 67 % at 4, full from 5 (D1 as built). No code change;
  story 2.4 done.
- **Q1 → nightlies, at most weekly.** D7's default becomes the decision; the watcher's `CHANNEL: nightly`
  stays. Story 1.9 done.
- **Q3 → do not report upstream.** The UiBasedCollector high-mmol bug found in D16 is not posted under the
  owner's account. Story 3.2 dropped; the finding stays in `deferred-work.md`. Revisit only if the owner
  later says upstream welcomes AI-driven bug reports. Never post to upstream without asking.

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
*Confirmed by the owner 2026-12-06 (D17).*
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
