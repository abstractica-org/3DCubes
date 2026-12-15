package org.abstractica.smartcubes.structure;

import org.abstractica.smartcubes.base.connection.Direction;

/**
 * Three whole numbers: a cell of the grid, or a step on the lattice of quarter cells, as the user of it says. No
 * millimetres: those come only from the grid size ({@link Structure#cellSize()}).
 */
public record Vec3i(int x, int y, int z)
{
	public static final Vec3i ZERO = new Vec3i(0, 0, 0);

	public static Vec3i of(Direction d)
	{
		return new Vec3i(d.x, d.y, d.z);
	}

	public Vec3i plus(Vec3i o)
	{
		return new Vec3i(x + o.x, y + o.y, z + o.z);
	}

	public Vec3i minus(Vec3i o)
	{
		return new Vec3i(x - o.x, y - o.y, z - o.z);
	}

	public Vec3i times(int k)
	{
		return new Vec3i(k * x, k * y, k * z);
	}

	public int dot(Vec3i o)
	{
		return x * o.x + y * o.y + z * o.z;
	}

	public int get(int axis)
	{
		return axis == 0 ? x : axis == 1 ? y : z;
	}

	@Override
	public String toString()
	{
		return "(" + x + ", " + y + ", " + z + ")";
	}
}
