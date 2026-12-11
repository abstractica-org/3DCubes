package org.abstractica.smartcubes.bambustuff;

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

public class PrinterStand
{
	private final JavaCSG csg;
	private final double scale;
	private final int angularResolution;
	private final Features features;

	public PrinterStand(JavaCSG csg, double scale, int angularResolution)
	{
		this.csg = csg;
		this.scale = scale;
		this.angularResolution = angularResolution;
		this.features = new Features(csg, scale, angularResolution);
	}

	/** {@code BambuLab/PrinterStand.stl}: {@link #printerStandPart}'s shape. */
	public Geometry3D printerStand()
	{
		return printerStandPart().printShape();
	}

	/**
	 * A stand under one of the Bambu Lab printer's feet: a 56 × 56 × 16 mm block (a 3 × 3 brick footprint, z = 0 to
	 * 16), printed as it is made. Its bottom face takes bars: four blind clicker holes at (12, 12), (44, 12), (12, 44)
	 * and (44, 44), each a {@link Kind#HOLE} at z = 0 facing -z, and a 4 × 4 grid of dimples from (4, 4) every 16 mm,
	 * each a {@link Kind#DIMPLE} at z = 0 facing -z. The 28 mm hole in its top face takes the printer's own foot (a
	 * bought part: no point).
	 */
	public MadePart printerStandPart()
	{
		Geometry3D plate = csg.box3D(scale*56, scale*56, scale*16, false);
		plate = csg.translate3D(scale*28, scale*28, 0).transform(plate);
		List<Geometry3D> cutouts = new ArrayList<>();
		List<ConnectionPoint> points = new ArrayList<>();
		Geometry3D clickHole = features.singleClickHole(true);
		for (double[] xy : new double[][]{{12, 12}, {44, 12}, {12, 44}, {44, 44}})
		{
			cutouts.add(csg.translate3D(scale*xy[0], scale*xy[1], 0).transform(clickHole));
			// a blind hole, opening on the bottom face only
			points.add(new ConnectionPoint(Kind.HOLE, scale*xy[0], scale*xy[1], 0, Direction.Z_MINUS, Turn.FREE));
		}
		Geometry3D footHole = csg.cylinder3D(28, 4, angularResolution, true);
		footHole = csg.translate3D(28+5, 28+5, scale*16).transform(footHole);
		cutouts.add(footHole);
		Feature dimples = features.dimpleGrid(4, 4, 0, Direction.Z_MINUS);
		cutouts.add(dimples.shape());
		points.addAll(dimples.points());
		return new MadePart("PrinterStand", csg.difference3D(plate, cutouts), points, csg.identity3D());
	}

	public static void main(String[] args)
	{
		JavaCSG csg = JavaCSGFactory.createDefault();
		PrinterStand printerStand = new PrinterStand(csg, 1, 128);
		Geometry3D printerStandGeometry = printerStand.printerStand();
		csg.view(printerStandGeometry);
	}
}
