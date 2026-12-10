package org.abstractica.smartcubes.base.connection;

import org.abstractica.javacsg.Geometry3D;
import org.abstractica.javacsg.JavaCSG;
import org.abstractica.javacsg.JavaCSGFactory;
import org.abstractica.smartcubes.base.Clickers;
import org.abstractica.smartcubes.base.MadePart;
import org.abstractica.smartcubes.base.bricks.BasicBricks;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * The probes are shown able to fail: each declared point of a bar and a clicker, moved one lattice step
 * (4 mm) along each axis, turned to face another way, or given another kind, is rejected. Together with the
 * scan this is what makes a wrong declaration visible.
 */
class ProbesCanFailTest
{
	private static final JavaCSG CSG = JavaCSGFactory.createManifold();
	private static final Probes PROBES = new Probes(CSG);

	@Test
	void barPoints_movedTurnedOrMiskinded_areRejected()
	{
		MadePart bar = new BasicBricks(CSG, 1.0, 32).bar(2, 1, 1);
		assertEveryWrongVersionRejected(bar);
	}

	@Test
	void clickerPoints_movedTurnedOrMiskinded_areRejected()
	{
		assertEveryWrongVersionRejected(new Clickers(CSG, 1.0, 32).doubleBaseClicker(1, 1));
		assertEveryWrongVersionRejected(new Clickers(CSG, 1.0, 32).baseClicker());
	}

	@Test
	void scan_onABarWithADimpleFilledIn_doesNotFindThatDimple()
	{
		MadePart bar = new BasicBricks(CSG, 1.0, 32).bar(1, 1, 1);
		ConnectionPoint d = bar.points().stream().filter(p -> p.kind() == Kind.DIMPLE).findFirst().orElseThrow();
		Geometry3D plug = CSG.translate3D(d.x(), d.y(), d.z()).transform(CSG.sphere3D(5, 32, true));
		Geometry3D filled = CSG.union3D(bar.shape(), CSG.intersection3D(plug, CSG.boxCorners3D(CSG.vector3D(0, 0, 0), CSG.vector3D(24, 24, 24))));
		MadePart broken = new MadePart(bar.name(), filled, bar.points(), bar.printTurn());
		assertNotNull(PROBES.check(filled, d), "the filled dimple must not fit");
		Set<ConnectionPoint> expected = new HashSet<>(bar.points());
		expected.remove(d);
		Set<ConnectionPoint> found = PROBES.scan(broken, List.of(Kind.HOLE, Kind.DIMPLE));
		Set<ConnectionPoint> missing = new HashSet<>(expected);
		missing.removeAll(found);
		Set<ConnectionPoint> extra = new HashSet<>(found);
		extra.removeAll(expected);
		assertEquals(expected, found, "missing " + missing + " extra " + extra);
	}

	private static void assertEveryWrongVersionRejected(MadePart part)
	{
		for (ConnectionPoint p : part.points())
		{
			assertNull(PROBES.check(part.shape(), p), "declared point must fit: " + p);
			for (double[] step : new double[][]{{4, 0, 0}, {-4, 0, 0}, {0, 4, 0}, {0, -4, 0}, {0, 0, 4}, {0, 0, -4}})
			{
				ConnectionPoint moved = new ConnectionPoint(p.kind(), p.x() + step[0], p.y() + step[1], p.z() + step[2], p.direction(), p.turn());
				if (part.points().contains(moved))
				{
					continue; // another declared point
				}
				assertNotNull(PROBES.check(part.shape(), moved), part.name() + ": moved point fits: " + moved);
			}
			for (Direction d : Direction.values())
			{
				if (d != p.direction())
				{
					ConnectionPoint turned = new ConnectionPoint(p.kind(), p.x(), p.y(), p.z(), d, p.turn());
					if (part.points().contains(turned))
					{
						continue; // another declared point (the double clicker's two bases)
					}
					assertNotNull(PROBES.check(part.shape(), turned), part.name() + ": turned point fits: " + turned);
				}
			}
			for (Kind k : Kind.values())
			{
				if (k != p.kind())
				{
					ConnectionPoint other = new ConnectionPoint(k, p.x(), p.y(), p.z(), p.direction(), p.turn());
					assertNotNull(PROBES.check(part.shape(), other), part.name() + ": point of another kind fits: " + other);
				}
			}
		}
	}
}
