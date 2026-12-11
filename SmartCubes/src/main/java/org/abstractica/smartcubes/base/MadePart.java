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
 * The older {@link Part} interface (a name and a recipe for the shape) is what the fixed-size plates and the
 * motor bricks still use; as phase 7 reaches them they return a {@code MadePart} too.
 */
public record MadePart(String name, Geometry3D shape, List<ConnectionPoint> points, Transform3D printTurn)
{
	public MadePart
	{
		points = List.copyOf(points);
	}

	/** The shape turned for printing: what the STL file holds. */
	public Geometry3D printShape()
	{
		return printTurn.transform(shape);
	}
}
