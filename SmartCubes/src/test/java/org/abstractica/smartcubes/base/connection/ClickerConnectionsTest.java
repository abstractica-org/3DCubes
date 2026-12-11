package org.abstractica.smartcubes.base.connection;

import org.abstractica.javacsg.JavaCSG;
import org.abstractica.javacsg.JavaCSGFactory;
import org.abstractica.smartcubes.base.Clickers;
import org.abstractica.smartcubes.base.MadePart;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The three catalogue clickers declare their bases and tips, and every point fits the shape (phase 7). */
class ClickerConnectionsTest
{
	private static final JavaCSG CSG = JavaCSGFactory.createManifold();
	private static final Probes PROBES = new Probes(CSG);
	private static final Clickers CLICKERS = new Clickers(CSG, 1.0, 128); // small parts: probed at the printed resolution

	@Test
	void baseClicker_declaresBaseAndTip_andTheyFit()
	{
		MadePart c = CLICKERS.baseClicker();
		assertEquals(List.of(
				new ConnectionPoint(Kind.CLICKER_BASE, 0, 0, 0, Direction.Z_PLUS, Turn.HALF),
				new ConnectionPoint(Kind.CLICKER_TIP, 0, 0, 4, Direction.Z_PLUS, Turn.FREE)), c.points());
		assertFits(c);
	}

	@Test
	void doubleBaseClicker_declaresTwoBasesAndTwoTips_mirrored_andTheyFit()
	{
		for (MadePart c : List.of(CLICKERS.doubleBaseClicker(1, 1), CLICKERS.doubleBaseClicker(3, 3)))
		{
			assertEquals(List.of(
					new ConnectionPoint(Kind.CLICKER_BASE, 0, 0, 0, Direction.Z_PLUS, Turn.HALF),
					new ConnectionPoint(Kind.CLICKER_TIP, 0, 0, 4, Direction.Z_PLUS, Turn.FREE),
					new ConnectionPoint(Kind.CLICKER_BASE, 0, 0, 0, Direction.Z_MINUS, Turn.HALF),
					new ConnectionPoint(Kind.CLICKER_TIP, 0, 0, -4, Direction.Z_MINUS, Turn.FREE)), c.points(), c.name());
			assertFits(c);
		}
	}

	@Test
	void clickers_atHalfScale_pointsAreHalved_andFitTheHalfSizeShape()
	{
		Clickers half = new Clickers(CSG, 0.5, 128);
		Probes probes = new Probes(CSG, 0.5);
		for (MadePart[] c : List.of(new MadePart[]{CLICKERS.baseClicker(), half.baseClicker()},
				new MadePart[]{CLICKERS.doubleBaseClicker(1, 1), half.doubleBaseClicker(1, 1)},
				new MadePart[]{CLICKERS.doubleBaseClicker(3, 3), half.doubleBaseClicker(3, 3)}))
		{
			assertEquals(BarConnectionsTest.halved(c[0].points()), c[1].points(), c[1].name() + ": the points scale with the shape");
			List<String> failures = probes.checkAll(c[1]);
			assertTrue(failures.isEmpty(), String.join("\n", failures));
		}
	}

	@Test
	void clickers_haveTheCatalogueNames()
	{
		assertEquals("BaseClicker", CLICKERS.baseClicker().name());
		assertEquals("DoubleBaseClicker", CLICKERS.doubleBaseClicker(1, 1).name());
		assertEquals("DoubleBaseClicker3x3", CLICKERS.doubleBaseClicker(3, 3).name());
	}

	private static void assertFits(MadePart c)
	{
		List<String> failures = PROBES.checkAll(c);
		assertTrue(failures.isEmpty(), String.join("\n", failures));
	}
}
