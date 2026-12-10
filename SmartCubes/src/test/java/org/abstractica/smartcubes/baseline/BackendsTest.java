package org.abstractica.smartcubes.baseline;

import org.abstractica.javacsg.JavaCSG;
import org.abstractica.javacsg.JavaCSGFactory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The shape check of {@link Backends}: the volume of (A−B)∪(B−A) between two STLs, on boxes whose
 * answer is known by hand. A 10 mm cube moved 1 mm along x leaves a 1×10×10 slab on each side.
 */
class BackendsTest
{
	private static final Path OUT = Path.of("target/test-parts/backends");

	@Test
	@Timeout(value = 60, unit = TimeUnit.SECONDS)
	void shapeDifference_sameBox_isZero_movedBox_isTwoSlabs() throws Exception
	{
		JavaCSG csg = JavaCSGFactory.createManifold();
		Files.createDirectories(OUT);
		Path a = OUT.resolve("a.stl"), b = OUT.resolve("b.stl"), tmp = Files.createDirectories(OUT.resolve("tmp"));
		csg.saveSTL(a.toString(), csg.box3D(10, 10, 10, false));
		csg.saveSTL(b.toString(), csg.translate3DX(1).transform(csg.box3D(10, 10, 10, false)));
		assertEquals(0.0, Backends.shapeDifference(csg, a, a, tmp), 1e-6);
		assertEquals(200.0, Backends.shapeDifference(csg, a, b, tmp), 1e-3);
	}
}
