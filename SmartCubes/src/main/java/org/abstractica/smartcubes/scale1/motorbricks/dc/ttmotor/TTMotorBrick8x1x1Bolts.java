package org.abstractica.smartcubes.scale1.motorbricks.dc.ttmotor;

import org.abstractica.javacsg.Geometry3D;
import org.abstractica.javacsg.JavaCSG;
import org.abstractica.javacsg.JavaCSGFactory;
import org.abstractica.smartcubes.base.Features;
import org.abstractica.smartcubes.base.MadePart;
import org.abstractica.smartcubes.base.Part;
import org.abstractica.smartcubes.base.connection.Direction;
import org.abstractica.smartcubes.base.connection.Feature;
import org.abstractica.sourced.boltsandnuts.BoltAndHexNutCutout;
import org.abstractica.sourced.motors.dc.TTMotor;

import java.util.ArrayList;
import java.util.List;

/**
 * The TT motor brick ({@code Motors/TTMotor/TTMotorBrick.stl}): an 8 by 1 by 1 bar, its two end cells an ordinary
 * bar's, the six between hollowed for the yellow TT gear motor and closed by a lid held with four bolts. The file holds
 * the two pieces side by side; in use they are one brick (Tog, 2026-12-12).
 */
public class TTMotorBrick8x1x1Bolts implements Part
{
	public TTMotorBrick8x1x1Bolts()
	{

	}

	/** What the STL file holds: the two pieces laid out for printing. */
	@Override
	public Geometry3D getGeometry(JavaCSG csg, double scale, int angularResolution)
	{
		return madePart(csg, scale, angularResolution).printShape();
	}

	/**
	 * The assembled brick in the bars' frame (136 by 24 by 24 mm from the origin, as {@code Cube8x1x1}), with the
	 * holes and dimples of its two end cells, centred at x = 12 and 124. The hole along x is open at the brick's two
	 * ends only. The lid carries none: it meets only the motor and the bolts, bought parts. Its print layout is the
	 * lid upside down beside the bottom piece. The brick fits a bought motor, so only scale 1 makes sense.
	 */
	public MadePart madePart(JavaCSG csg, double scale, int angularResolution)
	{
		Features features = new Features(csg, scale, angularResolution);
		TTMotor motor = new TTMotor(csg, true, 0, 0.8);
		double sizeX = 16*8+8;
		double sizeY = 24;
		double sizeZ = 24;
		Geometry3D block = csg.box3D(sizeX, sizeY, sizeZ, true);
		block = csg.translate3DX(-24).transform(block);
		Geometry3D topBlockCutout = csg.box3D(6*16-8, 24, 12, false);
		topBlockCutout = csg.translate3DX(-24).transform(topBlockCutout);
		block = csg.difference3D(block, topBlockCutout);
		//block.debugMark();
		List<Geometry3D> cutouts = new ArrayList<>();

		// Add motor cutout
		Geometry3D motorCutout = motor.getCutout();
		motorCutout = csg.rotate3DZ(csg.degrees(-90)).transform(motorCutout);
		cutouts.add(motorCutout);

		//Create bolt cutouts
		BoltAndHexNutCutout bolt = new BoltAndHexNutCutout(24, 3.4, 6, 3.5, 5.7, 4.5);
		Geometry3D boltCutout = bolt.getCutout(csg, angularResolution/2);
		boltCutout = csg.translate3DZ(-12).transform(boltCutout);
		cutouts.add(csg.translate3D(16, 6, 0).transform(boltCutout));
		cutouts.add(csg.translate3D(16, -6, 0).transform(boltCutout));
		cutouts.add(csg.translate3D(-4*16, 6, 0).transform(boltCutout));
		cutouts.add(csg.translate3D(-4*16, -6, 0).transform(boltCutout));

		//Create topblock
		Geometry3D lid = csg.box3D(6*16-8, 24, 12, false);
		lid = csg.translate3DX(-24).transform(lid);
		lid = csg.difference3D(lid, cutouts);
		Geometry3D topBlock = csg.rotate3DX(csg.degrees(180)).transform(lid);
		topBlock = csg.translate3DY(20).transform(topBlock);

		// Where bars and plates join: the two end cells' dimples and holes
		List<Feature> joins = new ArrayList<>();
		Feature dimplesUp = features.dimpleGrid(2, 2, 0, Direction.Z_PLUS).transform(csg, csg.translate3D(-12, -12, 0));
		Feature dimplesDown = features.dimpleGrid(2, 2, 0, Direction.Z_MINUS).transform(csg, csg.translate3D(-12, -12, 0));
		Feature dimplesFront = dimplesUp.transform(csg, csg.rotate3DX(csg.degrees(90)));
		Feature dimplesBack = dimplesDown.transform(csg, csg.rotate3DX(csg.degrees(90)));
		Feature dimplesEast = dimplesUp.transform(csg, csg.rotate3DY(csg.degrees(90)));
		Feature dimplesWest = dimplesDown.transform(csg, csg.rotate3DY(csg.degrees(90)));

		joins.add(dimplesEast.transform(csg, csg.translate3DX(2*16+12)));
		joins.add(dimplesWest.transform(csg, csg.translate3DX(-5*16-12)));
		joins.add(dimplesDown.transform(csg, csg.translate3D(2*16, 0, -12)));
		joins.add(dimplesUp.transform(csg, csg.translate3D(2*16, 0, 12)));
		joins.add(dimplesDown.transform(csg, csg.translate3D(-5*16, 0, -12)));
		joins.add(dimplesUp.transform(csg, csg.translate3D(-5*16, 0, 12)));
		joins.add(dimplesFront.transform(csg, csg.translate3D(2*16, -12, 0)));
		joins.add(dimplesBack.transform(csg, csg.translate3D(2*16, 12, 0)));
		joins.add(dimplesFront.transform(csg, csg.translate3D(-5*16, -12, 0)));
		joins.add(dimplesBack.transform(csg, csg.translate3D(-5*16, 12, 0)));

		Feature holeZ = features.clickerHole(3).transform(csg, csg.translate3DZ(-12));
		joins.add(holeZ.transform(csg, csg.translate3DX(2*16)));
		joins.add(holeZ.transform(csg, csg.translate3DX(-5*16)));
		Feature holeY = holeZ.transform(csg, csg.rotate3DX(csg.degrees(90)));
		joins.add(holeY.transform(csg, csg.translate3DX(2*16)));
		joins.add(holeY.transform(csg, csg.translate3DX(-5*16)));
		Feature holeX = features.clickerHole(1).transform(csg, csg.rotate3DY(csg.degrees(90)));
		joins.add(holeX.transform(csg, csg.translate3DX(2*16+4)).onlyFacing(Direction.X_PLUS));
		joins.add(holeX.transform(csg, csg.translate3DX(-6*16+4)).onlyFacing(Direction.X_MINUS));
		for (Feature f : joins)
		{
			cutouts.add(f.shape());
		}

		// Add spheres
		Geometry3D sphere = features.brickCenterSphereCutout();
		cutouts.add(csg.translate3DX(2*16).transform(sphere));
		cutouts.add(csg.translate3DX(-5*16).transform(sphere));

		Geometry3D bottom = csg.difference3D(block, cutouts);
		Geometry3D bottomBlock = csg.translate3DY(-20).transform(bottom);
		Geometry3D printLayout = csg.union3D(topBlock, bottomBlock);

		// As used: the lid on the bottom piece, moved from the motor's frame to the bars'
		Feature brick = new Feature(csg.cache(csg.union3D(bottom, lid)), Feature.pointsOf(joins))
				.transform(csg, csg.translate3D(5*16+12, 12, 12));
		return new MadePart("TTMotorBrick", brick.shape(), brick.points(), csg.identity3D(), printLayout);
	}

	public static void main(String[] args)
	{
		JavaCSG csg = JavaCSGFactory.createDefault();
		TTMotorBrick8x1x1Bolts brick = new TTMotorBrick8x1x1Bolts();
		Geometry3D geometry = brick.getGeometry(csg, 1, 128);
		csg.view(geometry);
	}

}
