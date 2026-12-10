---
id: 2026-12-10-should-smartcubes-move-to-cmdline-v0-1-1-the
title: Should SmartCubes move to CmdLine v0.1.1, the upstream fix, instead of carrying its own copy of the class?
status: proposed
stakes: low
confidence: 80
opened: 2026-12-10
repo: 3dcubes
by: fca99bff-31e2-4051-ba43-2fb18535a2f6
recommends: keep-the-copy-until-phase-6
---

## Problem

SmartCubes makes its STL files through JavaCSG v1.6.0, which runs OpenSCAD through a small helper library, CmdLine v0.1.0. That helper has a bug on Linux: it splits the OpenSCAD command on spaces, so OpenSCAD starts with no arguments and fails. Saving any part to STL is impossible on Linux as published.

Run 1 worked around this without touching the build. SmartCubes now contains its own copy of that one class (`SmartCubes/src/main/java/org/abstractica/cmdline/CmdLine.java`), and Java uses it in place of the broken one. The copy does more than fix the bug:
- It finds OpenSCAD when it is not on PATH, through the `OPENSCAD` setting. `Generate` uses this to fall back to `~/.local/opt/openscad/openscad`, which is how OpenSCAD is installed on this machine.
- It stops a hung OpenSCAD after a time limit (an hour by default).

Upstream fixed the bug itself in CmdLine v0.1.1 (checked in the local Maven repository), but v0.1.1 has neither extra. It does print OpenSCAD's output, so a failing part still shows. Using it means adding a 5-line dependency block to `SmartCubes/pom.xml`: either CmdLine v0.1.1 directly, or JavaOpenSCAD v0.6.1, which already depends on it. Build and dependency changes are yours to rule on. Either way the question ends at phase 6, the move to JavaCSG main with the Manifold backend, which no longer runs OpenSCAD.

## Options

### Keep the copy until phase 6

**Pros:**
- No build change. It works, two reviews have checked it, and it made all 91 parts
- Keeps the OpenSCAD fallback that `Generate` relies on, and the time limit
- Phase 6 removes it anyway

**Cons:**
- A class with the same name as a dependency's class surprises anyone reading the code
- Keeps code in SmartCubes for a bug upstream has already fixed

### Pin CmdLine v0.1.1 (or JavaOpenSCAD v0.6.1) and delete the copy

**Pros:**
- Uses the real upstream fix, with no copied class hiding a dependency's class (JavaOpenSCAD v0.6.1 may bring other changes too; CmdLine v0.1.1 alone would not)
- Removes about 120 lines of workaround code

**Cons:**
- A build change, which needs your ruling
- More than a pom edit: OpenSCAD must then be on PATH on every machine that generates parts (it is not on this one), or `Generate` and its README have to change
- Loses the time limit, so a hung OpenSCAD would hang Generate
- Short-lived: phase 6 removes OpenSCAD from the path anyway

## Recommendation

Keep the copy until phase 6. Moving to v0.1.1 fixes only the bug and drops the OpenSCAD lookup `Generate` uses, and the time limit. It would also need OpenSCAD on PATH, or changes to `Generate`, to stay working, all for code that phase 6 retires within a few phases. The copy is documented in its own comment and in `SmartCubes/baseline/README.md` as temporary. If you would rather not carry a class that hides a dependency's, the move works too, together with putting OpenSCAD on PATH.

## If nothing is decided

The copied class stays until phase 6 removes the need for it. Everything works meanwhile.
