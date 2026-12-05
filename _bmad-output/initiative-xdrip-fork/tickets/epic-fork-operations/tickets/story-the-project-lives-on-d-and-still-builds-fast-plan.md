---
title: "The project lives on D: and still builds fast"
type: chore
ticket: '5'
created: '2026-12-05'
status: built
route: oneshot
---

**Traces:** E01-REQ-05, E01-REQ-06, INV-5

## Implementation Notes

2026-12-05: owner asked for the project in D:\\CodeProjects\\xdrip (their backups run from D:). Repo moved there; the former ~/xdrip became the build mirror ~/xdrip-build (push disabled). New tools/fork/mirror.sh and gradle.sh; build-release.sh builds the exact commit in the mirror and writes APKs to releases/ on D:. DECISIONS D10.
