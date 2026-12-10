package org.abstractica.smartcubes.baseline;

import org.abstractica.smartcubes.Generate;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * SmartCubes builds and tests with no OpenSCAD installed (PLAN.md, phase 6, "Done"). Points
 * {@code OPENSCAD} at a file that does not exist, so any call to OpenSCAD fails, then makes a part
 * the way the other tests do ({@link Generate#make(Generate.Part, Path)}, the Manifold backend).
 * The second test is the proof that this check can fail: the same part through the OpenSCAD
 * backend does fail.
 */
class NoOpenSCADTest
{
	private static final Path OUT = Path.of("target/test-parts/no-openscad");
	private static String saved;

	@BeforeAll
	static void hideOpenSCAD()
	{
		saved = System.getProperty("OPENSCAD");
		System.setProperty("OPENSCAD", "/nonexistent/openscad");
	}

	@AfterAll
	static void restore()
	{
		if (saved == null)
		{
			System.clearProperty("OPENSCAD");
		}
		else
		{
			System.setProperty("OPENSCAD", saved);
		}
	}

	private static Generate.Part clicker()
	{
		return Generate.parts().stream().filter(p -> p.path().equals("Clickers/BaseClicker.stl")).findFirst().orElseThrow();
	}

	@Test
	@Timeout(value = 60, unit = TimeUnit.SECONDS)
	void make_withoutOpenSCAD_writesThePart() throws Exception
	{
		Path out = OUT.resolve("manifold.stl");
		Generate.make(clicker(), out);
		assertTrue(Files.size(out) > 0, "empty STL at " + out);
		assertTrue(Measure.measure(out).closed(), "not a closed mesh: " + out);
	}

	@Test
	@Timeout(value = 60, unit = TimeUnit.SECONDS)
	void makeWithOpenSCADBackend_withoutOpenSCAD_fails()
	{
		Path out = OUT.resolve("openscad.stl");
		assertThrows(Throwable.class, () -> Generate.make(clicker(), out, Generate.Backend.OPENSCAD));
		assertFalse(Files.exists(out), "a file was left at " + out);
	}
}
