package org.abstractica.smartcubes.structure;

import org.abstractica.smartcubes.base.connection.Direction;

import java.util.ArrayList;
import java.util.List;

/**
 * A joint between two placed parts, {@code a} and {@code b} (their {@link Placement} names), and the choices it
 * carries (PLAN.md, phase 8: "kind, quarter turn, plain or bearing, stiffening plates").
 * <p>
 * Where: the joint's axis runs through the structure's {@code cell}, a cell of {@code a}, along {@code toward}, the
 * way from {@code a} to {@code b}. It starts at {@code a}'s face (12 · scale mm from that cell's centre) and takes
 * the half cell (8 · scale mm) to {@code b}'s face; {@code b}'s cell on the axis is {@code cell + 2 · toward}. A
 * hole of each part opens there ({@link Structure#check} says when one does not).
 * <p>
 * The choices:
 * <ul>
 * <li>{@code kind}: fixed, rotating plain or rotating with a bearing (so "plain or bearing" is part of the
 * kind).</li>
 * <li>Which part turns, for a rotating kind: {@code b} always. The plain recipe puts the turn plate toward
 * {@code b}; {@code a} keeps the clicker. (Physically the two turn against each other; the choice is which side the
 * clicker is held to.) To make {@code a} the turning side, swap the names.</li>
 * <li>The quarter turn is not stored: it is already in the two parts' placements. With {@code a} placed, the four
 * quarter turns of a fixed joint are four placements of {@code b} turned about the joint's axis, and a placement
 * holds one rotation; storing a quarter turn as well would say the same thing twice, and the two could disagree.
 * The recipes need none: the square plate looks the same at each quarter turn, and the cross pocket holds the
 * clicker at each of them. An editor (phase 9) offers the quarter turn as a way to place {@code b}.</li>
 * <li>{@code stiffeners}: the plates round the joint ({@link Stiffener}), none unless chosen
 * ({@link Structure#stiffen}). They hold a and b to each other, so they belong on a fixed joint; on a rotating one
 * {@link Structure#check} reports that it cannot turn.</li>
 * </ul>
 */
public record Joint(String a, String b, Vec3i cell, Direction toward, JointKind kind, List<Stiffener> stiffeners)
{
	public Joint
	{
		stiffeners = List.copyOf(stiffeners);
		for (Stiffener s : stiffeners)
		{
			if (!s.suits(toward))
			{
				throw new IllegalArgumentException("A joint along " + toward + " has no such plate: " + s);
			}
		}
	}

	/** A joint without stiffening plates. */
	public Joint(String a, String b, Vec3i cell, Direction toward, JointKind kind)
	{
		this(a, b, cell, toward, kind, List.of());
	}

	/** The same joint with one stiffening plate more. */
	public Joint with(Stiffener s)
	{
		List<Stiffener> all = new ArrayList<>(stiffeners);
		all.add(s);
		return new Joint(a, b, cell, toward, kind, all);
	}

	/** {@code b}'s cell on the joint's axis: {@code cell + 2 · toward}. */
	public Vec3i bCell()
	{
		return cell.plus(Vec3i.of(toward).times(2));
	}

	/** The centre of {@code cell}, in quarter cells: {@code 4 · cell + 3}. */
	public Vec3i centre()
	{
		return cell.times(4).plus(Placement.FIRST_CELL_CENTRE);
	}

	/** Where the axis meets {@code a}'s face, in quarter cells: 3 quarters from the centre, toward {@code b}. */
	public Vec3i faceA()
	{
		return centre().plus(Vec3i.of(toward).times(3));
	}

	/** The middle of the half cell, in quarter cells: where a recipe's clicker has its bases. */
	public Vec3i middle()
	{
		return centre().plus(Vec3i.of(toward).times(4));
	}

	/** Where the axis meets {@code b}'s face, in quarter cells: 5 quarters from {@code a}'s cell centre. */
	public Vec3i faceB()
	{
		return centre().plus(Vec3i.of(toward).times(5));
	}

	public boolean rotating()
	{
		return kind != JointKind.FIXED;
	}
}
