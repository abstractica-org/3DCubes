package org.abstractica.smartcubes.base.plates;

import org.abstractica.javacsg.Geometry3D;
import org.abstractica.javacsg.JavaCSG;
import org.abstractica.javacsg.JavaCSGFactory;
import org.abstractica.javacsg.Transform3D;
import org.abstractica.smartcubes.base.Features;
import org.abstractica.smartcubes.base.MadePart;
import org.abstractica.smartcubes.base.connection.ConnectionPoint;
import org.abstractica.smartcubes.base.connection.Feature;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * The flat plates of the fixed-size instances ({@code plates/instances/}). Like {@link PlatesOld}, each is made
 * as a {@link MadePart} whose pocket and ball points come from the {@link Features} helpers that cut them; the
 * methods returning {@link Geometry3D} are the same shapes.
 */
public class BasePlates
{
	private final JavaCSG csg;
	private final double scale;
	private final Features features;
	private final int angularResolution;


	public BasePlates(JavaCSG csg, double scale, int angularResolution)
	{
		this.csg = csg;
		this.scale = scale;
		this.features = new Features(csg, scale, angularResolution);
		this.angularResolution = angularResolution;
	}

	public Geometry3D turnPlate()
	{
		return turnPlatePart().shape();
	}

	/** The same turn plate as {@link PlatesOld#turnPlatePart()}: one round pocket, point at (0, 0, 4) facing +z. */
	public MadePart turnPlatePart()
	{
		Geometry3D plate = csg.cylinder3D(scale*24, scale*4, angularResolution, false);
		Feature cutOut = features.roundPocket();
		Geometry3D turnPlate = csg.difference3D(plate, cutOut.shape());
		Transform3D flip = csg.rotate3DX(csg.degrees(180));
		turnPlate = flip.transform(turnPlate);
		cutOut = cutOut.transform(csg, flip);
		Transform3D lift = csg.translate3DZ(scale*4);
		turnPlate = lift.transform(turnPlate);
		cutOut = cutOut.transform(csg, lift);
		return new MadePart("TurnPlate", turnPlate, cutOut.points(), csg.identity3D());
	}

	public Geometry3D basePlate(int x, int y,
	                             int extraNorth, int extraSouth, int extraEast, int extraWest,
	                             boolean roundHoles)
	{
		return basePlate(x, y, extraNorth, extraSouth, extraEast, extraWest, roundHoles, null);
	}

	public Geometry3D basePlate(int x, int y,
	                             int extraNorth, int extraSouth, int extraEast, int extraWest,
	                             boolean roundHoles,
	                             Set<Vector2i> removeHoles)
	{
		return basePlatePart(x, y, extraNorth, extraSouth, extraEast, extraWest, roundHoles, removeHoles,
				"Plate" + x + "x" + y).shape();
	}

	/**
	 * A plate of x by y cells, widened by 4 mm steps on each side: a pocket (cross, or round when
	 * {@code roundHoles}) at every cell but the removed ones, its point facing -z on the bottom face, and a ball
	 * at every grid corner on the top face (z = 4), facing +z. Printed as made.
	 */
	public MadePart basePlatePart(int x, int y,
	                              int extraNorth, int extraSouth, int extraEast, int extraWest,
	                              boolean roundHoles,
	                              Set<Vector2i> removeHoles,
	                              String name)
	{
		double xSize = scale*(16*x+8);
		double ySize = scale*(16*y+8);
		double totalXSize = xSize + scale*4*extraEast + scale*4*extraWest;
		double totalYSize = ySize + scale*4*extraNorth + scale*4*extraSouth;

		//Plate
		Geometry3D plate = csg.box3D(totalXSize, totalYSize, scale*4, false);
		plate = csg.translate3D(0.5*totalXSize, 0.5*totalYSize, 0).transform(plate);
		if(extraEast > 0)
		{
			plate = csg.translate3DX(-scale*4*extraEast).transform(plate);
		}
		if(extraSouth > 0)
		{
			plate = csg.translate3DY(-scale * 4 * extraSouth).transform(plate);
		}


		//Holes
		Feature hole = roundHoles ? features.roundPocket() : features.crossPocket();
		List<Feature> holeFeatures = new ArrayList<>();
		for(int ix = 0; ix < x; ++ix)
		{
			for(int iy = 0; iy < y; ++iy)
			{
				if(removeHoles == null || !removeHoles.contains(new Vector2i(ix, iy)))
				{
					holeFeatures.add(hole.transform(csg, csg.translate3D(scale * (12 + 16 * ix), scale * (12 + 16 * iy), 0)));
				}
			}
		}
		List<Geometry3D> holes = new ArrayList<>();
		for(Feature f : holeFeatures)
		{
			holes.add(f.shape());
		}
		Geometry3D allHoles = csg.union3D(holes);
		plate = csg.difference3D(plate, allHoles);


		//Balls
		Feature balls = features.ballGrid(x+1, y+1);
		balls = balls.transform(csg, csg.translate3DZ(scale*4));
		plate = csg.union3D(plate, balls.shape());

		List<ConnectionPoint> points = new ArrayList<>(Feature.pointsOf(holeFeatures));
		points.addAll(balls.points());
		return new MadePart(name, plate, points, csg.identity3D());
	}

	public static void main(String[] args)
	{
		JavaCSG csg = JavaCSGFactory.createDefault();
		BasePlates sp = new BasePlates(csg, 1.0, 64);
		Set<Vector2i> removeHoles = Set.of(new Vector2i(1, 0));
		csg.view(sp.basePlate(3, 1, 2, 1, 1, 0, false, removeHoles));
		//csg.view(sp.longPlate(2, false));
		//csg.view(sp.turnPlate());
	}

}
