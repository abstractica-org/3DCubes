package org.abstractica.smartcubes.structure;

import org.abstractica.javacsg.Geometry3D;
import org.abstractica.javacsg.JavaCSG;
import org.abstractica.smartcubes.base.connection.ConnectionPoint;
import org.abstractica.smartcubes.base.connection.Direction;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * One of the 24 turns that keep the axes on the axes (the cube's rotations; no mirror images): a 3 by 3 matrix of
 * 0, 1 and -1, one non-zero entry per row and column, determinant 1. These are the only turns a part placed on the
 * grid can have. A rotation turns about the origin; where that origin is, the user of it says.
 */
public final class Rotation
{
	public static final Rotation IDENTITY = new Rotation(new int[] {1, 0, 0, 0, 1, 0, 0, 0, 1});

	private static final List<Rotation> ALL = generateAll();

	private final int[] m; // row-major

	private Rotation(int[] m)
	{
		this.m = m;
	}

	/** All 24, the identity first. */
	public static List<Rotation> all()
	{
		return ALL;
	}

	/** {@code quarterTurns} quarter turns about {@code axis}, right-handed (counter-clockwise looking against it). */
	public static Rotation about(Direction axis, int quarterTurns)
	{
		int[] q = new int[9];
		// one quarter turn about the unit vector a: v -> a (a . v) + a x v (cos 90 = 0, sin 90 = 1)
		int[] a = {axis.x, axis.y, axis.z};
		for (int col = 0; col < 3; col++)
		{
			int[] v = new int[3];
			v[col] = 1;
			int dot = a[0] * v[0] + a[1] * v[1] + a[2] * v[2];
			int[] cross = {a[1] * v[2] - a[2] * v[1], a[2] * v[0] - a[0] * v[2], a[0] * v[1] - a[1] * v[0]};
			for (int row = 0; row < 3; row++)
			{
				q[3 * row + col] = a[row] * dot + cross[row];
			}
		}
		Rotation one = new Rotation(q);
		Rotation r = IDENTITY;
		for (int i = 0; i < Math.floorMod(quarterTurns, 4); i++)
		{
			r = one.after(r);
		}
		return r;
	}

	/**
	 * The rotation that turns +z to {@code d}, a fixed choice among the four that do: the identity for +z, half a
	 * turn about x for -z, a quarter turn about y for ±x and about x for ±y. Parts made standing along +z (clickers,
	 * plates) are turned onto a joint's axis by it.
	 */
	public static Rotation zTo(Direction d)
	{
		return switch (d)
		{
			case Z_PLUS -> IDENTITY;
			case Z_MINUS -> about(Direction.X_PLUS, 2);
			case X_PLUS -> about(Direction.Y_PLUS, 1);
			case X_MINUS -> about(Direction.Y_PLUS, -1);
			case Y_PLUS -> about(Direction.X_PLUS, -1);
			case Y_MINUS -> about(Direction.X_PLUS, 1);
		};
	}

	/** This rotation done after {@code first}: {@code this.after(first).apply(v) == this.apply(first.apply(v))}. */
	public Rotation after(Rotation first)
	{
		int[] r = new int[9];
		for (int i = 0; i < 3; i++)
		{
			for (int j = 0; j < 3; j++)
			{
				int s = 0;
				for (int k = 0; k < 3; k++)
				{
					s += m[3 * i + k] * first.m[3 * k + j];
				}
				r[3 * i + j] = s;
			}
		}
		return new Rotation(r);
	}

	public Vec3i apply(Vec3i v)
	{
		return new Vec3i(m[0] * v.x() + m[1] * v.y() + m[2] * v.z(), m[3] * v.x() + m[4] * v.y() + m[5] * v.z(),
				m[6] * v.x() + m[7] * v.y() + m[8] * v.z());
	}

	public Direction apply(Direction d)
	{
		Vec3i v = apply(Vec3i.of(d));
		return Direction.of(v.x(), v.y(), v.z());
	}

	/** The position (x, y, z) turned by this rotation. */
	public double[] apply(double x, double y, double z)
	{
		return new double[] {m[0] * x + m[1] * y + m[2] * z, m[3] * x + m[4] * y + m[5] * z, m[6] * x + m[7] * y + m[8] * z};
	}

	/** The point turned by this rotation, then moved by (dx, dy, dz) mm. */
	public ConnectionPoint apply(ConnectionPoint p, double dx, double dy, double dz)
	{
		double[] r = apply(p.x(), p.y(), p.z());
		return new ConnectionPoint(p.kind(), r[0] + dx, r[1] + dy, r[2] + dz, apply(p.direction()), p.turn());
	}

	private static List<Rotation> generateAll()
	{
		Set<Rotation> found = new LinkedHashSet<>();
		found.add(IDENTITY);
		List<Rotation> queue = new ArrayList<>(found);
		List<Rotation> steps = List.of(about(Direction.X_PLUS, 1), about(Direction.Y_PLUS, 1), about(Direction.Z_PLUS, 1));
		for (int i = 0; i < queue.size(); i++)
		{
			for (Rotation s : steps)
			{
				Rotation r = s.after(queue.get(i));
				if (found.add(r))
				{
					queue.add(r);
				}
			}
		}
		if (found.size() != 24)
		{
			throw new IllegalStateException("Expected 24 rotations, found " + found.size());
		}
		return List.copyOf(found);
	}

	@Override
	public boolean equals(Object o)
	{
		return o instanceof Rotation r && Arrays.equals(m, r.m);
	}

	@Override
	public int hashCode()
	{
		return Arrays.hashCode(m);
	}

	/** {@code g} turned by this rotation, in quarter turns about x, then y, then z. */
	public Geometry3D apply(JavaCSG csg, Geometry3D g)
	{
		for (int x = 0; x < 4; x++)
		{
			for (int y = 0; y < 4; y++)
			{
				for (int z = 0; z < 4; z++)
				{
					Rotation r = about(Direction.Z_PLUS, z).after(about(Direction.Y_PLUS, y)).after(about(Direction.X_PLUS, x));
					if (r.equals(this))
					{
						g = x == 0 ? g : csg.rotate3DX(csg.degrees(90 * x)).transform(g);
						g = y == 0 ? g : csg.rotate3DY(csg.degrees(90 * y)).transform(g);
						return z == 0 ? g : csg.rotate3DZ(csg.degrees(90 * z)).transform(g);
					}
				}
			}
		}
		throw new IllegalStateException("No quarter turns make " + this);
	}

	/** The images of +x, +y and +z, e.g. {@code [+x, +y, +z]} for the identity. */
	@Override
	public String toString()
	{
		return "[" + apply(Direction.X_PLUS) + ", " + apply(Direction.Y_PLUS) + ", " + apply(Direction.Z_PLUS) + "]";
	}
}
