package org.abstractica.smartcubes.base.connection;

/**
 * What a connection point is. The list grows as more parts declare their points (phase 7 of PLAN.md);
 * the first four are the bars' and the clickers', the last three the plates'.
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
	 * is the ball's centre, on that face, facing the way it sticks out. Sits in a {@link #DIMPLE}.
	 */
	BALL
}
