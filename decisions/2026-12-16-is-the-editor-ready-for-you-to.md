---
id: 2026-12-16-is-the-editor-ready-for-you-to
title: Is the editor ready for you to try building the printer stand, or should the runs add more first?
status: done
stakes: medium
confidence: 82
opened: 2026-12-16
ruled: 2026-12-23
repo: 3dcubes
by: a0a0490c-549a-4999-ad9c-6a11652d417e
recommends: try-it-now-runs-fix-what-you-find
---

## Problem

Phase 9 of the plan (the editor in the browser) is "done" only when you build the printer stand in it yourself. The editor now does everything the plan lists for phase 9:
- add bars, braces and feet;
- turn, remove and undo;
- join parts fixed, turning or on a bearing;
- see rule breaks at once;
- choose plates for the whole structure, or add one stiffening plate by hand;
- show the parts list;
- write the print files (one STL per part, plus parts.txt).

Since run 32 it can also start from nothing: name a file that is not there yet, press A, and the first bar appears. Before that, it could only change a structure that already existed.

The runs could keep polishing the small leftover faults (each is minor and written down), but that no longer moves the goal. Only your try can tell whether the editor is usable for real work. So the question is whether to stop adding and let you try now, or first add something that makes the first try easier.

How to start it: first build, from the repo's root folder:
  mvn -q -o install -pl SmartCubes -DskipTests
  mvn -q -o install -pl editor -DskipTests
then, from the editor/ folder:
  mvn -q -o dependency:build-classpath -Dmdep.outputFile=target/classpath.txt
  java --enable-native-access=ALL-UNNAMED -cp target/classes:$(cat target/classpath.txt) org.abstractica.smartcubes.editor.EditorServer /tmp/my-stand.txt
Then open http://localhost:7070/. Every button shows its key and a tooltip. To start from the finished stand instead, pass a copy of SmartCubes/structures/printer-stand.txt. Never pass the file itself: saving over it turns a test red.

## Options

### Try it now; runs fix what you find

**Pros:**
- Your try is the only real test of phase 9; everything else is guessing what you will stumble on
- Nothing is built that you may not need
- Each problem you name becomes one small, clear run

**Cons:**
- The first session may hit rough edges (no help panel beyond button tooltips; choosing plates on the whole stand takes about two minutes with no cancel)
- Needs about half an hour of your time at the keyboard

### First a short guide on the page, then try

**Pros:**
- A small help panel (the keys, the order: add, join, choose plates, print) makes the first session smoother
- Cheap: one run

**Cons:**
- Guesses what you will need instead of learning it
- Delays the try by a run; the button tooltips already name every key

### First make choosing plates faster or cancellable, then try

**Pros:**
- Removes the one known slow step (about two minutes on the whole stand, during which the editor waits)

**Cons:**
- Tuning the plate chooser without a real slow case has gone badly before (the runs' own notes say not to)
- It may not bother you at all: you can choose plates once, at the end

### Runs keep polishing the small leftover faults

**Pros:**
- Closes the written-down nits

**Cons:**
- None of them blocks building the stand; spends money without moving the goal

## Recommendation

Try it now. The editor covers every step the stand needs, it can start from nothing, and each step is tested by the editor's 71 tests and by scripts that drive the real page. What is left is unknown until you use it: a guide or a speed-up written now guesses at your problems, while your try names them. The two known rough edges are not worth a run before you have seen them: the button tooltips already name every key, and choosing plates is done once, at the end. If you would rather have a short guide on the page first, that is one run.

## If nothing is decided

The runs carry on with the small leftover faults, which do not move the goal. Phase 9 stays open until you have built the stand in the editor.

## Ruling

Tog, 2026-12-23, from the project pages: Before Tog tries again, the runs first measure and fix the editor's slow framerate, using simplified low-poly display shapes while print files stay exact, and then add a step-by-step tutorial on the page.

## Done

2026-12-23, run 34: the framerate measured and fixed (simplified shapes, 2.0 million triangles a frame down to 0.15 million; print files still the exact parts, pinned by a test), and a ten-step tutorial added to the page, on a practice structure of its own. Tog's next try is the test.
