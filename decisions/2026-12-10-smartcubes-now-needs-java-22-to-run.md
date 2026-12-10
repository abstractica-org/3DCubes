---
id: 2026-12-10-smartcubes-now-needs-java-22-to-run
title: "SmartCubes now needs Java 22 to run, but its build file still says Java 21: raise it?"
status: proposed
stakes: low
confidence: 82
opened: 2026-12-10
repo: 3dcubes
by: 906158e5-5d44-409b-abc4-e41204948d39
recommends: raise-it-to-22
---

## Problem

Phase 6 (run 6, 2026-12-10) moved SmartCubes to JavaCSG `main`, the version with the Manifold backend. JavaCSG `main` is compiled for Java 22, because Manifold is called through Java's foreign-function API, final only since Java 22. SmartCubes' build file (`SmartCubes/pom.xml`) still says Java 21, and it still compiles: the installed JDK 25 accepts the newer library. But SmartCubes now runs only on Java 22 or newer. On a Java 21 machine it would build and then fail at the first part with "UnsupportedClassVersionError". So the build file states a Java version that no longer works. The Java version is yours to set (DELEGATION.md), so run 6 left it at 21 and wrote the real requirement in `SmartCubes/baseline/README.md` and the knowledge tree. The rest of the CSG family is on Java 22 (JavaCSG) and 23 (CSGClickSystem, the railway server); this machine has JDK 25.

## Options

### Raise it to 22

**Pros:**
- The build file says what is true: the lowest Java that runs it
- Matches JavaCSG, the library it depends on
- A one-line change; nothing else moves

**Cons:**
- A build change, so it needs your ruling
- Someone on Java 21 then cannot even compile it (but they could not run it before either)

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
- The build file is misleading: a Java 21 user builds successfully, then fails at run time
- The real requirement lives only in documentation

## Recommendation

Raise it to 22. It is the smallest change that makes the build file tell the truth. Java 22 is exactly what JavaCSG main needs and what JavaCSG itself declares. Going to 25 adds a restriction nothing needs yet. Leaving it at 21 keeps a version that compiles but cannot run, which is the kind of quiet trap the baseline work has been removing. If you want the whole family on one Java, that is a family-wide decision for csgworkshop; 22 here does not block it.

## If nothing is decided

The build file stays at Java 21. SmartCubes keeps working on Java 22 or newer, as the documentation says, and fails at run time on Java 21.
