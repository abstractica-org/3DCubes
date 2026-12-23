---
type: project-node
summary: "Open before changing the editor page's help, tutorial or hint line, or to try the editor from another machine — the help panel (H or ?), the yellow next-step line, the tutorial and its practice structure, why drivers close the help, and the SSH tunnel."
verified: 2026-12-23
---

# The page: help, tutorial, and trying it from elsewhere

Added 2026-12-16 after Tog's first try of the editor; the tutorial by his ruling of 2026-12-23 (run 34).

- **Tutorial** (`web/tutorial.js`; the Tutorial button, or the one in the help panel): ten steps, each with a `done` test on what the page shows or on what was done during the step, and a text that follows the picks, so a wrong click changes the text and not the lesson. New step: add to `STEPS`; what it can see is `state()` in `app.js` and the `did(...)` names (the API route's name, or `view`). It runs on a **practice structure**: `EditorServer.practice` stands before the user's own, which comes back untouched; it has no file, so save and print answer 400. Every page load ends it. The page goes over only when the other structure has come whole (`show`): a request lost halfway must not leave practice parts on screen with clicks going to the user's own (the second review of run 34 did that). The page's `X-Practice` header says which one it shows; a page out of step (a second tab) gets 409 (two tabs both practising are not told apart). Driver: `tools/pictures/editor-tutorial.mjs` (`tutorial-*.png`), built on `editor-page.mjs`, the shared headless harness new drivers should use.
- The camera frames the first part with 160 mm of room: closer, the second bar came mostly outside the view.
- **Help and the next-step line** (2026-12-16, after Tog's first try: he could not tell how it works): a help panel (`#help`, H or ?, open on a first visit, then as left, in `localStorage`) and the yellow `#picked` line saying what can be done now, keys drawn as `<kbd>`. It covers the left of the view, so every driver closes it after load; `editor-new.mjs` checks it opens and H hides and shows it.
- Trying it from another machine: the server answers `localhost` only (and 403s another Host), so tunnel: `ssh -N -L 7070:localhost:7070 tog@ai-dev`, then `http://localhost:7070/` on the laptop. Other projects' builds on this machine (load 20–50 on 6 cores, 2026-12-16) make every click slower; headless pictures of the whole stand then time out (use a small structure).
- **Testing new page state:** make one request fail at each step, click on, and check that page and server still agree on which structure is shown (`editor-tutorial.mjs` does it for leaving the tutorial). Run 34's reviewers found three faults that way.
