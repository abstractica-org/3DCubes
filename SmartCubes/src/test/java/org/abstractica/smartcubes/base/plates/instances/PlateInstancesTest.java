package org.abstractica.smartcubes.base.plates.instances;

import org.abstractica.smartcubes.Generate;
import org.abstractica.smartcubes.base.Part;
import org.abstractica.smartcubes.baseline.Measure;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.nio.file.Path;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Each fixed-size plate in {@code plates/instances/} is as many grid cells as its name says (PLAN.md, phase 3:
 * {@code Plate8x1} used to build a 2×1 plate). None of them has a committed STL, so the check is the grid itself:
 * a plate of n×m cells is {@code Plate1x1}'s width plus 16 mm per extra cell along each side, and the same thickness.
 * Made with the Manifold backend, like the pin tests: nothing needs to be installed.
 */
class PlateInstancesTest
{
	private static final Path OUT = Path.of("target/test-parts/plate-instances");
	private static final int RESOLUTION = 32;
	private static final double GRID = 16;
	private static final double TOL_MM = 0.01;
	private static final Pattern SIZE = Pattern.compile("Plate(\\d+)x(\\d+)(_.*)?");
	private static Measure.Stats one;

	@BeforeAll
	static void setUp() throws Exception
	{
		one = make(new Plate1x1());
	}

	static Stream<Named<Part>> plates()
	{
		return Stream.<Part>of(new Plate1x1(), new Plate2x1(), new Plate3x1(), new Plate4x1(), new Plate5x1(),
						new Plate6x1(), new Plate7x1(), new Plate8x1(), new Plate9x1(), new Plate10x1(),
						new Plate2x2(), new Plate3x2(), new Plate3x3(), new Plate3x3_4Holes())
				.map(p -> Named.of(p.getName(), p));
	}

	private static Measure.Stats make(Part plate) throws Exception
	{
		Path out = OUT.resolve(plate.getName() + ".stl");
		Generate.make(new Generate.Part(plate.getName(), plate.getName() + ".getGeometry(csg,1," + RESOLUTION + ")",
				csg -> plate.getGeometry(csg, 1, RESOLUTION), null), out);
		return Measure.measure(out);
	}

	private static double[] extent(Measure.Stats s)
	{
		return new double[]{s.max()[0] - s.min()[0], s.max()[1] - s.min()[1], s.max()[2] - s.min()[2]};
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("plates")
	@Timeout(value = 120, unit = TimeUnit.SECONDS)
	void plate_isAsManyCellsAsItsName(Part plate) throws Exception
	{
		Matcher m = SIZE.matcher(plate.getName());
		assertTrue(m.matches(), plate.getName() + " does not name its size");
		int n = Integer.parseInt(m.group(1)), k = Integer.parseInt(m.group(2));
		Measure.Stats s = make(plate);
		assertTrue(s.closed(), plate.getName() + " is not a closed mesh");
		double[] e = extent(s), e1 = extent(one);
		double longSide = Math.max(e[0], e[1]), shortSide = Math.min(e[0], e[1]);
		String got = String.format("%s: %.4f x %.4f x %.4f mm", plate.getName(), e[0], e[1], e[2]);
		assertEquals(e1[0] + GRID * (Math.max(n, k) - 1), longSide, TOL_MM, got);
		assertEquals(e1[1] + GRID * (Math.min(n, k) - 1), shortSide, TOL_MM, got);
		assertEquals(e1[2], e[2], TOL_MM, got);
	}
}
