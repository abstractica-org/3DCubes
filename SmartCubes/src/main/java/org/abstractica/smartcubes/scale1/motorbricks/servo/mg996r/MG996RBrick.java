package org.abstractica.smartcubes.scale1.motorbricks.servo.mg996r;

import org.abstractica.javacsg.Geometry3D;
import org.abstractica.javacsg.JavaCSG;
import org.abstractica.javacsg.JavaCSGFactory;
import org.abstractica.smartcubes.base.Features;
import org.abstractica.smartcubes.base.MadePart;
import org.abstractica.smartcubes.base.Part;
import org.abstractica.smartcubes.base.connection.Direction;
import org.abstractica.smartcubes.base.connection.Feature;
import org.abstractica.sourced.boltsandnuts.BoltAndHexNutCutout;
import org.abstractica.sourced.motors.servo.MG996R;

import java.util.ArrayList;
import java.util.List;

/**
 * The servo brick ({@code Motors/MG996R/ServoBrick.stl}): a mount of 1 by 5 by 3 cells with two arms, one clamping the
 * MG996R servo, the other the 22 mm ball bearing on its output. Each arm is split in two, its lower half in one piece
 * with the mount, its upper half a lid bolted on. The file holds three pieces, the mount and the two lids; in use they
 * are one brick (Tog, 2026-12-12).
 */
public class MG996RBrick implements Part
{
	/** What the STL file holds: the three pieces laid out for printing ({@code scale} is ignored). */
	@Override
	public Geometry3D getGeometry(JavaCSG csg, double scale, int angularResolution)
	{
		return madePart(csg, angularResolution).printShape();
	}

	/**
	 * The assembled brick in the bars' frame, 88 by 88 by 56 mm from the origin: the mount is a bar of 1 by 5 by 3
	 * cells (x = 0 to 24), the arms reach on along +x. The mount's holes and dimples are on its five outer faces; the
	 * face the arms stand on has none. The arms carry none: they meet only the servo, its bearing and the bolts,
	 * bought parts. Its print layout is the two lids upside down beside the rest. Made at scale 1 only, for a bought
	 * servo.
	 */
	public MadePart madePart(JavaCSG csg, int angularResolution)
	{
		Features features = new Features(csg, 1, angularResolution);
		Feature mount = mountBrick(csg, angularResolution, features);
		Geometry3D servoTop = csg.box3D(64, 24, 28, false);
		servoTop = csg.translate3DX(12).transform(servoTop);
		Geometry3D servoBottom = csg.translate3DZ(-28).transform(servoTop);
		Geometry3D bearingTop = servoTop;
		Geometry3D bearingBottom = servoBottom;
		//Bolts
		BoltAndHexNutCutout bolt = new BoltAndHexNutCutout(56, 3.4, 6, 13.5, 5.7, 14.5);
		Geometry3D boltCutout = bolt.getCutout(csg, angularResolution/2);
		List<Geometry3D> boltCutouts = new ArrayList<>();
		boltCutouts.add(csg.translate3D(-15, 8, -28).transform(boltCutout));
		boltCutouts.add(csg.translate3D(-15, -8, -28).transform(boltCutout));
		boltCutouts.add(csg.translate3D(39, 8, -28).transform(boltCutout));
		boltCutouts.add(csg.translate3D(39, -8, -28).transform(boltCutout));
		servoTop = csg.difference3D(servoTop, boltCutouts);
		servoBottom = csg.difference3D(servoBottom, boltCutouts);
		bearingTop = csg.difference3D(bearingTop, boltCutouts);
		bearingBottom = csg.difference3D(bearingBottom, boltCutouts);

		//Servo motor
		MG996R mg996r = new MG996R(csg, angularResolution);
		Geometry3D servoCutout = mg996r.motorCutout(18, 20);
		servoCutout = csg.rotate3DZ(csg.degrees(180)).transform(servoCutout);
		servoCutout = csg.rotate3DX(csg.degrees(-90)).transform(servoCutout);
		servoCutout = csg.translate3DY(6).transform(servoCutout);
		servoTop = csg.difference3D(servoTop, servoCutout);
		servoBottom = csg.difference3D(servoBottom, servoCutout);

		//Ball bearing
		Geometry3D ballBearing = ballBearingCutout(csg, angularResolution);
		bearingTop = csg.difference3D(bearingTop, ballBearing);
		bearingBottom = csg.difference3D(bearingBottom, ballBearing);

		servoBottom = csg.translate3DY(-32).transform(servoBottom);
		bearingBottom = csg.translate3DY(32).transform(bearingBottom);
		Geometry3D res = csg.union3D(mount.shape(), servoBottom, bearingBottom);

		// As used: each lid on its arm's lower half, moved to the bars' frame
		Geometry3D assembled = csg.union3D(res, csg.translate3DY(-32).transform(servoTop),
				csg.translate3DY(32).transform(bearingTop));
		Feature brick = new Feature(csg.cache(assembled), mount.points()).transform(csg, csg.translate3D(44, 44, 28));

		servoTop = csg.rotate3DX(csg.degrees(180)).transform(servoTop);
		servoTop = csg.translate3DY(-60).transform(servoTop);

		bearingTop = csg.rotate3DX(csg.degrees(180)).transform(bearingTop);
		bearingTop = csg.translate3DY(60).transform(bearingTop);
		Geometry3D printLayout = csg.union3D(res, servoTop, bearingTop);
		return new MadePart("ServoBrick", brick.shape(), brick.points(), csg.identity3D(), printLayout);
	}

	private Geometry3D ballBearingCutout(JavaCSG csg, int angularResolution)
	{
		Geometry3D ballBearing = csg.cylinder3D(22, 7, angularResolution, false);
		Geometry3D axle = csg.cylinder3D(16, 30, angularResolution, false);
		axle = csg.translate3DZ(-5).transform(axle);
		ballBearing = csg.union3D(ballBearing, axle);
		ballBearing = csg.rotate3DX(csg.degrees(90)).transform(ballBearing);
		return ballBearing;
	}

	private Feature mountBrick(JavaCSG csg, int angularResolution, Features features)
	{
		List<Geometry3D> cutouts = new ArrayList<>();
		// Where bars and plates join, in the frame the mount is built in (its top at z = 0)
		List<Feature> dimples = new ArrayList<>();
		List<Feature> holes = new ArrayList<>();

		// Dimples
		dimples.add(features.dimpleGrid(6, 4, 0, Direction.Z_PLUS));
		dimples.add(features.dimpleGrid(2, 4, 0, Direction.Z_MINUS).transform(csg, csg.rotate3DY(csg.degrees(90))));
		dimples.add(features.dimpleGrid(2, 4, 0, Direction.Z_PLUS).transform(csg, csg.rotate3DY(csg.degrees(90)))
				.transform(csg, csg.translate3DX(88)));
		dimples.add(features.dimpleGrid(6, 2, 0, Direction.Z_MINUS).transform(csg, csg.rotate3DX(csg.degrees(-90))));
		dimples.add(features.dimpleGrid(6, 2, 0, Direction.Z_PLUS).transform(csg, csg.rotate3DX(csg.degrees(-90)))
				.transform(csg, csg.translate3DY(56)));
		for (Feature f : dimples)
		{
			cutouts.add(f.shape());
		}

		// Center spheres
		Geometry3D centerSphere = features.brickCenterSphereCutout();
		for(int y = 0; y < 3; y++)
		{
			for(int x = 0; x < 5; x++)
			{
				Geometry3D sphere = csg.translate3D(12 + x * 16, 12 + y * 16, -12).transform(centerSphere);
				cutouts.add(sphere);
			}
		}

		// Top holes: open at the top only, their other end inside the cell
		Feature topHole = features.clickerHole(1).onlyFacing(Direction.Z_PLUS);
		for(int y = 0; y < 3; y++)
		{
			for(int x = 0; x < 5; x++)
			{
				holes.add(topHole.transform(csg, csg.translate3D(12 + x * 16, 12 + y * 16, -8)));
			}
		}

		// Holes along x
		Feature xHole = features.clickerHole(11).transform(csg, csg.rotate3DY(csg.degrees(90)));
		for(int y = 0; y < 3; y++)
		{
			holes.add(xHole.transform(csg, csg.translate3D(0, 12 + y * 16, -12)));
		}

		// Holes along y
		Feature yHole = features.clickerHole(7).transform(csg, csg.rotate3DX(csg.degrees(-90)));
		for(int x = 0; x < 5; x++)
		{
			holes.add(yHole.transform(csg, csg.translate3D(12 + x * 16, 0, -12)));
		}
		for (Feature f : holes)
		{
			cutouts.add(f.shape());
		}
		Geometry3D cutout = csg.union3D(cutouts);

		// Create brick
		Geometry3D brick = csg.box3D(88, 56, 24, false);
		brick = csg.translate3D(44, 28,-24).transform(brick);
		brick = csg.difference3D(brick, cutout);
		List<Feature> joins = new ArrayList<>(dimples);
		joins.addAll(holes);
		return new Feature(brick, Feature.pointsOf(joins))
				.transform(csg, csg.translate3D(-44, -28, 16))
				.transform(csg, csg.rotate3DZ(csg.degrees(90)))
				.transform(csg, csg.rotate3DY(csg.degrees(-90)))
				.transform(csg, csg.translate3DX(-28));
	}


	public static void main(String[] args)
	{
		JavaCSG csg = JavaCSGFactory.createDefault();
		MG996RBrick brick = new MG996RBrick();
		Geometry3D geometry = brick.getGeometry(csg, 1, 128);
		csg.view(geometry);
	}
}
