package org.abstractica.smartcubes.structure;

/** The kinds of joint (PLAN.md, "The model behind phases 7–9", layer 2). */
public enum JointKind
{
	/** Rigid: double clicker + square plate + square plate. */
	FIXED,
	/** Turning about the joint's axis: double clicker + square plate + turn plate, the turn plate toward the part that turns. */
	ROTATING_PLAIN,
	/** Turning about the joint's axis on the 16 mm thrust ball bearing: {@code BBPlate} + bearing + {@code BBPlate}, a free insert in each. The axle is not in the recipe yet. */
	ROTATING_BEARING
}
