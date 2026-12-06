---
title: "The fork follows the upstream channel the owner chose"
ticket: 9
status: done
---

**Traces:** E01-REQ-03

## Implementation Notes

2026-12-06 — Decision (D17): owner chose nightlies, at most weekly ("2) A"). `.github/workflows/fork-upstream-watch.yml`
already has `CHANNEL: nightly` (line 26), matching the decision; no change needed. Verified by reading the workflow.
