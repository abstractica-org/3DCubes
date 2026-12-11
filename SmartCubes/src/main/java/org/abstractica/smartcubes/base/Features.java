package org.abstractica.smartcubes.base;

import org.abstractica.javacsg.*;
import org.abstractica.smartcubes.base.connection.ConnectionPoint;
import org.abstractica.smartcubes.base.connection.Direction;
import org.abstractica.smartcubes.base.connection.Feature;
import org.abstractica.smartcubes.base.connection.Kind;
import org.abstractica.smartcubes.base.connection.Turn;

import java.util.ArrayList;
import java.util.List;

public class Features
{
	private final JavaCSG csg;
	private final double scale;
	private final double clickDiameter = 9;
	private final double brickHoleDiameter = clickDiameter + 2;
	private final double baseDiameter = brickHoleDiameter + 2;
	private final double clickerWidth = 7;
	private final double clickerSlit = 4.0;
	private final double clickTolerance = 0.1;
	private final double clickerBaseCutoutDiameterAdjust = 0.1;
	private final double clickerBaseCutoutWidthAdjust = 0.1;

	private final int angularResolution;

	public Features(JavaCSG csg, double scale, int angularResolution)
	{
		this.csg = csg;
		this.scale = scale;
		this.angularResolution = angularResolution;
	}

	//*********************************************  Brick axle cutout  ********************************************
	public Geometry3D brickAxleCutout(int length)
	{
		Geometry2D profile = brickAxleCutoutProfile(length);
		return csg.rotateExtrude(csg.degrees(360), angularResolution, profile);
	}

	/**
	 * A clicker hole through a part, {@code length} 8 mm click sections long, along +z from z = 0, with its
	 * two openings: a {@link Kind#HOLE} at each end, facing out of it (round, so it turns freely). The
	 * shape is {@link #brickAxleCutout(int)}.
	 */
	public Feature clickerHole(int length)
	{
		Geometry3D shape = brickAxleCutout(length);
		return new Feature(shape, List.of(
				new ConnectionPoint(Kind.HOLE, 0, 0, 0, Direction.Z_MINUS, Turn.FREE),
				new ConnectionPoint(Kind.HOLE, 0, 0, scale * 8 * length, Direction.Z_PLUS, Turn.FREE)));
	}

	public Geometry3D singleClickHole(boolean fixOverhang)
	{
		Geometry2D profile = clickHoleProfile(fixOverhang);
		return csg.cache(csg.rotateExtrude(csg.degrees(360), angularResolution, profile));
	}

	private Geometry2D brickAxleCutoutProfile(int length)
	{
		if(length < 1)
		{
			throw new IllegalArgumentException("length must be >= 1");
		}
		List<Geometry2D> sections = new ArrayList<>();
		for(int i = 0; i < length; ++i)
		{
			Geometry2D section = clickHoleProfile(false);
			section = csg.translate2DY(scale*8*i).transform(section);
			sections.add(section);
		}
		return csg.union2D(sections);
	}

	private Geometry2D clickHoleProfile(boolean fixOverhang)
	{
		List<Vector2D> points = new ArrayList<>();
		points.add(csg.vector2D(0, 0));
		points.add(csg.vector2D(scale * brickHoleDiameter * 0.5, 0));
		points.add(csg.vector2D(scale * brickHoleDiameter * 0.5, scale * 2));
		points.add(csg.vector2D(scale * clickDiameter * 0.5, scale * 3));
		points.add(csg.vector2D(scale * clickDiameter * 0.5, scale * 5));
		points.add(csg.vector2D(scale * brickHoleDiameter * 0.5, scale * 6));
		points.add(csg.vector2D(scale * brickHoleDiameter * 0.5, scale * 8));
		double overhangHeight = fixOverhang ? scale * brickHoleDiameter * 0.5 : 0;
		points.add(csg.vector2D(0, scale * 8 + overhangHeight));
		return csg.polygon2D(points);
	}

	//*********************************************  Brick Center Sphere  ********************************************

	public Geometry3D brickCenterSphereCutout()
	{
		return csg.cache(csg.sphere3D(scale*16, angularResolution, true));
	}

	//*********************************************  Brick Balls  ****************************************************

	public Geometry3D ballCutout()
	{
		Geometry3D res = csg.sphere3D(scale*4+0.2, angularResolution/2, true);
		return csg.cache(res);
	}
	/**
	 * A dimple cut into a face, centred at the origin, with its {@link Kind#DIMPLE} point facing
	 * {@code outward} (the outward normal of the face it is cut into). The shape is {@link #ballCutout()}.
	 */
	public Feature dimple(Direction outward)
	{
		return new Feature(ballCutout(), List.of(new ConnectionPoint(Kind.DIMPLE, 0, 0, 0, outward, Turn.FREE)));
	}

	public Geometry3D ballCutoutRow(int xCount)
	{
		return makeRow(scale*4, scale*16, xCount, ballCutout());
	}
	public Geometry3D ballCutoutGrid(int xCount, int yCount, double height)
	{
		Geometry3D grid = make2DGrid(scale*4, scale*16, xCount, yCount, ballCutout());
		return csg.translate3DZ(height).transform(grid);
	}

	/**
	 * {@link #ballCutoutGrid(int, int, double)} with its points: a dimple every 16 mm from (4, 4) in the plane
	 * z = {@code height}, each facing {@code outward} (the outward normal of the face the grid is cut into). The
	 * shape is made by the same steps as {@code ballCutoutGrid}'s.
	 */
	public Feature dimpleGrid(int xCount, int yCount, double height, Direction outward)
	{
		return makeFeatureGrid(scale*4, scale*16, xCount, yCount, dimple(outward))
				.transform(csg, csg.translate3DZ(height));
	}

	public Geometry3D ballAddon()
	{
		Geometry3D res = csg.sphere3D(scale*4, angularResolution/2, true);
		return csg.cache(res);
	}

	public Geometry3D ballAddonRow(int xCount)
	{
		return makeRow(scale*4, scale*16, xCount, ballAddon());
	}

	/**
	 * A ball standing on a face, centred at the origin, with its {@link Kind#BALL} point facing
	 * {@code outward} (the way it sticks out of the face). The shape is {@link #ballAddon()}.
	 */
	public Feature ball(Direction outward)
	{
		return new Feature(ballAddon(), List.of(new ConnectionPoint(Kind.BALL, 0, 0, 0, outward, Turn.FREE)));
	}

	public Geometry3D ballAddonGrid(int xCount, int yCount)
	{
		return ballGrid(xCount, yCount).shape();
	}

	/**
	 * {@link #ballAddonGrid(int, int)} with its points: a ball every 16 mm from (4, 4) in the plane z = 0, each
	 * facing +z (the plates put the grid on their top face).
	 */
	public Feature ballGrid(int xCount, int yCount)
	{
		return makeFeatureGrid(scale*4, scale*16, xCount, yCount, ball(Direction.Z_PLUS));
	}

	//******************************* Clicker Base and Clicker Base cutout ********************************************

	public Geometry3D clickerBaseCutout()
	{
		Geometry2D profile = clickerBaseProfile(clickerBaseCutoutDiameterAdjust, 0);
		Geometry3D baseCutout = csg.rotateExtrude(csg.degrees(360), angularResolution, profile);
		Geometry3D widthBox = csg.box3D(scale*16, scale*clickerWidth+ clickerBaseCutoutWidthAdjust, scale*8, false);
		return csg.cache(csg.intersection3D(baseCutout, widthBox));
	}

	public Geometry3D doubleClickerBaseCutout()
	{
		Geometry3D baseA = clickerBaseCutout();
		Geometry3D baseB = csg.rotate3DZ(csg.degrees(90)).transform(baseA);
		Geometry3D base = csg.union3D(baseA, baseB);
		return csg.cache(base);
	}

	public Geometry3D roundClickerBaseCutout()
	{
		Geometry2D profile = clickerBaseProfile(clickerBaseCutoutDiameterAdjust, 0);
		return csg.cache(csg.rotateExtrude(csg.degrees(360), angularResolution, profile));
	}

	/**
	 * The cross pocket a clicker's base sits in, {@link #doubleClickerBaseCutout()}, cut from z = 0 (its wide
	 * flange end) to z = 4 (its narrow end, where the tip goes on). Its {@link Kind#CROSS_POCKET} point is at the
	 * origin facing -z, out of the face the flange end opens on; it holds the base's flats at quarter turns.
	 */
	public Feature crossPocket()
	{
		return new Feature(doubleClickerBaseCutout(),
				List.of(new ConnectionPoint(Kind.CROSS_POCKET, 0, 0, 0, Direction.Z_MINUS, Turn.QUARTER)));
	}

	/**
	 * The round pocket, {@link #roundClickerBaseCutout()}, cut like {@link #crossPocket()}: its
	 * {@link Kind#ROUND_POCKET} point at the origin facing -z, free to turn.
	 */
	public Feature roundPocket()
	{
		return new Feature(roundClickerBaseCutout(),
				List.of(new ConnectionPoint(Kind.ROUND_POCKET, 0, 0, 0, Direction.Z_MINUS, Turn.FREE)));
	}

	private Geometry3D clickerBase(double extraLength)
	{
		Geometry2D profile = clickerBaseProfile(-clickTolerance, extraLength);
		Geometry3D baseCutout = csg.rotateExtrude(csg.degrees(360), angularResolution, profile);
		Geometry3D widthBox = csg.box3D(scale*16, scale*clickerWidth, scale*(8+extraLength), false);
		widthBox = csg.translate3DZ(-scale*extraLength).transform(widthBox);
		return csg.intersection3D(baseCutout, widthBox);
	}

	private Geometry2D clickerBaseProfile(double adjustRadius, double extraLength)
	{
		List<Vector2D> points = new ArrayList<>();
		points.add(csg.vector2D(0, -scale*extraLength));
		points.add(csg.vector2D(scale * baseDiameter * 0.5 + adjustRadius, -scale*extraLength));
		points.add(csg.vector2D(scale * baseDiameter * 0.5 + adjustRadius, scale * 1.5));
		points.add(csg.vector2D(scale * brickHoleDiameter * 0.5 + adjustRadius, scale * 2.5));
		points.add(csg.vector2D(scale * brickHoleDiameter * 0.5 + adjustRadius, scale * 4));
		points.add(csg.vector2D(0, scale * 4));
		return csg.polygon2D(points);
	}

	//*********************************************  Clicker Tip  ****************************************************

	private Geometry3D clickerTip(int length)
	{
		Geometry2D profile = clickerTipProfile(length);
		Geometry3D clicker = csg.rotateExtrude(csg.degrees(360), angularResolution, profile);
		Geometry3D widthBox = csg.box3D(scale*16, scale*clickerWidth, scale*8*length, false);
		clicker = csg.intersection3D(clicker, widthBox);
		return clicker;
	}

	private Geometry2D clickerTipProfile(int length)
	{
		double d = 0.4;
		List<Vector2D> points = new ArrayList<>();
		points.add(csg.vector2D(0, 0));
		points.add(csg.vector2D(scale * brickHoleDiameter * 0.5 - clickTolerance, 0));
		points.add(csg.vector2D(scale * brickHoleDiameter * 0.5 - clickTolerance, scale * 2));
		points.add(csg.vector2D(scale * clickDiameter * 0.5 - clickTolerance, scale * 3));
		double l = (length-1) * 8.0;
		points.add(csg.vector2D(scale * clickDiameter * 0.5 - clickTolerance, scale * (l+5)));
		points.add(csg.vector2D(scale * (brickHoleDiameter * 0.5 - 0.4) - clickTolerance, scale * (l+5.6)));
		points.add(csg.vector2D(scale * (brickHoleDiameter * 0.5 - 0.4) - clickTolerance, scale * (l+6.2)));
		points.add(csg.vector2D(scale * brickHoleDiameter * 0.5 - clickTolerance - scale * 0.8, scale * (l+7)));
		points.add(csg.vector2D(0, scale * (l+7)));
		return csg.polygon2D(points);
	}

	//********************************************* Base Clickers ****************************************************

	public Geometry3D baseClicker(int length)
	{
		return baseClicker(length, 0);
	}

	public Geometry3D baseClicker(int length, double extraTail)
	{
		Geometry3D base = clickerBase(extraTail);
		Geometry3D tip = clickerTip(length);
		tip = csg.translate3D(0,0,scale*4).transform(tip);
		Geometry3D clicker = csg.union3D(base, tip);
		Geometry3D slit = csg.box3D(scale*clickerSlit, scale*16, scale*10, false);
		slit = csg.translate3DZ(scale*(4+(length-1)*8)).transform(slit);
		clicker = csg.difference3D(clicker, slit);
		return csg.cache(clicker);
	}

	/**
	 * A clicker standing along +z: its flat-sided base from z = 0 to 4, its tip of {@code length} 8 mm
	 * sections above. Points: the {@link Kind#CLICKER_BASE} at the flange plane z = 0 and the
	 * {@link Kind#CLICKER_TIP} at z = 4, both facing +z (the way they stick out). The base turns by half
	 * turns (its flats sit in a plate's pocket); the tip is free (its outside, what touches the hole, is
	 * round), by Tog's ruling in decisions/2026-12-11-should-a-connection-point-s-turn-rule-describe.md.
	 * The shape is {@link #baseClicker(int)}.
	 */
	public Feature baseClickerFeature(int length)
	{
		return baseClickerFeature(length, 0);
	}

	/**
	 * {@link #baseClickerFeature(int)} with its base carried on {@code extraTail} mm below the flange plane (the base's
	 * diameter and flats, down to z = -{@code extraTail}): the same two points. The shape is
	 * {@link #baseClicker(int, double)}. The tail's end declares no point here: what it meets depends on the part.
	 */
	public Feature baseClickerFeature(int length, double extraTail)
	{
		Geometry3D shape = baseClicker(length, extraTail);
		return new Feature(shape, List.of(
				new ConnectionPoint(Kind.CLICKER_BASE, 0, 0, 0, Direction.Z_PLUS, Turn.HALF),
				new ConnectionPoint(Kind.CLICKER_TIP, 0, 0, scale * 4, Direction.Z_PLUS, Turn.FREE)));
	}

	public Geometry3D doubleBaseClicker(int lengthA, int lengthB)
	{
		return doubleBaseClickerFeature(lengthA, lengthB).shape();
	}

	/** Two clickers base to base, mirrored at z = 0: tips of {@code lengthA} sections up and {@code lengthB} down. */
	public Feature doubleBaseClickerFeature(int lengthA, int lengthB)
	{
		Feature bottom = baseClickerFeature(lengthA);
		Feature top = baseClickerFeature(lengthB).transform(csg, csg.mirror3D(0,0,1));
		List<ConnectionPoint> points = new ArrayList<>(bottom.points());
		points.addAll(top.points());
		return new Feature(csg.cache(csg.union3D(bottom.shape(), top.shape())), points);
	}

	// *****************************************  Special adapters ***************************************

	/** {@code Motors/TTMotor/TTMotorAxle2.stl} (length 2): {@link #ttMotorAxleAdapterPart}'s print shape. */
	public Geometry3D getTTMotorAxleAdapter(int length)
	{
		return ttMotorAxleAdapterPart(length).printShape();
	}

	/**
	 * The TT motor's axle adapter: a clicker of one tip section whose base is carried on 5.2 + 8 · {@code length} mm
	 * below its flange plane (the tail), standing along +z on z = 0, the motor's D-shaft hole cut up into the tail's
	 * end (it joins the bought motor: no point). Printed lying down, turned 90° about x. Points: the
	 * {@link Kind#CLICKER_BASE} at the flange plane, z = 5.2 + 8 · {@code length}, and the {@link Kind#CLICKER_TIP} 4 mm
	 * above it, both facing +z, as {@link #baseClickerFeature(int)}'s: a plate's cross pocket holds the base's flats, the
	 * tail standing out of the pocket's flange face. Mixed scale (only 1.0 is printed): the tail's length scales, but
	 * the lift and the shaft hole (the bought motor's) do not, so at another scale the tail no longer reaches z = 0.
	 */
	public MadePart ttMotorAxleAdapterPart(int length)
	{
		double extraLength = 5.2 + length * 8;
		Feature clicker = baseClickerFeature(1, extraLength).transform(csg, csg.translate3DZ(extraLength));
		Geometry3D cyl = csg.cylinder3D(5.35, 7.8, angularResolution/2, true);
		Geometry3D box = csg.box3D(3.8, 6, 10, true);
		Geometry3D axle = csg.intersection3D(cyl, box);
		axle = csg.translate3D(0, 0, 3.89).transform(axle);
		Geometry3D res = csg.difference3D(clicker.shape(), axle);
		return new MadePart("TTMotorAxle" + length, res, clicker.points(), csg.rotate3DX(csg.degrees(90)));
	}

	/** {@code Motors/MG996R/ServoMotorClicker.stl}: {@link #servoMotorClickerPart}'s print shape. */
	public Geometry3D getServoMotorClicker()
	{
		return servoMotorClickerPart().printShape();
	}

	/**
	 * The MG996R servo's clicker: a clicker of one tip section whose base is carried on 4 mm below its flange plane,
	 * {@link #baseClicker(int, double) baseClicker(1, 4)}, standing along +z, printed lying down (turned 90° about x).
	 * Points: the {@link Kind#CLICKER_BASE} at z = 0 and the {@link Kind#CLICKER_TIP} at z = 4, facing +z, and the
	 * {@link Kind#CLICKER_TAIL} at the tail's end, z = -4, facing -z: the tail goes into the servo adapter's
	 * {@link Kind#TAIL_SLOT} ({@link #servoMotorAxleMountPart}) and bottoms on its floor; its flats are held there, half.
	 */
	public MadePart servoMotorClickerPart()
	{
		double extraLength = 4;
		Feature clicker = baseClickerFeature(1, extraLength);
		List<ConnectionPoint> points = new ArrayList<>(clicker.points());
		points.add(new ConnectionPoint(Kind.CLICKER_TAIL, 0, 0, -scale*extraLength, Direction.Z_MINUS, Turn.HALF));
		return new MadePart("ServoMotorClicker", clicker.shape(), points, csg.rotate3DX(csg.degrees(90)));
	}

	/** {@code Motors/MG996R/ServoMotorAdapter.stl}: {@link #servoMotorAxleMountPart}'s shape. */
	public Geometry3D getServoMotorAxelMount()
	{
		return servoMotorAxleMountPart().printShape();
	}

	/**
	 * The MG996R servo's adapter: a 15 mm disc, z = 0 to 9.6, printed as it is made. Its 5.8 mm hole at the bottom
	 * takes the servo's splined shaft (the bought servo: no point). From z = 5.6 up is the slot for the servo clicker's
	 * tail, the clicker base's 13 mm diameter clipped to 7 mm wide: a {@link Kind#TAIL_SLOT} on the axis at its floor,
	 * z = 5.6, facing +z (out of the top face it opens on), half (it holds the tail's flats). Mixed scale (only 1.0 is
	 * printed): the slot's width and diameter scale, the disc, the spline hole and the heights do not.
	 */
	public MadePart servoMotorAxleMountPart()
	{
		Geometry3D cylinder = csg.cylinder3D(15, 9.6, angularResolution/2, false);
		Geometry3D hole = csg.cylinder3D(5.8, 5, angularResolution/2, false);
		hole = csg.translate3DZ(-1).transform(hole);
		Geometry3D res = csg.difference3D(cylinder, hole);
		Geometry3D axle = csg.cylinder3D(scale*baseDiameter, 5, angularResolution/2, false);
		Geometry3D widthBox = csg.box3D(scale*16, scale*clickerWidth, scale*8, false);
		axle = csg.intersection3D(axle, widthBox);
		double slotFloor = 5.6;
		axle = csg.translate3DZ(slotFloor).transform(axle);
		res = csg.difference3D(res, axle);
		return new MadePart("ServoMotorAdapter", res,
				List.of(new ConnectionPoint(Kind.TAIL_SLOT, 0, 0, slotFloor, Direction.Z_PLUS, Turn.HALF)),
				csg.identity3D());
	}

	/** {@code Motors/MG996R/ServoBallBearingClicker.stl}: {@link #servoMotorBallBearingClickerPart}'s print shape. */
	public Geometry3D getServoMotorBallBearingClicker()
	{
		return servoMotorBallBearingClickerPart().printShape();
	}

	/**
	 * The clicker for the servo's ball bearing: a clicker of one tip section, its base carried on 9 mm below the flange
	 * plane, turned to stand along -z with the tail's end on z = 0; above it, z = 0 to 8, an 8 mm stub with 7 mm flats
	 * that goes into the bought 22 mm bearing (no point). Printed lying down, turned 90° about x. Points: the
	 * {@link Kind#CLICKER_BASE} at z = -9 and the {@link Kind#CLICKER_TIP} at z = -13, both facing -z.
	 */
	public MadePart servoMotorBallBearingClickerPart()
	{
		Feature clicker = baseClickerFeature(1, 9)
				.transform(csg, csg.translate3DZ(9))
				.transform(csg, csg.rotate3DX(csg.degrees(180)));
		Geometry3D axle = csg.cylinder3D(8, 8, angularResolution/2, false);
		Geometry3D widthBox = csg.box3D(scale*16, scale*clickerWidth, 8, false);
		axle = csg.intersection3D(axle, widthBox);
		Geometry3D res = csg.union3D(clicker.shape(), axle);

		/*
		//Temporary code to make the axle fit the ball bearing hole
		Geometry3D cutCyl1 = csg.cylinder3D(10, 15, angularResolution/2, false);
		cutCyl1 = csg.translate3DZ(-6).transform(cutCyl1);
		Geometry3D cutCyl2 = csg.cylinder3D(20, 20, angularResolution/2, false);
		cutCyl2 = csg.translate3DZ(-26).transform(cutCyl2);
		Geometry3D cutcyl = csg.union3D(cutCyl1, cutCyl2);
		res = csg.intersection3D(res, cutcyl);
		*/
		return new MadePart("ServoBallBearingClicker", res, clicker.points(), csg.rotate3DX(csg.degrees(90)));
	}

	// ***************************************** Helper functions ****************************************

	private Geometry3D makeRow(double offSet, double spacing, int xCount, Geometry3D geometry)
	{
		List<Geometry3D> row = new ArrayList<>();
		for(int i = 0; i < xCount; ++i)
		{
			Geometry3D g = csg.translate3DX(offSet + spacing*i).transform(geometry);
			row.add(g);
		}
		return csg.union3D(row);
	}

	/** {@link #make2DGrid} for a feature: the same shapes in the same order, united, with every copy's points. */
	private Feature makeFeatureGrid(double offSet, double spacing, int xCount, int yCount, Feature feature)
	{
		List<Feature> grid = new ArrayList<>();
		for(int y = 0; y < yCount; ++y)
		{
			for(int x = 0; x < xCount; ++x)
			{
				grid.add(feature.transform(csg, csg.translate3D(offSet + spacing*x, offSet + spacing*y, 0)));
			}
		}
		List<Geometry3D> shapes = new ArrayList<>();
		for(Feature f : grid)
		{
			shapes.add(f.shape());
		}
		return new Feature(csg.union3D(shapes), Feature.pointsOf(grid));
	}

	private Geometry3D make2DGrid(double offSet, double spacing, int xCount, int yCount, Geometry3D geometry)
	{
		List<Geometry3D> grid = new ArrayList<>();
		for(int y = 0; y < yCount; ++y)
		{
			for(int x = 0; x < xCount; ++x)
			{
				Geometry3D g =
					csg.translate3D(offSet + spacing*x, offSet + spacing*y, 0).transform(geometry);
				grid.add(g);
			}
		}
		return csg.union3D(grid);
	}

	public static void main(String[] args)
	{
		JavaCSG csg = JavaCSGFactory.createDefault();
		Features features = new Features(csg, 1.0, 128);

		//Geometry3D test = features.brickAxleCutout(3);

		//Geometry3D test = features.clickerBaseCutout();

		//Geometry3D test = features.baseClicker(1, 8);

		//Geometry3D test = features.singleClickHole(true);


		//Geometry3D test = features.clickerBase(0);

		//Geometry2D test = features.clickerProfile();

		//Geometry2D test = features.axle2EndProfile();

		//Geometry2D test = features.axle2TipProfile();

		//Geometry3D test = features.clickerTip();

		//Geometry2D test = features.axle2Profile(3);

		//Geometry3D test = features.axle2(6);
		//test = csg.rotate3DX(csg.degrees(90)).transform(test);

		//Geometry3D test = features.doubleBaseClicker(3, 1);
		//test = csg.rotate3DX(csg.degrees(90)).transform(test);

		//Geometry3D test = features.doubleBaseClicker(3,3);
		//test = csg.rotate3DX(csg.degrees(90)).transform(test);

		//Geometry2D test = features.axleProfile(3);

		//Geometry3D test = features.axle(3);
		//test = csg.rotate3DX(csg.degrees(90)).transform(test);

		//Geometry3D test = features.roundClickerBaseCutout();

		//Geometry3D test = features.getTTMotorAxleAdapter(2);

		//Geometry3D test = features.getServoMotorAxelMount();

		//Geometry3D test = features.getServoMotorBallBearingClicker();

		//Geometry3D test = features.getServoMotorClicker();

		Geometry3D test = features.getTTMotorAxleAdapter(2);

		csg.view(test, 1);
	}
}
