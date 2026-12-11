package org.abstractica.smartcubes.scale1.ballbearings;

import org.abstractica.javacsg.*;
import org.abstractica.smartcubes.base.Features;
import org.abstractica.smartcubes.base.MadePart;
import org.abstractica.smartcubes.base.connection.ConnectionPoint;
import org.abstractica.smartcubes.base.connection.Direction;
import org.abstractica.smartcubes.base.connection.Feature;
import org.abstractica.smartcubes.base.connection.Kind;
import org.abstractica.smartcubes.base.connection.Turn;

import java.util.ArrayList;
import java.util.List;

public class BBAxlesAndPlates
{
	private final JavaCSG csg;
	private final int angularResolution;
	private final Features features;

	private final double axleDiameter = 8.1;
	private final double axleWidth = 7;
	private final double slitWidth = 2.4;
	private final double axleCutoutTolerance = 0.2;

	public BBAxlesAndPlates(JavaCSG csg, int angularResolution)
	{
		this.csg = csg;
		this.angularResolution = angularResolution;
		this.features = new Features(csg, 1, this.angularResolution);
	}

	/**
	 * An axle {@code length} units long, turned to lie along -y: {@link #axlePart}'s print shape.
	 */
	public Geometry3D axle(int length, boolean doubleSlit)
	{
		return axlePart(length, doubleSlit).printShape();
	}

	/**
	 * An axle {@code length} units long, standing along +z with its head (or, double-slit, a snap end) at the bottom,
	 * and turned to lie along -y for printing. Length 1 is the printed {@code Axle1.stl}: it keeps the shape of the older
	 * axle ({@link BBAxlesAndPlatesOld#axlePart(int)}: plain end profile, no long slit, 25.2 mm long — longer than
	 * length 2 here, because the older axle counted its length differently), and has no double-slit form.
	 * <p>
	 * Its points: an {@link Kind#AXLE_HEAD} at the head's top (z = 1.8, facing +z) — a double-slit axle has a second
	 * {@link Kind#AXLE_SNAP} there instead, its lip's shoulder — and an {@link Kind#AXLE_SNAP} at the top lip's shoulder
	 * (z = l + 2, facing -z). The flats and the long slit on one side make both fixed.
	 */
	public MadePart axlePart(int length, boolean doubleSlit)
	{
		if(length == 1 && !doubleSlit)
		{
			MadePart axle1 = new BBAxlesAndPlatesOld(csg, angularResolution).axlePart(1);
			return new MadePart("Axle1", axle1.shape(), axle1.points(), axle1.printTurn());
		}
		if(length < 2) throw new IllegalArgumentException("Axle length must be at least 2 (or 1 without double slit)");
		if(doubleSlit && length < 3) throw new IllegalArgumentException("Axle length must be at least 3 for double slit");
		double l = 2*6.5 + (length-2)*8;
		Geometry2D profile = axleProfile(l, doubleSlit);
		Geometry3D axle = csg.rotateExtrude(csg.degrees(360), angularResolution, profile);
		Geometry3D widthBox = csg.box3D(16, axleWidth, 22 + 8*length, false);
		widthBox = csg.translate3DZ(-2).transform(widthBox);
		axle = csg.intersection3D(axle, widthBox);

		//Cutouts
		List<Geometry3D> cutOut = new ArrayList<>();

		//Long slit
		Geometry3D longSlit = csg.box3D(slitWidth, 10, 22 + 8*length, false);
		longSlit = csg.translate3DY(5+0.5*axleWidth-1).transform(longSlit);
		longSlit = csg.translate3DZ(1.8).transform(longSlit);


		//End slits
		Geometry3D slit = csg.box3D(slitWidth, 16, 15, false);
		if(doubleSlit)
		{
			Geometry3D bottomSLit = csg.translate3DZ(-15 + 1.8 + 9).transform(slit);
			cutOut.add(bottomSLit);
		}

		cutOut.add(longSlit);
		slit = csg.translate3DZ(l+2-9).transform(slit);
		cutOut.add(slit);
		axle = csg.difference3D(axle, cutOut);
		List<ConnectionPoint> points = List.of(
				new ConnectionPoint(doubleSlit ? Kind.AXLE_SNAP : Kind.AXLE_HEAD, 0, 0, 1.8, Direction.Z_PLUS, Turn.FIXED),
				new ConnectionPoint(Kind.AXLE_SNAP, 0, 0, l + 2, Direction.Z_MINUS, Turn.FIXED));
		String name = (doubleSlit ? "SlittedAxle" : "Axle") + length;
		return new MadePart(name, axle, points, csg.rotate3DX(csg.degrees(90)));
	}

	/** {@code BBAndAxles/AxleLock.stl}: {@link #axleLockPart}'s print shape. */
	public Geometry3D axleLock()
	{
		return axleLockPart().printShape();
	}

	/**
	 * The axle lock, standing along +z with its head at the bottom (a 2 mm slice, 0.4 mm thinner than the axle's end
	 * slit, of a short axle's profile, split by a 4 mm gap from z = 2 into two prongs), turned to lie along -y for
	 * printing. Its one point (Tog's ruling, 2026-12-11, decisions/2026-12-11-what-does-the-axle-lock-axlelock-join.md):
	 * an {@link Kind#AXLE_LOCK} at the barbs' shoulder (z = 7, facing -z, towards the head), where they catch the
	 * hole's inner edge.
	 */
	public MadePart axleLockPart()
	{
		Geometry2D profile = axleProfile(5, false);
		Geometry3D lock = csg.rotateExtrude(csg.degrees(360), angularResolution, profile);
		Geometry3D widthBox = csg.box3D(16, slitWidth-0.4, 20, false);
		lock = csg.intersection3D(lock, widthBox);
		Geometry3D slit = csg.box3D(4, 16, 15, false);
		slit = csg.translate3DZ(2).transform(slit);
		lock = csg.difference3D(lock, slit);
		return new MadePart("AxleLock", lock,
				List.of(new ConnectionPoint(Kind.AXLE_LOCK, 0, 0, 7, Direction.Z_MINUS, Turn.HALF)),
				csg.rotate3DX(csg.degrees(90)));
	}

	public Geometry3D bbDummy()
	{
		Geometry2D profile = csg.circle2D(16, angularResolution);
		profile = csg.difference2D(profile, csg.circle2D(8.4, angularResolution));
		Geometry3D bb = csg.linearExtrude(5, false, profile);
		return bb;
	}

	public Geometry2D axleProfile(double length, boolean doubleSlit)
	{
		List<Vector2D> points = new ArrayList<>();
		if(doubleSlit)
		{
			points.add(csg.vector2D(0, -0.4));
			points.add(csg.vector2D(axleDiameter * 0.5-0.6, -0.4));
			points.add(csg.vector2D(axleDiameter * 0.5+0.6, 0.8));
			points.add(csg.vector2D(axleDiameter * 0.5+0.6, 1.8));
			points.add(csg.vector2D(axleDiameter * 0.5, 1.8));
		}
		else
		{
			points.add(csg.vector2D(0, 0));
			points.add(csg.vector2D(axleDiameter * 0.5 + 1, 0));
			points.add(csg.vector2D(axleDiameter * 0.5 + 1, 1.8));
			points.add(csg.vector2D(axleDiameter * 0.5, 1.8));
		}
		points.add(csg.vector2D(axleDiameter * 0.5, length+2));
		points.add(csg.vector2D(axleDiameter * 0.5+0.6, length+2));
		points.add(csg.vector2D(axleDiameter * 0.5+0.6, length+3));
		points.add(csg.vector2D(axleDiameter * 0.5-0.6, length+4.2));
		points.add(csg.vector2D(0, length+4.2));
		return csg.polygon2D(points);
	}

	public Geometry3D bbSimplePlate()
	{
		return bbSimplePlatePart().shape();
	}

	/**
	 * {@code BBAndAxles/BBSimplePlate.stl}: a 24 by 24 by 3.6 mm plate with a {@link #bearingSeat() bearing seat}
	 * opening on its bottom face and four {@link #bearingPlateBalls balls} on its top face, which goes against a
	 * bar. No insert pocket: nothing holds an axle in it.
	 */
	public MadePart bbSimplePlatePart()
	{
		Geometry3D plate = csg.box3D(24, 24, 3.6, false);
		Feature seat = bearingSeat();
		plate = csg.difference3D(plate, seat.shape());
		List<ConnectionPoint> points = new ArrayList<>(seat.points());
		plate = bearingPlateBalls(plate, points);
		return new MadePart("BBSimplePlate", plate, points, csg.identity3D());
	}

	public Geometry3D bbPlate()
	{
		return bbPlatePart().shape();
	}

	/**
	 * {@code BBAndAxles/BBPlate.stl}, one side of the bearing joint (PLAN.md, recipes): {@link #bbSimplePlatePart()}
	 * with the {@link #insertPocket() insert pocket} cut into its top face, where a free or a lock insert sits with
	 * its boss in the bar's hole.
	 */
	public MadePart bbPlatePart()
	{
		Geometry3D plate = csg.box3D(24, 24, 3.6, false);
		Feature seat = bearingSeat();
		Feature pocket = insertPocket();
		Geometry3D bbCutout = csg.union3D(seat.shape(), pocket.shape());
		plate = csg.difference3D(plate, bbCutout);
		List<ConnectionPoint> points = new ArrayList<>(seat.points());
		points.addAll(pocket.points());
		plate = bearingPlateBalls(plate, points);
		return new MadePart("BBPlate", plate, points, csg.identity3D());
	}

	/**
	 * The seat for one ring of the bought 16 mm thrust bearing, cut from z = 0: 16.1 mm across and 2.2 mm deep,
	 * then a cone narrowing to 13.3 mm at z = 3.6, which the ring rests on. Its {@link Kind#BEARING_SEAT} point is on
	 * the axis at the seat's floor (z = 2.2, where the ring's face touches), facing -z, out of the face it opens on;
	 * round, so free.
	 */
	private Feature bearingSeat()
	{
		Geometry3D bbCutout = csg.cylinder3D(16.1, 2.2, angularResolution, false);
		Geometry3D bbLock = csg.cone3D(16.1, 13.3, 1.4, angularResolution, false);
		bbLock = csg.translate3DZ(2.2).transform(bbLock);
		bbCutout = csg.union3D(bbCutout, bbLock);
		return new Feature(bbCutout, List.of(new ConnectionPoint(Kind.BEARING_SEAT, 0, 0, 2.2, Direction.Z_MINUS, Turn.FREE)));
	}

	/**
	 * The cross-shaped pocket an insert's key sits in ({@link #bbPlateAxleFreePart()}, {@link #bbPlateAxleLockPart()}):
	 * two 4 mm wide, 20 mm long arms crossed, 1.4 mm deep, cut down from the plate's top face (z = 3.6). Its
	 * {@link Kind#INSERT_POCKET} point is on the axis at that face, facing +z; the cross holds the key at quarter turns.
	 */
	private Feature insertPocket()
	{
		Geometry3D cross = csg.linearExtrude(1.4, false, roundCross(0.1));
		cross = csg.translate3DZ(2.2).transform(cross);
		return new Feature(cross, List.of(new ConnectionPoint(Kind.INSERT_POCKET, 0, 0, 3.6, Direction.Z_PLUS, Turn.QUARTER)));
	}

	/**
	 * The four balls of a bearing plate's top face (z = 3.6), 16 mm apart around the axis, added to the plate; their
	 * {@link Kind#BALL} points go into {@code points}. These balls stand 0.2 mm lower than a plain plate's: their centre is
	 * at z = 3.4, under the face. The point is on the face (z = 3.6), where the plate meets the bar whose dimples they
	 * sit in, so a ball joined to a dimple puts the plate against the bar, not 0.2 mm into it.
	 */
	private Geometry3D bearingPlateBalls(Geometry3D plate, List<ConnectionPoint> points)
	{
		Geometry3D ball = features.ballAddon();
		List<Geometry3D> union = new ArrayList<>();
		union.add(plate);
		double[][] corners = {{8, 8}, {-8, 8}, {8, -8}, {-8, -8}};
		for (double[] c : corners)
		{
			union.add(csg.translate3D(c[0], c[1], 3.4).transform(ball));
			points.add(new ConnectionPoint(Kind.BALL, c[0], c[1], 3.6, Direction.Z_PLUS, Turn.FREE));
		}
		return csg.union3D(union);
	}

	public Geometry3D bbPlateAxleLock()
	{
		return bbPlateAxleLockPart().shape();
	}

	/**
	 * {@code BBAndAxles/SlittedBBPlateAxelLock.stl}: the lock insert, which grips the axle's flats and, by a ridge, its
	 * long slit, so the axle turns with the plate. Its {@link Kind#AXLE_HOLE} points have no symmetry (the ridge is on
	 * one side): fixed.
	 */
	public MadePart bbPlateAxleLockPart()
	{
		Feature insert = bbPlate2Extension();
		Geometry3D plate = csg.difference3D(insert.shape(), axleCutout(5));
		List<ConnectionPoint> points = new ArrayList<>(insert.points());
		points.addAll(axleHoleOpenings(Turn.FIXED));
		return new MadePart("SlittedBBPlateAxelLock", plate, points, csg.identity3D());
	}

	public Geometry3D bbPlateAxleFree()
	{
		return bbPlateAxleFreePart().shape();
	}

	/**
	 * {@code BBAndAxles/BBPlateAxelFree.stl}: the free insert, a round 9 mm hole the axle spins in. Its
	 * {@link Kind#AXLE_HOLE} points are free.
	 */
	public MadePart bbPlateAxleFreePart()
	{
		Feature insert = bbPlate2Extension();
		Geometry3D cutout = csg.cylinder3D(9, 5, angularResolution, false);
		Geometry3D plate = csg.difference3D(insert.shape(), cutout);
		List<ConnectionPoint> points = new ArrayList<>(insert.points());
		points.addAll(axleHoleOpenings(Turn.FREE));
		return new MadePart("BBPlateAxelFree", plate, points, csg.identity3D());
	}

	/** An insert's two axle-hole openings: its bottom face (z = 0, facing -z) and the top of its boss (z = 4.4, facing +z). */
	private static List<ConnectionPoint> axleHoleOpenings(Turn turn)
	{
		return List.of(new ConnectionPoint(Kind.AXLE_HOLE, 0, 0, 0, Direction.Z_MINUS, turn),
				new ConnectionPoint(Kind.AXLE_HOLE, 0, 0, INSERT_HEIGHT, Direction.Z_PLUS, turn));
	}

	public Geometry3D bbThinSpacer()
	{
		return spacer(1.4);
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

	public Geometry3D bbExtensionRingA()
	{
		return bbExtensionRingAPart().shape();
	}

	public Geometry3D bbExtensionRingB()
	{
		return bbExtensionRingBPart().shape();
	}

	public Geometry3D bbExtensionRingC()
	{
		return bbExtensionRingCPart().shape();
	}

	public Geometry3D bbExtensionRingD()
	{
		return bbExtensionRingDPart().shape();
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

	private Geometry3D axleCutout(double length)
	{
		Geometry3D axleCutout = csg.cylinder3D(axleDiameter+axleCutoutTolerance, length, angularResolution, false);
		Geometry3D widthBox = csg.box3D(16, axleWidth+axleCutoutTolerance, length, false);
		axleCutout = csg.intersection3D(axleCutout, widthBox);
		Geometry3D longSlit = csg.box3D(slitWidth-0.1, 10, length, false);
		longSlit = csg.translate3DY(5+0.5*axleWidth-0.9).transform(longSlit);
		axleCutout = csg.difference3D(axleCutout, longSlit);
		return axleCutout;
	}

	private Geometry3D spacer(double width)
	{
		Geometry3D spacer = csg.cylinder3D(10.4, width, angularResolution, false);
		Geometry3D hole = axleCutout(width);
		return csg.difference3D(spacer, hole);
	}

	private Geometry3D bbExtensionRing(double height)
	{
		Geometry3D ring = csg.cylinder3D(16.1, height, angularResolution, false);
		Geometry3D hole = csg.cylinder3D(11, height, angularResolution, false);
		ring = csg.difference3D(ring, hole);
		return ring;
	}

	/** {@code BBAndAxles/BBExtensionRingA.stl}: {@link #bbExtensionRingPart(String, double) a housing ring} 1.4 mm tall. */
	public MadePart bbExtensionRingAPart()
	{
		return bbExtensionRingPart("BBExtensionRingA", 1.4);
	}

	/** {@code BBAndAxles/BBExtensionRingB.stl}: a housing ring 3 mm tall. */
	public MadePart bbExtensionRingBPart()
	{
		return bbExtensionRingPart("BBExtensionRingB", 3);
	}

	/** {@code BBAndAxles/BBExtensionRingC.stl}: a housing ring 8 mm tall. */
	public MadePart bbExtensionRingCPart()
	{
		return bbExtensionRingPart("BBExtensionRingC", 8);
	}

	/** {@code BBAndAxles/BBExtensionRingD.stl}: a housing ring 9.6 mm tall. */
	public MadePart bbExtensionRingDPart()
	{
		return bbExtensionRingPart("BBExtensionRingD", 9.6);
	}

	/**
	 * A housing ring ({@link #bbExtensionRing(double)}: 16.1 mm across with an 11 mm hole, standing on z = 0), which
	 * stacks with the thrust bearing in the housing's bore ({@code BBAxlesAndPlatesOld.bbExtensionPart()}); its two
	 * end faces are {@link Kind#RING} points, at z = 0 facing -z and at its height facing +z. Round: free.
	 */
	private MadePart bbExtensionRingPart(String name, double height)
	{
		return new MadePart(name, bbExtensionRing(height), List.of(
				new ConnectionPoint(Kind.RING, 0, 0, 0, Direction.Z_MINUS, Turn.FREE),
				new ConnectionPoint(Kind.RING, 0, 0, height, Direction.Z_PLUS, Turn.FREE)), csg.identity3D());
	}

	/** An insert's height: the cross key (1.4), the boss (2) and its cone (1). */
	private static final double INSERT_HEIGHT = 4.4;

	/**
	 * An insert without its axle hole: a cross key (z = 0 to 1.4) on a 13.1 mm disc, which sits in a
	 * {@link #bbPlatePart() BBPlate}'s insert pocket, and a 10.8 mm boss (z = 1.4 to 4.4) that goes into the bar's
	 * 11 mm hole. Both points are on the axis at z = 1.4, the plane of the plate's top face: the
	 * {@link Kind#INSERT_KEY} facing -z (the cross holds it at quarter turns) and the {@link Kind#INSERT_BOSS} facing +z
	 * (round: free).
	 */
	private Feature bbPlate2Extension()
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
		return new Feature(plate, List.of(
				new ConnectionPoint(Kind.INSERT_KEY, 0, 0, 1.4, Direction.Z_MINUS, Turn.QUARTER),
				new ConnectionPoint(Kind.INSERT_BOSS, 0, 0, 1.4, Direction.Z_PLUS, Turn.FREE)));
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
		BBAxlesAndPlates bbAxlesAndPlates = new BBAxlesAndPlates(csg, 256);


		//Geometry2D test = bbAxlesAndPlates.axleProfile(21, true);
		//Geometry3D test = bbAxlesAndPlates.axle(9, true);
		//Geometry3D test = bbAxlesAndPlates.axleLock();
		//test = csg.rotate3DX(csg.degrees(90)).transform(test);

		//Geometry3D test = bbAxlesAndPlates.bbSimplePlate();
		//Geometry3D test = bbAxlesAndPlates.axleLock();

		//Geometry3D test = bbAxlesAndPlates.bbThinSpacer();
		//Geometry3D test = bbAxlesAndPlates.bbUnitSpacer();

		//Geometry3D test = csg.box3D(24, 12, 4, false);
		//test = csg.difference3D(test, bbAxlesAndPlates.axleCutout(12));

		//Geometry3D test = bbAxlesAndPlates.bbExtensionSingleSupportPlate();

		//Geometry3D test = bbAxlesAndPlates.bbPlate();
		Geometry3D test = bbAxlesAndPlates.bbPlateAxleLock();
		//Geometry3D test = bbAxlesAndPlates.bbPlateAxleFree();
		//Geometry3D test = bbAxlesAndPlates.bbDummy();

		//Geometry3D test = bbAxlesAndPlates.bbExtensionRingA();
		//Geometry3D test = bbAxlesAndPlates.bbExtensionRingB();
		//Geometry3D test = bbAxlesAndPlates.bbExtensionRingC();
		//Geometry3D test = bbAxlesAndPlates.bbExtensionRingD();
		csg.view(test,1);
	}
}
