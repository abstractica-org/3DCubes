package org.abstractica.smartcubes.wheels;

import org.abstractica.javacsg.Geometry3D;
import org.abstractica.javacsg.JavaCSG;
import org.abstractica.javacsg.JavaCSGFactory;
import org.abstractica.smartcubes.base.Features;
import org.abstractica.smartcubes.base.MadePart;
import org.abstractica.smartcubes.base.connection.ConnectionPoint;
import org.abstractica.smartcubes.base.connection.Direction;
import org.abstractica.smartcubes.base.connection.Feature;
import org.abstractica.smartcubes.base.connection.Kind;
import org.abstractica.smartcubes.base.connection.Turn;

import java.util.ArrayList;
import java.util.List;

public class Wheels
{
	private final JavaCSG csg;
	private final int angularResolution;

	public Wheels(JavaCSG csg, int angularResolution)
	{
		this.csg = csg;
		this.angularResolution = angularResolution;
	}

	/** {@code Wheels/Tire.stl}: {@link #tirePart}'s shape. */
	public Geometry3D tire(double height, double outerDiameter, double thickness, double slitSize, double slitWidth)
	{
		return tirePart(height, outerDiameter, thickness, slitSize, slitWidth).shape();
	}

	/**
	 * The tyre, standing on z = 0 about the z axis, printed as it is made. Its points: a {@link Kind#TYRE} on the axis at
	 * the ridge's mid-plane ({@code height / 2}), one facing each way along the axis (it fits either way up).
	 */
	public MadePart tirePart(double height, double outerDiameter, double thickness, double slitSize, double slitWidth)
	{
		return new MadePart("Tire", tireShape(height, outerDiameter, thickness, slitSize, slitWidth),
				midPlanePoints(Kind.TYRE, height), csg.identity3D());
	}

	/** The two points of a rim or tyre: on the axis at the mid-plane, facing each way along it; round, so free. */
	private static List<ConnectionPoint> midPlanePoints(Kind kind, double height)
	{
		return List.of(new ConnectionPoint(kind, 0, 0, height / 2, Direction.Z_PLUS, Turn.FREE),
				new ConnectionPoint(kind, 0, 0, height / 2, Direction.Z_MINUS, Turn.FREE));
	}

	private Geometry3D tireShape(double height, double outerDiameter, double thickness, double slitSize, double slitWidth)
	{
		double h = (height - 2*slitSize - slitWidth)/2;
		double d1 = outerDiameter - 2*thickness;
		double d2 = outerDiameter - 2*thickness-2*slitSize;
		List<Geometry3D> cutouts = new ArrayList<>();
		Geometry3D cutout1 = csg.cylinder3D(d1, h, angularResolution, false);
		cutouts.add(cutout1);
		Geometry3D cutout2 = csg.cone3D(d1, d2, slitSize, angularResolution, false);
		cutout2 = csg.translate3DZ(h).transform(cutout2);
		cutouts.add(cutout2);
		Geometry3D cutout3 = csg.cylinder3D(d2, slitWidth, angularResolution, false);
		cutout3 = csg.translate3DZ(h+slitSize).transform(cutout3);
		cutouts.add(cutout3);
		Geometry3D cutout4 = csg.cone3D(d2, d1, slitSize, angularResolution, false);
		cutout4 = csg.translate3DZ(h+slitSize+slitWidth).transform(cutout4);
		cutouts.add(cutout4);
		Geometry3D cutout5 = csg.cylinder3D(d1, h, angularResolution, false);
		cutout5 = csg.translate3DZ(h+slitSize+slitWidth+slitSize).transform(cutout5);
		cutouts.add(cutout5);

		Geometry3D tire = csg.cylinder3D(outerDiameter, height, angularResolution, false);
		tire = csg.difference3D(tire, cutouts);
		return tire;
	}

	/** {@code Wheels/Wheel.stl}: {@link #wheelPart}'s shape. */
	public Geometry3D wheel(double height, double outerDiameter, double thickness, double slitSize, double slitWidth)
	{
		return wheelPart(height, outerDiameter, thickness, slitSize, slitWidth).shape();
	}

	/**
	 * The wheel, standing on z = 0 about the z axis, printed as it is made. Its hub is a one-cell brick (24 mm along z
	 * whatever the height): a clicker hole along the axis, a {@link Kind#HOLE} at each end (z = 0 facing -z, z = 24
	 * facing +z), and four dimples in each end face at (±8, ±8). Its rim's groove, where the tyre sits: a {@link Kind#RIM}
	 * on the axis at the mid-plane ({@code height / 2}), one facing each way along the axis.
	 */
	public MadePart wheelPart(double height, double outerDiameter, double thickness, double slitSize, double slitWidth)
	{
		List<Geometry3D> cutouts = new ArrayList<>();
		Geometry3D tire = tireShape(height, outerDiameter, thickness, slitSize, slitWidth);
		cutouts.add(tire);
		Geometry3D rimCutout = csg.cylinder3D(outerDiameter-4*thickness, height, angularResolution, false);
		cutouts.add(rimCutout);
		Geometry3D rim = csg.cylinder3D(outerDiameter, height, angularResolution, false);
		rim = csg.difference3D(rim, cutouts);
		List<Geometry3D> union = new ArrayList<>();
		union.add(rim);
		double centerDiameter = Math.sqrt(12*12+12*12)*2;
		Geometry3D center = csg.cylinder3D(centerDiameter, height, angularResolution, false);
		union.add(center);
		Geometry3D spoke = csg.box3D(outerDiameter-3*thickness, 8, height, false);
		union.add(spoke);
		for(int i = 1; i < 4; ++i)
		{
			union.add(csg.rotate3DZ(csg.degrees(45*i)).transform(spoke));
		}
		Geometry3D wheel = csg.union3D(union);
		Features features = new Features(csg, 1, angularResolution);
		Feature hole = features.clickerHole(3);
		Geometry3D sphere = features.brickCenterSphereCutout();
		sphere = csg.translate3DZ(12).transform(sphere);
		Feature bottomDimples = features.dimpleGrid(2, 2, 0, Direction.Z_MINUS).transform(csg, csg.translate3D(-12, -12, 0));
		Feature topDimples = features.dimpleGrid(2, 2, 24, Direction.Z_PLUS).transform(csg, csg.translate3D(-12, -12, 0));
		List<Geometry3D> featureCutouts = List.of(hole.shape(), sphere, bottomDimples.shape(), topDimples.shape());
		wheel = csg.difference3D(wheel, featureCutouts);
		List<ConnectionPoint> points = new ArrayList<>(Feature.pointsOf(List.of(hole, bottomDimples, topDimples)));
		points.addAll(midPlanePoints(Kind.RIM, height));
		return new MadePart("Wheel", wheel, points, csg.identity3D());
	}

	public static void main(String[] args)
	{
		JavaCSG csg = JavaCSGFactory.createDefault();
		Wheels wheels = new Wheels(csg, 128);
		Geometry3D tire = wheels.wheel(24,200, 8, 4, 8);
		csg.view(tire);
	}
}
