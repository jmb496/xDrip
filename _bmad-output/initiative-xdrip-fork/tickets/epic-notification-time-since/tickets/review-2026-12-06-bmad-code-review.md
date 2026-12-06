# Triage: bmad-code-review of story 3.1 (upstream 2026.11.30..2026.12.05 merge), 2026-12-06
Lenses: blind-hunter, edge-case-hunter, verification-gap, intent-alignment. failed_layers: none.

## Raw findings
R1 verification-gap | No test that XdripNotification.build keeps caller's when/showWhen | XdripNotification.java:31-35 | verdict medium (gap) | route patch
R2 verification-gap | No test that indefinite-disable confirmation guards applySnooze | SnoozeActivity.java:284-301 | medium (gap) | patch
R3 verification-gap(other)+blind-hunter | Compact persistent notification never shows time (setWhen only in !compact branch) | Notifications.java:641-644 | medium: verified, checklist A3 fails for compact-mode users; pre-existing upstream behaviour, but A3 wording written in this change | patch (checklist)
R4 verification-gap(other)+blind-hunter | Plan notes omit SnoozeActivity/GCM/UiBasedCollector changes; review skipped | plan | low: real, docs only, direct fix | patch
R5 verification-gap(other)+blind-hunter | lastMessageReceived set before drops; key-not-initialized drop only logs | GcmListenerSvc.java:209-213,270 | low: setting before drops is intentional (code comment); silent drop rarely visible, owner uses Dexcom Share not xDrip Sync; fix = new toast in upstream file (INV-3) | rejected
R6 blind-hunter | Hard-coded English toast strings | GcmListenerSvc.java | low cosmetic, upstream style | rejected
R7 blind-hunter+edge-case | Delete-all replayable within 24h | GcmListenerSvc.java:285-299 | real; pre-existing (before: replayable forever, unencrypted accepted); change narrows it | defer
R8 blind-hunter+edge-case(claim) | sensorupdate / btmm/bgmm not dropped on decrypt/checksum failure | GcmListenerSvc.java:247-258 | real, pre-existing, comment admits it | defer
R9 blind-hunter | GcmListenerSvcPayloadTest gaps | test | low: upstream tests, not owner path | rejected
R10 blind-hunter | UiBasedCollector: unlabelled decimal >=29 dropped; user unit setting no longer used | UiBasedCollector.java:385-411 | high for a companion-app mmol user (very high reading lost); verified by reading; not owner path (Dexcom Share follower) | decision_needed
R11 edge-case | UiBasedCollector: text with both mmol and mg/dL rejected | UiBasedCollector.java:385-411 | maybe-false: depends on real companion notifications containing both; settle with a sample notification | grouped with R10
R12 blind-hunter | UiBasedCollectorTest unused import, no unit-pref case | test | low cosmetic | rejected (substance covered by R10)
R13 blind-hunter+edge-case | GcmActivityDeleteAllTest fragile (log scraping, sleep, tearDown race) | GcmActivityDeleteAllTest.java:46-54 | low: passes in 2 full runs; fix edits an upstream test (INV-3, never loosen upstream tests) | rejected; if it flakes, report upstream
R14 blind-hunter | Calibration mixes JoH.tsl() and new Date() | Calibration.java | false: JoH.tsl() is System.currentTimeMillis() in production | rejected
R15 blind-hunter | Bulgarian string errors | strings-bg.xml | low cosmetic, owner uses English | rejected
R16 blind-hunter+edge-case | Confirm AlertDialog not tied to activity lifecycle (leak on rotate) | SnoozeActivity.java:284-298 | low: window-leak log only; no alarm effect | rejected
R17 blind-hunter | Confirmation only on this dialog, not other snoozeForType callers | SnoozeActivity.java | false: other callers are programmatic (Tasker/broadcast), by design | rejected
R18 edge-case | Delete-all with >1 day clock skew ignored silently | GcmListenerSvc.java:289-292 | low: log only, not owner path | rejected
R19 edge-case(claim) | ratelimit in memory, resets on restart | GcmListenerSvc.java:111-115 | low | rejected
R20 intent-alignment | R2/R3 (release, owner sees it) outside the diff; Q1 nightly-vs-latest open | — | not a defect: release recorded in plan; owner check = checklist A3; Q1 tracked as 1.9 | rejected

## Deduplicated
F1 high decision_needed | UiBasedCollector unit detection can drop readings (R10, R11) | blind-hunter+edge-case-hunter
  Options: (a) report upstream, no fork change; (b) FORK hook restoring Unitized.usingMgDl() fallback; (c) do nothing.
  Recommended: (a) — owner follows via Dexcom Share so this collector never runs on their phone; a fix is multi-line upstream logic (INV-3); upstream owns it. Posting an issue is outward-facing, so it needs the owner's OK.
F2 medium patch | No test guards the notification reading time (R1) -> XdripNotificationTimeTest
F3 medium patch | No test guards the indefinite-disable confirmation (R2) -> SnoozeActivityIndefiniteConfirmTest
F4 medium patch | Checklist A3 does not say compact mode hides the time (R3)
F5 low patch | Plan notes incomplete (R4)
F6 defer | Delete-all replay within a day (R7)
F7 defer | sensorupdate/binary payloads not dropped (R8)
