package org.abstractica.smartcubes.base.connection;

import org.abstractica.javacsg.JavaCSG;
import org.abstractica.javacsg.Transform3D;
import org.abstractica.javacsg.Vector3D;

/**
 * Where a part can be joined to another: a kind, a position in mm in the part's as-used frame, the axis
 * direction it faces (see {@link Direction}) and its turn rule (see {@link Turn}). Positions are rounded to
 * a millionth of a millimetre, so a point moved by the same transforms as its feature compares equal to
 * the point written by hand.
 */
public record ConnectionPoint(Kind kind, double x, double y, double z, Direction direction, Turn turn)
{
	private static final double ROUND = 1e6;

	public ConnectionPoint
	{
		x = round(x);
		y = round(y);
		z = round(z);
	}

	private static double round(double v)
	{
		double r = Math.round(v * ROUND) / ROUND;
		return r == 0 ? 0 : r; // no -0.0
	}

	/** The same point moved by {@code t}, the transform that moves its feature's shape. */
	public ConnectionPoint transform(JavaCSG csg, Transform3D t)
	{
		Vector3D p = t.transformPoint(csg.vector3D(x, y, z));
		Direction d = Direction.of(t.transformDirection(direction.vector(csg)));
		return new ConnectionPoint(kind, p.x(), p.y(), p.z(), d, turn);
	}

	/** Whether the position lies on the 4 mm lattice. */
	public boolean onLattice(double lattice)
	{
		return isMultiple(x, lattice) && isMultiple(y, lattice) && isMultiple(z, lattice);
	}

	private static boolean isMultiple(double v, double lattice)
	{
		return Math.abs(v / lattice - Math.round(v / lattice)) < 1e-6;
	}

	@Override
	public String toString()
	{
		return kind + " at (" + x + ", " + y + ", " + z + ") facing " + direction + ", turn " + turn;
	}
}
