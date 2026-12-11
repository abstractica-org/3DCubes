package org.abstractica.smartcubes.base.connection;

/**
 * What a connection point is. The list grows as more parts declare their points (phase 7 of PLAN.md);
 * the first four are the bars' and the clickers', the next three the plates', the next six the bearing joint's
 * ({@code BBAxlesAndPlates}; their sizes are fixed millimetres, for the bought 16 mm thrust bearing and 8 mm axle), the
 * next two the axle's ends, then the bearing housing's rings and the axle lock's barbs, the next two the wheel's rim and
 * the tyre's ridge ({@code Wheels}; fixed millimetres too), the last two the servo motor's clicker tail and its adapter's
 * slot ({@code Features}' motor adapters).
 */
public enum Kind
{
	/** The opening of an 11 mm clicker hole on a face, where a clicker's tip goes in. */
	HOLE,
	/** A 4 mm dimple on a face, where a plate's ball seats; its position is the dimple sphere's centre. */
	DIMPLE,
	/** Where a clicker's tip starts: the plane the tip sticks out of, at the tip's axis. Goes into a {@link #HOLE}. */
	CLICKER_TIP,
	/** A clicker's flat-sided base: the plane of its flange, at its axis. Sits in a plate's clicker-base pocket. */
	CLICKER_BASE,
	/**
	 * A plate's cross pocket ({@code Features.doubleClickerBaseCutout}, two 7 mm slots crossed) where a
	 * clicker's base sits: the pocket's axis on the face its wide flange end opens on, facing out of that face.
	 * Holds the clicker's flats at any of four quarter turns.
	 */
	CROSS_POCKET,
	/**
	 * A plate's round pocket ({@code Features.roundClickerBaseCutout}) where a clicker's base sits and turns
	 * freely: the pocket's axis on the face its wide flange end opens on, facing out of that face.
	 */
	ROUND_POCKET,
	/**
	 * A plate's 4 mm ball ({@code Features.ballAddon}), half of it standing out of the plate's face: its position
	 * is the ball's centre, on that face, facing the way it sticks out. Sits in a {@link #DIMPLE}. The position is
	 * always on the face, where the plate meets the bar: a bearing plate's balls are set 0.2 mm into its face, so
	 * their point is on the face, 0.2 mm beyond their centre (the probe fits at either height; the test's drawn list
	 * of points is what checks it).
	 */
	BALL,
	/**
	 * A seat for one ring of the 16 mm thrust bearing (a bearing plate's 16.1 mm recess, or the floor of the bearing
	 * housing's 16.2 mm bore, {@code BBExtension}): its position is on the axis at the seat's floor, where the ring's
	 * face touches, facing out of the face the seat opens on. Meets a {@link #BEARING}, or a housing {@link #RING}.
	 */
	BEARING_SEAT,
	/**
	 * An end face of the 16 mm thrust bearing (bought; {@code BBDummy} is its printed stand-in): on the axis at that
	 * face, facing out of it. Sits on a {@link #BEARING_SEAT}.
	 */
	BEARING,
	/**
	 * A bearing plate's cross-shaped insert pocket (two 4 mm arms, 20 mm long, 1.4 mm deep): on the axis at the face
	 * it opens on, facing out of it. Holds an {@link #INSERT_KEY} at four quarter turns.
	 */
	INSERT_POCKET,
	/**
	 * An insert's cross key: on the axis at the plane where the key ends and the boss starts, facing the way the key
	 * sticks out. Sits in an {@link #INSERT_POCKET}.
	 */
	INSERT_KEY,
	/**
	 * An insert's 10.8 mm round boss: on the axis at the same plane as its key, facing the way the boss sticks out.
	 * Goes into a {@link #HOLE}.
	 */
	INSERT_BOSS,
	/**
	 * An opening of a hole the 8 mm axle passes through (an insert, the bearing): on the axis at the face it opens on,
	 * facing out of it. Its turn says whether the axle spins in it (round: free) or is held (flats: half; flats and a
	 * ridge in the axle's slit: fixed).
	 */
	AXLE_HOLE,
	/**
	 * An axle's head: on the axis at the plane where its 10.1 mm head flange meets the 8.1 mm shaft, facing the way the
	 * shaft goes. Sits on an {@link #AXLE_HOLE}'s opening, the shaft through it. Its turn is the shaft's: flats and the
	 * long slit on one side, fixed; flats only (the older axles), half.
	 */
	AXLE_HEAD,
	/**
	 * An axle's snap end (the split end with its lip): on the axis at the lip's shoulder, where the 9.3 mm lip meets the
	 * shaft, facing the way the shaft goes. Catches on the far {@link #AXLE_HOLE}'s opening once pushed through it. Its
	 * turn is the shaft's, as for {@link #AXLE_HEAD}. A double-slit axle has a snap end at both ends.
	 */
	AXLE_SNAP,
	/**
	 * An end face of a housing ring ({@code BBExtensionRingA} to {@code D}: 16.1 mm across, an 11 mm hole, 1.4 to 9.6
	 * mm tall), which stacks with the thrust bearing in the bearing housing's bore ({@code BBExtension}) to set the
	 * bearing's height: on the axis at that face, facing out of it. Sits on a {@link #BEARING_SEAT}, a {@link #BEARING}
	 * face or another ring's face; its 11 mm hole clears the axle, so it touches only the bearing's outer part.
	 * Round: free.
	 */
	RING,
	/**
	 * The axle lock's barbs ({@code AxleLock}: a 2 mm slice of a short axle, its two prongs split by a 4 mm gap, each
	 * ending in a barb shaped like the axle's lip). Tog (2026-12-11): the lock slides into the slit at an axle's snap
	 * end, after that end has gone through a hole, to stop the end squeezing; its barbs catch the hole's inner edge.
	 * The lock is thinner than the slit, so nothing but its barbs sets how deep it goes. The point is where the barbs
	 * catch: on the lock's axis at their shoulder, where the 9.3 mm barbs meet the prongs, facing along the prongs
	 * towards the lock's head, as an {@link #AXLE_SNAP} faces. Catches on an {@link #AXLE_HOLE}'s opening, the lock in
	 * the slit of an axle whose snap end is through that hole. Flat, it fits the slit either way round: half.
	 */
	AXLE_LOCK,
	/**
	 * The wheel's rim ({@code Wheel}): the groove round its outside that the tyre's ridge sits in (the 200 mm wheel:
	 * the rim is radius 92 at its two edges and 88 in the groove's floor, the groove 8 mm wide with 4 mm cones either
	 * side, the exact complement of the tyre's inside). On the wheel's axis at the groove's mid-plane, facing along the
	 * axis; the wheel has two, one facing each way, as the tyre fits either way up (as a {@link #RING} has a point per
	 * end face). Meets a {@link #TYRE}. The touching surface is round, so by the turn rule it is free; in practice the
	 * stretched tyre's friction on the rim holds it, which the model does not describe.
	 */
	RIM,
	/**
	 * The tyre's ridge ({@code Tire}): the inside of the tyre, radius 92 at its two edges and 88 along the ridge in the
	 * middle, which sits in a wheel's {@link #RIM} groove. On the tyre's axis at the ridge's mid-plane, facing along
	 * the axis; one point facing each way, as for the rim. Free, as the rim (the stretched tyre's friction holds it in
	 * practice).
	 */
	TYRE,
	/**
	 * The end of a clicker's tail ({@code ServoMotorClicker}: {@code Features.baseClicker(1, 4)}, its base's 12.8 mm
	 * diameter with 7 mm flats carried on 4 mm below the flange plane): on the axis at the tail's end face, facing the
	 * way the tail sticks out. The tail goes into a {@link #TAIL_SLOT} and its end bottoms on the slot's floor. Its
	 * flats are held by the slot's: half.
	 */
	CLICKER_TAIL,
	/**
	 * The servo adapter's slot ({@code ServoMotorAdapter}: 13 mm across clipped to 7 mm wide, 4 mm deep from the top
	 * face) that a {@link #CLICKER_TAIL} goes into: on the axis at the slot's floor, where the tail's end rests, facing
	 * out of the face the slot opens on (as a {@link #BEARING_SEAT} is on its floor). Holds the tail's flats: half.
	 */
	TAIL_SLOT
}
