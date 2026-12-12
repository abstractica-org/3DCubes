package org.abstractica.smartcubes.base;

import org.abstractica.javacsg.Geometry3D;
import org.abstractica.javacsg.Transform3D;
import org.abstractica.smartcubes.base.connection.ConnectionPoint;

import java.util.List;

/**
 * A part as made (phase 7 of PLAN.md): its name, its shape in the position it is used in, the points where
 * it joins other parts (in that same frame), and the turn that lays it on the print bed. Clickers, for
 * example, are used standing along +z and printed lying down. The catalogue, an assembly and the print file
 * all come from this one object.
 * <p>
 * The two motor bricks are each bolted together from several pieces printed in one file. Tog ruled (2026-12-12,
 * {@code decisions/2026-12-11-the-two-motor-bricks-are-each-printed.md}) that such a brick is one part: its shape and
 * points are the assembled brick's, and its {@code printLayout} is the pieces laid out on the bed, which no turn of the
 * assembled shape can give. Every other part has no layout ({@code null}): it prints as its shape turned.
 * <p>
 * The older {@link Part} interface (a name and a recipe for the shape) is what the fixed-size plates and the
 * motor bricks also offer; it returns the {@link #printShape()}.
 */
public record MadePart(String name, Geometry3D shape, List<ConnectionPoint> points, Transform3D printTurn,
					   Geometry3D printLayout)
{
	public MadePart
	{
		points = List.copyOf(points);
	}

	/** A part in one piece, printed as its shape turned by {@code printTurn}. */
	public MadePart(String name, Geometry3D shape, List<ConnectionPoint> points, Transform3D printTurn)
	{
		this(name, shape, points, printTurn, null);
	}

	/** What the STL file holds: the pieces laid out for printing if the part has several, else the shape turned. */
	public Geometry3D printShape()
	{
		return printLayout != null ? printLayout : printTurn.transform(shape);
	}
}
