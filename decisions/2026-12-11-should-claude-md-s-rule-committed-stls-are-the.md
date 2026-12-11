---
id: 2026-12-11-should-claude-md-s-rule-committed-stls-are-the
title: "Should CLAUDE.md's rule \"Committed STLs are the baseline\" be reworded now that the STL files are out of git?"
status: done
stakes: low
confidence: 85
opened: 2026-12-11
ruled: 2026-12-11
repo: 3dcubes
by: 9a4fe252-355c-43f2-8391-0be06d3080ec
recommends: reword-it-to-point-at-the-release-and-the-pinned-numbers
---

## Problem

CLAUDE.md is the short file of rules every Claude session in 3dcubes reads first. It is yours, so runs do not edit it. One of its rules says "Committed STLs are the baseline until a generate command reproduces them; compare against them, do not overwrite them by hand." Since phase 5 (2026-12-10) there are no committed STL files. The printed files are kept byte for byte in the GitHub release printed-baseline-2026-12, and their measurements are in SmartCubes/baseline/parts.tsv. The tests check every part against those numbers, or against today's code where you ruled so (baseline/code-pins.tsv). The rule still means the right thing, but it points at files that are gone, which can confuse a new session.

## Options

### Reword it to point at the release and the pinned numbers

**Pros:**
- Proposed wording: 'The printed parts are the baseline: kept byte for byte in the release printed-baseline-2026-12, their numbers in SmartCubes/baseline/parts.tsv (and code-pins.tsv where you ruled). mvn verify pins every part; never change a pin to make a test pass.'
- Every session reads a true rule.

**Cons:**
- Needs your word, or your own edit, since the file is yours.

### Leave it as it is

**Pros:**
- No work; the spirit of the rule is still right.

**Cons:**
- Each new session reads about files that no longer exist, and runs keep reporting it.

### Delete the rule

**Pros:**
- The tests and the knowledge tree already enforce and explain the baseline.

**Cons:**
- Loses a one-line reminder of the most important rule in the project: do not change a printed part silently.

## Recommendation

The rule protects what matters most here (new prints must fit old ones), so keep it, but make it point at what exists today. If you approve, a run makes exactly that one-line edit.

## If nothing is decided

The rule stays as it is, harmless but out of date. Runs stop mentioning it in their reports; this record holds it.

## Ruling

**Reword it to point at the release and the pinned numbers** (`reword-it-to-point-at-the-release-and-the-pinned-numbers`). Tog, 2026-12-11, from the project pages.

## Done

2026-12-11, driven run 14: CLAUDE.md's baseline rule reworded to the recommended wording (the release `printed-baseline-2026-12`, `baseline/parts.tsv` and `code-pins.tsv`, `mvn verify` pins every part).
