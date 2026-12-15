package org.abstractica.smartcubes.editor;

import org.abstractica.smartcubes.structure.PlacedPart;
import org.abstractica.smartcubes.structure.Rotation;

/**
 * Where a placed part sits, as a 4 by 4 matrix in mm, column-major (the order of three.js's {@code Matrix4.fromArray}
 * and of glTF). It does what {@link PlacedPart#solid} does to the part's shape: lift it by {@code lift} mm along z, turn
 * it by its rotation, then move it by {@code quarter} times its offset. So the matrix is T(quarter · offset) · R · T(0, 0, lift).
 */
public final class PartMatrix
{
	private PartMatrix()
	{
	}

	public static double[] of(PlacedPart p, double quarter)
	{
		Rotation r = p.rotation();
		double[] ex = r.apply(1, 0, 0), ey = r.apply(0, 1, 0), ez = r.apply(0, 0, 1);
		double tx = ez[0] * p.lift() + quarter * p.offset().x();
		double ty = ez[1] * p.lift() + quarter * p.offset().y();
		double tz = ez[2] * p.lift() + quarter * p.offset().z();
		return new double[] {
				ex[0], ex[1], ex[2], 0,
				ey[0], ey[1], ey[2], 0,
				ez[0], ez[1], ez[2], 0,
				tx, ty, tz, 1};
	}

	/** The point (x, y, z) moved by the column-major matrix {@code m}. */
	public static double[] apply(double[] m, double x, double y, double z)
	{
		return new double[] {
				m[0] * x + m[4] * y + m[8] * z + m[12],
				m[1] * x + m[5] * y + m[9] * z + m[13],
				m[2] * x + m[6] * y + m[10] * z + m[14]};
	}
}
