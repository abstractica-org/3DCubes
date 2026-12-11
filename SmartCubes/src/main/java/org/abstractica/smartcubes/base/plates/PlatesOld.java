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
 * The plates in use (the name is old; this is the live generator). Each plate is made as a {@link MadePart}
 * whose points come from the {@link Features} helpers that cut its pockets and add its balls, moved with them
 * (phase 7): a {@code CROSS_POCKET} or {@code ROUND_POCKET} at the flange end of every clicker-base pocket and
 * a {@code BALL} at the centre of every ball. Each is used and printed as made (print turn: none). The methods
 * returning {@link Geometry3D} are the same shapes, kept for their callers.
 */
public class PlatesOld
{
	private final JavaCSG csg;
	private final double scale;
	private final Features features;
	private final int angularResolution;


	public PlatesOld(JavaCSG csg, double scale, int angularResolution)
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

	/**
	 * {@code Plates/TurnPlate.stl}: a 24 mm disc, 4 mm thick, with one round pocket and no balls. Its pocket's
	 * point is at (0, 0, 4) facing +z.
	 */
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
		return made("TurnPlate", turnPlate, cutOut.points());
	}

	public Geometry3D simplePlate(int x, int y, boolean roundHoles)
	{
		return simplePlate(x, y, roundHoles, null);
	}

	public Geometry3D simplePlate(int x, int y, boolean roundHoles, Set<Vector2i> removeHoles)
	{
		return simplePlatePart(x, y, roundHoles, removeHoles).shape();
	}

	/**
	 * A plate of x by y cells: a pocket (cross, or round when {@code roundHoles}) at every cell but the removed
	 * ones, pockets' points facing -z on the bottom face, and a ball at every grid corner on the top face (z = 4),
	 * facing +z. {@code Plates/SinglePlate.stl} is (1, 1, false), moved by (-12, -12, 0).
	 */
	public MadePart simplePlatePart(int x, int y, boolean roundHoles, Set<Vector2i> removeHoles)
	{
		double xSize = scale*(16*x+8);
		double ySize = scale*(16*y+8);

		//Plate
		Geometry3D plate = csg.box3D(xSize, ySize, scale*4, false);
		plate = csg.translate3D(0.5*xSize, 0.5*ySize, 0).transform(plate);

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
		plate = csg.difference3D(plate, holes);


		//Balls
		Feature balls = features.ballGrid(x+1, y+1);
		balls = balls.transform(csg, csg.translate3DZ(scale*4));
		plate = csg.union3D(plate, balls.shape());

		List<ConnectionPoint> points = new ArrayList<>(Feature.pointsOf(holeFeatures));
		points.addAll(balls.points());
		return made("SimplePlate" + x + "x" + y + (roundHoles ? "Round" : ""), plate, points);
	}

	public Geometry3D longPlate(int length, boolean extraLength)
	{
		return longPlatePart(length, extraLength).shape();
	}

	/**
	 * {@code Plates/LongPlate<n>.stl} (and {@code _el} with {@code extraLength}): n square tiles in a row along
	 * x, one every 32 mm, each a cross pocket and four balls.
	 */
	public MadePart longPlatePart(int length, boolean extraLength)
	{
		Feature tile = tile(false);
		Geometry3D space = csg.box3D(scale*4, scale*24, scale*4, false);
		space = csg.translate3D(scale*2, scale*12, 0).transform(space);
		List<Geometry3D> parts = new ArrayList<>();
		List<Feature> tiles = new ArrayList<>();
		double xPos = 0;
		for(int i = 0; i < length; ++i)
		{
			if(i > 0 || extraLength)
			{
				parts.add(csg.translate3DX(xPos).transform(space));
				xPos += scale*4;
			}
			parts.add(add(tiles, tile.transform(csg, csg.translate3DX(xPos))));
			xPos += scale*24;
			if(i < length-1 || extraLength)
			{
				parts.add(csg.translate3DX(xPos).transform(space));
				xPos += scale*4;
			}
		}
		return made("LongPlate" + length + (extraLength ? "_el" : ""), csg.union3D(parts), Feature.pointsOf(tiles));
	}

	public Geometry3D squarePlate()
	{
		return squarePlatePart().shape();
	}

	/**
	 * {@code Plates/SquarePlate.stl}: 56 by 56 mm, four cross pockets 32 mm apart (points facing -z on the
	 * bottom face) and 4 by 4 balls on the top face (z = 4, facing +z).
	 */
	public MadePart squarePlatePart()
	{
		Geometry3D plate = csg.box3D(scale*56, scale*56, scale*4, false);
		plate = csg.translate3D(scale*28, scale*28, 0).transform(plate);
		List<Geometry3D> cutouts = new ArrayList<>();
		List<Feature> pockets = new ArrayList<>();
		Feature baseCutout = features.crossPocket();
		cutouts.add(add(pockets, baseCutout.transform(csg, csg.translate3D(scale*12, scale*12, 0))));
		cutouts.add(add(pockets, baseCutout.transform(csg, csg.translate3D(scale*44, scale*12, 0))));
		cutouts.add(add(pockets, baseCutout.transform(csg, csg.translate3D(scale*12, scale*44, 0))));
		cutouts.add(add(pockets, baseCutout.transform(csg, csg.translate3D(scale*44, scale*44, 0))));
		Geometry3D cutout = csg.union3D(cutouts);
		plate = csg.difference3D(plate, cutout);
		Feature balls = features.ballGrid(4, 4).transform(csg, csg.translate3DZ(scale*4));
		List<ConnectionPoint> points = new ArrayList<>(Feature.pointsOf(pockets));
		points.addAll(balls.points());
		return made("SquarePlate", csg.union3D(plate, balls.shape()), points);
	}

	public Geometry3D sidePlate(int xNeg, int xPos, int yNeg, int yPos)
	{
		return sidePlatePart(xNeg, xPos, yNeg, yPos).shape();
	}

	/**
	 * A flat cross of square tiles: one centred on the origin and arms of tiles along -x, +x, -y and +y, one
	 * every 32 mm. Each tile is a cross pocket and four balls. {@code Plates/SideCornerPlate2x2.stl} is
	 * (0, 1, 0, 1) moved by (12, 12, 0).
	 */
	public MadePart sidePlatePart(int xNeg, int xPos, int yNeg, int yPos)
	{
		List<Geometry3D> parts = new ArrayList<>();
		List<Feature> tiles = new ArrayList<>();
		Feature tile = tile(false);
		tile = tile.transform(csg, csg.translate3D(scale*-12, scale*-12, 0));
		parts.add(add(tiles, tile));
		Geometry3D xSpace = csg.box3D(scale*4, scale*24, scale*4, false);
		Geometry3D xSpaceNeg = csg.translate3DX(scale*-2).transform(xSpace);
		Feature xTileNeg = tile.transform(csg, csg.translate3DX(scale*-12));
		double x = scale*-12;
		if(xNeg > 0)
		{
			parts.add(csg.translate3DX(x).transform(xSpaceNeg));
			x -= scale*4;
		}
		for(int i = 0; i < xNeg; ++i)
		{
			parts.add(csg.translate3DX(x).transform(xSpaceNeg));
			x -= scale*4;
			parts.add(add(tiles, xTileNeg.transform(csg, csg.translate3DX(x))));
			x -= scale*24;
			parts.add(csg.translate3DX(x).transform(xSpaceNeg));
			x -= scale*4;
		}
		Geometry3D xSpacePos = csg.translate3DX(scale*2).transform(xSpace);
		Feature xTilePos = tile.transform(csg, csg.translate3DX(scale*12));
		x = scale*12;
		if(xPos > 0)
		{
			parts.add(csg.translate3DX(x).transform(xSpacePos));
			x += scale*4;
		}
		for(int i = 0; i < xPos; ++i)
		{
			parts.add(csg.translate3DX(x).transform(xSpacePos));
			x += scale*4;
			parts.add(add(tiles, xTilePos.transform(csg, csg.translate3DX(x))));
			x += scale*24;
			parts.add(csg.translate3DX(x).transform(xSpacePos));
			x += scale*4;
		}

		Geometry3D ySpace = csg.box3D(scale*24, scale*4, scale*4, false);
		Geometry3D ySpaceNeg = csg.translate3DY(scale*-2).transform(ySpace);
		Feature yTileNeg = tile.transform(csg, csg.translate3DY(scale*-12));
		double y = scale*-12;
		if(yNeg > 0)
		{
			parts.add(csg.translate3DY(y).transform(ySpaceNeg));
			y -= scale*4;
		}
		for(int i = 0; i < yNeg; ++i)
		{
			parts.add(csg.translate3DY(y).transform(ySpaceNeg));
			y -= scale*4;
			parts.add(add(tiles, yTileNeg.transform(csg, csg.translate3DY(y))));
			y -= scale*24;
			parts.add(csg.translate3DY(y).transform(ySpaceNeg));
			y -= scale*4;
		}
		Geometry3D ySpacePos = csg.translate3DY(scale*2).transform(ySpace);
		Feature yTilePos = tile.transform(csg, csg.translate3DY(scale*12));
		y = scale*12;
		if(yPos > 0)
		{
			parts.add(csg.translate3DY(y).transform(ySpacePos));
			y += scale*4;
		}
		for(int i = 0; i < yPos; ++i)
		{
			parts.add(csg.translate3DY(y).transform(ySpacePos));
			y += scale*4;
			parts.add(add(tiles, yTilePos.transform(csg, csg.translate3DY(y))));
			y += scale*24;
			parts.add(csg.translate3DY(y).transform(ySpacePos));
			y += scale*4;
		}
		return made("SidePlate" + xNeg + "_" + xPos + "_" + yNeg + "_" + yPos, csg.union3D(parts), Feature.pointsOf(tiles));
	}

	public Geometry3D insideCorner(int a, int b)
	{
		return insideCornerPart(a, b).shape();
	}

	/**
	 * {@code Plates/InsideCornerPlate1x1.stl} is (1, 1): two walls of round-pocket tiles standing on the edge
	 * x = 0, y = 0 (a column 4 by 4 mm), a tiles along +x in the wall y = 0..4 and b along +y in the wall
	 * x = 0..4, the first tile 8 mm from the corner. The balls are on the walls' outer faces (y = 0 facing -y,
	 * x = 0 facing -x); the pockets open on the inner faces (y = 4 facing +y, x = 4 facing +x).
	 */
	public MadePart insideCornerPart(int a, int b)
	{
		List<Geometry3D> parts = new ArrayList<>();
		List<Feature> tiles = new ArrayList<>();
		Feature xTile = tile(true);
		xTile = xTile.transform(csg, csg.rotate3DX(csg.degrees(90)));
		xTile = xTile.transform(csg, csg.translate3DY(scale*4));
		Feature yTile = tile(true);
		yTile = yTile.transform(csg, csg.rotate3DY(csg.degrees(-90)));
		yTile = yTile.transform(csg, csg.translate3DX(scale*4));
		Geometry3D space = csg.box3D(scale*4, scale*4, scale*24, false);
		space = csg.translate3D(scale*2, scale*2, 0).transform(space);
		parts.add(space);
		double xPos = scale*4;
		for(int i = 0; i < a; ++i)
		{
			parts.add(csg.translate3DX(xPos).transform(space));
			xPos += scale*4;
			parts.add(add(tiles, xTile.transform(csg, csg.translate3DX(xPos))));
			xPos += scale*24;
			parts.add(csg.translate3DX(xPos).transform(space));
			xPos += scale*4;
		}
		double yPos = scale*4;
		for(int i = 0; i < b; ++i)
		{
			parts.add(csg.translate3DY(yPos).transform(space));
			yPos += scale*4;
			parts.add(add(tiles, yTile.transform(csg, csg.translate3DY(yPos))));
			yPos += scale*24;
			parts.add(csg.translate3DY(yPos).transform(space));
			yPos += scale*4;
		}
		return made("InsideCornerPlate" + a + "x" + b, csg.union3D(parts), Feature.pointsOf(tiles));
	}

	public Geometry3D outsideCorner(int a, int b)
	{
		return outsideCornerPart(a, b).shape();
	}

	/**
	 * {@code Plates/OutsideCornerPlate2x2.stl} is (2, 2): two walls of round-pocket tiles meeting at the edge
	 * x = 0, y = 0, a tiles along +x in the wall y = -4..0 and b along +y in the wall x = -4..0. The balls are on
	 * the walls' inner faces (y = 0 facing +y, x = 0 facing +x), so they hold the edge of a part standing in the
	 * corner; the pockets open on the outer faces (y = -4 facing -y, x = -4 facing -x).
	 */
	public MadePart outsideCornerPart(int a, int b)
	{
		List<Geometry3D> parts = new ArrayList<>();
		List<Feature> tiles = new ArrayList<>();
		Feature xTile = tile(true);
		xTile = xTile.transform(csg, csg.rotate3DX(csg.degrees(-90)));
		xTile = xTile.transform(csg, csg.translate3D(0, scale*-4, scale*24));
		Feature yTile = tile(true);
		yTile = yTile.transform(csg, csg.rotate3DY(csg.degrees(90)));
		yTile = yTile.transform(csg, csg.translate3D(scale*-4, 0, scale*24));
		Geometry3D space = csg.box3D(scale*4, scale*4, scale*24, false);
		space = csg.translate3D(scale*-2, scale*-2, 0).transform(space);
		parts.add(space);
		Geometry3D xSpace = csg.translate3DX(scale*4).transform(space);
		double xPos = 0;
		for(int i = 0; i < a; ++i)
		{
			if(i > 0)
			{
				parts.add(csg.translate3DX(xPos).transform(xSpace));
				xPos += scale * 4;
			}
			parts.add(add(tiles, xTile.transform(csg, csg.translate3DX(xPos))));
			xPos += scale*24;
			parts.add(csg.translate3DX(xPos).transform(xSpace));
			xPos += scale*4;
		}
		Geometry3D ySpace = csg.translate3DY(scale*4).transform(space);
		double yPos = 0;
		for(int i = 0; i < b; ++i)
		{
			if(i > 0)
			{
				parts.add(csg.translate3DY(yPos).transform(ySpace));
				yPos += scale * 4;
			}
			parts.add(add(tiles, yTile.transform(csg, csg.translate3DY(yPos))));
			yPos += scale*24;
			parts.add(csg.translate3DY(yPos).transform(ySpace));
			yPos += scale*4;
		}
		return made("OutsideCornerPlate" + a + "x" + b, csg.union3D(parts), Feature.pointsOf(tiles));
	}

	/**
	 * One 24 by 24 by 4 mm tile: a pocket (round or cross) at (12, 12) on the bottom face, its point facing -z,
	 * and four balls on the top face (z = 4), facing +z.
	 */
	private Feature tile(boolean roundHole)
	{
		Geometry3D section = csg.box3D(scale*24, scale*24, scale*4, false);
		section = csg.translate3D(scale*12, scale*12, 0).transform(section);
		Feature balls = features.ballGrid(2,2);
		balls = balls.transform(csg, csg.translate3DZ(scale*4));
		section = csg.union3D(section, balls.shape());
		Feature baseCutout = roundHole ? features.roundPocket() : features.crossPocket();
		baseCutout = baseCutout.transform(csg, csg.translate3D(scale*12, scale*12, 0));
		section = csg.difference3D(section, baseCutout.shape());
		List<ConnectionPoint> points = new ArrayList<>(baseCutout.points());
		points.addAll(balls.points());
		return new Feature(csg.cache(section), points);
	}

	/** Adds the feature to the list and returns its shape. */
	private static Geometry3D add(List<Feature> list, Feature f)
	{
		list.add(f);
		return f.shape();
	}

	private MadePart made(String name, Geometry3D shape, List<ConnectionPoint> points)
	{
		return new MadePart(name, shape, points, csg.identity3D());
	}

	/**
	 * {@code Plates/PlateOfCorners.stl}: a print bed of 16 {@link #outsideCorner(int, int) outsideCorner(2, 2)}
	 * and 16 {@link #insideCorner(int, int) insideCorner(1, 1)}, the outside ones turned 45° about z to fit. It is
	 * a print layout, not a part used in an assembly, so it declares no points of its own: each corner on it is
	 * the corner part, with that part's points.
	 */
	public Geometry3D printPlateOfCorners()
	{
		List<Geometry3D> plate = new ArrayList<>();
		Geometry3D outsideCorner = outsideCorner(2,2);
		Geometry3D outSideCornerXNeg = csg.rotate3DZ(csg.degrees(135)).transform(outsideCorner);
		for(int i = 0; i < 4; ++i)
		{
			plate.add(csg.translate3DX(-scale*16*(i+1)).transform(outSideCornerXNeg));
		}
		Geometry3D outSideCornerXPos = csg.rotate3DZ(csg.degrees(-45)).transform(outsideCorner);
		for(int i = 0; i < 4; ++i)
		{
			plate.add(csg.translate3DX(scale*16*(i+1)).transform(outSideCornerXPos));
		}
		Geometry3D outSideCornerYNeg = csg.rotate3DZ(csg.degrees(225)).transform(outsideCorner);
		for(int i = 0; i < 4; ++i)
		{
			plate.add(csg.translate3DY(-scale*16*(i+1)).transform(outSideCornerYNeg));
		}
		Geometry3D outSideCornerYPos = csg.rotate3DZ(csg.degrees(45)).transform(outsideCorner);
		for(int i = 0; i < 4; ++i)
		{
			plate.add(csg.translate3DY(scale*16*(i+1)).transform(outSideCornerYPos));
		}
		Geometry3D insideCorner = insideCorner(1,1);
		Geometry3D insideCornerXNegYPos = csg.rotate3DZ(csg.degrees(90)).transform(insideCorner);
		for(int i = 0; i < 4; ++i)
		{
			plate.add(csg.translate3D(-scale*8*(i+6), scale*8*(i+6), 0).transform(insideCornerXNegYPos));
		}

		Geometry3D insideCornerXPosYPos = csg.rotate3DZ(csg.degrees(0)).transform(insideCorner);;
		for(int i = 0; i < 4; ++i)
		{
			plate.add(csg.translate3D(scale*8*(i+6), scale*8*(i+6), 0).transform(insideCornerXPosYPos));
		}

		Geometry3D insideCornerXPosYNeg = csg.rotate3DZ(csg.degrees(-90)).transform(insideCorner);;
		for(int i = 0; i < 4; ++i)
		{
			plate.add(csg.translate3D(scale*8*(i+6), -scale*8*(i+6), 0).transform(insideCornerXPosYNeg));
		}

		Geometry3D insideCornerXNegYNeg = csg.rotate3DZ(csg.degrees(180)).transform(insideCorner);;
		for(int i = 0; i < 4; ++i)
		{
			plate.add(csg.translate3D(-scale*8*(i+6), -scale*8*(i+6), 0).transform(insideCornerXNegYNeg));
		}
		return csg.union3D(plate);
	}

	public static void main(String[] args)
	{
		JavaCSG csg = JavaCSGFactory.createDefault();
		PlatesOld sp = new PlatesOld(csg, 1.0, 64);
		Set<Vector2i> removeHoles = Set.of(new Vector2i(1, 0));
		csg.view(sp.simplePlate(3, 1, false, removeHoles));
		//csg.view(sp.longPlate(2, false));
		//csg.view(sp.turnPlate());
	}

}
