package org.abstractica.smartcubes.base.connection;

import org.abstractica.javacsg.Geometry3D;
import org.abstractica.javacsg.JavaCSG;
import org.abstractica.javacsg.JavaCSGFactory;
import org.abstractica.smartcubes.bambustuff.NamePlate;
import org.abstractica.smartcubes.bambustuff.PrinterStand;
import org.abstractica.smartcubes.base.Clickers;
import org.abstractica.smartcubes.base.Features;
import org.abstractica.smartcubes.base.MadePart;
import org.abstractica.smartcubes.base.bricks.BasicBricks;
import org.abstractica.smartcubes.base.bricks.CrossBricks;
import org.abstractica.smartcubes.base.plates.PlatesOld;
import org.abstractica.smartcubes.scale1.ballbearings.BBAxlesAndPlates;
import org.abstractica.smartcubes.scale1.ballbearings.BBAxlesAndPlatesOld;
import org.abstractica.smartcubes.wheels.Wheels;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * The probes are shown able to fail: each declared point of a bar, a diagonal brace, a clicker, the plates (cross pocket,
 * round pocket, ball) and the bearing joint's parts (seat, bearing, insert pocket, key and boss, axle hole, the axle's ends) and the bearing
 * housing's (the seat on its bore's floor, a ring's faces), the wheel's (hub holes and dimples, the rim) and the tyre's, the motor
 * adapters' (a clicker's base and tip on a tail, the servo clicker's tail and its adapter's slot), the printer stand's and a
 * name plate's, moved one lattice step (4 mm) along each axis, turned to face another way, or given
 * another kind, is rejected; at scale 0.5 the same with a 2 mm step. Together with the scan this is what makes
 * a wrong declaration visible.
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
	void bracePoints_movedTurnedOrMiskinded_areRejected()
	{
		assertEveryWrongVersionRejected(new CrossBricks(CSG, 1.0, 32).crossBrickPart(2, 1, 1));
	}

	@Test
	void clickerPoints_movedTurnedOrMiskinded_areRejected()
	{
		assertEveryWrongVersionRejected(new Clickers(CSG, 1.0, 32).doubleBaseClicker(1, 1));
		assertEveryWrongVersionRejected(new Clickers(CSG, 1.0, 32).baseClicker());
	}

	@Test
	void platePoints_movedTurnedOrMiskinded_areRejected()
	{
		PlatesOld plates = new PlatesOld(CSG, 1.0, 32);
		assertEveryWrongVersionRejected(plates.simplePlatePart(1, 1, false, null)); // cross pocket, balls
		assertEveryWrongVersionRejected(plates.turnPlatePart()); // round pocket
		assertEveryWrongVersionRejected(plates.insideCornerPart(1, 1)); // round pockets and balls on turned walls
		assertEveryWrongVersionRejected(plates.outsideCornerPart(1, 1));
	}

	@Test
	void bearingJointPoints_movedTurnedOrMiskinded_areRejected()
	{
		BBAxlesAndPlates bb = new BBAxlesAndPlates(CSG, 32);
		BBAxlesAndPlatesOld old = new BBAxlesAndPlatesOld(CSG, 32);
		assertEveryWrongVersionRejected(bb.bbPlatePart()); // bearing seat, insert pocket, balls on the face
		assertEveryWrongVersionRejected(bb.bbSimplePlatePart());
		assertEveryWrongVersionRejected(bb.bbPlateAxleFreePart()); // insert key and boss, axle hole
		assertEveryWrongVersionRejected(bb.bbPlateAxleLockPart());
		assertEveryWrongVersionRejected(old.bbPlate2AxleLockPart());
		assertEveryWrongVersionRejected(old.bbDummyPart()); // bearing faces
		assertEveryWrongVersionRejected(old.bbThinSpacerPart()); // a 1.4 mm thin axle hole
		assertEveryWrongVersionRejected(bb.axlePart(5, false)); // axle head and snap end
		assertEveryWrongVersionRejected(bb.axlePart(9, true)); // a snap end at both ends
		assertEveryWrongVersionRejected(bb.axlePart(1, false)); // the older axle's shape
		assertEveryWrongVersionRejected(bb.axleLockPart()); // the axle lock's barbs
	}

	@Test
	void bearingHousingPoints_movedTurnedOrMiskinded_areRejected()
	{
		BBAxlesAndPlates bb = new BBAxlesAndPlates(CSG, 32);
		BBAxlesAndPlatesOld old = new BBAxlesAndPlatesOld(CSG, 32);
		assertEveryWrongVersionRejected(old.bbExtensionPart()); // the seat on a deep bore's floor, dimples, balls
		assertEveryWrongVersionRejected(bb.bbExtensionRingAPart()); // ring faces
		assertEveryWrongVersionRejected(bb.bbExtensionRingBPart());
		// the two tall rings' 11 mm hole also fits the clicker hole's probe (BearingConnectionsTest): every wrong version
		// but that one kind is still rejected
		assertEveryWrongVersionRejected(bb.bbExtensionRingCPart(), PROBES, Set.of(Kind.HOLE));
		assertEveryWrongVersionRejected(bb.bbExtensionRingDPart(), PROBES, Set.of(Kind.HOLE));
		assertEveryWrongVersionRejected(old.bbExtensionSingleSupportPlatePart());
	}

	@Test
	void wheelAndTirePoints_movedTurnedOrMiskinded_areRejected()
	{
		assertEveryWrongVersionRejected(new Wheels(CSG, 32).wheelPart(24, 200, 8, 4, 8)); // hub holes and dimples, the rim
		assertEveryWrongVersionRejected(new Wheels(CSG, 32).tirePart(24, 200, 8, 4, 8)); // the tyre's ridge
	}

	/**
	 * The rim's probe needs the groove: a wheel whose groove is filled in (its rim a plain cylinder to radius 92) is
	 * rejected. The tyre's needs the ridge: a plain tube (radius 92 to 100, no ridge) is rejected, and so is a tyre
	 * whose ridge is too shallow (radius 90.5 inside, half the 4 mm ridge).
	 */
	@Test
	void rimAndTyreProbes_withoutTheGrooveOrTheRidge_rejectThePart()
	{
		MadePart wheel = new Wheels(CSG, 32).wheelPart(24, 200, 8, 4, 8);
		ConnectionPoint rim = wheel.points().stream().filter(p -> p.kind() == Kind.RIM).findFirst().orElseThrow();
		Geometry3D band = CSG.difference3D(CSG.cylinder3D(184, 24, 32, false), CSG.cylinder3D(168, 24, 32, false));
		assertNotNull(PROBES.check(CSG.union3D(wheel.shape(), band), rim), "a wheel without its groove must not fit");
		MadePart tire = new Wheels(CSG, 32).tirePart(24, 200, 8, 4, 8);
		ConnectionPoint ridge = tire.points().getFirst();
		assertNull(PROBES.check(tire.shape(), ridge), "the tyre itself fits");
		Geometry3D tube = CSG.difference3D(CSG.cylinder3D(200, 24, 32, false), CSG.cylinder3D(184, 24, 32, false));
		assertNotNull(PROBES.check(tube, ridge), "a tube without the ridge must not fit");
		Geometry3D shallow = CSG.difference3D(CSG.cylinder3D(200, 24, 32, false), CSG.cylinder3D(181, 24, 32, false));
		assertNotNull(PROBES.check(shallow, ridge), "a ridge too shallow must not fit");
	}

	@Test
	void motorAndBambuPoints_movedTurnedOrMiskinded_areRejected()
	{
		Features f = new Features(CSG, 1, 32);
		assertEveryWrongVersionRejected(f.ttMotorAxleAdapterPart(2)); // a clicker's base and tip on a long tail
		assertEveryWrongVersionRejected(f.servoMotorClickerPart()); // base, tip and the tail's end
		assertEveryWrongVersionRejected(f.servoMotorAxleMountPart()); // the tail's slot
		assertEveryWrongVersionRejected(f.servoMotorBallBearingClickerPart()); // base and tip facing -z
		assertEveryWrongVersionRejected(new PrinterStand(CSG, 1, 32).printerStandPart()); // blind holes, dimples
		assertEveryWrongVersionRejected(new NamePlate(CSG, 1, 32).namePlatePart(5, "P1S 1")); // balls, cross pockets
	}

	/**
	 * The tail's probe needs the tail: the plain base clicker's flange end (1.5 mm before its cone), a 4 mm tail without
	 * its flats (round, radius 6.4), and a bar's wall between its face's edge and its hole (6.5 mm, as wide as the tail
	 * between its flats, which the scan found before the probe looked for room round the tail's round sides) are each
	 * rejected.
	 */
	@Test
	void clickerTailProbe_withoutAFlatTailOfFourMillimetres_rejectsThePart()
	{
		Features f = new Features(CSG, 1, 32);
		MadePart servo = f.servoMotorClickerPart();
		ConnectionPoint tail = servo.points().stream().filter(p -> p.kind() == Kind.CLICKER_TAIL).findFirst().orElseThrow();
		assertNull(PROBES.check(servo.shape(), tail), "the servo clicker itself fits");
		ConnectionPoint flangeEnd = new ConnectionPoint(Kind.CLICKER_TAIL, 0, 0, 0, Direction.Z_MINUS, Turn.HALF);
		assertNotNull(PROBES.check(f.baseClicker(1), flangeEnd), "a base clicker's flange must not fit");
		Geometry3D round = CSG.union3D(servo.shape(), CSG.translate3DZ(-4).transform(CSG.cylinder3D(12.8, 4, 32, false)));
		assertNotNull(PROBES.check(round, tail), "a round tail must not fit");
		ConnectionPoint wall = new ConnectionPoint(Kind.CLICKER_TAIL, 12, 4, 0, Direction.Z_MINUS, Turn.HALF);
		assertNotNull(PROBES.check(new BasicBricks(CSG, 1.0, 32).bar(1, 1, 1).shape(), wall), "a bar's wall must not fit");
	}

	/**
	 * The slot's probe needs the slot: a round slot (13 mm, not clipped to 7 mm), a cross of two slots, and a slot cut
	 * right through (no floor) are each rejected.
	 */
	@Test
	void tailSlotProbe_withoutAFlatSlotAndItsFloor_rejectsThePart()
	{
		MadePart adapter = new Features(CSG, 1, 32).servoMotorAxleMountPart();
		ConnectionPoint slot = adapter.points().getFirst();
		assertNull(PROBES.check(adapter.shape(), slot), "the adapter itself fits");
		Geometry3D disc = CSG.cylinder3D(15, 9.6, 32, false);
		Geometry3D roundSlot = CSG.translate3DZ(5.6).transform(CSG.cylinder3D(13, 5, 32, false));
		assertNotNull(PROBES.check(CSG.difference3D(disc, roundSlot), slot), "a round slot must not fit");
		Geometry3D flatSlot = CSG.intersection3D(roundSlot, CSG.translate3DZ(5.6).transform(CSG.box3D(16, 7, 8, false)));
		Geometry3D cross = CSG.union3D(flatSlot, CSG.rotate3DZ(CSG.degrees(90)).transform(flatSlot));
		assertNotNull(PROBES.check(CSG.difference3D(disc, cross), slot), "a cross slot must not fit");
		Geometry3D through = CSG.intersection3D(CSG.translate3DZ(-1).transform(CSG.cylinder3D(13, 12, 32, false)),
				CSG.translate3DZ(-1).transform(CSG.box3D(16, 7, 12, false)));
		assertNotNull(PROBES.check(CSG.difference3D(disc, through), slot), "a slot without a floor must not fit");
	}

	/**
	 * Two places the scans of run 17 found before the hole and tip probes were made stricter: the inner end of the
	 * printer stand's blind hole (the 45° cone that closes it, still 4.5 mm in radius 1 mm past the last section, was
	 * taken for the room past an opening), a plane 1.2 mm under the TT adapter's tip (inside the base's neck, with
	 * its long tail behind, as a tip has its flange), and, by the axle-hole probe, the servo adapter's 5.8 mm spline
	 * hole (too narrow for the 8 mm axle). All three are rejected now.
	 */
	@Test
	void holeTipAndAxleHoleProbes_atABlindHolesEndABasesNeckOrASplineHole_rejectThem()
	{
		MadePart stand = new PrinterStand(CSG, 1, 32).printerStandPart();
		assertNotNull(PROBES.check(stand.shape(), new ConnectionPoint(Kind.HOLE, 12, 12, 8, Direction.Z_PLUS, Turn.FREE)),
				"a blind hole's inner end must not fit");
		MadePart tt = new Features(CSG, 1, 32).ttMotorAxleAdapterPart(2);
		assertNotNull(PROBES.check(tt.shape(), new ConnectionPoint(Kind.CLICKER_TIP, 0, 0, 24, Direction.Z_PLUS, Turn.FREE)),
				"a plane inside the base's neck must not fit");
		MadePart adapter = new Features(CSG, 1, 32).servoMotorAxleMountPart();
		assertNotNull(PROBES.check(adapter.shape(), new ConnectionPoint(Kind.AXLE_HOLE, 0, 0, 0, Direction.Z_MINUS, Turn.FREE)),
				"the spline hole must not fit");
	}

	/**
	 * The axle hole's wall band is 1 to 1.3 mm in, so that the 1.4 mm spacer fits it: a washer the spacer's width with a
	 * hole too wide for the axle (a clicker hole's 11 mm, or 9.6 mm), or one too thin for the band (0.9 mm), is rejected.
	 */
	@Test
	void axleHoleProbe_onAWasherWithTooWideAHoleOrTooThin_rejectsIt()
	{
		ConnectionPoint top = new ConnectionPoint(Kind.AXLE_HOLE, 0, 0, 1.4, Direction.Z_PLUS, Turn.HALF);
		assertNull(PROBES.check(new BBAxlesAndPlatesOld(CSG, 32).bbThinSpacer(), top), "the spacer itself fits");
		for (double hole : new double[]{11, 9.6})
		{
			Geometry3D washer = CSG.difference3D(CSG.cylinder3D(10.4, 1.4, 32, false), CSG.cylinder3D(hole, 1.4, 32, false));
			assertNotNull(PROBES.check(washer, top), "a " + hole + " mm hole must not fit");
		}
		// the spacer's top 0.9 mm (z = 0.5 to 1.4)
		Geometry3D thin = CSG.intersection3D(new BBAxlesAndPlatesOld(CSG, 32).bbThinSpacer(),
				CSG.translate3DZ(0.5).transform(CSG.cylinder3D(12, 0.9, 32, false)));
		assertNotNull(PROBES.check(thin, top), "a 0.9 mm washer must not fit");
	}

	@Test
	void scanPlanes_onABearingPlateWithItsInsertPocketFilledIn_doesNotFindThePocket()
	{
		MadePart plate = new BBAxlesAndPlates(CSG, 32).bbPlatePart();
		ConnectionPoint pocket = plate.points().stream().filter(p -> p.kind() == Kind.INSERT_POCKET).findFirst().orElseThrow();
		Geometry3D ring = CSG.difference3D(CSG.translate3DZ(2.2).transform(CSG.box3D(22, 22, 1.4, false)),
				CSG.cylinder3D(16.1, 4, 32, false));
		MadePart broken = new MadePart(plate.name(), CSG.union3D(plate.shape(), ring), plate.points(), plate.printTurn());
		assertNotNull(PROBES.check(broken.shape(), pocket), "the filled pocket must not fit");
		Set<ConnectionPoint> expected = new HashSet<>(plate.points());
		expected.remove(pocket);
		assertEquals(expected, PROBES.scanPlanes(broken, List.of(Kind.values()), 0, 2.2, 3.6));
	}

	@Test
	void platePoints_atHalfScale_movedTurnedOrMiskinded_areRejected()
	{
		PlatesOld plates = new PlatesOld(CSG, 0.5, 32);
		Probes half = new Probes(CSG, 0.5);
		assertEveryWrongVersionRejected(plates.simplePlatePart(1, 1, false, null), half);
		assertEveryWrongVersionRejected(plates.turnPlatePart(), half);
	}

	@Test
	void plateProbe_atTheWrongScale_rejectsThePoints()
	{
		MadePart full = new PlatesOld(CSG, 1.0, 32).simplePlatePart(1, 1, false, null);
		Probes half = new Probes(CSG, 0.5);
		for (ConnectionPoint p : full.points())
		{
			assertNotNull(half.check(full.shape(), p), "a half-scale probe fits a full-size feature: " + p);
		}
	}

	@Test
	void scan_onAPlateWithABallCutOffAndAPocketFilledIn_findsNeither()
	{
		MadePart plate = new PlatesOld(CSG, 1.0, 32).simplePlatePart(1, 1, false, null);
		ConnectionPoint ball = plate.points().stream().filter(p -> p.kind() == Kind.BALL).findFirst().orElseThrow();
		ConnectionPoint pocket = plate.points().stream().filter(p -> p.kind() == Kind.CROSS_POCKET).findFirst().orElseThrow();
		Geometry3D cut = CSG.difference3D(plate.shape(),
				CSG.translate3D(ball.x(), ball.y(), ball.z()).transform(CSG.box3D(6, 6, 4, false)));
		Geometry3D filled = CSG.union3D(cut, CSG.translate3D(pocket.x(), pocket.y(), 0).transform(CSG.cylinder3D(14, 4, 32, false)));
		MadePart broken = new MadePart(plate.name(), filled, plate.points(), plate.printTurn());
		Set<ConnectionPoint> expected = new HashSet<>(plate.points());
		expected.remove(ball);
		expected.remove(pocket);
		assertEquals(expected, PROBES.scanLattice(broken, List.of(Kind.values())));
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
		assertEveryWrongVersionRejected(part, PROBES);
	}

	private static void assertEveryWrongVersionRejected(MadePart part, Probes probes)
	{
		assertEveryWrongVersionRejected(part, probes, Set.of());
	}

	/** As above, but re-kinding a point to one of the {@code fitting} kinds is not checked: that kind's probe is known to fit there too. */
	private static void assertEveryWrongVersionRejected(MadePart part, Probes probes, Set<Kind> fitting)
	{
		double l = probes.lattice();
		for (ConnectionPoint p : part.points())
		{
			assertNull(probes.check(part.shape(), p), "declared point must fit: " + p);
			for (double[] step : new double[][]{{l, 0, 0}, {-l, 0, 0}, {0, l, 0}, {0, -l, 0}, {0, 0, l}, {0, 0, -l}})
			{
				ConnectionPoint moved = new ConnectionPoint(p.kind(), p.x() + step[0], p.y() + step[1], p.z() + step[2], p.direction(), p.turn());
				if (part.points().contains(moved))
				{
					continue; // another declared point
				}
				assertNotNull(probes.check(part.shape(), moved), part.name() + ": moved point fits: " + moved);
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
					assertNotNull(probes.check(part.shape(), turned), part.name() + ": turned point fits: " + turned);
				}
			}
			for (Kind k : Kind.values())
			{
				if (k != p.kind() && !fitting.contains(k))
				{
					ConnectionPoint other = new ConnectionPoint(k, p.x(), p.y(), p.z(), p.direction(), p.turn());
					if (part.points().contains(other))
					{
						continue; // another declared point (the bearing's face and its axle hole's opening)
					}
					assertNotNull(probes.check(part.shape(), other), part.name() + ": point of another kind fits: " + other);
				}
			}
		}
	}
}
