---
id: 2026-12-12-what-does-your-printer-stand-look-like
title: What does your printer stand look like, so it can be the first structure saved as a file?
status: done
stakes: medium
confidence: 85
opened: 2026-12-12
ruled: 2026-12-14
repo: 3dcubes
by: 3128c3bc-8899-44c7-bdb5-3ad4b4f8eb46
recommends: you-describe-the-real-stand-in-a-few-lines-or-with-a-photo
---

## Problem

The plan says phase 8 (whole structures, saved as files) is finished when the printer stand exists as a saved structure that passes every check. Later you build the same stand in the editor. But nothing in the project says how the stand is built. The only thing here is its foot block: 56 by 56 by 16 mm, with four holes underneath that take bars and a round recess on top for one of the printer's feet. Which bars you used, how many, how high the stand is and how far apart the feet sit is not written down anywhere, neither in this project nor in the survey of your parts. Saving files comes first, and that waits on another question (whether a joint stores its quarter turn), but the layout will be needed right after it. So it is asked now, to save a round of waiting.

## Options

### You describe the real stand, in a few lines or with a photo

**Pros:**
- The first saved structure is something you have built, so the checks and the parts list can be held against the real thing
- Shows at once which joints and plates you use in practice

**Cons:**
- Takes some minutes of your time
- A photo may leave details to ask about

### A run designs a simple stand, and you correct it

**Pros:**
- Costs you only a look at a picture
- Work can start as soon as saving is ruled

**Cons:**
- It is a guess: passing the checks says nothing about whether it matches your stand
- The distance between the printer's feet must be found or measured, and you may have to correct it

### Another structure you know well takes the stand's place

**Pros:**
- You can pick something small that you remember exactly
- Could include a turning joint, which a stand probably does not

**Cons:**
- Changes what the plan calls done
- You still have to describe it

## Recommendation

The point of the test is to hold the code against something that works in your makerlab. A stand designed by a run would pass the checks because it was designed to pass them. A few lines are enough: the bars by length and which way they go (for example "four uprights of 6, joined at the top by two of 12 and two of 10"), the height, the distance between the feet, and where you put corner or side plates. If you would rather not, a run's own design that you correct is a fair second choice: it still proves that saving and loading work.

## If nothing is decided

Runs build saving to files once that question is ruled, and test it on small made-up structures. The printer stand, and with it the end of phase 8, waits.

## Ruling

**You describe the real stand, in a few lines or with a photo** (`you-describe-the-real-stand-in-a-few-lines-or-with-a-photo`). Tog, 2026-12-14, in conversation with session dfda3a33.

Tog's words: “It is a cubic frame, same lenght on all three sides. [...] When the stands are put together, that is done with double-clickers between them. [...] 1. both will actually work, but I think to remember making it with 12 long that runs throug. 2. There is not on the picture, but there should be. 3. yes, two square plates and the recess points inward. 4. yes, you did that correctly. 5. yes where two bars connect to make a longer bar it is strengthend with plates on all four sides. 6. yes, exactly 28”

What it means, as the session reads it (not Tog's words): Tog sent a photo and corrected a 3D model made from it. The numbers answer: (1) cube or 12-long bars in the corners, (2) an inside corner plate in each corner of the open front, (3) the feet, (4) a square plate on the closed sides' corners that also holds the brace's end, (5) long plates where two bars meet, (6) how many double clickers join two stands. The layout is in knowledge/structures/printer-stand/; which way the 12-long bars run was not said.

## Done

2026-12-15 (run 23): the stand is built from this layout (`PrinterStandStructure`, the 12-long bars as the uprights) and saved as `SmartCubes/structures/printer-stand.txt`; it passes every check. Its plates are the chooser's, not the ones described here: `decisions/2026-12-15-should-the-saved-printer-stand-use-the.md` asks which you want.
