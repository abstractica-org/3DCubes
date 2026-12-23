package org.abstractica.smartcubes.structure;

import org.abstractica.javacsg.JavaCSG;
import org.abstractica.javacsg.JavaCSGFactory;
import org.abstractica.smartcubes.base.connection.Direction;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Tog's printer stand as a structure (his description of 2026-12-14, {@code decisions/2026-12-12-what-does-your-printer-stand-look-like.md};
 * the layout cell by cell is in {@code knowledge/structures/printer-stand/}): a cube 408 mm a side, cells 0 to 24 each way
 * (x right, y back, z up; the front, y = 0, is open).
 * <ul>
 * <li>Each of the twelve edges is two bars meeting in the middle, with a joint over cell 12: the uprights are 12 long
 * ({@code Cube12x1x1}, cells 0–11 and 13–24) and run through the corners, the others 10 long (cells 2–11 and 13–22).
 * Which way the 12-long bars run Tog did not say; the uprights are what the model he corrected showed.</li>
 * <li>Five faces (all but the front) have an X of four braces ({@code CrossBrick10x1x1}), from the cells next to the
 * corners to the middle.</li>
 * <li>A foot ({@code PrinterStand}) on each top corner, on four joints, its recess turned inwards.</li>
 * <li>Every two cells of different parts two cells apart, with nothing between, are a fixed joint.</li>
 * </ul>
 * {@link #build} gives it without stiffening plates; {@link #main} lets {@link PlateChooser} choose them (Tog's ruling,
 * 2026-12-15, preferring the plates he has printed) and writes the stand with them to {@code structures/printer-stand.txt}
 * (run from {@code SmartCubes/}; about two minutes). The chooser puts two square plates under each foot, as on Tog's
 * stand: one on the four parts' tops and one on the foot's own faces, each in the place of the four joints' small plates
 * (Tog's ruling of 2026-12-23: such a plate counts as stiffening them), so no joint is bare. How its plates compare with
 * Tog's: {@code knowledge/structures/printer-stand/}.

 */
public final class PrinterStandStructure
{
	/** The side in cells, corner cell to corner cell. */
	public static final int SIDE = 24;

	private static final Direction[] AXES = {Direction.X_PLUS, Direction.Y_PLUS, Direction.Z_PLUS};

	/** The file the stand is saved in, relative to {@code SmartCubes/}. */
	public static final Path FILE = Path.of("structures", "printer-stand.txt");

	private final Structure s = new Structure(1);
	private final PartCatalogue catalogue;
	/** Which part takes each structure cell. */
	private final Map<Vec3i, String> owner = new HashMap<>();

	private PrinterStandStructure(PartCatalogue catalogue)
	{
		this.catalogue = catalogue;
	}

	/** The stand's parts and joints, without stiffening plates; its parts from the catalogue (16 mm grid). */
	public static Structure build(PartCatalogue catalogue)
	{
		PrinterStandStructure b = new PrinterStandStructure(catalogue);
		b.edges();
		b.braces();
		b.feet();
		b.joints();
		return b.s;
	}

	private void place(String name, String part, Vec3i cell, Rotation r, List<Vec3i> cells)
	{
		s.place(name, catalogue.part(part), cell, r);
		for (Vec3i c : cells)
		{
			String before = owner.put(cell.plus(r.apply(c)), name);
			if (before != null)
			{
				throw new IllegalStateException(name + " and " + before + " take one cell");
			}
		}
	}

	private static Direction dir(int axis, boolean plus)
	{
		return plus ? AXES[axis] : AXES[axis].opposite();
	}

	/** The first of the 24 turns that sends +x to {@code x} and +y to {@code y}, or only +x to {@code x} when {@code y} is null. */
	private static Rotation turn(Direction x, Direction y)
	{
		for (Rotation r : Rotation.all())
		{
			if (r.apply(Direction.X_PLUS) == x && (y == null || r.apply(Direction.Y_PLUS) == y))
			{
				return r;
			}
		}
		throw new IllegalArgumentException(x + ", " + y);
	}

	private static List<Vec3i> line(int n, int diagonal)
	{
		List<Vec3i> l = new ArrayList<>();
		for (int i = 0; i < n; i++)
		{
			l.add(new Vec3i(i, diagonal * i, 0));
		}
		return l;
	}

	/** Two bars on each edge, each from its corner end inwards: 12 long along z, 10 long along x and y. */
	private void edges()
	{
		for (int a = 0; a < 3; a++)
		{
			boolean through = a == 2;
			int n = through ? 12 : 10;
			for (int i = 0; i < 2; i++)
			{
				for (int j = 0; j < 2; j++)
				{
					for (int e = 0; e < 2; e++)
					{
						int[] c = new int[3];
						c[(a + 1) % 3] = SIDE * i;
						c[(a + 2) % 3] = SIDE * j;
						c[a] = e == 0 ? (through ? 0 : 2) : (through ? SIDE : SIDE - 2);
						place("bar " + "xyz".charAt(a) + i + j + e, "Cube" + n + "x1x1", new Vec3i(c[0], c[1], c[2]), turn(dir(a, e == 0), null),
								line(n, 0));
					}
				}
			}
		}
	}

	/** An X of four braces in every face but the front, each from a cell next to a corner to the middle. */
	private void braces()
	{
		int[][] faces = {{0, 0}, {0, SIDE}, {1, SIDE}, {2, 0}, {2, SIDE}};
		for (int[] f : faces)
		{
			int a = f[0], u = (a + 1) % 3, w = (a + 2) % 3;
			for (int i = 0; i < 2; i++)
			{
				for (int j = 0; j < 2; j++)
				{
					int[] c = new int[3];
					c[a] = f[1];
					c[u] = i == 0 ? 2 : SIDE - 2;
					c[w] = j == 0 ? 2 : SIDE - 2;
					place("brace " + "xyz".charAt(a) + f[1] + " " + i + j, "CrossBrick10x1x1", new Vec3i(c[0], c[1], c[2]),
							turn(dir(u, i == 0), dir(w, j == 0)), line(10, 1));
				}
			}
		}
	}

	/** A foot on each top corner, on the four cells round it, turned so that its recess points inwards. */
	private void feet()
	{
		int[][] corners = {{0, 0}, {SIDE, 0}, {SIDE, SIDE}, {0, SIDE}};
		List<Vec3i> under = List.of(new Vec3i(0, 0, 0), new Vec3i(2, 0, 0), new Vec3i(0, 2, 0), new Vec3i(2, 2, 0));
		for (int i = 0; i < 4; i++)
		{
			place("foot " + i, "PrinterStand", new Vec3i(corners[i][0], corners[i][1], SIDE + 2), Rotation.about(Direction.Z_PLUS, i), under);
		}
	}

	/** A fixed joint between every two cells of different parts two cells apart along an axis, with no part between. */
	private void joints()
	{
		List<Vec3i> cells = new ArrayList<>(owner.keySet());
		cells.sort(Comparator.comparingInt(Vec3i::x).thenComparingInt(Vec3i::y).thenComparingInt(Vec3i::z));
		for (Vec3i c : cells)
		{
			for (Direction d : AXES)
			{
				String a = owner.get(c), b = owner.get(c.plus(Vec3i.of(d).times(2)));
				if (b != null && !a.equals(b) && !owner.containsKey(c.plus(Vec3i.of(d))))
				{
					s.join(a, b, c, d, JointKind.FIXED);
				}
			}
		}
	}

	/** Builds the stand, chooses its plates, checks it and writes it to {@link #FILE}; refuses to write a stand that fails a check. */
	public static void main(String[] args) throws Exception
	{
		JavaCSG csg = JavaCSGFactory.createManifold();
		Structure stand = build(new PartCatalogue(csg, 1, 32));
		JointRecipes recipes = new JointRecipes(csg, 1, 32);
		PlateChooser.Choice choice = new PlateChooser(stand, recipes).choose();
		choice.applyTo(stand);
		List<String> problems = stand.check(recipes);
		if (!problems.isEmpty())
		{
			throw new IllegalStateException("The stand fails its check: " + problems);
		}
		Files.createDirectories(FILE.getParent());
		StructureFile.save(stand, FILE);
		System.out.println("Wrote " + FILE + ": " + stand.placements().size() + " parts, " + stand.joints().size() + " joints, "
				+ choice.chosen().size() + " plates chosen, " + choice.bare().size() + " joints bare");
		System.out.print(PartsList.of(stand, recipes).text());
	}
}
