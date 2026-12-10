---
id: 2026-12-10-should-smartcubes-move-to-cmdline-v0-1-1-the
title: Should SmartCubes move to CmdLine v0.1.1, the upstream fix, instead of carrying its own copy of the class?
status: proposed
stakes: low
confidence: 80
opened: 2026-12-10
repo: 3dcubes
by: fca99bff-31e2-4051-ba43-2fb18535a2f6
recommends: pin-cmdline-v0-1-1-in-the-pom-and-delete-the-copy
---

## Problem

SmartCubes makes its STL files through JavaCSG v1.6.0. To run OpenSCAD, that library uses a small helper library, CmdLine v0.1.0, which has a bug on Linux: it splits the OpenSCAD command on spaces, so OpenSCAD starts with no arguments and fails. Saving any part to STL is therefore impossible on Linux as published. Run 1 got around this without touching the build: SmartCubes now contains its own fixed copy of that one class (SmartCubes/src/main/java/org/abstractica/cmdline/CmdLine.java), which Java picks up in place of the broken one. The bug is already fixed upstream in CmdLine v0.1.1, and pinning that version is one short dependency entry in SmartCubes/pom.xml. Runs may not make build or dependency changes; the delegation keeps those for you. Either way the question ends at phase 6, the move to JavaCSG main with the Manifold backend, which no longer runs OpenSCAD.

## Options

### Pin CmdLine v0.1.1 in the pom and delete the copy

**Pros:**
- Uses the real upstream fix instead of a copied class that hides a dependency's class
- Removes about 120 lines of workaround code from SmartCubes
- A one-entry pom change, checked by regenerating all 91 parts

**Cons:**
- A build change, which needs your ruling
- Short-lived either way: phase 6 removes OpenSCAD from the path

### Keep the copy until phase 6

**Pros:**
- No build change at all; it already works and was reviewed
- Disappears with phase 6 anyway

**Cons:**
- A class with the same name as a dependency's class is surprising to anyone who reads the code
- Keeps code in SmartCubes that upstream already fixed

## Recommendation

Pin v0.1.1. It is the honest fix: the bug belongs to CmdLine, upstream has fixed it, and the copy would only stay in SmartCubes until phase 6. The pom change is tiny, and Generate shows at once whether all 91 parts still come out the same. Keeping the copy is also fine, so this is low stakes.

## If nothing is decided

The copied class stays until phase 6 removes the need for it. Everything works meanwhile.
