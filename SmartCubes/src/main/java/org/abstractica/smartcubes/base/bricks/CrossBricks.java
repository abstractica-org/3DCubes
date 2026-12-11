package org.abstractica.smartcubes.base.bricks;

import org.abstractica.javacsg.*;
import org.abstractica.smartcubes.base.Features;
import org.abstractica.smartcubes.base.MadePart;
import org.abstractica.smartcubes.base.connection.ConnectionPoint;
import org.abstractica.smartcubes.base.connection.Direction;
import org.abstractica.smartcubes.base.connection.Feature;
import org.abstractica.smartcubes.base.connection.Kind;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class CrossBricks
{
	private final JavaCSG csg;
	private final double scale;
	private final Features features;

	public CrossBricks(JavaCSG csg, double scale, int angularResolution)
	{
		this.csg = csg;
		this.scale = scale;
		this.features = new Features(csg, scale, angularResolution);
	}

	public Geometry3D crossBrick(int length, int width, int height)
	{
		return crossBrickPart(length, width, height).shape();
	}

	/**
	 * A diagonal brace: a {@code width} by {@code height} bar running diagonally across {@code length} cells
	 * (the catalogue's are n by 1 by 1, {@code CrossBricks/CrossBrick<n>x1x1.stl}), with its connection points.
	 * Every feature is axis-aligned on the 4 mm lattice; the two 45° faces have none. Points:
	 * <ul>
	 * <li>a {@link Kind#HOLE} at both ends of every vertical clicker hole (top and bottom faces);</li>
	 * <li>a {@link Kind#DIMPLE} at every grid corner of the top and bottom faces;</li>
	 * <li>on each of the four end faces (front and left at the start, back and right at the far end), a
	 * {@link Kind#HOLE} at the outer end of every horizontal clicker hole, and a {@link Kind#DIMPLE} at every
	 * grid corner. These holes are blind: they run one bar width into the brace and end inside it, so their
	 * inner end is no connection point.</li>
	 * </ul>
	 * Each point comes from the {@link Features} helper that cuts its feature and is moved with it. Printed as it
	 * is used.
	 */
	public MadePart crossBrickPart(int length, int width, int height)
	{
		double h = scale*(16*height+8);
		Geometry3D brick = csg.cache(csg.linearExtrude(h, false, crossBrickProfile(length, width)));
		List<Feature> cutouts = new ArrayList<>();

		//Horizontal plane
		//Axles
		Feature zHole = features.clickerHole(height*2+1);
		Geometry3D zAxle = csg.cache(zHole.shape());
		List<Geometry3D> zAxleParts = new ArrayList<>();
		zAxleParts.add(zAxle);
		Geometry3D sphere = features.brickCenterSphereCutout();
		for(int i = 0; i < height; ++i)
		{
			zAxleParts.add(csg.translate3DZ(scale*(i*16+12)).transform(sphere));
		}
		Feature zAxleFeature = new Feature(csg.cache(csg.union3D(zAxleParts)), zHole.points());
		//Diagonal
		int diag = length + width - 1;
		for(int i = 0; i < diag; ++i)
		{
			double pos = scale*(12+i*16);
			cutouts.add(zAxleFeature.transform(csg, csg.translate3D(pos, pos, 0)));
		}
		//xAxis
		int l = length + width - 2;
		for(int i = 1; i < width; ++i)
		{
			double tx = scale*(12+i*16);
			for(int j = 0; j < l; ++j)
			{
				double ty = scale*(12+j*16);
				cutouts.add(zAxleFeature.transform(csg, csg.translate3D(tx, ty, 0)));
				tx += scale*16;
			}
			--l;
		}
		//yAxis
		l = length + width - 2;
		for(int i = 1; i < width; ++i)
		{
			double ty = scale*(12+i*16);
			for(int j = 0; j < l; ++j)
			{
				double tx = scale*(12+j*16);
				cutouts.add(zAxleFeature.transform(csg, csg.translate3D(tx, ty, 0)));
				ty += scale*16;
			}
			--l;
		}
		//Balls (dimples on the bottom and the top face)
		Feature bottomDimple = features.dimple(Direction.Z_MINUS);
		Feature topDimple = features.dimple(Direction.Z_PLUS).transform(csg, csg.translate3DZ(scale*(8+height*16)));
		Feature ballAxle = new Feature(csg.union3D(bottomDimple.shape(), topDimple.shape()),
				Feature.pointsOf(List.of(bottomDimple, topDimple)));
		int columns = length + width;
		int columnLength = width + 1;
		double tyBall = scale*4;
		for(int c = 0; c < columns; ++c)
		{
			double tx = scale*(4+c*16);
			for(int j = 0; j < columnLength; ++j)
			{
				cutouts.add(ballAxle.transform(csg, csg.translate3D(tx, tyBall+scale*j*16, 0)));
			}
			if(c < length-1)
			{
				++columnLength;
			}
			if(c >= width)
			{
				--columnLength;
				tyBall += scale*16;
			}
		}
		//Vertical planes
		Feature widthAxle = features.clickerHole(width*2+1);
		//XZ planes
		Feature yAxis = widthAxle.transform(csg, csg.rotate3DX(csg.degrees(-90)));
		//Front
		Feature frontHole = outerEnd(yAxis, Direction.Y_MINUS);
		for(int i = 0; i < height; ++i)
		{
			double tz = scale*(i*16+12);
			for(int j = 0; j < width; ++j)
			{
				double tx = scale*(j*16+12);
				cutouts.add(frontHole.transform(csg, csg.translate3D(tx, 0, tz)));
			}
		}
		Feature ball = features.dimple(Direction.Y_MINUS);
		for(int i = 0; i <= height; ++i)
		{
			double tz = scale*(i*16+4);
			for(int j = 0; j <= width; ++j)
			{
				double tx = scale*(j*16+4);
				cutouts.add(ball.transform(csg, csg.translate3D(tx, 0, tz)));
			}
		}
		//Back
		Feature backHole = outerEnd(yAxis, Direction.Y_PLUS);
		for(int i = 0; i < height; ++i)
		{
			double tz = scale*(i*16+12);
			for(int j = 0; j < width; ++j)
			{
				double tx = scale*(j*16+12);
				cutouts.add(backHole.transform(csg, csg.translate3D(scale*(length-1)*16+tx, scale*(length-1)*16, tz)));
			}
		}
		ball = features.dimple(Direction.Y_PLUS);
		for(int i = 0; i <= height; ++i)
		{
			double tz = scale*(i*16+4);
			for(int j = 0; j <= width; ++j)
			{
				double tx = scale*(j*16+4);
				cutouts.add(ball.transform(csg, csg.translate3D(scale*(length-1)*16+tx, scale*((length-1)*16+width*16+8), tz)));
			}
		}

		//YZ planes
		Feature xAxis = widthAxle.transform(csg, csg.rotate3DY(csg.degrees(90)));
		//Left
		Feature leftHole = outerEnd(xAxis, Direction.X_MINUS);
		for(int i = 0; i < height; ++i)
		{
			double tz = scale*(i*16+12);
			for(int j = 0; j < width; ++j)
			{
				double ty = scale*(j*16+12);
				cutouts.add(leftHole.transform(csg, csg.translate3D(0, ty, tz)));
			}
		}
		ball = features.dimple(Direction.X_MINUS);
		for(int i = 0; i <= height; ++i)
		{
			double tz = scale*(i*16+4);
			for(int j = 0; j <= width; ++j)
			{
				double ty = scale*(j*16+4);
				cutouts.add(ball.transform(csg, csg.translate3D(0, ty, tz)));
			}
		}
		//Right
		Feature rightHole = outerEnd(xAxis, Direction.X_PLUS);
		for(int i = 0; i < height; ++i)
		{
			double tz = scale*(i*16+12);
			for(int j = 0; j < width; ++j)
			{
				double ty = scale*(j*16+12);
				cutouts.add(rightHole.transform(csg, csg.translate3D(scale*(length-1)*16, scale*(length-1)*16+ty, tz)));
			}
		}
		ball = features.dimple(Direction.X_PLUS);
		for(int i = 0; i <= height; ++i)
		{
			double tz = scale*(i*16+4);
			for(int j = 0; j <= width; ++j)
			{
				double ty = scale*(j*16+4);
				cutouts.add(ball.transform(csg, csg.translate3D( scale*((length-1)*16+width*16+8),scale*(length-1)*16+ty, tz)));
			}
		}
		List<Geometry3D> shapes = new ArrayList<>(cutouts.size());
		for(Feature f : cutouts)
		{
			shapes.add(f.shape());
		}
		Geometry3D cutoutsUnion = csg.cache(csg.union3D(shapes));
		Geometry3D shape = csg.cache(csg.difference3D(brick, cutoutsUnion));
		return new MadePart("CrossBrick" + length + "x" + width + "x" + height, shape, Feature.pointsOf(cutouts),
				csg.identity3D());
	}

	/**
	 * The hole with only its opening that faces {@code outward}: a horizontal hole in a brace runs one bar
	 * width in from an end face and ends inside the brace, so its other end is no connection point.
	 */
	private static Feature outerEnd(Feature hole, Direction outward)
	{
		List<ConnectionPoint> kept = new ArrayList<>();
		for(ConnectionPoint p : hole.points())
		{
			if(p.direction() == outward)
			{
				kept.add(p);
			}
		}
		if(kept.size() != 1)
		{
			throw new IllegalStateException("A hole has one opening facing " + outward + ", not " + kept.size());
		}
		return new Feature(hole.shape(), kept);
	}

	private Geometry2D crossBrickProfile(int length, int width)
	{
		double crossSide = (length-1)*2*8*scale;
		double widthSide = scale*(width*16+8);

		List<Vector2D> points = new ArrayList<>();
		points.add(csg.vector2D(0,0));
		points.add(csg.vector2D(widthSide, 0));
		points.add(csg.vector2D(widthSide+crossSide, crossSide));
		points.add(csg.vector2D(widthSide+crossSide, crossSide+widthSide));
		points.add(csg.vector2D(crossSide, crossSide+widthSide));
		points.add(csg.vector2D(0, widthSide));

		return csg.polygon2D(points);
	}

	public static void main(String[] args) throws IOException
	{
		JavaCSG csg = JavaCSGFactory.createDefault();
		CrossBricks cb = new CrossBricks(csg, 1.0, 128);
		csg.saveSTL("FinalParts/CrossBricks/CrossBrick" + 7 + "x1x1.stl", cb.crossBrick(7, 1, 1));
	}
}
