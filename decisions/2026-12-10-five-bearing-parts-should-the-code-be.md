---
id: 2026-12-10-five-bearing-parts-should-the-code-be
title: "Five bearing parts: should the code be changed to match the printed files, or should the tests pin what the code makes now?"
status: proposed
stakes: medium
confidence: 75
opened: 2026-12-10
repo: 3dcubes
by: fca99bff-31e2-4051-ba43-2fb18535a2f6
recommends: pin-what-the-code-makes-now
---

## Problem

Phase 1 of the plan regenerates every committed part from the code and compares it with the committed STL file, which is the part you printed. 75 of the 91 parts match. Five bearing-and-axle parts were exported from versions of the code that were never committed, so today's code makes slightly different shapes: the spacer (BBSpacer) is 10 mm across in the printed file and 10.4 mm in the code; the bearing stand-in (BBDummy) has a bore of about 8.3 mm in the file and 8.4 mm in the code; and three axles (Axle5, Axle9, Axle13) have an end profile with no bottom slit, a mix the code never had (volume differs by 0.7–7 %). Phase 2 writes tests that pin each part's numbers, and it cannot pin these five until you say which version is right. Phase 5 later removes the STL files from git, and from then on the code is what makes new prints. Each difference is listed in SmartCubes/baseline/README.md.

## Options

### Pin what the code makes now

**Pros:**
- The code was edited after these exports, probably on purpose (for example a looser bore after a test print), so its values are likely the improved ones
- No part's code changes; the tests pin today's output for these five, and the printed files' numbers stay recorded beside them
- Phase 2 can go ahead at once

**Cons:**
- If the printed files are the ones that fit, a new spacer, dummy or axle printed from the code will differ slightly from the old ones
- The guess that the edits were deliberate cannot be checked from git: only you or a test print can tell

### Change the code to reproduce the printed files

**Pros:**
- Every committed file is then made exactly by the code, so the baseline is complete
- Matches the rule that the printed part is the final test

**Cons:**
- Undoes the later edits (10.4 mm, 8.4 mm, the slit layout), which may have been fixes
- Needs a new axle variant in the code just to reproduce three old files
- Each change comes back to you with before/after pictures

### Test-print the code's version first, then decide

**Pros:**
- Settles which version fits from a real print, not a guess
- Costs one spacer, one dummy and one short axle

**Cons:**
- Waits on you to print and try the parts
- Phase 2 leaves these five unpinned until then

### Do nothing

**Pros:**
- No work now

**Cons:**
- Phase 2 cannot pin these five, and the phases after it wait

## Recommendation

Pin what the code makes now. Every one of these edits happened after the export: someone (you) changed 10 to 10.4 and 8.3 to 8.4, and that looks like fixing a fit, not drifting. Pinning today's code changes no part, keeps the printed files' numbers on record, and lets phase 2 proceed. If you remember that the old prints fit better, or want certainty, test-printing first is the safer path, at the cost of a few days. Confidence 75 because only you or a print can say which version fits.

## If nothing is decided

Phase 2 pins the other 86 parts (75 matching and the 11 name plates, as their own record decides) and leaves these five out, each listed with this record's path. Phase 3 and later phases can proceed, but the baseline stays incomplete for these five.
