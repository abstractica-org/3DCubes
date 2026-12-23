---
id: 2026-12-23-should-the-foundation-get-a-files-exists-gotcha
title: "Should the foundation's Java notes get a Files.exists gotcha?"
status: ruled
stakes: low
confidence: 80
opened: 2026-12-23
ruled: 2026-12-23
repo: 3dcubes
by: 4e09d666-1730-455c-8574-0f7b020a1638
recommends: add-it-to-the-foundation-s-java-notes
---

## Problem

In Java, `!Files.exists(p)` is true not only when a file is missing but also when Java cannot tell (a folder without permission, a link loop). Code that means 'the file is not there' then treats an unreadable file as missing: the SmartCubes editor would have opened an empty structure over a file it could not read. Two independent reviews (runs 32 and 33) caught this; the fix is `Files.notExists(p)`, which is true only when the file is known to be absent. It is a general Java fact, not a SmartCubes one, and the foundation's Java notes do not have it. Adding to the shared library is your call (the promotion rule), so it waits for you.

## Options

### Add it to the foundation's Java notes

**Pros:**
- Every Java project reads it at session start; the next one avoids the mistake without a review finding it
- Short: one gotcha node with the symptom, cause and fix

**Cons:**
- One more line in every Java project's session pack
- Seen in one project only, though twice

### Keep it in 3dcubes only (flag it as a promotion candidate)

**Pros:**
- Follows the promotion rule's wait-for-a-second-project path
- Costs nothing now

**Cons:**
- Other Java projects will not see it until one hits the same bug

### Do nothing

**Pros:**
- No work

**Cons:**
- The fact lives only in the 3dcubes code comment and session logs

## Recommendation

It is a plain, stable fact of the Java library (not a design opinion), it was missed twice by the code's own author and found only by fresh reviews, and the fix is one call. The usual argument for waiting (premature generalisation) does not apply to a fact about the JDK.

## If nothing is decided

It stays recorded in the 3dcubes editor code and tree; other projects are unaffected until they meet the bug.

## Ruling

**Add it to the foundation's Java notes** (`add-it-to-the-foundation-s-java-notes`). Tog, 2026-12-23, from the project pages.
