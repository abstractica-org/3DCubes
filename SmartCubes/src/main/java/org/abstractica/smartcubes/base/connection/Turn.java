package org.abstractica.smartcubes.base.connection;

/**
 * How a feature may turn about its direction and still fit the same way: its symmetry. A round hole or
 * pocket is {@link #FREE}; a cross pocket (two slots) {@link #QUARTER}; a clicker's flat-sided base or tip
 * {@link #HALF}; a feature with no symmetry {@link #FIXED}. Whether a joint may turn follows from both
 * sides and from the other points of the same joint (balls in dimples lock it): that is phase 8's rule.
 */
public enum Turn
{
	FREE, QUARTER, HALF, FIXED
}
