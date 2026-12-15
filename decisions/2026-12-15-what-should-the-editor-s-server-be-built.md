---
id: 2026-12-15-what-should-the-editor-s-server-be-built
title: "What should the editor's server be built on?"
status: done
stakes: high
confidence: 80
opened: 2026-12-15
ruled: 2026-12-15
repo: 3dcubes
by: d3f4c94f-019b-4f81-884a-a94ed502820b
recommends: javalin-a-small-web-library-with-jackson-for-json
---

## Problem

Phase 9 of the plan is the editor. In it you place bars in grid cells, pick each joint's kind, and see rule breaks, the parts list and the print files. Phase 8 is done for the frame: structures, joints, the checks and saving to a file all work, and the printer stand passes every check. The delegation keeps the editor's technology for you, so phase 9 cannot start until you rule on it.

You already decided the outline (2026-12-10). It runs in the browser. A Java server owns the parts, the rules and the geometry. The page is a thin 3D view in plain JavaScript, written and kept up by AI, that you never have to read.

The rest of the design is the same whichever option you choose. A ruling on this record is taken to approve these points too (the new module and the three.js copy are build changes, which are yours), unless you say otherwise:
- The editor gets its own Maven module beside `SmartCubes/`, which it uses as a library. The parts library gains no web dependency.
- The server keeps the structure you are building. Each click (add a bar, set a joint, turn, remove, undo) is one small request. The answer carries the changed placements and the check results (overlaps, a joint held still, a loop that locks).
- The server makes each part's shape once with Manifold, as it does today, and sends it to the page as a mesh. The page keeps it and only moves copies around, so a click never waits for geometry.
- three.js, the 3D library, is a copy of release 128 (2021), with the two add-ons the overview page also uses (turning the view with the mouse, and loading meshes), kept in the repo under its MIT licence. That is the release csgworkshop's overview page loads from the web, so the page can show parts the way that page does, as the plan says. The old viewer's copy in `SmartCubes/out/html/deps/` is release 122 (2020) and is not reused. There is no npm and no build step, so the page is a few plain files.
- It runs on your machine at first (`localhost`). Going online comes after the plan.

What is left to choose is what the Java server itself is built on. That is a dependency choice, which is also yours. It decides how much plumbing code there is, and what going online later starts from.

## Options

### Javalin, a small web library, with Jackson for JSON

**Pros:**
- Little plumbing: a route is one line of Java, and JSON goes in and out of plain Java records with no hand-written code
- Has WebSockets if the page should later be told about changes it did not ask for
- Starts in under a second, has no annotations, and composes like a library: the server is a plain main method that you can read
- Runs the same way behind a proxy when the editor goes online

**Cons:**
- New dependencies in the editor's module, to keep up to date: Javalin and Jackson, and what they bring with them (the Jetty web server, Kotlin's standard library, since Javalin is written in Kotlin, and the SLF4J logging interface)
- Not the stack your other web apps use (the school platform and webapp-foundation are Spring Boot)

### The web server built into Java, with no new library

**Pros:**
- No new dependency at all: Java already has a small HTTP server built in
- Nothing to update but Java itself

**Cons:**
- Java has no JSON support, so a small JSON reader and writer must be written by hand and tested (or the page reads the structure file's own text format)
- Routing, errors and serving the page's files are hand-written too, maybe 200–400 lines of plumbing that is not about cubes
- No WebSockets

### Spring Boot, as in webapp-foundation and the school platform

**Pros:**
- The same stack as your other web apps, so going online could later take sign-in and hosting from webapp-foundation
- Everything is there: JSON, WebSockets, static files, testing

**Cons:**
- Heavy for one page and a handful of requests on your own machine: slower start, many dependencies, and wiring done by annotations
- To use webapp-foundation's jars it would need Java 25 (this repo uses 22), which is another change for you to approve
- Going online is after this plan, so its needs would be paid for now and used later

### Decide later

**Pros:**
- Nothing is added to the build

**Cons:**
- Phase 9, the last phase of the goals, cannot start, and runs can only do housekeeping and the optional items

## Recommendation

Everything that matters already lives in plain Java classes: the structure, the joints, the checks, the plate chooser and the file format. The server only passes clicks to them and answers back. So the server layer is thin, and a later move to another stack would rewrite only that layer.

Javalin keeps that layer short and readable, with no annotations, and adds only what is needed (HTTP, JSON, WebSockets if wanted). The built-in Java server avoids dependencies, but the cost is a hand-written JSON reader and writer plus routing: plumbing that has to be tested and kept up, and that is not about cubes. Spring Boot is what your other web apps use. It pays now for going online later, when the editor is for you on your own machine first, and reusing webapp-foundation's code would also need a Java version change.

If you would rather take webapp-foundation's sign-in when the editor goes online, the server layer can be moved into a Spring app then.

Confidence: 80.

## If nothing is decided

Phase 9 waits. Runs carry out the open record on the printer stand's plates if you rule it, and otherwise do only housekeeping and the optional items (for example, trying the plate chooser on the buggy).

## Ruling

**Javalin, a small web library, with Jackson for JSON** (`javalin-a-small-web-library-with-jackson-for-json`). Tog, 2026-12-15, from the project pages.

## Done

2026-12-16 (run 26): the `editor/` Maven module is built on Javalin 7.3.0 with Jackson 2 and slf4j-simple, beside `SmartCubes/` under a root aggregator pom; its server serves the printer stand from its file and the page (three.js r128 with OrbitControls and GLTFLoader, kept in the repo) draws it. The rest of phase 9 (clicks, editing, checks) builds on it in later runs.
