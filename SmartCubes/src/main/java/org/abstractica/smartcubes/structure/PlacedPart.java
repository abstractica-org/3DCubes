package org.abstractica.smartcubes.structure;

import org.abstractica.javacsg.Geometry3D;
import org.abstractica.javacsg.JavaCSG;
import org.abstractica.smartcubes.base.MadePart;
import org.abstractica.smartcubes.base.connection.ConnectionPoint;

import java.util.ArrayList;
import java.util.List;

/**
 * A part where it sits in a structure, on the lattice of quarter cells: turned by {@code rotation} about its own
 * origin (the origin of the frame its points are declared in), then moved by {@code offset} quarter cells. A
 * quarter cell is 4 mm at scale 1 ({@link Structure#quarter()}). The structural parts ({@link Placement}) sit in
 * whole cells; what a recipe adds (clickers, plates) sits on the quarter-cell lattice.
 * <p>
 * {@code lift} is for the bearing joint's parts, whose heights are fixed millimetres (a bought bearing, a 3.6 mm plate)
 * and so miss the lattice: before anything else the part is moved by {@code lift} mm along its own +z, which puts the
 * plane that meets something else at its origin. It is 0 for every other part.
 */
public record PlacedPart(String name, MadePart part, Rotation rotation, Vec3i offset, double lift)
{
	/** A part wholly on the lattice. */
	public PlacedPart(String name, MadePart part, Rotation rotation, Vec3i offset)
	{
		this(name, part, rotation, offset, 0);
	}

	/** The same part under another name. */
	public PlacedPart named(String newName)
	{
		return new PlacedPart(newName, part, rotation, offset, lift);
	}

	/** The part's solid where it sits; {@code quarter} is the lattice step in mm (4 · scale). */
	public Geometry3D solid(JavaCSG csg, double quarter)
	{
		Geometry3D g = rotation.apply(csg, csg.translate3DZ(lift).transform(part.shape()));
		return csg.translate3D(quarter * offset.x(), quarter * offset.y(), quarter * offset.z()).transform(g);
	}

	/** The part's points where it sits; {@code quarter} is the lattice step in mm (4 · scale). */
	public List<ConnectionPoint> points(double quarter)
	{
		List<ConnectionPoint> moved = new ArrayList<>(part.points().size());
		for (ConnectionPoint p : part.points())
		{
			ConnectionPoint lifted = new ConnectionPoint(p.kind(), p.x(), p.y(), p.z() + lift, p.direction(), p.turn());
			moved.add(rotation.apply(lifted, quarter * offset.x(), quarter * offset.y(), quarter * offset.z()));
		}
		return moved;
	}
}
