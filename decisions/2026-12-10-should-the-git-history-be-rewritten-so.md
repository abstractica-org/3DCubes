---
id: 2026-12-10-should-the-git-history-be-rewritten-so
title: Should the git history be rewritten so a clone of SmartCubes shrinks from 131 MB?
status: done
stakes: medium
confidence: 80
opened: 2026-12-10
ruled: 2026-12-10
repo: 3dcubes
by: e96ebd7c-9de1-4f63-90e5-fec0e647c668
recommends: leave-the-history-as-it-is
---

## Problem

Phase 5 has taken the 91 printed STL files out of the tree; they are kept byte for byte in the release `printed-baseline-2026-12`. But git keeps every file ever committed, so a fresh clone still downloads 131 MB: about 88 MB of it is old STL files (SmartCubes' and FunWithCubes'), 43 MB the Bambu Studio print projects (`.3mf`, see their own record), and under 1 MB everything else. Only rewriting the history makes a clone smaller, and the delegation keeps that for you. Rewriting means a tool (git filter-repo) produces a new copy of every commit without the STL files, and that copy is force-pushed over `main`. Every commit gets a new id. That matters here: the code and the baseline notes cite commits by id as evidence of where a part came from (eight places, e.g. "Axle1 (6c35762, 2024-01-26)" in `Generate`), and the tags — `funwithcubes-final`, `printed-baseline-2026-12` and the autopilot's `autopilot/run-0001` … — point at commits that would no longer be on `main`. Two people forked the repository on GitHub in April 2024 (`kotteletfisk/3DCubes` and `veronikaMinddal/3DCubes`); their forks keep the old history whatever happens here. The repository has 4 stars.

## Options

### Leave the history as it is

**Pros:**
- Nothing breaks: commit ids cited in code and notes, tags, the release, merged pull requests all stay valid
- Every printed file is still in history, as well as in the release
- Anyone who wants a small download can already have one: `git clone --filter=blob:none` fetches old files only when needed (about 1 MB plus the print projects); one line in the README can say so

**Cons:**
- A plain clone stays 131 MB, and grows with every new print project
- The repository on GitHub keeps its size

### Rewrite the history without the STL files

**Pros:**
- A plain clone shrinks to about 44 MB (the print projects remain), or about 1 MB if the print projects also leave history
- The history matches the tree's new rule: STL files are not source

**Cons:**
- Every commit id changes: the eight cited ids in code and notes must be rewritten, and links to old commits and pull-request diffs on GitHub stop matching `main`
- Every tag must be moved or re-made by hand, including the autopilot's run tags, which the scheduler checks are on `main`; the release `printed-baseline-2026-12` must be re-attached
- Hard to undo once pushed; any existing clone must be thrown away and re-cloned
- The two existing forks would no longer share history with this repository: anything they offer back could not be merged without work
- The FunWithCubes tag would no longer hold FunWithCubes' STLs unless it is kept outside the rewrite

### Start a new, clean repository and archive this one

**Pros:**
- The new one is small from day one; the old one stays complete and untouched as the archive, every id and tag in it still valid

**Cons:**
- Two repositories to explain; issues, pull requests and stars stay on the old one
- The autopilot, the registry and csgworkshop all point at this repository and would need moving (other repositories: your call too)
- The provenance in code ("Axle5 (6c35762)") points into a different repository
- The two forks stay attached to the archived repository, not the new one

## Recommendation

Leave it, and add one line to the README telling people who want a small download to use `git clone --filter=blob:none`. The saving from a rewrite is real but small for a repository few people clone (131 MB is a slow minute), while the cost falls on things this project relies on: the commit ids cited as evidence for where each odd part came from, the tags the autopilot uses to prove its runs merged, and the printed-baseline release. A partial clone already gives anyone the small download without breaking anything. Revisit this if the editor goes online and many people start cloning, or if the print projects grow much larger.

## If nothing is decided

The history stays as it is (the recommended option); a plain clone stays 131 MB. Nothing in the plan waits on this.

## Ruling

**Leave the history as it is** (`leave-the-history-as-it-is`). Tog, 2026-12-10, from the project pages.

## Done

2026-12-11 (run 8): nothing rewritten; the README now tells people who want a small download to clone with `git clone --filter=blob:none`, as the recommendation said. Revisit if the editor goes online and many people clone, or the print projects grow much larger.
