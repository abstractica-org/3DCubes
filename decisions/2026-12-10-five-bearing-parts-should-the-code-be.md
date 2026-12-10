---
id: 2026-12-10-five-bearing-parts-should-the-code-be
title: "Five bearing parts: should the code be changed to match the printed files, or should the tests pin what the code makes now?"
status: done
stakes: medium
confidence: 75
opened: 2026-12-10
ruled: 2026-12-10
repo: 3dcubes
by: fca99bff-31e2-4051-ba43-2fb18535a2f6
recommends: pin-what-the-code-makes-now
---

## Problem

Phase 1 of the plan regenerates every committed part from the code and compares it with the committed STL file, which is the part you printed. 75 of the 91 parts match. Of the 16 that differ, 11 are the printer name-plate texts, whose cause is a missing font (their own record, decisions/2026-12-10-the-printer-name-plate-text-comes-out-in.md). This record is about the other five: bearing-and-axle parts that were exported from states of the code that were never committed, so today's code makes slightly different shapes. The spacer (BBSpacer) is 10 mm across with an 8.2 mm axle hole in the printed file, and 10.4 mm across with an 8.3 mm hole in the code; the bearing stand-in (BBDummy) has a bore of about 8.3 mm in the file and 8.4 mm in the code; and three axles (Axle5, Axle9, Axle13) have an end profile with no bottom slit, a mix the code never had (volume differs by 0.7–7 %). Phase 2 writes tests that pin each part's numbers, and it cannot pin these five until you say which version is right. Phase 5 later removes the STL files from git, and from then on the code is what makes new prints. Each difference is listed in SmartCubes/baseline/README.md.

## Options

### Pin what the code makes now

**Pros:**
- The code's values are most likely the later ones: the spacer and dummy files were committed together with code that already said 10.4/8.3/8.4 (one commit, 2023-10-25), so the files were probably exported just before a last edit — plausibly loosening the holes around an 8 mm axle after a test print (the spacer's outside also grew, which is not clearly a loosening)
- No part's code changes; the tests pin today's output for these five, and the printed files' numbers stay recorded beside them
- Phase 2 can go ahead at once

**Cons:**
- If the printed files are the ones that fit, a new spacer, dummy or axle printed from the code will differ slightly from the old ones
- Git cannot show the order (the files and that code arrived in the same commit), nor whether the edits were deliberate: only you or a test print can tell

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

Pin what the code makes now. The likely reading is that the files were exported and then the code was edited (10 to 10.4 across, 8.2 to 8.3 for the axle hole, 8.3 to 8.4 for the dummy's bore) before the commit, and the two hole edits loosen a fit around an 8 mm axle, which looks like a correction after a test print rather than drift (the spacer's outside growing from 10 to 10.4 mm is not clearly a loosening). Git cannot prove the order, though. Pinning today's code changes no part, keeps the printed files' numbers on record, and lets phase 2 proceed. If you remember that the old prints fit better, or want certainty, test-printing first is the safer path, at the cost of a few days. Confidence 75 because only you or a print can say which version fits.

## If nothing is decided

Phase 2 pins the 75 parts that match and leaves these five out, each listed with this record's path (the 11 name-plate texts follow their own record). Phase 3 and later phases can proceed, but the baseline stays incomplete for these five.

## Ruling

**Pin what the code makes now** (`pin-what-the-code-makes-now`). Tog, 2026-12-10, from the project pages.

## Done

2026-12-10 (run 3): the five parts were measured from what today's code makes into `SmartCubes/baseline/code-pins.tsv` and are pinned by `PinnedPartsTest` against it; they left `NotPinned` (80 of 91 parts pinned now). `parts.tsv` keeps the printed files' numbers, and `compare.tsv` still reports these five as differing from the printed files. No part's code changed.
