package org.abstractica.smartcubes.base.connection;

import org.abstractica.javacsg.Geometry3D;
import org.abstractica.javacsg.JavaCSG;
import org.abstractica.javacsg.Transform3D;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * A shape together with the connection points it makes: what a helper in {@code Features} returns, so the
 * code that cuts a hole is the code that declares it. {@link #transform} moves both by the same step, so a
 * point cannot drift away from its hole. The shape is a cut-out or an add-on, whichever the helper makes.
 */
public record Feature(Geometry3D shape, List<ConnectionPoint> points)
{
	public Feature
	{
		points = List.copyOf(points);
	}

	public Feature transform(JavaCSG csg, Transform3D t)
	{
		List<ConnectionPoint> moved = new ArrayList<>(points.size());
		for (ConnectionPoint p : points)
		{
			moved.add(p.transform(csg, t));
		}
		return new Feature(t.transform(shape), moved);
	}

	/**
	 * The same shape with only the points facing {@code d}: for a hole open at one end only, its other end inside
	 * the part.
	 */
	public Feature onlyFacing(Direction d)
	{
		return new Feature(shape, points.stream().filter(p -> p.direction() == d).toList());
	}

	/** All the points of the given features, in order. */
	public static List<ConnectionPoint> pointsOf(Collection<Feature> features)
	{
		List<ConnectionPoint> all = new ArrayList<>();
		for (Feature f : features)
		{
			all.addAll(f.points());
		}
		return all;
	}
}
