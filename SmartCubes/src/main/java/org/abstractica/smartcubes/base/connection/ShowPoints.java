package org.abstractica.smartcubes.base.connection;

import org.abstractica.javacsg.JavaCSG;
import org.abstractica.javacsg.JavaCSGFactory;
import org.abstractica.smartcubes.base.Clickers;
import org.abstractica.smartcubes.base.MadePart;
import org.abstractica.smartcubes.base.bricks.BasicBricks;

import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Writes the parts that declare connection points, as used (not turned for printing), into
 * {@code build/points/<name>.stl} with their points in {@code <name>.tsv}, for
 * {@code tools/pictures/points.py} to draw. Run from {@code SmartCubes/}.
 */
public final class ShowPoints
{
	private ShowPoints()
	{
	}

	public static void main(String[] args) throws Exception
	{
		JavaCSG csg = JavaCSGFactory.createManifold();
		Clickers clickers = new Clickers(csg, 1.0, 64);
		List<MadePart> parts = List.of(new BasicBricks(csg, 1.0, 64).bar(3, 1, 1), clickers.baseClicker(),
				clickers.doubleBaseClicker(1, 1));
		Path dir = Path.of("build/points");
		Files.createDirectories(dir);
		for (MadePart p : parts)
		{
			csg.saveSTL(dir.resolve(p.name() + ".stl").toString(), p.shape());
			try (PrintWriter w = new PrintWriter(Files.newBufferedWriter(dir.resolve(p.name() + ".tsv"), StandardCharsets.UTF_8)))
			{
				w.println("kind\tx\ty\tz\tdirection\tturn");
				for (ConnectionPoint c : p.points())
				{
					w.println(c.kind() + "\t" + c.x() + "\t" + c.y() + "\t" + c.z() + "\t" + c.direction() + "\t" + c.turn());
				}
			}
			System.out.println(dir.resolve(p.name() + ".stl") + ": " + p.points().size() + " points");
		}
	}
}
