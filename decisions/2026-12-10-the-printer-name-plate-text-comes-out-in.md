---
id: 2026-12-10-the-printer-name-plate-text-comes-out-in
title: "New printer name plates now come out in JetBrains Mono instead of Consolas: accept the new lettering and pin it, or work to get Consolas back?"
status: done
stakes: low
confidence: 80
opened: 2026-12-10
ruled: 2026-12-11
repo: 3dcubes
by: fca99bff-31e2-4051-ba43-2fb18535a2f6
recommends: pin-the-new-lettering
---

## Problem

The 11 printer name plates (P1S 1 to P1S 11) each have a separate text part, printed in a second colour and set 0.4 mm into the plate. The printed ones were made on Windows in the Consolas font. This record first asked (phase 2) what to do because Linux has no Consolas; you had not ruled, and it said phase 6 would bring the font back to you. It has.

Phase 6 moved SmartCubes to JavaCSG `main` with the Manifold backend (run 6, 2026-12-10). JavaCSG `main` no longer asks the computer for Consolas: it carries one font of its own, JetBrains Mono Bold (free, SIL Open Font Licence), and uses it on every machine and in both backends. JavaCSG has no option to choose another font, and changing that is another repository. So any name plate made from today's code has JetBrains Mono lettering: a little bolder and wider than the printed Consolas. The 11 plates themselves change too: their 0.4 mm cut-in lettering is now JetBrains Mono as well. That moves their volume against the printed files from about −0.07 % to about −0.2 %, still inside the test tolerance (0.5 %), so the plates stay pinned, but the tests cannot notice a font change in them. Only the 11 text parts are unpinned, because they differ from the printed files by 23–34 % in volume. Before and after pictures of plate P1S 1 are in `SmartCubes/baseline/README.md` (phase 6 section) and `docs/pictures/phase-6/`.

What is decided: whether the tests should pin the 11 text parts to what the code makes now (as you ruled for the five bearing parts), so the new lettering cannot change unnoticed — or leave them unchecked. Name plates are labels; nothing fits into the lettering.

## Options

### Pin the new lettering

Measure the 11 text parts as the code makes them now and add them to `baseline/code-pins.tsv`, the table of parts pinned to today's code; take them off the not-pinned list. The printed files' numbers stay in `parts.tsv`, and the comparison keeps saying, truthfully, that the printed text differs.

**Pros:**
- All 91 parts are then checked by a test; nothing changes unnoticed
- Reproducible on any machine: the font is inside JavaCSG, with no licence question
- The same shape of ruling you already made for the five bearing parts

**Cons:**
- New name plates will have different lettering from the 11 printed ones (bolder JetBrains Mono, not Consolas), and the tests would then hold that in place
- If you later want Consolas or another font back, the pins are re-measured (one command)

### Leave the text parts unpinned

Keep them on the not-pinned list, naming this record.

**Pros:**
- No commitment to the new lettering
- Nothing to do

**Cons:**
- 11 parts with no test: a change to the text code or to JavaCSG's font would pass unnoticed
- New plates still get JetBrains Mono anyway; leaving them unpinned does not bring Consolas back

### Ask JavaCSG for a font option, and use Consolas where it is installed

A change in JavaCSG (another repository) so a part can name its font; SmartCubes would then ask for Consolas.

**Pros:**
- New plates could match the printed ones exactly, on a machine with Consolas

**Cons:**
- Work in another repository, and Consolas comes with Windows and Office: copying it to Linux build machines is a licence grey area
- Tests would depend on a font being installed, which the move to Manifold just removed

## Recommendation

Pin the new lettering. It costs nothing and checks the last 11 unchecked parts. The lettering has already changed, whether or not it is pinned. Consolas could only come back through another repository and a font with a licence question. And name plates are labels, where a bolder font is a matter of taste, not fit. If you would rather keep Consolas for new plates, the third option is the way, and the text parts stay unpinned until JavaCSG has a font option.

## If nothing is decided

The 11 text parts stay unpinned and new name plates get JetBrains Mono lettering. Everything else is checked by tests.

## Ruling

**Pin the new lettering** (`pin-the-new-lettering`). Tog, 2026-12-11, from the project pages.

## Done

2026-12-11: the 11 text parts are measured from today's code into `SmartCubes/baseline/code-pins.tsv` (`Baseline pin-code`), `NotPinned` is empty, and `PinCoverageTest` expects the 16 code-pinned parts; all 91 parts are now pinned.
