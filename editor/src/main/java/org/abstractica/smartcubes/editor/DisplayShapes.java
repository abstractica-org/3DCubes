package org.abstractica.smartcubes.editor;

import org.abstractica.javacsg.Geometry3D;
import org.abstractica.javacsg.JavaCSG;
import org.abstractica.smartcubes.base.MadePart;
import org.abstractica.smartcubes.base.connection.ConnectionPoint;
import org.abstractica.smartcubes.base.connection.Direction;
import org.abstractica.smartcubes.base.connection.Kind;
import org.abstractica.smartcubes.baseline.ShapeCheck;
import org.abstractica.smartcubes.structure.JointRecipes;
import org.abstractica.smartcubes.structure.PartCatalogue;
import org.abstractica.smartcubes.structure.PlacedPart;
import org.abstractica.smartcubes.structure.Structure;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * The simplified shapes the page draws (Tog's ruling, 2026-12-23,
 * {@code decisions/2026-12-16-is-the-editor-ready-for-you-to.md}): the printer stand's exact shapes are two million
 * triangles a frame, most of them dimples and the insides of holes. These are for looking at and clicking on only: the
 * checks measure, and the print files hold, the exact parts, which nothing here touches.
 * <p>
 * Each starts from the part made again by its own generator at {@link #RESOLUTION} segments a circle, in the same frame, and
 * its declared connection points say what may go:
 * <ul>
 * <li>a bar or a brace is convex but for its holes and dimples: its hull, with a plain round hole (no snap ridges, no
 * hollow at the crossings) at each {@link Kind#HOLE}, and no dimples;</li>
 * <li>a clicker: the hull of its base, and of each tip (a {@link Kind#CLICKER_TIP} is where one starts), so no slit and no
 * snap ridge: in a structure the tips are inside holes;</li>
 * <li>a plate whose balls all stand on one face: without them (in a structure they are inside dimples);</li>
 * <li>the joints' own square plate ({@code SinglePlate}): a plain tile, since its pocket faces another plate and is never seen;</li>
 * <li>anything else as its generator makes it.</li>
 * </ul>
 * The outer faces of bars, braces and plates stay where they are, so a click lands on the same face as on the exact part.
 */
final class DisplayShapes
{
	/** Segments a circle: too few for a part to be checked or printed (32 and 128), enough to see that a hole is round. */
	static final int RESOLUTION = 8;
	/** Segments of the holes in bars and braces, the most seen of all. */
	private static final int HOLE_RESOLUTION = 12;

	private static final Pattern CONVEX = Pattern.compile("(Cube|CrossBrick)\\d+x\\d+x\\d+");
	private static final double HOLE_DIAMETER = 11, CELL = 16, HALF_BAR = 12; // mm at scale 1
	private static final double FAR = 10_000;

	private final JavaCSG csg;
	private final double scale;
	private final JointRecipes recipes;
	private final PartCatalogue catalogue;

	DisplayShapes(JavaCSG csg, double scale)
	{
		this.csg = csg;
		this.scale = scale;
		this.recipes = new JointRecipes(csg, scale, RESOLUTION);
		this.catalogue = new PartCatalogue(csg, scale, RESOLUTION);
	}

	/**
	 * {@code s}'s parts in the order of {@link Structure#parts}, those its joints and plates add made coarse; its placed
	 * parts are the structure's own, so ask {@link #of} for their shape.
	 */
	List<PlacedPart> coarseParts(Structure s)
	{
		return s.parts(recipes);
	}

	/** The shape to draw for a part: {@code coarse} is it from {@link #coarseParts}. */
	Geometry3D of(MadePart coarse)
	{
		MadePart part = PartCatalogue.knows(coarse.name()) ? catalogue.part(coarse.name()) : coarse;
		// Measured only to have the part worked out now. Manifold works a shape out when first asked, and one cut from a part not
		// yet worked out gets other triangles (of the same solid) when the garbage collector has freed the part by then.
		ShapeCheck.boundingBox(part.shape());
		if (CONVEX.matcher(part.name()).matches())
		{
			return withPlainHoles(part);
		}
		if (part.points().stream().anyMatch(p -> p.kind() == Kind.CLICKER_TIP))
		{
			return clicker(part);
		}
		if (part.name().equals("SinglePlate"))
		{
			return csg.hull3D(withoutBalls(part));
		}
		return withoutBalls(part);
	}

	/** The part's hull with a plain hole at each hole's opening: right through when another opens opposite it, else to the middle of the first cell. */
	private Geometry3D withPlainHoles(MadePart part)
	{
		List<Geometry3D> holes = new ArrayList<>();
		List<ConnectionPoint> openings = part.points().stream().filter(p -> p.kind() == Kind.HOLE).toList();
		for (ConnectionPoint p : openings)
		{
			double through = openings.stream().filter(q -> q.direction() == p.direction().opposite())
					.mapToDouble(q -> depthTo(p, q)).filter(d -> d > 0).max().orElse(0);
			if (through > 0 && (p.direction() == Direction.X_MINUS || p.direction() == Direction.Y_MINUS || p.direction() == Direction.Z_MINUS))
			{
				continue; // the opening at its other end cuts it
			}
			double depth = through > 0 ? through : HALF_BAR * scale;
			double over = CELL * scale; // past the face, so the cut is clean
			Direction d = p.direction();
			Geometry3D hole = along(d, csg.cylinder3D(HOLE_DIAMETER * scale, depth + over + (through > 0 ? over : 0), HOLE_RESOLUTION, false));
			double start = -depth - (through > 0 ? over : 0); // from the opening, along its outward direction
			holes.add(csg.translate3D(p.x() + start * d.x, p.y() + start * d.y, p.z() + start * d.z).transform(hole));
		}
		return csg.difference3D(csg.hull3D(part.shape()), holes);
	}

	/** How far {@code q} lies straight in from the opening {@code p}; negative when it is not on p's axis, or not inward. */
	private static double depthTo(ConnectionPoint p, ConnectionPoint q)
	{
		double dx = p.x() - q.x(), dy = p.y() - q.y(), dz = p.z() - q.z();
		double depth = dx * p.direction().x + dy * p.direction().y + dz * p.direction().z;
		double off = Math.sqrt(Math.max(0, dx * dx + dy * dy + dz * dz - depth * depth));
		return off < 1e-3 ? depth : -1;
	}

	private Geometry3D clicker(MadePart part)
	{
		List<Geometry3D> pieces = new ArrayList<>();
		List<Geometry3D> tips = new ArrayList<>();
		for (ConnectionPoint p : part.points())
		{
			if (p.kind() == Kind.CLICKER_TIP)
			{
				Geometry3D beyond = beyond(p);
				tips.add(beyond);
				pieces.add(csg.hull3D(csg.intersection3D(part.shape(), beyond)));
			}
		}
		pieces.add(csg.hull3D(csg.difference3D(part.shape(), tips)));
		return csg.union3D(pieces);
	}

	private Geometry3D withoutBalls(MadePart part)
	{
		List<ConnectionPoint> balls = part.points().stream().filter(p -> p.kind() == Kind.BALL).toList();
		Set<Direction> ways = new HashSet<>();
		Set<Long> planes = new HashSet<>();
		for (ConnectionPoint p : balls)
		{
			ways.add(p.direction());
			planes.add(Math.round(1000 * (p.x() * p.direction().x + p.y() * p.direction().y + p.z() * p.direction().z)));
		}
		if (ways.size() != 1 || planes.size() != 1)
		{
			return part.shape(); // none, or on two faces (a bent plate), where cutting along one would cut the other's side off
		}
		return csg.difference3D(part.shape(), beyond(balls.get(0)));
	}

	/** Everything past the plane through {@code p}, the way it faces. */
	private Geometry3D beyond(ConnectionPoint p)
	{
		return csg.translate3D(p.x(), p.y(), p.z()).transform(along(p.direction(), csg.box3D(FAR, FAR, FAR, false)));
	}

	/** {@code g}, made standing on z = 0 along +z, turned to stand along {@code d}. */
	private Geometry3D along(Direction d, Geometry3D g)
	{
		return switch (d)
		{
			case Z_PLUS -> g;
			case Z_MINUS -> csg.rotate3DX(csg.degrees(180)).transform(g);
			case X_PLUS -> csg.rotate3DY(csg.degrees(90)).transform(g);
			case X_MINUS -> csg.rotate3DY(csg.degrees(-90)).transform(g);
			case Y_PLUS -> csg.rotate3DX(csg.degrees(-90)).transform(g);
			case Y_MINUS -> csg.rotate3DX(csg.degrees(90)).transform(g);
		};
	}
}
