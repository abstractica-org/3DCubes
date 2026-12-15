package org.abstractica.smartcubes.structure;

import org.abstractica.smartcubes.base.connection.Direction;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * A flush flat stiffening plate lying over several joints (decision 2026-12-15, "list every possible plate, then choose
 * the best set as a whole"): its tiles lie on cells' faces that all look {@code facing}, in one plane, two cells (8
 * quarter cells) apart. Made by {@code SimplePlates.plate(filled, holes)}: a 24 mm square at each tile and at each cell
 * between two neighbouring tiles, a cross pocket at every tile, a ball at every corner of a filled cell. It ends flush
 * with its last tiles: no 4 mm extra.
 * <p>
 * The shapes, each arm one tile: {@link Shape#TWO} (2 tiles in a line), {@link Shape#THREE} (3 in a line), {@link Shape#L}
 * (a centre and two arms at a right angle), {@link Shape#T} (a centre and three arms), {@link Shape#X} (a centre and four).
 * As made ({@link Shape#outline}) the plate lies with its balls up (+z), on the cells (x, y) of the outline, cell (x, y)'s
 * square from 16 · (x, y) to 16 · (x, y) + 24 mm; it is turned so that +z looks into the parts ({@code facing}'s opposite)
 * and each made tile's pocket lands a quarter cell out from its face. A tile on a joint's face stands in for that joint's
 * own plate, as a {@link Stiffener}'s cross tile does.
 *
 * @param tiles the parts and faces under the tiles, sorted by position
 */
public record FlatPlate(Direction facing, List<Stiffener.Tile> tiles)
{
	/** The shapes, each with its catalogue name, the tiles as made (cells), and a weight for the chooser (larger is stiffer). */
	public enum Shape
	{
		TWO("FlatPlate2", 1, new int[][] {{0, 0}, {2, 0}}),
		THREE("FlatPlate3", 2, new int[][] {{0, 0}, {2, 0}, {4, 0}}),
		L("FlatPlateL", 3, new int[][] {{0, 0}, {2, 0}, {0, 2}}),
		T("FlatPlateT", 4, new int[][] {{0, 0}, {2, 0}, {4, 0}, {2, 2}}),
		X("FlatPlateX", 5, new int[][] {{2, 0}, {0, 2}, {2, 2}, {4, 2}, {2, 4}});

		public final String partName;
		public final int weight;
		private final int[][] tiles;

		Shape(String partName, int weight, int[][] tiles)
		{
			this.partName = partName;
			this.weight = weight;
			this.tiles = tiles;
		}

		/** The tiles' cells as made. */
		public List<int[]> tileCells()
		{
			return List.of(tiles);
		}

		/** The filled cells as made: the tiles and the cell between each two neighbouring tiles. */
		public List<int[]> outline()
		{
			List<int[]> all = new ArrayList<>(List.of(tiles));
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
			}
			return all;
		}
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
		if (placing(facing, tiles) == null)
		{
			throw new IllegalArgumentException("No flat plate has its tiles at " + tiles);
		}
	}

	/** How the plate is made and placed: its shape, its turn, and where its as-made origin goes (quarter cells). */
	public record Placing(Shape shape, Rotation rotation, Vec3i offset)
	{
	}

	/** The as-made pocket of a tile on cell (x, y), in quarter cells: (16x + 12, 16y + 12, 0) mm. */
	private static Vec3i madePocket(int[] cell)
	{
		return new Vec3i(4 * cell[0] + 3, 4 * cell[1] + 3, 0);
	}

	/** The shape, turn and offset that put a made plate's pockets a quarter out from every tile's face; null if none does. */
	private static Placing placing(Direction facing, List<Stiffener.Tile> tiles)
	{
		Set<Vec3i> want = new HashSet<>();
		for (Stiffener.Tile t : tiles)
		{
			want.add(t.face().pocket());
		}
		for (Shape shape : Shape.values())
		{
			if (shape.tiles.length != tiles.size())
			{
				continue;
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
					Vec3i offset = anchor.face().pocket().minus(r.apply(madePocket(shape.tiles[0])));
					Set<Vec3i> got = new HashSet<>();
					for (int[] c : shape.tiles)
					{
						got.add(r.apply(madePocket(c)).plus(offset));
					}
					if (got.equals(want))
					{
						return new Placing(shape, r, offset);
					}
				}
			}
		}
		return null;
	}

	public Placing placing()
	{
		return placing(facing, tiles);
	}

	public Shape shape()
	{
		return placing().shape();
	}

	/**
	 * The faces under the plate's filled cells, in quarter cells (each cell's face position, as {@link Stiffener.Face#at}):
	 * the tiles' and, between each two neighbouring tiles, the face of the cell halfway.
	 */
	public List<Stiffener.Face> outlineFaces()
	{
		Placing p = placing();
		List<Stiffener.Face> faces = new ArrayList<>();
		for (int[] c : p.shape().outline())
		{
			Vec3i pocket = p.rotation().apply(madePocket(c)).plus(p.offset());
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
