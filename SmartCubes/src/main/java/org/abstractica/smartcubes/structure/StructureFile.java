package org.abstractica.smartcubes.structure;

import org.abstractica.javacsg.JavaCSG;
import org.abstractica.smartcubes.base.connection.Direction;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * A structure saved as a file (PLAN.md, phase 8): each part with its placement, each joint with its choices (kind and
 * stiffening plates), and each flat plate over several joints; not the clickers and plates the recipes add, which loading
 * makes again. A joint's quarter turn is not stored: it is in the placements (Tog, 2026-12-13). Plain text, one thing a
 * line, so it can be read and compared:
 * <pre>
 * SmartCubes structure 1
 * scale 1.0
 * part "lower" Cube3x1x1 at 0 0 0 turn X_PLUS Y_PLUS
 * part "upper" Cube3x1x1 at 0 0 2 turn X_PLUS Y_PLUS
 * joint "lower" "upper" at 0 0 0 toward Z_PLUS FIXED
 * stiffener LONG corner a along - side Y_PLUS
 * plate TWO Z_MINUS "lower" 3 3 0 "lower" 11 3 0
 * </pre>
 * <ul>
 * <li>{@code part}: its name in quotes, its catalogue name ({@link PartCatalogue}), its first cell, and its turn as where
 * it sends +x and +y.</li>
 * <li>{@code joint}: a's and b's names, a's cell on the axis, the way from a to b, the kind. Each {@code stiffener} line
 * after it is one of its stiffening plates: shape, the part the corner is on (a or b), {@code along} and {@code side}
 * ({@code -} where the shape has none).</li>
 * <li>{@code plate}: its shape ({@link FlatPlate.Shape}), the way its tiles' faces look, then each tile's part and face
 * (quarter cells). Without the shape (files from before run 25) it is the first shape with those tiles.</li>
 * </ul>
 * Lines that start with {@code #} and empty lines are skipped. Names may not hold a quote or a line break.
 */
public final class StructureFile
{
	/** The first line, with the format's version. */
	public static final String HEADER = "SmartCubes structure 1";

	private StructureFile()
	{
	}

	/** The structure as the file's text. Fails for a part the catalogue cannot make again from its name. */
	public static String text(Structure s)
	{
		StringBuilder sb = new StringBuilder(HEADER).append('\n');
		sb.append("scale ").append(s.scale()).append('\n');
		for (Placement p : s.placements())
		{
			if (!PartCatalogue.knows(p.part().name()))
			{
				throw new IllegalArgumentException("Cannot save " + p.name() + ": " + p.part().name() + " is not in the catalogue");
			}
			sb.append("part ").append(quoted(p.name())).append(' ').append(p.part().name()).append(" at ").append(cell(p.cell()))
					.append(" turn ").append(p.rotation().apply(Direction.X_PLUS).name()).append(" ").append(p.rotation().apply(Direction.Y_PLUS).name()).append('\n');
		}
		for (Joint j : s.joints())
		{
			sb.append("joint ").append(quoted(j.a())).append(' ').append(quoted(j.b())).append(" at ").append(cell(j.cell()))
					.append(" toward ").append(j.toward().name()).append(" ").append(j.kind().name()).append('\n');
			for (Stiffener st : j.stiffeners())
			{
				sb.append("stiffener ").append(st.shape().name()).append(" corner ").append(st.cornerOnB() ? "b" : "a")
						.append(" along ").append(orDash(st.along())).append(" side ").append(orDash(st.side())).append('\n');
			}
		}
		for (FlatPlate p : s.plates())
		{
			sb.append("plate ").append(p.shape().name()).append(' ').append(p.facing().name());
			for (Stiffener.Tile t : p.tiles())
			{
				sb.append(' ').append(quoted(t.part())).append(' ').append(cell(t.face().at()));
			}
			sb.append('\n');
		}
		return sb.toString();
	}

	public static void save(Structure s, Path file) throws IOException
	{
		Files.writeString(file, text(s));
	}

	public static Structure load(Path file, JavaCSG csg, int angularResolution) throws IOException
	{
		return read(Files.readString(file), csg, angularResolution);
	}

	/** The structure the text describes, its parts made by a {@link PartCatalogue} at its scale. Fails at the first line it cannot read, naming it. */
	public static Structure read(String text, JavaCSG csg, int angularResolution)
	{
		String[] lines = text.split("\n", -1);
		Structure s = null;
		PartCatalogue catalogue = null;
		boolean header = false;
		for (int n = 0; n < lines.length; n++)
		{
			String line = lines[n].strip();
			if (line.isEmpty() || line.startsWith("#"))
			{
				continue;
			}
			try
			{
				if (!header)
				{
					if (!line.equals(HEADER))
					{
						throw new IllegalArgumentException("expected \"" + HEADER + "\"");
					}
					header = true;
					continue;
				}
				List<String> w = words(line);
				if (s == null)
				{
					expect(w, 2, "scale");
					double scale = Double.parseDouble(w.get(1));
					s = new Structure(scale);
					catalogue = new PartCatalogue(csg, scale, angularResolution);
					continue;
				}
				switch (w.get(0))
				{
					case "part" ->
					{
						expect(w, 10, "part", null, null, "at", null, null, null, "turn");
						s.place(w.get(1), catalogue.part(w.get(2)), cell(w, 4), rotation(Direction.valueOf(w.get(8)), Direction.valueOf(w.get(9))));
					}
					case "joint" ->
					{
						expect(w, 10, "joint", null, null, "at", null, null, null, "toward");
						s.join(w.get(1), w.get(2), cell(w, 4), Direction.valueOf(w.get(8)), JointKind.valueOf(w.get(9)));
					}
					case "stiffener" ->
					{
						expect(w, 8, "stiffener", null, "corner", null, "along", null, "side");
						if (s.joints().isEmpty())
						{
							throw new IllegalArgumentException("a stiffener before any joint");
						}
						if (!w.get(3).equals("a") && !w.get(3).equals("b"))
						{
							throw new IllegalArgumentException("the corner is on a or b, not " + w.get(3));
						}
						s.stiffen(s.joints().size() - 1, new Stiffener(Stiffener.Shape.valueOf(w.get(1)), w.get(3).equals("b"), direction(w.get(5)),
								direction(w.get(7))));
					}
					case "plate" ->
					{
						boolean named = w.size() > 1 && Arrays.stream(FlatPlate.Shape.values()).anyMatch(sh -> sh.name().equals(w.get(1)));
						int first = named ? 2 : 1;
						if (w.size() < first + 1 || (w.size() - first - 1) % 4 != 0)
						{
							throw new IllegalArgumentException("a plate is its shape, its facing, then a part and three numbers for each tile");
						}
						Direction facing = Direction.valueOf(w.get(first));
						List<Stiffener.Tile> tiles = new ArrayList<>();
						for (int k = first + 1; k < w.size(); k += 4)
						{
							s.placement(w.get(k));
							tiles.add(new Stiffener.Tile(w.get(k), new Stiffener.Face(cell(w, k + 1), facing)));
						}
						s.addPlate(named ? new FlatPlate(FlatPlate.Shape.valueOf(w.get(1)), facing, tiles) : new FlatPlate(facing, tiles));
					}
					default -> throw new IllegalArgumentException("no such line: " + w.get(0));
				}
			}
			catch (RuntimeException e)
			{
				throw new IllegalArgumentException("Line " + (n + 1) + " (" + line + "): " + e.getMessage(), e);
			}
		}
		if (s == null)
		{
			throw new IllegalArgumentException(header ? "No scale line" : "Not a structure: no \"" + HEADER + "\" line");
		}
		return s;
	}

	/** The rotation that sends +x to {@code x} and +y to {@code y}. */
	static Rotation rotation(Direction x, Direction y)
	{
		for (Rotation r : Rotation.all())
		{
			if (r.apply(Direction.X_PLUS) == x && r.apply(Direction.Y_PLUS) == y)
			{
				return r;
			}
		}
		throw new IllegalArgumentException("No turn sends +x to " + x + " and +y to " + y);
	}

	private static String quoted(String name)
	{
		if (name.contains("\"") || name.contains("\n") || name.contains("\r"))
		{
			throw new IllegalArgumentException("A name to save may not hold a quote or a line break: " + name);
		}
		return '"' + name + '"';
	}

	private static String cell(Vec3i v)
	{
		return v.x() + " " + v.y() + " " + v.z();
	}

	private static Vec3i cell(List<String> w, int from)
	{
		return new Vec3i(Integer.parseInt(w.get(from)), Integer.parseInt(w.get(from + 1)), Integer.parseInt(w.get(from + 2)));
	}

	private static String orDash(Direction d)
	{
		return d == null ? "-" : d.name();
	}

	private static Direction direction(String word)
	{
		return word.equals("-") ? null : Direction.valueOf(word);
	}

	/** Checks the number of words and the fixed ones ({@code null} for a word that varies). */
	private static void expect(List<String> w, int count, String... fixed)
	{
		if (w.size() != count)
		{
			throw new IllegalArgumentException("expected " + count + " words, found " + w.size());
		}
		for (int i = 0; i < fixed.length; i++)
		{
			if (fixed[i] != null && !fixed[i].equals(w.get(i)))
			{
				throw new IllegalArgumentException("expected \"" + fixed[i] + "\" as word " + (i + 1) + ", found \"" + w.get(i) + "\"");
			}
		}
	}

	/** The line's words: split at spaces, but a quoted name is one word, without its quotes. */
	private static List<String> words(String line)
	{
		List<String> w = new ArrayList<>();
		int i = 0;
		while (i < line.length())
		{
			char c = line.charAt(i);
			if (c == ' ')
			{
				i++;
			}
			else if (c == '"')
			{
				int end = line.indexOf('"', i + 1);
				if (end < 0)
				{
					throw new IllegalArgumentException("a name without its closing quote");
				}
				w.add(line.substring(i + 1, end));
				i = end + 1;
			}
			else
			{
				int end = line.indexOf(' ', i);
				end = end < 0 ? line.length() : end;
				w.add(line.substring(i, end));
				i = end;
			}
		}
		return w;
	}
}
