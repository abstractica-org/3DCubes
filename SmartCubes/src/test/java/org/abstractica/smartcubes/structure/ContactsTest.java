package org.abstractica.smartcubes.structure;

import org.abstractica.javacsg.JavaCSG;
import org.abstractica.javacsg.JavaCSGFactory;
import org.abstractica.smartcubes.base.MadePart;
import org.abstractica.smartcubes.base.bricks.BasicBricks;
import org.abstractica.smartcubes.base.connection.ConnectionPoint;
import org.abstractica.smartcubes.base.connection.Direction;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link JointRule#contacts()} compares only points on one axis line (2026-12-16: the plain search over every pair of
 * parts took seconds on the printer stand, three times per editor click). It must give the very list the plain search
 * gives, in the same order: checked here against that search on the printer stand (fixed joints, 124 flat plates) and on
 * four cubes with a bearing joint and its axle, a plain turning joint and a fixed joint.
 */
class ContactsTest
{
	private static final JavaCSG CSG = JavaCSGFactory.createManifold();
	private static final int RES = 32;
	private static final JointRecipes RECIPES = new JointRecipes(CSG, 1, RES);
	private static final MadePart CUBE = new BasicBricks(CSG, 1, RES).bar(1, 1, 1);

	/** The plain search: every pair of parts, every pair of their points. */
	private static List<JointRule.Contact> byEveryPair(Structure s)
	{
		List<PlacedPart> parts = s.parts(RECIPES);
		List<JointRule.Contact> all = new ArrayList<>();
		for (int a = 0; a < parts.size(); a++)
		{
			for (int b = a + 1; b < parts.size(); b++)
			{
				for (ConnectionPoint pa : parts.get(a).points(s.quarter()))
				{
					for (ConnectionPoint pb : parts.get(b).points(s.quarter()))
					{
						if (JointRule.mates(pa, pb))
						{
							all.add(new JointRule.Contact(a, b, pa, pb));
						}
					}
				}
			}
		}
		return all;
	}

	private static void sameAsEveryPair(Structure s)
	{
		JointRule rule = s.rule(RECIPES);
		List<JointRule.Contact> expected = byEveryPair(s);
		assertTrue(!expected.isEmpty(), "the structure has contacts");
		assertEquals(expected, rule.contacts());
		assertSame(rule.contacts(), rule.contacts(), "kept, not searched again");
	}

	@Test
	void thePrinterStandGivesTheSameContacts() throws Exception
	{
		sameAsEveryPair(StructureFile.load(Path.of("structures/printer-stand.txt"), CSG, RES));
	}

	/** A bearing joint along x (its far faces free for the axle), a fixed joint up z from b, a plain turning one along y from a. */
	@Test
	void turningAndBearingJointsGiveTheSameContacts()
	{
		Structure s = new Structure(1);
		Vec3i x2 = Vec3i.of(Direction.X_PLUS).times(2);
		s.place("a", CUBE, Vec3i.ZERO, Rotation.IDENTITY);
		s.place("b", CUBE, x2, Rotation.IDENTITY);
		s.place("c", CUBE, x2.plus(Vec3i.of(Direction.Z_PLUS).times(2)), Rotation.IDENTITY);
		s.place("e", CUBE, Vec3i.of(Direction.Y_MINUS).times(2), Rotation.IDENTITY);
		s.join("a", "b", Vec3i.ZERO, Direction.X_PLUS, JointKind.ROTATING_BEARING);
		s.join("b", "c", x2, Direction.Z_PLUS, JointKind.FIXED);
		s.join("a", "e", Vec3i.ZERO, Direction.Y_MINUS, JointKind.ROTATING_PLAIN);
		assertTrue(!s.axles().isEmpty(), "the bearing joint has its axle");
		sameAsEveryPair(s);
	}

	/** Placing a part after the contacts were asked for searches again. */
	@Test
	void placingAPartSearchesAgain()
	{
		JointRule rule = new Structure(1).rule(RECIPES);
		Structure s = new Structure(1);
		s.place("a", CUBE, Vec3i.ZERO, Rotation.IDENTITY);
		s.place("b", CUBE, Vec3i.of(Direction.X_PLUS).times(2), Rotation.IDENTITY);
		s.join("a", "b", Vec3i.ZERO, Direction.X_PLUS, JointKind.FIXED);
		assertEquals(List.of(), rule.contacts());
		for (PlacedPart p : s.parts(RECIPES))
		{
			rule.place(p.name(), p.points(s.quarter()));
		}
		assertEquals(byEveryPair(s), rule.contacts());
	}
}
