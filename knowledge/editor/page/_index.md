---
type: project-node
summary: "Open before changing the editor page's help or hint line, or to try the editor from another machine — the help panel (H or ?), the yellow next-step line, why drivers close the help, and the SSH tunnel."
verified: 2026-12-23
---

# The page: help, and trying it from elsewhere

Added 2026-12-16 after Tog's first try of the editor.


- **Help and the next-step line** (2026-12-16, after Tog's first try: he could not tell how it works): a help panel (`#help`, H or ?, open on a first visit, then as left, in `localStorage`) and the yellow `#picked` line saying what can be done now, keys drawn as `<kbd>`. It covers the left of the view, so every driver closes it after load; `editor-new.mjs` checks it opens and H hides and shows it.
- Trying it from another machine: the server answers `localhost` only (and 403s another Host), so tunnel: `ssh -N -L 7070:localhost:7070 tog@ai-dev`, then `http://localhost:7070/` on the laptop. Other projects' builds on this machine (load 20–50 on 6 cores, 2026-12-16) make every click slower; headless pictures of the whole stand then time out (use a small structure).
