package org.abstractica.smartcubes.structure;

import org.abstractica.smartcubes.base.MadePart;
import org.abstractica.smartcubes.base.connection.ConnectionPoint;

import java.util.ArrayList;
import java.util.List;

/**
 * A part where it sits in a structure, on the lattice of quarter cells: turned by {@code rotation} about its own
 * origin (the origin of the frame its points are declared in), then moved by {@code offset} quarter cells. A
 * quarter cell is 4 mm at scale 1 ({@link Structure#quarter()}). The structural parts ({@link Placement}) sit in
 * whole cells; what a recipe adds (clickers, plates) sits on the quarter-cell lattice.
 */
public record PlacedPart(String name, MadePart part, Rotation rotation, Vec3i offset)
{
	/** The part's points where it sits; {@code quarter} is the lattice step in mm (4 · scale). */
	public List<ConnectionPoint> points(double quarter)
	{
		List<ConnectionPoint> moved = new ArrayList<>(part.points().size());
		for (ConnectionPoint p : part.points())
		{
			moved.add(rotation.apply(p, quarter * offset.x(), quarter * offset.y(), quarter * offset.z()));
		}
		return moved;
	}
}
