---
id: 1
type: story
title: "Ascending alerts can start sounding after one minute"
parent: epic-ascending-short-delay
covers: [E05-REQ-01, E05-REQ-02, E05-REQ-03, E05-REQ-04, E05-REQ-05, E05-REQ-06, E05-REQ-07, E05-REQ-08, E05-REQ-09, E05-REQ-10]
invariants: [INV-1, INV-2, INV-3, INV-4]
context: [docs/fork/FORK-CHANGES.md, docs/fork/ALERTS-GUIDE.md, docs/fork/PHONE-TEST-CHECKLIST.md]
after: ['2.5']
refined: true
hitl: true
risk: high
---

# Ascending alerts can start sounding after one minute

## Description

A new "Delay only 1 minute" switch (off by default) makes Ascending alerts sound at 33% after 1 minute,
67% at 2 and full from 3. The owner's part is the last step: install the build, turn the switch on and
run the new phone checklist section.

## Requirements

Each line is the parent epic's requirement of the same id; the epic holds the wording.

- **E05-REQ-01 — Short delay ramp:** WHILE both delay switches are on, an Ascending glucose alert shall play 0%, 33%, 67%, then 100% from minute 3.
- **E05-REQ-02 — Off means stock:** WHILE "Delay only 1 minute" is off, every alert shall play at the volume upstream computes.
- **E05-REQ-03 — Needs the delay:** WHILE "Delay Ascending Volume" is off, the new switch shall change no alert's volume.
- **E05-REQ-04 — Never quieter:** The volume of every sounding with the new switch on shall be at least upstream's volume for that sounding.
- **E05-REQ-05 — Ascend to medium:** WHILE "Ascend to medium" applies to an alert, its short-delay ramp shall stop at 70%.
- **E05-REQ-06 — Other profiles untouched:** WHILE the glucose volume profile is not Ascending, the new switch shall change no glucose alert's volume.
- **E05-REQ-07 — Other alerts follow:** WHILE a fork "Ascending volume" switch is on, that missed reading or falling fast ramp shall follow E05-REQ-01's steps.
- **E05-REQ-08 — Never silent:** IF "Vibrate on alert" is off for a ramping other alert, THEN its short-delay ramp shall start at 33%.
- **E05-REQ-09 — The switch:** The Ascending Volume settings screen shall show "Delay only 1 minute", off by default, greyed out while "Delay Ascending Volume" is off.
- **E05-REQ-10 — Owner check:** WHEN this build is first installed, the owner shall run the phone checklist section for the 1-minute delay.

## Invariants & Boundaries

- Binding invariants: `INV-1` (switch off means stock), `INV-2` (never quieter or later), `INV-3` (upstream files nearly untouched), `INV-4` (full suite passes)
- Must not change: when an alert repeats, how a snooze or swipe works, vibration, the ramp with "Delay Ascending Volume" off, the Medium, High, Vibrate-only and Silent profiles.
- Must not change: a glucose alert that returns after a snooze starts its ramp again from minute 0 (stock behaviour; the short ramp inherits it).

## Verification

Tests are in `app/src/test/java/com/eveningoutpost/dexdrip/utilitymodels/`. `Player` = `AscendingShortDelayPlayerTest`,
`Rule` = `AscendingShortDelayTest`, `Other` = `AscendingOtherAlertsTest`, `OtherPlayer` = `AscendingOtherAlertsPlayerTest`.

| Case / ID | Input / Condition | Expected Observable Output | Check Method |
| --- | --- | --- | --- |
| E05-REQ-01 | Both delay switches on, Ascending profile, glucose alert at minutes 0, 1, 2, 3, 6 | No sound, then alarm volume 33%, 67%, 100%, 100% | `Player.bothSwitchesOnSoundFromMinuteOneAndFullAtMinuteThree` (real player), `Player.exactVolumesWithTheSwitchOnAndOff`, `Rule.shortRampIsAThirdPerMinuteFromMinuteOne`, `Rule.shortRampIsUpstreamsDelayRampTwoMinutesEarlier`, `Rule.bothSwitchesOnRaiseTheVolumeToTheShortRamp` |
| E05-REQ-01 | The alert's own clock: start, then 60, 120, 180 s later; a tick before the repeat is due; a wake-up 130 s late | No sound, 33%, 67%, 100%; nothing; 67% | `Player.startAlertAndClockTickFollowTheShortRamp`, `Player.lateWakeUpPlaysTheStepForTheElapsedTime` |
| E05-REQ-02 | New switch off, same minutes | Stock: no sound at 0–2, 33% at 3, 67% at 4, 100% from 5 | `Player.switchOffPlaysUpstreamsThreeMinuteDelay` (real player), `Player.startAlertAndClockTickWithTheSwitchOffFollowUpstreamsRamp`, `Rule.switchOffReturnsTheStockVolumeUntouched`, `Rule.theSwitchIsOffUntilTheOwnerTurnsItOn` |
| E05-REQ-03 | New switch on, "Delay Ascending Volume" off, minutes 0–4 | Stock no-delay steps: 33%, 50%, 67%, 83%, 100% | `Player.delayAscendingVolumeOffKeepsUpstreamsNoDelayRamp`, `Rule.delayAscendingVolumeOffMakesTheSwitchDoNothing`, `Other.oneMinuteDelaySwitchDoesNothingWithTheDelayOff` |
| E05-REQ-04 | Every minute -1..10, every mix of delay, "Ascend to medium" and profile | Volume with the switch on is never below the volume with it off | `Player.neverQuieterThanUpstreamInAnyCell`, `Rule.theRuleNeverLowersAVolume`, `Rule.negativeMinutesStayAtOrBelowZero`, `Other.oneMinuteDelayNeverMakesTheForkRampQuieter` |
| E05-REQ-04 | A falling fast replay right after the low alarm's minute-1 sound, and right after its minute-0 vibration | Waits (upstream's priority rule, epic Notes F1); sounds at its ramp volume | `Player.lowAlarmSoundingAtMinuteOneMakesAFallingFastReplayWait`, `Player.lowAlarmVibrateOnlyStepLetsAFallingFastReplaySound` |
| E05-REQ-04 | Official falling fast in the same pass, right after the low alarm's minute 1, switch on and off | Its sound is requested at its normal volume both times (epic Notes) | `Player.officialFallingFastRightAfterTheLowAlarmsMinuteOneSoundsAtItsNormalVolume`, `Player.officialFallingFastRightAfterAVibrateOnlyMinuteOneSoundsAtTheSameVolume` |
| E05-REQ-04 | A quiet missed reading or falling fast ramp step while another alert's sound is active | Plays at official xDrip's volume, not the quiet step; vibrate-only steps and steps at or above that volume unchanged | `Other.quietMissedReadingStepPlaysAtStockVolumeWhileAnotherAlertSounds`, `Other.stepsAtOrAboveStockAndVibrateOnlyStepsAreUnchangedWhileAnotherAlertSounds`, `Other.quietFallingFastStepPlaysAtStockVolumeOverALowerRankedSound`, `OtherPlayer.quietStepThatReplacesTheLowAlarmSoundPlaysAtStockVolume` |
| E05-REQ-05 | Both delay switches and "Ascend to medium" on, minutes 1, 2, 3, 6 | 33%, 67%, 70%, 70% | `Player.ascendToMediumCapsTheShortRampAtSeventyPercent`, `Other.oneMinuteDelayStopsAtMediumWithAscendToMedium` |
| E05-REQ-06 | New switch on, profile High, Medium, Vibrate-only, Silent, at minute 0 | High 100%, Medium 70%, the other two no sound, as stock | `Player.otherProfilesPlayAsUpstream` (real player), `Player.otherProfilesExactVolumes` |
| E05-REQ-06 | The built-in "55" low alert under Vibrate only (upstream treats it as Ascending) | Switch off: upstream's ramp; switch on: the short ramp, never quieter | `Player.legacyLowAlertUnderVibrateOnlyFollowsTheProfileUpstreamGivesIt` |
| E05-REQ-07 | Missed reading ramp on, both delay switches on, episode 0, 1, 2, 3 minutes old | No sound, 33%, 67%, 100% | `Other.missedReadingFollowsTheOneMinuteDelay`, `OtherPlayer.oneMinuteDelayPlaysAThirdAtMinuteOne`, `OtherPlayer.oneMinuteDelayStillOnlyVibratesAtMinuteZero`, `Other.oneMinuteDelayAppliesToTheForkRampsWhateverTheGlucoseProfile` |
| E05-REQ-07 | Falling fast ramp on, same | Same steps | `Other.fallingFastFollowsTheOneMinuteDelay`, `Other.oneMinuteDelayLeavesAnAlertThatIsNotRampingAtStockVolume` |
| E05-REQ-08 | As above, "Vibrate on alert" off, minute 0 | Sound at 33%, not silence and not full volume | `OtherPlayer.oneMinuteDelayWithVibrationOffPlaysAThirdAtMinuteZero` (real player), `Other.oneMinuteDelayWithVibrationOffStartsAtAThird` |
| E05-REQ-09 | Read the settings screen definition and the defaults list | The switch exists under "Ascending Volume settings", default off, depends on "Delay Ascending Volume" | `Rule.theSwitchSitsUnderDelayAscendingVolumeOffByDefault`, `utils/settings/SettingsDefaultsTest.defaultsMatchGolden` |
| Must not change | Minute 0 of a low alert with "Vibrate" on, switch on; an alert that returns after a snooze | Vibrates, no sound; starts again from minute 0 | `Player.minuteZeroStillVibratesAndPlaysNoSound`, `Player.alertReturningAfterASnoozeStartsAgainFromMinuteZero` |
| INV-1 | New switch off, hook removed vs present | Identical volumes at every minute | Covered by the E05-REQ-02 rows |
| INV-3 | Search upstream files for `FORK:`; the hook's place in upstream's volume code | Every hook is listed in `FORK-CHANGES.md`; the hook sits between upstream's formula and its limits | `Rule.glucoseHookSitsBetweenUpstreamsFormulaAndItsLimits`, review step |
| INV-4 | `tools/fork/gradle.sh assembleProdRelease testProdReleaseUnitTest` | 0 failures | Full suite |
| E05-REQ-10 | Owner turns the switch on and triggers a low or high alert on the phone | Vibration at once, sound at about 1 minute, louder each minute, full by minute 3 | Phone checklist section E |

Verify: With the switch on, a low or high alert on the owner's phone vibrates at once, makes sound one minute later, and is at full volume by minute 3.

## References

- parent — _bmad-output/initiative-xdrip-fork/tickets/epic-ascending-short-delay/epic-ascending-short-delay.md, section Requirements
- decisions — docs/fork/DECISIONS.md, D19
- hooks — docs/fork/FORK-CHANGES.md, section Hooks in upstream files
- guide — docs/fork/ALERTS-GUIDE.md, sections on volume profiles and "Your settings"
- checklist — docs/fork/PHONE-TEST-CHECKLIST.md

## Notes

- Decision: 2026-12-06 Screen wording, chosen by Claude and shown to the owner in the recommendation: title "Delay only 1 minute", placed directly under "Delay Ascending Volume".
- Decision: 2026-12-06 Risk high: first fork change to the Low/High alarm volume. Check beyond the criteria: a table test proves the switch can only raise the volume, never lower it, at every minute (E05-REQ-04), and the BMAD review looks at the hook's place in the upstream volume code.
- Decision: 2026-12-06 Owner installed fork-2026.12.05-2 and reports "it seems to be working well so far". This is not the E05-REQ-10 result: the owner did not say section E was run. Plan stays `built` until the owner reports section E.
