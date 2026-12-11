---
id: 2026-12-10-smartcubes-now-needs-java-22-to-run
title: "SmartCubes now needs Java 22 to run, but its build file still says Java 21: raise it?"
status: done
stakes: low
confidence: 82
opened: 2026-12-10
ruled: 2026-12-11
repo: 3dcubes
by: 906158e5-5d44-409b-abc4-e41204948d39
recommends: raise-it-to-22
---

## Problem

Phase 6 (run 6, 2026-12-10) moved SmartCubes to JavaCSG `main`, the version with the Manifold backend. JavaCSG `main` is compiled for Java 22, because Manifold is called through Java's foreign-function API, final only since Java 22. SmartCubes' build file (`SmartCubes/pom.xml`) still says Java 21, and it still builds here, because the installed JDK 25 accepts the newer library. But SmartCubes now needs Java 22 or newer, both to build and to run: a Java 21 JDK refuses JavaCSG's classes when compiling ("class file has wrong version 66.0, should be 65.0"). So the build file names a Java version that can no longer build it. The Java version is yours to set (DELEGATION.md), so run 6 left it at 21 and wrote the real requirement in `SmartCubes/baseline/README.md` and the knowledge tree. The rest of the CSG family is on Java 22 (JavaCSG, CSGRailroads) and 23 (CSGBlox; CSGClickSystem and the railway server per csgworkshop's survey); this machine has JDK 25.

## Options

### Raise it to 22

**Pros:**
- The build file says what is true: the lowest Java that runs it
- Matches JavaCSG, the library it depends on
- A one-line change; nothing else moves

**Cons:**
- A build change, so it needs your ruling
- None worth the name: Java 21 cannot build it either way; the change only makes the error clearer (Maven says the release is not supported instead of a class-file error)

### Raise it to 25

**Pros:**
- The current long-term-support Java, and the one installed here
- Allows newer language features later

**Cons:**
- Asks more than needed: excludes Java 22–24 for no present reason
- Out of step with the rest of the family (22 and 23)

### Leave it at 21

**Pros:**
- No build change
- It works on this machine and on any machine with Java 22 or newer

**Cons:**
- The build file is misleading: a Java 21 user gets a puzzling class-file-version error instead of a plain "needs Java 22"
- The real requirement lives only in documentation

## Recommendation

Raise it to 22. It is the smallest change that makes the build file tell the truth. Java 22 is exactly what JavaCSG main needs and what JavaCSG itself declares. Going to 25 adds a restriction nothing needs yet. Leaving it at 21 keeps a version that can no longer build it, which is the kind of quiet trap the baseline work has been removing. If you want the whole family on one Java, that is a family-wide decision for csgworkshop; 22 here does not block it.

## If nothing is decided

The build file stays at Java 21. SmartCubes keeps working on Java 22 or newer, as the documentation says, and fails at run time on Java 21.

## Ruling

**Raise it to 22** (`raise-it-to-22`). Tog, 2026-12-11, from the project pages.

## Done

2026-12-11: `SmartCubes/pom.xml` compiles for Java 22; the baseline README and the knowledge tree say so.
