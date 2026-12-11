package org.abstractica.smartcubes.base.bricks;

import org.abstractica.javacsg.Geometry3D;
import org.abstractica.javacsg.JavaCSG;
import org.abstractica.javacsg.JavaCSGFactory;
import org.abstractica.smartcubes.base.Features;
import org.abstractica.smartcubes.base.MadePart;
import org.abstractica.smartcubes.base.connection.Direction;
import org.abstractica.smartcubes.base.connection.Feature;
import org.abstractica.smartcubes.base.connection.Kind;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class BasicBricks
{
	private final JavaCSG csg;
	private final double scale;
	private final Features features;

	public BasicBricks(JavaCSG csg, double scale, int angularResolution)
	{
		this.csg = csg;
		this.scale = scale;
		this.features = new Features(csg, scale, angularResolution);
	}

	public Geometry3D basicBrick(int x, int y, int z)
	{
		return bar(x, y, z).shape();
	}

	/**
	 * A bar of x by y by z cells (the catalogue's are n by 1 by 1, {@code Cubes/Cube<n>x1x1.stl}), with its
	 * connection points: a {@link Kind#HOLE} at both ends of every clicker hole, and a
	 * {@link Kind#DIMPLE} at every grid corner of every face. Each point comes from the {@link Features}
	 * helper that cuts its feature and is moved with it. Printed as it is used.
	 */
	public MadePart bar(int x, int y, int z)
	{
		double sizeX = scale*(16*x+8);
		double sizeY = scale*(16*y+8);
		double sizeZ = scale*(16*z+8);
		Geometry3D block = csg.box3D(sizeX, sizeY, sizeZ, true);
		block = csg.translate3D(0.5*sizeX, 0.5*sizeY, 0.5*sizeZ).transform(block);
		List<Geometry3D> cutouts = new ArrayList<>();
		List<Feature> features = new ArrayList<>();

		//xAxle cutouts
		Feature xAxleCutout = this.features.clickerHole(2*x+1);
		xAxleCutout = xAxleCutout.transform(csg, csg.rotate3DY(csg.degrees(90)));
		xAxleCutout = xAxleCutout.transform(csg, csg.translate3D(0,scale*12,scale*12));
		for(int iz = 0; iz < z; ++iz)
		{
			for(int iy = 0; iy < y; ++iy)
			{
				features.add(xAxleCutout.transform(csg, csg.translate3D(0, scale*iy*16, scale*iz*16)));
			}
		}

		//yAxle cutouts
		Feature yAxleCutout = this.features.clickerHole(2*y+1);
		yAxleCutout = yAxleCutout.transform(csg, csg.rotate3DX(csg.degrees(-90)));
		yAxleCutout = yAxleCutout.transform(csg, csg.translate3D(scale*12,0,scale*12));
		for(int iz = 0; iz < z; ++iz)
		{
			for(int ix = 0; ix < x; ++ix)
			{
				features.add(yAxleCutout.transform(csg, csg.translate3D(scale*ix*16, 0, scale*iz*16)));
			}
		}

		//zAxle cutouts
		Feature zAxleCutout = this.features.clickerHole(2*z+1);
		zAxleCutout = zAxleCutout.transform(csg, csg.translate3D(scale*12,scale*12,0));
		for(int iy = 0; iy < y; ++iy)
		{
			for(int ix = 0; ix < x; ++ix)
			{
				features.add(zAxleCutout.transform(csg, csg.translate3D(scale*ix*16, scale*iy*16, 0)));
			}
		}
		for(Feature f : features)
		{
			cutouts.add(f.shape());
		}

		Geometry3D sphere = this.features.brickCenterSphereCutout();
		sphere = csg.translate3D(scale * 12, scale * 12, scale * 12).transform(sphere);
		for (int iz = 0; iz < z; ++iz)
		{
			for (int iy = 0; iy < y; ++iy)
			{
				for (int ix = 0; ix < x; ++ix)
				{
					Geometry3D sphereCutout =
						csg.translate3D(scale * ix * 16, scale * iy * 16, scale * iz * 16).transform(sphere);
					cutouts.add(sphereCutout);
				}
			}
		}

		//Dimples: on each face, at every grid corner, 4 mm in from the edges and then every 16 mm
		List<Feature> dimples = new ArrayList<>();
		Feature dimple;

		//Front
		dimple = this.features.dimple(Direction.Y_MINUS).transform(csg, csg.translate3D(scale*4, 0, scale*4));
		for(int iz = 0; iz <= z; ++iz)
		{
			for(int ix = 0; ix <= x; ++ix)
			{
				dimples.add(dimple.transform(csg, csg.translate3D(scale*ix*16, 0, scale*iz*16)));
			}
		}

		//Back
		dimple = this.features.dimple(Direction.Y_PLUS).transform(csg, csg.translate3D(scale*4, scale*y*16+(scale*8), scale*4));
		for(int iz = 0; iz <= z; ++iz)
		{
			for(int ix = 0; ix <= x; ++ix)
			{
				dimples.add(dimple.transform(csg, csg.translate3D(scale*ix*16, 0, scale*iz*16)));
			}
		}

		//Left
		dimple = this.features.dimple(Direction.X_MINUS).transform(csg, csg.translate3D(0, scale*4, scale*4));
		for(int iz = 0; iz <= z; ++iz)
		{
			for(int iy = 0; iy <= y; ++iy)
			{
				dimples.add(dimple.transform(csg, csg.translate3D(0, scale*iy*16, scale*iz*16)));
			}
		}

		//Right
		dimple = this.features.dimple(Direction.X_PLUS).transform(csg, csg.translate3D(scale*x*16+(scale*8), scale*4, scale*4));
		for(int iz = 0; iz <= z; ++iz)
		{
			for(int iy = 0; iy <= y; ++iy)
			{
				dimples.add(dimple.transform(csg, csg.translate3D(0, scale*iy*16, scale*iz*16)));
			}
		}

		//Bottom
		dimple = this.features.dimple(Direction.Z_MINUS).transform(csg, csg.translate3D(scale*4, scale*4, 0));
		for(int iy = 0; iy <= y; ++iy)
		{
			for(int ix = 0; ix <= x; ++ix)
			{
				dimples.add(dimple.transform(csg, csg.translate3D(scale*ix*16, scale*iy*16, 0)));
			}
		}

		//Top
		dimple = this.features.dimple(Direction.Z_PLUS).transform(csg, csg.translate3D(scale*4, scale*4, scale*z*16+(scale*8)));
		for(int iy = 0; iy <= y; ++iy)
		{
			for(int ix = 0; ix <= x; ++ix)
			{
				dimples.add(dimple.transform(csg, csg.translate3D(scale*ix*16, scale*iy*16, 0)));
			}
		}
		for(Feature f : dimples)
		{
			cutouts.add(f.shape());
		}
		features.addAll(dimples);

		Geometry3D cutout = csg.union3D(cutouts);
		Geometry3D shape = csg.cache(csg.difference3D(block, cutout));
		return new MadePart("Cube" + x + "x" + y + "x" + z, shape, Feature.pointsOf(features), csg.identity3D());
	}

	public static void main(String[] args) throws IOException
	{
		JavaCSG csg = JavaCSGFactory.createDefault();
		BasicBricks bb = new BasicBricks(csg, 1.0, 128);
		for(int i = 8; i <= 12; ++i)
		{
			csg.saveSTL("FinalParts/Cubes/Cube" + i + "x1x1.stl", bb.basicBrick(i, 1, 1));
		}
	}
}
