package org.abstractica.smartcubes.structure;

import org.abstractica.javacsg.JavaCSG;
import org.abstractica.javacsg.JavaCSGFactory;
import org.abstractica.smartcubes.base.MadePart;
import org.abstractica.smartcubes.base.bricks.BasicBricks;
import org.abstractica.smartcubes.base.connection.ConnectionPoint;
import org.abstractica.smartcubes.base.connection.Direction;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The 24 rotations, and a placement in cells turning a part about its first cell's centre. */
class RotationAndPlacementTest
{
	@Test
	void thereAre24DistinctRotationsKeepingTheAxesAndHandedness()
	{
		List<Rotation> all = Rotation.all();
		assertEquals(24, new HashSet<>(all).size());
		Set<List<Direction>> images = new HashSet<>();
		for (Rotation r : all)
		{
			Direction x = r.apply(Direction.X_PLUS), y = r.apply(Direction.Y_PLUS), z = r.apply(Direction.Z_PLUS);
			// right-handed: x × y = z
			Vec3i cross = new Vec3i(x.y * y.z - x.z * y.y, x.z * y.x - x.x * y.z, x.x * y.y - x.y * y.x);
			assertEquals(Vec3i.of(z), cross, r.toString());
			images.add(List.of(x, y, z));
		}
		assertEquals(24, images.size());
	}

	@Test
	void zToTurnsZOntoTheDirectionAndAboutKeepsItsAxis()
	{
		for (Direction d : Direction.values())
		{
			assertEquals(d, Rotation.zTo(d).apply(Direction.Z_PLUS));
			for (int q = 0; q < 4; q++)
			{
				assertEquals(d, Rotation.about(d, q).apply(d));
			}
			assertEquals(Rotation.IDENTITY, Rotation.about(d, 4));
			assertEquals(4, new HashSet<>(List.of(Rotation.about(d, 0), Rotation.about(d, 1), Rotation.about(d, 2),
					Rotation.about(d, 3))).size());
		}
		// right-handed: a quarter turn about +z takes +x to +y
		assertEquals(Direction.Y_PLUS, Rotation.about(Direction.Z_PLUS, 1).apply(Direction.X_PLUS));
	}

	/** Written from the drawing: turned about (12, 12, 12) · scale, then moved by 16 · scale per cell. */
	@Test
	void aPlacementTurnsAboutTheFirstCellsCentreAndMovesInWholeCells()
	{
		JavaCSG csg = JavaCSGFactory.createManifold();
		for (double scale : new double[] {1.0, 0.5})
		{
			MadePart bar = new BasicBricks(csg, scale, 16).bar(2, 1, 3);
			Vec3i cell = new Vec3i(3, -2, 5);
			for (Rotation r : Rotation.all())
			{
				Placement p = new Placement("bar", bar, cell, r);
				List<ConnectionPoint> placed = p.placed().points(4 * scale);
				for (int i = 0; i < bar.points().size(); i++)
				{
					ConnectionPoint m = bar.points().get(i);
					double c = 12 * scale;
					double[] t = r.apply(m.x() - c, m.y() - c, m.z() - c);
					ConnectionPoint want = new ConnectionPoint(m.kind(), t[0] + c + 16 * scale * cell.x(),
							t[1] + c + 16 * scale * cell.y(), t[2] + c + 16 * scale * cell.z(), r.apply(m.direction()), m.turn());
					assertEquals(want, placed.get(i), "scale " + scale + ", rotation " + r);
				}
			}
		}
	}
}
