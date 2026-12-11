package org.abstractica.smartcubes.scale1.ballbearings;

import org.abstractica.javacsg.*;
import org.abstractica.smartcubes.base.Features;
import org.abstractica.smartcubes.base.MadePart;
import org.abstractica.smartcubes.base.connection.ConnectionPoint;
import org.abstractica.smartcubes.base.connection.Direction;
import org.abstractica.smartcubes.base.connection.Kind;
import org.abstractica.smartcubes.base.connection.Turn;

import java.util.ArrayList;
import java.util.List;

public class BBAxlesAndPlatesOld
{
	private final JavaCSG csg;
	private final int angularResolution;
	private final Features features;

	private final double axleDiameter = 8.1;
	private final double axleWidth = 7;
	private final double slitWidth = 2.4;
	private final double axleCutoutTolerance = 0.2;

	public BBAxlesAndPlatesOld(JavaCSG csg, int angularResolution)
	{
		this.csg = csg;
		this.angularResolution = angularResolution;
		this.features = new Features(csg, 1, this.angularResolution);
	}

	public Geometry3D axle(int length)
	{
		double l = 2*6.5 + length*8;
		Geometry2D profile = axleProfile(2*6.5 + length*8);
		Geometry3D axle = csg.rotateExtrude(csg.degrees(360), angularResolution, profile);
		Geometry3D widthBox = csg.box3D(16, axleWidth, 20 + 8*length, false);
		axle = csg.intersection3D(axle, widthBox);
		Geometry3D slit = csg.box3D(slitWidth, 16, 15, false);
		slit = csg.translate3DZ(l+1-10).transform(slit);
		axle = csg.difference3D(axle, slit);
		return axle;
	}

	/**
	 * {@code BBAndAxles/Axle6.stl} … {@code Axle11.stl} and (through {@code BBAxlesAndPlates.axlePart(1, false)})
	 * {@code Axle1.stl}: {@link #axle(int)}, standing along +z with its head at the bottom, turned to lie along -y for
	 * printing, with points written here by hand beside the old code: an {@link Kind#AXLE_HEAD} at the head's top
	 * (z = 1.8, facing +z) and an {@link Kind#AXLE_SNAP} at the lip's shoulder (z = 15 + 8n, facing -z). This axle has
	 * flats but no long slit: half turns.
	 */
	public MadePart axlePart(int length)
	{
		return new MadePart("Axle" + length, axle(length), List.of(
				new ConnectionPoint(Kind.AXLE_HEAD, 0, 0, 1.8, Direction.Z_PLUS, Turn.HALF),
				new ConnectionPoint(Kind.AXLE_SNAP, 0, 0, 15 + 8 * length, Direction.Z_MINUS, Turn.HALF)),
				csg.rotate3DX(csg.degrees(90)));
	}

	public Geometry3D axleLock()
	{
		Geometry2D profile = axleProfile(5);
		Geometry3D lock = csg.rotateExtrude(csg.degrees(360), angularResolution, profile);
		Geometry3D widthBox = csg.box3D(16, slitWidth, 20, false);
		lock = csg.intersection3D(lock, widthBox);
		Geometry3D slit = csg.box3D(4, 16, 15, false);
		slit = csg.translate3DZ(2).transform(slit);
		lock = csg.difference3D(lock, slit);
		return lock;
	}

	public Geometry3D bbDummy()
	{
		Geometry2D profile = csg.circle2D(16, angularResolution);
		profile = csg.difference2D(profile, csg.circle2D(8.4, angularResolution));
		Geometry3D bb = csg.linearExtrude(5, false, profile);
		return bb;
	}

	/**
	 * {@code BBAndAxles/BBDummy.stl}, the printed stand-in for the bought 16 mm thrust bearing: {@link #bbDummy()} with
	 * points written here by hand, beside the old code (which is kept as it is, decisions/2026-12-10-how-should-a-smartcubes-part-declare-where.md):
	 * a {@link Kind#BEARING} face and a round {@link Kind#AXLE_HOLE} opening at each end (z = 0 facing -z, z = 5 facing +z).
	 */
	public MadePart bbDummyPart()
	{
		return new MadePart("BBDummy", bbDummy(), List.of(
				new ConnectionPoint(Kind.BEARING, 0, 0, 0, Direction.Z_MINUS, Turn.FREE),
				new ConnectionPoint(Kind.BEARING, 0, 0, 5, Direction.Z_PLUS, Turn.FREE),
				new ConnectionPoint(Kind.AXLE_HOLE, 0, 0, 0, Direction.Z_MINUS, Turn.FREE),
				new ConnectionPoint(Kind.AXLE_HOLE, 0, 0, 5, Direction.Z_PLUS, Turn.FREE)), csg.identity3D());
	}

	public Geometry2D axleProfile(double length)
	{
		List<Vector2D> points = new ArrayList<>();
		points.add(csg.vector2D(0, 0));
		points.add(csg.vector2D(axleDiameter * 0.5+1, 0));
		points.add(csg.vector2D(axleDiameter * 0.5+1, 1.8));
		points.add(csg.vector2D(axleDiameter * 0.5, 1.8));
		points.add(csg.vector2D(axleDiameter * 0.5, length+2));
		points.add(csg.vector2D(axleDiameter * 0.5+0.6, length+2));
		points.add(csg.vector2D(axleDiameter * 0.5+0.6, length+3));
		points.add(csg.vector2D(axleDiameter * 0.5-0.6, length+4.2));
		points.add(csg.vector2D(0, length+4.2));
		return csg.polygon2D(points);
	}

	public Geometry3D bbPlate()
	{
		Geometry3D plate = csg.box3D(24, 24, 3.6, false);
		Geometry3D bbCutout = csg.cylinder3D(16.1, 2.2, angularResolution, false);
		Geometry3D bbLock = csg.cone3D(16.1, 13.3, 1.4, angularResolution, false);
		bbLock = csg.translate3DZ(2.2).transform(bbLock);
		bbCutout = csg.union3D(bbCutout, bbLock);
		plate = csg.difference3D(plate, bbCutout);
		Geometry3D ball = features.ballAddon();
		List<Geometry3D> union = new ArrayList<>();
		union.add(plate);
		union.add(csg.translate3D(8, 8, 3.4).transform(ball));
		union.add(csg.translate3D(-8, 8, 3.4).transform(ball));
		union.add(csg.translate3D(8, -8, 3.4).transform(ball));
		union.add(csg.translate3D(-8, -8, 3.4).transform(ball));
		plate = csg.union3D(union);
		return plate;
	}

	public Geometry3D bbPlate2()
	{
		Geometry3D plate = csg.box3D(24, 24, 3.6, false);
		/*Geometry3D bbCutout = csg.cylinder3D(16.1, 3.6, angularResolution, false);*/
		Geometry3D cross = csg.linearExtrude(1.4, false, roundCross(0.1));
		Geometry3D bbCutout = csg.cylinder3D(16.1, 2.2, angularResolution, false);
		Geometry3D bbLock = csg.cone3D(16.1, 13.3, 1.4, angularResolution, false);
		bbLock = csg.translate3DZ(2.2).transform(bbLock);
		bbCutout = csg.union3D(bbCutout, bbLock);
		cross = csg.translate3DZ(2.2).transform(cross);
		bbCutout = csg.union3D(bbCutout, cross);
		plate = csg.difference3D(plate, bbCutout);
		Geometry3D ball = features.ballAddon();
		List<Geometry3D> union = new ArrayList<>();
		union.add(plate);
		union.add(csg.translate3D(8, 8, 3.4).transform(ball));
		union.add(csg.translate3D(-8, 8, 3.4).transform(ball));
		union.add(csg.translate3D(8, -8, 3.4).transform(ball));
		union.add(csg.translate3D(-8, -8, 3.4).transform(ball));
		plate = csg.union3D(union);
		return plate;
	}

	public Geometry3D bbPlate2AxleLock()
	{
		Geometry3D plate = bbPlate2Extension();
		Geometry3D cutout = axleCutout(5);
		plate = csg.difference3D(plate, cutout);
		return plate;
	}

	/**
	 * {@code BBAndAxles/BBPlateAxelLock.stl}, the older lock insert (before the axle had its long slit):
	 * {@link #bbPlate2AxleLock()} with points written here by hand, beside the old code. Its key and boss are the
	 * insert's ({@code BBAxlesAndPlates.bbPlateAxleFreePart}); its axle hole grips only the axle's two flats, so its
	 * {@link Kind#AXLE_HOLE} openings hold the axle at half turns.
	 */
	public MadePart bbPlate2AxleLockPart()
	{
		return new MadePart("BBPlateAxelLock", bbPlate2AxleLock(), List.of(
				new ConnectionPoint(Kind.INSERT_KEY, 0, 0, 1.4, Direction.Z_MINUS, Turn.QUARTER),
				new ConnectionPoint(Kind.INSERT_BOSS, 0, 0, 1.4, Direction.Z_PLUS, Turn.FREE),
				new ConnectionPoint(Kind.AXLE_HOLE, 0, 0, 0, Direction.Z_MINUS, Turn.HALF),
				new ConnectionPoint(Kind.AXLE_HOLE, 0, 0, 4.4, Direction.Z_PLUS, Turn.HALF)), csg.identity3D());
	}

	public Geometry3D bbPlate2AxleFree()
	{
		Geometry3D plate = bbPlate2Extension();
		Geometry3D cutout = csg.cylinder3D(9, 5, angularResolution, false);
		plate = csg.difference3D(plate, cutout);
		return plate;
	}

	public Geometry3D bbThinSpacer()
	{
		return spacer(1.4);
	}

	/**
	 * {@code BBAndAxles/BBSpacer.stl}: {@link #bbThinSpacer()}, a 10.4 mm washer 1.4 mm thick on an axle (the printed
	 * file is 10 mm across; the part is pinned to the code, code-pins.tsv), with points
	 * written here by hand beside the old code: an {@link Kind#AXLE_HOLE} opening at each face (z = 0 facing -z,
	 * z = 1.4 facing +z). Its hole grips the axle's two flats, so it turns with the axle at half turns.
	 */
	public MadePart bbThinSpacerPart()
	{
		return new MadePart("BBSpacer", bbThinSpacer(), List.of(
				new ConnectionPoint(Kind.AXLE_HOLE, 0, 0, 0, Direction.Z_MINUS, Turn.HALF),
				new ConnectionPoint(Kind.AXLE_HOLE, 0, 0, 1.4, Direction.Z_PLUS, Turn.HALF)), csg.identity3D());
	}

	public Geometry3D bbUnitSpacer()
	{
		return spacer(8);
	}

	public Geometry3D bbExtensionSingleSupportPlate()
	{
		Geometry3D plate = csg.box3D(40, 24, 4, false);
		plate = csg.translate3D(20, 12, 0).transform(plate);
		List<Geometry3D> addons = new ArrayList<>();
		addons.add(plate);
		Geometry3D balls = features.ballAddonGrid(3, 2);
		balls = csg.translate3DZ(4).transform(balls);
		addons.add(balls);
		plate = csg.union3D(addons);
		Geometry3D baseHole = features.doubleClickerBaseCutout();
		baseHole = csg.translate3D(12, 12, 0).transform(baseHole);
		plate = csg.difference3D(plate, baseHole);
		return plate;
	}

	/**
	 * {@code BBAndAxles/BBSingleSupportPlate.stl}: {@link #bbExtensionSingleSupportPlate()}, a 40 by 24 by 4 mm plate,
	 * with points written here by hand beside the old code: six {@link Kind#BALL}s on its top face (z = 4, facing +z)
	 * every 16 mm from (4, 4), and a {@link Kind#CROSS_POCKET} at (12, 12), its flange end opening on the bottom face
	 * (z = 0, facing -z), which holds a clicker's base at quarter turns.
	 */
	public MadePart bbExtensionSingleSupportPlatePart()
	{
		List<ConnectionPoint> points = new ArrayList<>();
		points.add(new ConnectionPoint(Kind.CROSS_POCKET, 12, 12, 0, Direction.Z_MINUS, Turn.QUARTER));
		for (double y : new double[]{4, 20})
		{
			for (double x : new double[]{4, 20, 36})
			{
				points.add(new ConnectionPoint(Kind.BALL, x, y, 4, Direction.Z_PLUS, Turn.FREE));
			}
		}
		return new MadePart("BBSingleSupportPlate", bbExtensionSingleSupportPlate(), points, csg.identity3D());
	}

	public Geometry3D bbExtensionRingA()
	{
		Geometry3D ring = csg.cylinder3D(16.1, 9.4, angularResolution, false);
		Geometry3D hole = csg.cylinder3D(11, 9.4, angularResolution, false);
		ring = csg.difference3D(ring, hole);
		return ring;
	}

	public Geometry3D bbExtensionRingB()
	{
		Geometry3D ring = csg.cylinder3D(16.1, 1.4, angularResolution, false);
		Geometry3D hole = csg.cylinder3D(11, 1.4, angularResolution, false);
		ring = csg.difference3D(ring, hole);
		return ring;
	}

	public Geometry3D bbExtensionRingC()
	{
		Geometry3D ring = csg.cylinder3D(16.1, 3, angularResolution, false);
		Geometry3D hole = csg.cylinder3D(11, 3, angularResolution, false);
		ring = csg.difference3D(ring, hole);
		return ring;
	}

	public Geometry3D bbExtension()
	{
		List<Geometry3D> cutouts = new ArrayList<>();
		List<Geometry3D> addons = new ArrayList<>();
		Geometry3D bottom = csg.cylinder3D(11, 1.4, angularResolution, false);
		Geometry3D top = csg.cylinder3D(16.2, 16-1.4, angularResolution, false);
		top = csg.translate3DZ(1.4).transform(top);
		Geometry3D cutout = csg.union3D(bottom, top);
		cutouts.add(cutout);
		Geometry3D ballCutout = features.ballCutout();
		cutouts.add(csg.translate3D(8, 8, 0).transform(ballCutout));
		cutouts.add(csg.translate3D(-8, 8, 0).transform(ballCutout));
		cutouts.add(csg.translate3D(8, -8, 0).transform(ballCutout));
		cutouts.add(csg.translate3D(-8, -8, 0).transform(ballCutout));

		cutouts.add(csg.translate3D(8, 12, 4).transform(ballCutout));
		cutouts.add(csg.translate3D(-8, 12, 4).transform(ballCutout));

		cutouts.add(csg.translate3D(8, -12, 4).transform(ballCutout));
		cutouts.add(csg.translate3D(-8, -12, 4).transform(ballCutout));

		cutouts.add(csg.translate3D(12, 8, 4).transform(ballCutout));
		cutouts.add(csg.translate3D(12, -8, 4).transform(ballCutout));

		cutouts.add(csg.translate3D(-12, 8, 4).transform(ballCutout));
		cutouts.add(csg.translate3D(-12, -8, 4).transform(ballCutout));


		Geometry3D block = csg.box3D(24, 24, 16, false);

		block = csg.difference3D(block, cutouts);

		Geometry3D ballAddon = features.ballAddon();
		addons.add(block);
		addons.add(csg.translate3D(8, 8, 16).transform(ballAddon));
		addons.add(csg.translate3D(-8, 8, 16).transform(ballAddon));
		addons.add(csg.translate3D(8, -8, 16).transform(ballAddon));
		addons.add(csg.translate3D(-8, -8, 16).transform(ballAddon));
		block = csg.union3D(addons);
		return block;
	}

	/**
	 * {@code BBAndAxles/BBExtension.stl}, the bearing housing: {@link #bbExtension()}, a 24 by 24 by 16 mm block with
	 * a 16.2 mm bore from its top face down to a 1.4 mm floor with an 11 mm hole in it, with points written here by
	 * hand beside the old code:
	 * <ul>
	 * <li>a {@link Kind#BEARING_SEAT} on the bore's floor (z = 1.4, facing +z), where the thrust bearing or a housing
	 * ring ({@code BBAxlesAndPlates.bbExtensionRingAPart()} …) rests;</li>
	 * <li>four {@link Kind#DIMPLE}s in its bottom face (z = 0, facing -z) and two in each side face (z = 4, 8 mm
	 * either side of the middle), and four {@link Kind#BALL}s on its top face (z = 16, facing +z), all 16 mm apart
	 * around the axis.</li>
	 * </ul>
	 */
	public MadePart bbExtensionPart()
	{
		List<ConnectionPoint> points = new ArrayList<>();
		points.add(new ConnectionPoint(Kind.BEARING_SEAT, 0, 0, 1.4, Direction.Z_PLUS, Turn.FREE));
		for (double a : new double[]{-8, 8})
		{
			for (double b : new double[]{-8, 8})
			{
				points.add(new ConnectionPoint(Kind.DIMPLE, a, b, 0, Direction.Z_MINUS, Turn.FREE));
				points.add(new ConnectionPoint(Kind.BALL, a, b, 16, Direction.Z_PLUS, Turn.FREE));
			}
			points.add(new ConnectionPoint(Kind.DIMPLE, a, 12, 4, Direction.Y_PLUS, Turn.FREE));
			points.add(new ConnectionPoint(Kind.DIMPLE, a, -12, 4, Direction.Y_MINUS, Turn.FREE));
			points.add(new ConnectionPoint(Kind.DIMPLE, 12, a, 4, Direction.X_PLUS, Turn.FREE));
			points.add(new ConnectionPoint(Kind.DIMPLE, -12, a, 4, Direction.X_MINUS, Turn.FREE));
		}
		return new MadePart("BBExtension", bbExtension(), points, csg.identity3D());
	}

	private Geometry3D axleCutout(double length)
	{
		Geometry3D cutout = csg.cylinder3D(axleDiameter+axleCutoutTolerance, length, angularResolution, false);
		Geometry3D widthBox = csg.box3D(16, axleWidth+axleCutoutTolerance, length, false);
		return csg.intersection3D(cutout, widthBox);
	}

	private Geometry3D spacer(double width)
	{
		Geometry3D spacer = csg.cylinder3D(10.4, width, angularResolution, false);
		Geometry3D hole = axleCutout(width);
		return csg.difference3D(spacer, hole);
	}

	private Geometry3D bbPlate2Extension()
	{
		List<Geometry3D> union = new ArrayList<>();
		Geometry3D cross = csg.linearExtrude(1.4, false, roundCross(0.0));
		union.add(cross);
		Geometry3D cylinder1 = csg.cylinder3D(13.1, 1.4, angularResolution, false);
		union.add(cylinder1);
		Geometry3D cylinder2 = csg.cylinder3D(10.8, 2, angularResolution, false);
		union.add(csg.translate3DZ(1.4).transform(cylinder2));
		Geometry3D cone = csg.cone3D(10.8, 8.8, 1, angularResolution, false);
		union.add(csg.translate3DZ(3.4).transform(cone));
		Geometry3D plate = csg.union3D(union);
		return plate;
	}

	private Geometry2D roundCross(double diameterAdjust)
	{
		Geometry2D c = csg.circle2D(4+diameterAdjust, angularResolution);
		Geometry2D circle1 = csg.translate2DX(8).transform(c);
		Geometry2D circle2 = csg.translate2DX(-8).transform(c);
		Geometry2D shape = csg.hull2D(circle1, circle2);
		Geometry2D cross = csg.union2D(csg.rotate2D(csg.degrees(90)).transform(shape), shape);
		return cross;
	}

	public static void main(String[] args)
	{
		JavaCSG csg = JavaCSGFactory.createDefault();
		BBAxlesAndPlatesOld bbAxlesAndPlates = new BBAxlesAndPlatesOld(csg, 128);

		//Geometry3D test = bbAxlesAndPlates.axle(0);
		//Geometry3D test = bbAxlesAndPlates.axleLock();
		//test = csg.rotate3DX(csg.degrees(90)).transform(test);

		Geometry3D test = bbAxlesAndPlates.bbPlate();
		//Geometry3D test = bbAxlesAndPlates.bbExtensionRingC();
		//Geometry3D test = bbAxlesAndPlates.axleLock();

		//Geometry3D test = bbAxlesAndPlates.bbThinSpacer();
		//Geometry3D test = bbAxlesAndPlates.bbUnitSpacer();

		//Geometry3D test = csg.box3D(24, 12, 4, false);
		//test = csg.difference3D(test, bbAxlesAndPlates.axleCutout(12));

		//Geometry3D test = bbAxlesAndPlates.bbExtensionSingleSupportPlate();

		//Geometry3D test = bbAxlesAndPlates.bbPlate2();
		//Geometry3D test = bbAxlesAndPlates.bbDummy();
		csg.view(test);
	}
}
