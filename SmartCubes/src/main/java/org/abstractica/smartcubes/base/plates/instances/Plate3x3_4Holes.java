package org.abstractica.smartcubes.base.plates.instances;

import org.abstractica.javacsg.Geometry3D;
import org.abstractica.javacsg.JavaCSG;
import org.abstractica.javacsg.JavaCSGFactory;
import org.abstractica.smartcubes.base.plates.BasePlates;
import org.abstractica.smartcubes.base.plates.Vector2i;
import org.abstractica.smartcubes.base.MadePart;
import org.abstractica.smartcubes.base.Part;

import java.util.Set;

public class Plate3x3_4Holes implements Part
{
	@Override
	public Geometry3D getGeometry(JavaCSG csg, double scale, int angularResolution)
	{
		return madePart(csg, scale, angularResolution).shape();
	}

	/** The plate with its pocket and ball points (phase 7); {@link #getGeometry} is its shape. */
	public MadePart madePart(JavaCSG csg, double scale, int angularResolution)
	{
		BasePlates bp = new BasePlates(csg, scale, angularResolution);
		Set<Vector2i> removeHoles = Set.of(
				new Vector2i(1, 0),
				new Vector2i(0, 1),
				new Vector2i(1, 1),
				new Vector2i(2, 1),
				new Vector2i(1, 2)
		);
		return bp.basePlatePart(3, 3, 0, 0, 0, 0, true, removeHoles, getName());
	}

	public static void main(String[] args)
	{
		JavaCSG csg = JavaCSGFactory.createDefault();
		Plate3x3_4Holes plate = new Plate3x3_4Holes();
		System.out.println("Generating " + plate.getName() + " as view0.scad");
		Geometry3D geometry = plate.getGeometry(csg, 1, 128);
		csg.view(geometry);
	}
}
