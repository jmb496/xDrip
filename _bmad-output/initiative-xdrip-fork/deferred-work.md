
## Deferred from: code review of story-a-fork-release-includes-upstream-s-time-since-fix-plan (2026-12-06)

- **xDrip Sync delete-all can be replayed for a day** (`GcmListenerSvc.java` `dat` handling): a captured encrypted delete-all with a time within ±24 h is accepted every time it arrives. Pre-existing (before 2026.12.05 it was replayable forever and also accepted unencrypted); upstream's change narrows it. The owner follows via Dexcom Share, not xDrip Sync. Revisit if the owner starts using xDrip Sync; fix belongs upstream (remember the last acted-on time).
- **xDrip Sync `sensorupdate` and binary payloads are not dropped when unreadable** (`GcmListenerSvc.java` ~247-258): the new "drop what does not decrypt" rule skips them, as the code comment says. Pre-existing. Same owner-path note.
