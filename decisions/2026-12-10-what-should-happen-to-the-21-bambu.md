---
id: 2026-12-10-what-should-happen-to-the-21-bambu
title: What should happen to the 21 Bambu Studio print projects now that the STL files have left git?
status: done
stakes: low
confidence: 82
opened: 2026-12-10
ruled: 2026-12-11
repo: 3dcubes
by: e96ebd7c-9de1-4f63-90e5-fec0e647c668
recommends: keep-them-in-git-as-they-are
---

## Problem

SmartCubes keeps 21 ready-to-print Bambu Studio projects (`.3mf` files, 35 MB in all) in `SmartCubes/FinalParts/`, next to where the STL files used to be. Each one is a print plate you set up by hand in Bambu Studio: for example `35xCube2x1x1.3mf` lays out 35 two-long bars with your print settings, so a printer can start right away. Phase 5 of the plan has just taken the 91 STL part files out of git (they are kept byte for byte in the release `printed-baseline-2026-12`, and `Generate` makes them again on demand). The plan says the print projects stay until you decide, and the delegation keeps them for you. They are different from the STLs: no code makes them, because they hold your plate layout and slicer settings, and each one carries its own copy of the part meshes. They make up 43 MB of the 131 MB a fresh clone downloads (the old STLs in history are 88 MB of it; there is a separate record on rewriting history).

## Options

### Keep them in git, as they are

**Pros:**
- Nothing to do, nothing can be lost; anyone who clones can print at once
- They are hand-made work (layout, settings) that no command can make again, which is the line phase 5 drew: generated files leave, hand-made files stay
- 35 MB in the working tree is modest next to the 367 MB the STLs were

**Cons:**
- Each print project carries a copy of the meshes as printed in 2023–25; once a part changes (for example with Manifold in phase 6, or a ruled geometry fix) the project silently prints the old version
- Every new version of a print project adds its full size to history again

### Move them to a release too, and remove them from the tree

**Pros:**
- The tree holds only source, small text and pictures; a clone of the working tree has no binaries at all
- Same treatment as the STLs, so one rule for every printable file

**Cons:**
- To print, someone has to find and download a release asset instead of opening the folder
- Without history rewritten, the clone does not get smaller: the files stay in history anyway
- A new or changed print project has nowhere natural to live; you would add release assets by hand

### Keep them in git through Git LFS (large-file storage)

**Pros:**
- The files stay next to the code, but a clone downloads only the versions it checks out

**Cons:**
- A build and tooling change: everyone who clones needs git-lfs installed, or they get small pointer files instead of print projects
- GitHub's free plan has only a small LFS storage and download quota; clones of 35 MB each soon use it up
- Moving existing files into LFS only helps with history rewritten as well

## Recommendation

Keep them. They are hand-made, small, and what you actually print from; the reasons to move the STLs out (generated, 367 MB, reproducible from code) do not apply to them. The real risk is a print project going stale once a part's geometry changes, and the fix for that is a rule, not a move: when a part with a print project changes (always your decision anyway), the run that changes it lists the print projects that contain it so you can re-slice them. Moving them to a release only helps together with a history rewrite, and LFS costs every cloner a tool and runs into GitHub's free limits.

## If nothing is decided

The 21 print projects stay in git exactly as now, which is the same as the recommended option; nothing waits on this.

## Ruling

**Keep them in git, as they are** (`keep-them-in-git-as-they-are`). Tog, 2026-12-11, from the project pages.

## Done

2026-12-11: nothing to change; the 21 print projects stay in `SmartCubes/FinalParts/`. The recommendation's rule applies from now on: a change to a part that has a print project lists the print projects that contain it, so Tog can re-slice them.
