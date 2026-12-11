---
id: 2026-12-10-should-smartcubes-move-to-cmdline-v0-1-1-the
title: Now that SmartCubes runs without OpenSCAD, should its own copy of the CmdLine class be deleted?
status: done
stakes: low
confidence: 80
opened: 2026-12-10
ruled: 2026-12-11
repo: 3dcubes
by: fca99bff-31e2-4051-ba43-2fb18535a2f6
recommends: delete-the-copy
---

## Problem

SmartCubes carries its own copy of one class from a small helper library, CmdLine, which JavaCSG uses to start OpenSCAD (`SmartCubes/src/main/java/org/abstractica/cmdline/CmdLine.java`, about 120 lines). Run 1 added it because CmdLine v0.1.0 broke on Linux: it split the OpenSCAD command on spaces, so no part could be saved. The copy has the same name, so Java uses it in place of the library's. It also adds two extras: it finds OpenSCAD when it is not on PATH (through the `OPENSCAD` setting, which `Generate` fills in with `~/.local/opt/openscad/openscad` on this machine), and it stops a hung OpenSCAD after an hour.

This record first asked (phase 2) whether to swap it for the upstream fix, CmdLine v0.1.1. You had not ruled. Both of its options said phase 6 would settle it. Phase 6 is now done (run 6, 2026-12-10), and it settled half. JavaCSG `main` already brings CmdLine v0.1.1, with no change to SmartCubes' build. And SmartCubes no longer runs OpenSCAD at all, except in one developer command: `Generate --backend openscad`, which makes the parts with OpenSCAD to compare the two backends (worth re-running whenever JavaCSG is updated). The copy now matters only there. Deleting a committed file is yours to decide (DELEGATION.md).

## Options

### Delete the copy

Delete the class, and the OpenSCAD lookup in `Generate` that feeds it. The comparison command then needs OpenSCAD on PATH. On this machine that means prefixing the command with `PATH=~/.local/opt/openscad:$PATH`, written next to it in `SmartCubes/baseline/README.md`.

**Pros:**
- No class that silently replaces a library's class, which surprises anyone reading the code
- About 150 lines less (the copy and the lookup), for a bug upstream has fixed
- The everyday path (Manifold) never touched it anyway

**Cons:**
- The comparison command needs OpenSCAD on PATH, one more thing to remember for a rare task
- Loses the one-hour limit, so a hung OpenSCAD would hang the comparison (it has never hung on these parts)
- One test has to be rewritten, which is also yours to rule on: `NoOpenSCADTest`'s check that the OpenSCAD backend fails when OpenSCAD is hidden works by pointing the copy's `OPENSCAD` setting at a missing file. Without the copy, it would have to hide OpenSCAD another way (for example by emptying PATH for that one call), or be dropped

### Keep the copy

Leave it as it is, documented as serving only the comparison command.

**Pros:**
- Nothing changes; the comparison works as it does today, with OpenSCAD found automatically
- Keeps the time limit

**Cons:**
- A class that replaces a library's class stays in the code for a developer-only command
- Its reason (the Linux bug) is gone, so its comment has to explain a workaround for a bug that no longer exists

## Recommendation

Delete the copy. Its reason, the Linux bug, is fixed upstream and already in the build. What remains are conveniences for a command run perhaps once per JavaCSG update, and a PATH prefix covers them. A class that silently replaces a library's is exactly what a later reader trips over. Keep it only if you expect to run the OpenSCAD comparison often.

## If nothing is decided

The copy stays and serves only `Generate --backend openscad`. Everything works as it does now.

## Ruling

**Delete the copy** (`delete-the-copy`). Tog, 2026-12-11, from the project pages.

## Done

2026-12-11: the copy and `Generate.setUpOpenSCAD` are deleted; `Generate --backend openscad` now needs `openscad` on PATH (`SmartCubes/baseline/README.md` gives the prefix for Tog's machine), and `NoOpenSCADTest` hides OpenSCAD by running each call in a child JVM whose PATH holds only `sh`, shown able to fail with a stand-in `openscad`.
