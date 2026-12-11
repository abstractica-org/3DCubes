package org.abstractica.smartcubes.base.connection;

import org.abstractica.javacsg.JavaCSG;
import org.abstractica.javacsg.Vector3D;

/**
 * One of the six axis directions. A connection point faces one of them: for a hollow feature (hole, dimple,
 * pocket) it is the outward normal of the face it opens on; for a protruding feature (a clicker's tip or base,
 * a ball) it is the way the feature sticks out from its contact plane. Two points join when they sit at the
 * same position and face opposite ways.
 */
public enum Direction
{
	X_PLUS(1, 0, 0), X_MINUS(-1, 0, 0), Y_PLUS(0, 1, 0), Y_MINUS(0, -1, 0), Z_PLUS(0, 0, 1), Z_MINUS(0, 0, -1);

	public final int x, y, z;

	Direction(int x, int y, int z)
	{
		this.x = x;
		this.y = y;
		this.z = z;
	}

	public Direction opposite()
	{
		return of(-x, -y, -z);
	}

	public Vector3D vector(JavaCSG csg)
	{
		return csg.vector3D(x, y, z);
	}

	public static Direction of(int x, int y, int z)
	{
		for (Direction d : values())
		{
			if (d.x == x && d.y == y && d.z == z)
			{
				return d;
			}
		}
		throw new IllegalArgumentException("Not an axis direction: " + x + "," + y + "," + z);
	}

	/** The axis direction a transformed direction vector points along; fails loudly if it is not along an axis. */
	public static Direction of(Vector3D v)
	{
		int[] r = {(int) Math.round(v.x()), (int) Math.round(v.y()), (int) Math.round(v.z())};
		if (Math.abs(v.x() - r[0]) > 1e-6 || Math.abs(v.y() - r[1]) > 1e-6 || Math.abs(v.z() - r[2]) > 1e-6)
		{
			throw new IllegalArgumentException("Not an axis direction: " + v.x() + "," + v.y() + "," + v.z());
		}
		return of(r[0], r[1], r[2]);
	}
}
