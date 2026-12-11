package org.abstractica.smartcubes.base.connection;

/**
 * What a connection point is. The list grows as more parts declare their points (phase 7 of PLAN.md);
 * these are the kinds of the bars and the clickers.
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
	CLICKER_BASE
}
