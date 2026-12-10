---
id: 2026-12-10-the-printer-name-plate-text-comes-out-in
title: "The printer name-plate text comes out in the wrong font on Linux: how should it be generated and tested?"
status: proposed
stakes: low
confidence: 80
opened: 2026-12-10
repo: 3dcubes
by: fca99bff-31e2-4051-ba43-2fb18535a2f6
recommends: leave-the-text-parts-unpinned-until-the-manifold-move
---

## Problem

The 11 printer name plates (P1S 1 to P1S 11) each have a separate text part, printed in a second colour. JavaCSG v1.6.0, the CSG library the parts are built with, always asks OpenSCAD for the Consolas font. Consolas is a Microsoft font: the committed text files were made on Windows with it. This Linux machine has no Consolas, so the regenerated text comes out in another font and differs by 6.6–15 % in volume. The plates themselves still match, because the text is only a 0.4 mm cut. Phase 2's tests cannot pin the 11 text parts until you choose. The font is hard-coded inside JavaCSG v1.6.0, so SmartCubes cannot choose a font without a change in JavaCSG, another repository. Name plates are labels, not parts that must fit other parts.

## Options

### Leave the text parts unpinned until the Manifold move

**Pros:**
- No font licensing question and no change to any part
- The plate bodies are still pinned, so the part that clicks onto the frame is protected
- Phase 6 (JavaCSG main with Manifold) makes text by a different path — csgworkshop's backend comparison already shows text coming out differently there — and a free bundled font can be chosen there with before/after pictures

**Cons:**
- Until phase 6, nothing checks the 11 text parts
- A future name plate made on Linux would have different lettering from the existing ones

### Install Consolas on the machines that generate parts

**Pros:**
- The text should then match the printed files exactly, and everything can be pinned now

**Cons:**
- Consolas comes with Windows and Office; copying it onto Linux build machines is a licence grey area
- Every machine that runs the tests needs it, or the tests fail there

### Switch the name plates to a free font now

**Pros:**
- Reproducible on any machine, and pinned at once

**Cons:**
- Needs a font option in JavaCSG, which is another repository, or the move to JavaCSG main ahead of phase 6
- Changes the lettering of every future name plate (a part change, with pictures)

## Recommendation

Leave the text parts unpinned until the Manifold move. The name plates are labels and have all been printed. Their bodies, the part that matters for fit, already match and get pinned. Phase 6 changes text rendering anyway, and that is the natural place to pick a free font and show you the before and after. Installing Consolas raises a licence question and makes every test machine depend on a Windows font. Switching now means changing another repository early.

## If nothing is decided

The same as the recommendation, in effect. Phase 2 pins the 11 plate bodies and lists the 11 text parts as not pinned, naming this record. Phase 6 brings the font back to you.
