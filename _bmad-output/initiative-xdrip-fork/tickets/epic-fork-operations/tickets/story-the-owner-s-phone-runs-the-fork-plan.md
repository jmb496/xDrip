---
title: "The owner's phone runs the fork"
ticket: 7
status: built
---

**Traces:** INV-6

## Implementation Notes

The owner switches the phone themselves (README "Switching from the official app"). INV-6: the signing key
stays on the build PC; the phone install needs nothing from it.

- 2026-12-06: Owner started the Obtainium install and saw Android's "older version of Android / latest
  protections" warning. Expected: `targetSdkVersion 26` is upstream's (unchanged in the fork), so official
  xDrip shows it too. README "Updates with Obtainium" now explains it and that the signing key needs no
  action on the phone. Owner walked through the switch steps in chat.
- 2026-12-06: Decision: owner reports "I succesfully installed and will test functionality" (fork-2026.12.05 via
  Obtainium). Status built; done when checklist A1 (readings arriving, fork version shown) passes in story 2.2.
- 2026-12-06: Owner updated to fork-2026.12.05-2 through Obtainium ("i installed and it seems to be working
  well so far"). The update installed over the earlier fork build, so the release signing and the Obtainium
  path work. Status stays built; done when checklist A1 passes in story 2.2.
