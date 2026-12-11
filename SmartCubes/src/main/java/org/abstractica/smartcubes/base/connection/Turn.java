package org.abstractica.smartcubes.base.connection;

/**
 * How a feature may turn about its own direction and still fit its partner the same way: the symmetry of
 * its touching surface, not of its whole shape (Tog's ruling,
 * decisions/2026-12-11-should-a-connection-point-s-turn-rule-describe.md). A round hole, pocket or
 * clicker tip is {@link #FREE}; a cross pocket (two slots) {@link #QUARTER}; a clicker's flat-sided base
 * {@link #HALF}; a feature with no symmetry {@link #FIXED}.
 * <p>
 * The joint rule built on it (PLAN.md, "The model behind phases 7–9"): two parts can turn about an axis
 * only if every contact between them lies on that axis and lets it turn; a contact on the axis lets it
 * turn if either side is free; a contact off the axis (a ball in a dimple) holds it.
 */
public enum Turn
{
	FREE, QUARTER, HALF, FIXED
}
