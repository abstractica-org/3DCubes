# Claude Code — 3dcubes

SmartCubes: a 3D-printed building system of 24 mm bars on a 16 mm grid, joined by split pins, generated with JavaCSG

SmartCubes is the building system Tog actually prints: frames, small vehicles and makerlab furniture from 24 mm bars on a 16 mm grid, generated with JavaCSG. Status: alive and used; being brought up to date as phase 3 of `csgworkshop`'s plan. Orientation is in `knowledge/_index.md`; decisions in `decisions/`.

Rules worth enforcing every session:
- **A printed part is the final test.** Never change a part's geometry silently: a change to a committed part comes with a before/after picture and is said in the pull request.
- **Committed STLs are the baseline** until a generate command reproduces them; compare against them, do not overwrite them by hand.
- FunWithCubes, the frozen predecessor, is no longer in the tree: it lives at the tag `funwithcubes-final` (removed by Tog's ruling, 2026-12-10).
- Run from `SmartCubes/` (paths in the code are relative to it).

## Session start and end

Run `/wakeup` at session start and `/hibernate` at the end. They
delegate to `/do wakeup` / `/do hibernate` against the foundation at
`$KNOWLEDGE_FOUNDATION_PATH`. The hooks in `.claude/settings.json`
inject the session pack (`kt wakeup`) at `SessionStart` and capture
the session transcript.

If `/wakeup` says the env var is unset, add this to your shell
profile and restart your shell:

```bash
export KNOWLEDGE_FOUNDATION_PATH=~/Development/GitHub/knowledge-foundation
```

## Profile

`.profile.yml`: `archetype: load`; java-library, github-vcs; ai-collaboration, software-engineering.
