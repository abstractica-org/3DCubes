package org.abstractica.smartcubes.structure;

import org.abstractica.smartcubes.base.connection.Direction;
import org.abstractica.smartcubes.base.connection.Kind;

import java.util.ArrayList;
import java.util.List;

/**
 * A stiffening plate round a joint (PLAN.md, "The model behind phases 7–9", layer 3: "plates around the joint (corner
 * and side plates) stiffen and strengthen it where the layout allows"): one of the joint's choices, so it is
 * described from the joint. Each is a catalogue plate made of 24 · scale mm tiles; a tile lies on one cell's face of one
 * of the joint's two parts, its four balls in the dimples round that face's hole, and a base clicker through its pocket
 * into the hole.
 * <p>
 * The tiles are two cells apart, as two joined parts are. With n the joint's direction out of the part the corner is on
 * ({@code toward} on a, its opposite on b), c that part's cell on the joint's axis, o the other part's cell:
 * <ul>
 * <li>{@link Shape#LONG} ({@code LongPlate2}): flat across the joint on the two parts' {@code side} faces: c and o.</li>
 * <li>{@link Shape#SIDE_CORNER} ({@code SideCornerPlate2x2}): the same and one tile more, on the corner's part at
 * c + 2 · along: an L in one plane.</li>
 * <li>{@link Shape#INSIDE_CORNER} ({@code InsideCornerPlate1x1}): in the angle between the parts: on the corner's
 * part at c + 2 · along, facing n (beside the joint), and on o, facing {@code along}. Its place in Tog's third assembly
 * ({@code ThreeAssembliesTest} case 3).</li>
 * <li>{@link Shape#OUTSIDE_CORNER} ({@code OutsideCornerPlate2x2}): round the outside, where the two parts are flush:
 * on the corner's part at c and c + 2 · along, facing -n, and on c and o, facing -along.</li>
 * </ul>
 *
 * @param cornerOnB whether the corner is on the joint's b; false for a {@code LONG} plate, which has none
 * @param along     the way from the joint along the part the corner is on, across the joint's axis; null for {@code LONG}
 * @param side      the way the flat plate's faces look, across the joint's axis and {@code along}; null for the bent corners
 */
public record Stiffener(Shape shape, boolean cornerOnB, Direction along, Direction side)
{
	/** The plates, and the pocket each of their tiles has. */
	public enum Shape
	{
		LONG("long plate", Kind.CROSS_POCKET), SIDE_CORNER("side corner", Kind.CROSS_POCKET),
		INSIDE_CORNER("inside corner", Kind.ROUND_POCKET), OUTSIDE_CORNER("outside corner", Kind.ROUND_POCKET);

		public final String label;
		public final Kind pocket;

		Shape(String label, Kind pocket)
		{
			this.label = label;
			this.pocket = pocket;
		}
	}

	/** A part's cell face: {@code at}, the middle of the face in quarter cells, and the way it looks out of the part. */
	public record Face(Vec3i at, Direction facing)
	{
		/** The face of the cell centred on {@code centre} (quarter cells) that looks {@code facing}. */
		public static Face of(Vec3i centre, Direction facing)
		{
			return new Face(centre.plus(Vec3i.of(facing).times(3)), facing);
		}

		/** Where a plate lying on the face has its pocket: a quarter cell out. */
		public Vec3i pocket()
		{
			return at.plus(Vec3i.of(facing));
		}
	}

	/** One tile of a plate: the part it lies on and the face it covers. */
	public record Tile(String part, Face face)
	{
	}

	public Stiffener
	{
		boolean bent = shape == Shape.INSIDE_CORNER || shape == Shape.OUTSIDE_CORNER;
		if ((along == null) != (shape == Shape.LONG) || (side == null) != bent || (shape == Shape.LONG && cornerOnB))
		{
			throw new IllegalArgumentException("A " + shape.label + " is not described by corner on " + (cornerOnB ? "b" : "a")
					+ ", along " + along + ", side " + side);
		}
	}

	public static Stiffener longPlate(Direction side)
	{
		return new Stiffener(Shape.LONG, false, null, side);
	}

	public static Stiffener sideCorner(boolean cornerOnB, Direction along, Direction side)
	{
		return new Stiffener(Shape.SIDE_CORNER, cornerOnB, along, side);
	}

	public static Stiffener insideCorner(boolean cornerOnB, Direction along)
	{
		return new Stiffener(Shape.INSIDE_CORNER, cornerOnB, along, null);
	}

	public static Stiffener outsideCorner(boolean cornerOnB, Direction along)
	{
		return new Stiffener(Shape.OUTSIDE_CORNER, cornerOnB, along, null);
	}

	/** Every stiffening plate there is for a joint along {@code toward}, whether or not the parts leave room for it. */
	public static List<Stiffener> around(Direction toward)
	{
		List<Stiffener> all = new ArrayList<>();
		for (Direction d : Direction.values())
		{
			if (!across(d, toward))
			{
				continue;
			}
			all.add(longPlate(d));
			for (boolean onB : new boolean[] {false, true})
			{
				all.add(insideCorner(onB, d));
				all.add(outsideCorner(onB, d));
				for (Direction side : Direction.values())
				{
					if (across(side, toward) && across(side, d))
					{
						all.add(sideCorner(onB, d, side));
					}
				}
			}
		}
		return all;
	}

	/** Whether the plate's directions are across the joint's axis and each other, as they must be. */
	public boolean suits(Direction toward)
	{
		return (along == null || across(along, toward)) && (side == null || across(side, toward))
				&& (along == null || side == null || across(along, side));
	}

	private static boolean across(Direction d, Direction e)
	{
		return d != e && d != e.opposite();
	}

	/** The joint's direction out of the part the corner is on. */
	private Direction out(Joint j)
	{
		return cornerOnB ? j.toward().opposite() : j.toward();
	}

	/** The centre, in quarter cells, of the cell on the joint's axis of the part the corner is on. */
	private Vec3i corner(Joint j)
	{
		return cornerOnB ? j.centre().plus(Vec3i.of(j.toward()).times(8)) : j.centre();
	}

	/** The faces the plate covers round {@code j}, the first one the tile {@link #offset} starts from. */
	public List<Tile> tiles(Joint j)
	{
		String host = cornerOnB ? j.b() : j.a(), other = cornerOnB ? j.a() : j.b();
		Direction n = out(j);
		Vec3i c = corner(j), o = c.plus(Vec3i.of(n).times(8));
		Vec3i next = along == null ? null : c.plus(Vec3i.of(along).times(8));
		return switch (shape)
		{
			case LONG -> List.of(new Tile(host, Face.of(c, side)), new Tile(other, Face.of(o, side)));
			case SIDE_CORNER -> List.of(new Tile(host, Face.of(c, side)), new Tile(other, Face.of(o, side)),
					new Tile(host, Face.of(next, side)));
			case INSIDE_CORNER -> List.of(new Tile(host, Face.of(next, n)), new Tile(other, Face.of(o, along)));
			case OUTSIDE_CORNER -> List.of(new Tile(host, Face.of(c, n.opposite())), new Tile(host, Face.of(next, n.opposite())),
					new Tile(host, Face.of(c, along.opposite())), new Tile(other, Face.of(o, along.opposite())));
		};
	}

	/**
	 * The plate's turn. As made ({@code PlatesOld}) the flat plates lie with their balls up (+z), the long one along +x,
	 * the L's arms along +x and +y; the bent ones stand along z with their walls along +x and +y, the inside corner's balls
	 * facing -x and -y, the outside one's +x and +y.
	 */
	public Rotation rotation(Joint j)
	{
		Direction n = out(j);
		return switch (shape)
		{
			case LONG -> turning(Direction.X_PLUS, n, Direction.Z_PLUS, side.opposite());
			case SIDE_CORNER ->
			{
				// the L is its own mirror image, so one of the two ways to lay its arms needs no mirror
				Rotation r = turning(Direction.X_PLUS, n, Direction.Y_PLUS, along);
				yield r.apply(Direction.Z_PLUS) == side.opposite() ? r : turning(Direction.X_PLUS, along, Direction.Y_PLUS, n);
			}
			case INSIDE_CORNER, OUTSIDE_CORNER -> turning(Direction.X_PLUS, along, Direction.Y_PLUS, n);
		};
	}

	/** Where the plate sits, in quarter cells: its first tile's ball plane, as made, on the first face of {@link #tiles}. */
	public Vec3i offset(Joint j)
	{
		Vec3i asMade = switch (shape)
		{
			case LONG -> new Vec3i(3, 3, 1);
			case SIDE_CORNER -> new Vec3i(0, 0, 1);
			case INSIDE_CORNER -> new Vec3i(5, 0, 3);
			case OUTSIDE_CORNER -> new Vec3i(3, 0, 3);
		};
		return tiles(j).get(0).face().at().minus(rotation(j).apply(asMade));
	}

	/** The one rotation that turns {@code d} to {@code dTo} and {@code e} to {@code eTo}. */
	private static Rotation turning(Direction d, Direction dTo, Direction e, Direction eTo)
	{
		for (Rotation r : Rotation.all())
		{
			if (r.apply(d) == dTo && r.apply(e) == eTo)
			{
				return r;
			}
		}
		throw new IllegalArgumentException("No rotation turns " + d + " to " + dTo + " and " + e + " to " + eTo);
	}
}
