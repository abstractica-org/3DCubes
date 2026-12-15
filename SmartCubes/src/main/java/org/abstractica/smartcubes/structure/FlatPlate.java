package org.abstractica.smartcubes.structure;

import org.abstractica.smartcubes.base.connection.Direction;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * A flat stiffening plate lying over several joints (decision 2026-12-15, "list every possible plate, then choose the best
 * set as a whole"): its tiles lie on cells' faces that all look {@code facing}, in one plane, two cells (8 quarter cells)
 * apart. Each tile is a cross pocket and four balls; a ball at every corner of a filled cell.
 * <p>
 * The shapes ({@link Shape}), each arm one tile. Printed ones (Tog's ruling of 2026-12-15, "teach the chooser your printed
 * plates and let it prefer them"), each made by its printed generator in {@code PlatesOld}: {@link Shape#TWO}
 * ({@code LongPlate2}, 2 tiles in a line, flush), {@link Shape#SQUARE} ({@code SquarePlate}, 2 by 2 tiles, all 3 by 3 cells
 * filled, flush), {@link Shape#LONG_EL} ({@code LongPlate2_el}, 2 tiles and 4 mm past each end tile) and
 * {@link Shape#SIDE_CORNER} ({@code SideCornerPlate2x2}, an L, 4 mm past each arm's end). New ones, made by
 * {@code SimplePlates.plate(filled, holes)}, flush: {@link Shape#THREE} (3 in a line), {@link Shape#L} (a centre and two
 * arms at a right angle), {@link Shape#T} (a centre and three arms), {@link Shape#X} (a centre and four).
 * <p>
 * As made the plate lies with its balls up (+z), each made tile's pocket at {@link Shape#madePocket} with its point at
 * z = 0; it is turned so that +z looks into the parts ({@code facing}'s opposite) and each made tile's pocket lands a
 * quarter cell out from its face. A tile on a joint's face stands in for that joint's own plate, as a {@link Stiffener}'s
 * cross tile does. Two shapes can have the same tiles (TWO and LONG_EL, L and SIDE_CORNER), so the plate says its shape.
 *
 * @param tiles the parts and faces under the tiles, sorted by position
 */
public record FlatPlate(Shape shape, Direction facing, List<Stiffener.Tile> tiles)
{
	/**
	 * The shapes: the catalogue name, whether it is a plate Tog has printed, a weight for the chooser (larger is stiffer), the
	 * tiles as made (cells), the 4 mm extra edges as made (the cell each lies over: the next cell past an end tile), and where
	 * the first tile's pocket is as made (quarter cells; a cell (x, y) tile's pocket is 4 · (x, y) on from it).
	 */
	public enum Shape
	{
		TWO("LongPlate2", true, 1, new int[][] {{0, 0}, {2, 0}}, new int[][] {}, 3, 3),
		THREE("FlatPlate3", false, 2, new int[][] {{0, 0}, {2, 0}, {4, 0}}, new int[][] {}, 3, 3),
		L("FlatPlateL", false, 3, new int[][] {{0, 0}, {2, 0}, {0, 2}}, new int[][] {}, 3, 3),
		T("FlatPlateT", false, 4, new int[][] {{0, 0}, {2, 0}, {4, 0}, {2, 2}}, new int[][] {}, 3, 3),
		X("FlatPlateX", false, 5, new int[][] {{2, 0}, {0, 2}, {2, 2}, {4, 2}, {2, 4}}, new int[][] {}, 3, 3),
		/** {@code PlatesOld.squarePlatePart()}: 56 by 56 mm from the origin, pockets at 12 and 44 mm. */
		SQUARE("SquarePlate", true, 4, new int[][] {{0, 0}, {2, 0}, {0, 2}, {2, 2}}, new int[][] {}, 3, 3),
		/** {@code PlatesOld.longPlatePart(2, true)}: 64 mm along x from the origin, pockets at 16 and 48 mm. */
		LONG_EL("LongPlate2_el", true, 2, new int[][] {{0, 0}, {2, 0}}, new int[][] {{-1, 0}, {3, 0}}, 4, 3),
		/** {@code PlatesOld.sidePlatePart(0, 1, 0, 1)}: the corner tile centred on the origin, arms along +x and +y. */
		SIDE_CORNER("SideCornerPlate2x2", true, 3, new int[][] {{0, 0}, {2, 0}, {0, 2}}, new int[][] {{3, 0}, {0, 3}}, 0, 0);

		public final String partName;
		public final boolean printed;
		public final int weight;
		private final int[][] tiles;
		private final int[][] extraEdges;
		private final int pocketX, pocketY;

		Shape(String partName, boolean printed, int weight, int[][] tiles, int[][] extraEdges, int pocketX, int pocketY)
		{
			this.partName = partName;
			this.printed = printed;
			this.weight = weight;
			this.tiles = tiles;
			this.extraEdges = extraEdges;
			this.pocketX = pocketX;
			this.pocketY = pocketY;
		}

		/** The tiles' cells as made. */
		public List<int[]> tileCells()
		{
			return List.of(tiles);
		}

		/** The cells as made that the 4 mm extra edges lie over, one past each end tile; none for a flush plate. */
		public List<int[]> extraEdgeCells()
		{
			return List.of(extraEdges);
		}

		/** The as-made pocket of a tile on cell (x, y), in quarter cells. */
		public Vec3i madePocket(int[] cell)
		{
			return new Vec3i(4 * cell[0] + pocketX, 4 * cell[1] + pocketY, 0);
		}

		/**
		 * The filled cells as made: the tiles, the cell between each two neighbouring tiles, and the cell amid any four tiles
		 * in a square (the square plate's centre).
		 */
		public List<int[]> outline()
		{
			List<int[]> all = new ArrayList<>(List.of(tiles));
			Set<List<Integer>> tileSet = new HashSet<>();
			for (int[] t : tiles)
			{
				tileSet.add(List.of(t[0], t[1]));
			}
			for (int i = 0; i < tiles.length; i++)
			{
				for (int k = i + 1; k < tiles.length; k++)
				{
					int dx = tiles[k][0] - tiles[i][0], dy = tiles[k][1] - tiles[i][1];
					if (Math.abs(dx) + Math.abs(dy) == 2 && (dx == 0 || dy == 0))
					{
						all.add(new int[] {tiles[i][0] + dx / 2, tiles[i][1] + dy / 2});
					}
				}
				int x = tiles[i][0], y = tiles[i][1];
				if (tileSet.contains(List.of(x + 2, y)) && tileSet.contains(List.of(x, y + 2)) && tileSet.contains(List.of(x + 2, y + 2)))
				{
					all.add(new int[] {x + 1, y + 1});
				}
			}
			return all;
		}
	}

	/** The first shape, in the order listed, whose tiles lie at {@code tiles}: the flush one where a printed one has the same tiles. */
	public FlatPlate(Direction facing, List<Stiffener.Tile> tiles)
	{
		this(firstShape(facing, tiles), facing, tiles);
	}

	private static Shape firstShape(Direction facing, List<Stiffener.Tile> tiles)
	{
		for (Shape shape : Shape.values())
		{
			if (placing(shape, facing, tiles) != null)
			{
				return shape;
			}
		}
		throw new IllegalArgumentException("No flat plate has its tiles at " + tiles);
	}

	public FlatPlate
	{
		List<Stiffener.Tile> sorted = new ArrayList<>(tiles);
		sorted.sort(Comparator.comparing((Stiffener.Tile t) -> t.face().at().x()).thenComparing(t -> t.face().at().y())
				.thenComparing(t -> t.face().at().z()));
		tiles = List.copyOf(sorted);
		for (Stiffener.Tile t : tiles)
		{
			if (t.face().facing() != facing)
			{
				throw new IllegalArgumentException("A flat plate facing " + facing + " has a tile facing " + t.face().facing());
			}
		}
		if (new HashSet<>(tiles.stream().map(Stiffener.Tile::face).toList()).size() != tiles.size())
		{
			throw new IllegalArgumentException("Two tiles on one face: " + tiles);
		}
		if (placing(shape, facing, tiles) == null)
		{
			throw new IllegalArgumentException("No " + shape + " has its tiles at " + tiles);
		}
	}

	/** How the plate is made and placed: its shape, its turn, and where its as-made origin goes (quarter cells). */
	public record Placing(Shape shape, Rotation rotation, Vec3i offset)
	{
	}

	/** The turn and offset that put the shape's made pockets a quarter out from every tile's face; null if none does. */
	private static Placing placing(Shape shape, Direction facing, List<Stiffener.Tile> tiles)
	{
		if (shape.tiles.length != tiles.size())
		{
			return null;
		}
		Set<Vec3i> want = new HashSet<>();
		for (Stiffener.Tile t : tiles)
		{
			want.add(t.face().pocket());
		}
		for (Rotation r : Rotation.all())
		{
			if (r.apply(Direction.Z_PLUS) != facing.opposite())
			{
				continue;
			}
			// the first made tile on each of the tiles in turn
			for (Stiffener.Tile anchor : tiles)
			{
				Vec3i offset = anchor.face().pocket().minus(r.apply(shape.madePocket(shape.tiles[0])));
				Set<Vec3i> got = new HashSet<>();
				for (int[] c : shape.tiles)
				{
					got.add(r.apply(shape.madePocket(c)).plus(offset));
				}
				if (got.equals(want))
				{
					return new Placing(shape, r, offset);
				}
			}
		}
		return null;
	}

	public Placing placing()
	{
		return placing(shape, facing, tiles);
	}

	/**
	 * The faces under the plate's filled cells, in quarter cells (each cell's face position, as {@link Stiffener.Face#at}):
	 * the tiles' and, between each two neighbouring tiles, the face of the cell halfway.
	 */
	public List<Stiffener.Face> outlineFaces()
	{
		return facesOver(shape.outline());
	}

	/** The faces the 4 mm extra edges lie over (as {@link #outlineFaces}): one cell past each end tile; none for a flush plate. */
	public List<Stiffener.Face> extraEdgeFaces()
	{
		return facesOver(shape.extraEdgeCells());
	}

	private List<Stiffener.Face> facesOver(List<int[]> cells)
	{
		Placing p = placing();
		List<Stiffener.Face> faces = new ArrayList<>();
		for (int[] c : cells)
		{
			Vec3i pocket = p.rotation().apply(shape.madePocket(c)).plus(p.offset());
			faces.add(new Stiffener.Face(pocket.minus(Vec3i.of(facing)), facing));
		}
		return faces;
	}

	/** The two tiles of each neighbouring pair (two cells apart in a line), as indices into {@link #tiles}. */
	public List<int[]> neighbours()
	{
		List<int[]> pairs = new ArrayList<>();
		for (int i = 0; i < tiles.size(); i++)
		{
			for (int k = i + 1; k < tiles.size(); k++)
			{
				Vec3i d = tiles.get(k).face().at().minus(tiles.get(i).face().at());
				if (Math.abs(d.x()) + Math.abs(d.y()) + Math.abs(d.z()) == 8 && (d.x() == 0 ? 1 : 0) + (d.y() == 0 ? 1 : 0) + (d.z() == 0 ? 1 : 0) == 2)
				{
					pairs.add(new int[] {i, k});
				}
			}
		}
		return pairs;
	}

	@Override
	public String toString()
	{
		return shape() + " facing " + facing + " at " + tiles.stream().map(t -> t.part() + " " + t.face().at()).toList();
	}
}
