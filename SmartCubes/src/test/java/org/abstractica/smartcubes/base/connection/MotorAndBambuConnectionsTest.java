package org.abstractica.smartcubes.base.connection;

import org.abstractica.javacsg.JavaCSG;
import org.abstractica.javacsg.JavaCSGFactory;
import org.abstractica.smartcubes.bambustuff.NamePlate;
import org.abstractica.smartcubes.bambustuff.PrinterStand;
import org.abstractica.smartcubes.base.Clickers;
import org.abstractica.smartcubes.base.Features;
import org.abstractica.smartcubes.base.MadePart;
import org.abstractica.smartcubes.base.bricks.BasicBricks;
import org.abstractica.smartcubes.base.plates.PlatesOld;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The single-piece motor adapters and the Bambu Lab parts declare their connection points (phase 7): the TT motor's axle
 * adapter ({@code TTMotorAxle2}), the MG996R servo's clicker, adapter and ball-bearing clicker ({@code ServoMotorClicker},
 * {@code ServoMotorAdapter}, {@code ServoBallBearingClicker}), the printer stand ({@code PrinterStand}) and the eleven
 * name plates ({@code NamePlateP1S_n}), as {@code Generate} makes them. The text inlays ({@code TextP1S_n}) declare
 * none: they are fused into their plate in the same print.
 * <p>
 * The expected points are written from the drawings, not the code. The printer stand and the name plates are on the
 * 4 mm lattice: {@link Probes#scanLattice} looks for the core kinds and the motor kinds over the whole box. The motor
 * parts are fixed millimetres, their planes off the lattice in z (21.2, 5.6, -9 …): {@link Probes#scanPlanes} scans
 * every kind, all six directions, at the lattice in x and y and at each part's own feature planes and every 4 mm
 * between; a feature at another height would not be seen. Their parts that join bought ones (the TT motor's D shaft,
 * the servo's spline, the 22 mm bearing on the stub, the printer's foot) declare no point there, and the scans show
 * nothing fits there.
 * <p>
 * The motor kinds' probes are also run over a bar, a square plate and a base clicker, where they must find nothing.
 */
class MotorAndBambuConnectionsTest
{
	/** The motor adapters' kinds; {@code BearingConnectionsTest} checks every kind is in one list. */
	static final List<Kind> MOTOR_KINDS = List.of(Kind.CLICKER_TAIL, Kind.TAIL_SLOT);

	private static final JavaCSG CSG = JavaCSGFactory.createManifold();
	private static final int RES = 32;

	private static ConnectionPoint p(Kind k, double x, double y, double z, Direction d, Turn t)
	{
		return new ConnectionPoint(k, x, y, z, d, t);
	}

	private static List<Kind> coreAndMotorKinds()
	{
		List<Kind> kinds = new ArrayList<>(Probes.CORE_KINDS);
		kinds.addAll(MOTOR_KINDS);
		return kinds;
	}

	// ------------------------------------------------------------------------------------------- the printer stand

	/** Four blind clicker holes and sixteen dimples, all opening on the bottom face. */
	private static List<ConnectionPoint> printerStandPoints()
	{
		List<ConnectionPoint> points = new ArrayList<>();
		for (double[] xy : new double[][]{{12, 12}, {44, 12}, {12, 44}, {44, 44}})
		{
			points.add(p(Kind.HOLE, xy[0], xy[1], 0, Direction.Z_MINUS, Turn.FREE));
		}
		for (int i = 0; i < 4; i++)
		{
			for (int j = 0; j < 4; j++)
			{
				points.add(p(Kind.DIMPLE, 4 + 16 * i, 4 + 16 * j, 0, Direction.Z_MINUS, Turn.FREE));
			}
		}
		return points;
	}

	@Test
	@Timeout(120)
	void printerStand_declaresExactlyItsDrawnPoints_andEachFits()
	{
		MadePart stand = new PrinterStand(CSG, 1, RES).printerStandPart();
		assertDrawnPointsFit(stand, new PrinterStand(CSG, 1, 128).printerStandPart(), printerStandPoints(), "PrinterStand");
	}

	@Test
	@Timeout(600)
	void printerStand_latticeScan_findsExactlyTheDeclaredPoints()
	{
		MadePart stand = new PrinterStand(CSG, 1, RES).printerStandPart();
		assertScanFindsExactly(stand.points(), new Probes(CSG).scanLattice(stand, coreAndMotorKinds()), "PrinterStand");
	}

	// --------------------------------------------------------------------------------------------- the name plates

	/** Two rows of 3 + length balls on the top face, two cross pockets opening on the bottom face. */
	private static List<ConnectionPoint> namePlatePoints(int length)
	{
		List<ConnectionPoint> points = new ArrayList<>();
		for (int i = 0; i < 3 + length; i++)
		{
			points.add(p(Kind.BALL, 8 + 16 * i, 4, 4, Direction.Z_PLUS, Turn.FREE));
			points.add(p(Kind.BALL, 8 + 16 * i, 20, 4, Direction.Z_PLUS, Turn.FREE));
		}
		points.add(p(Kind.CROSS_POCKET, 16, 12, 0, Direction.Z_MINUS, Turn.QUARTER));
		points.add(p(Kind.CROSS_POCKET, 16 * (length + 2), 12, 0, Direction.Z_MINUS, Turn.QUARTER));
		return points;
	}

	@Test
	@Timeout(300)
	void namePlates_declareExactlyTheirDrawnPoints_andEachFits()
	{
		for (int i = 1; i <= 11; i++)
		{
			String name = "P1S " + i;
			MadePart plate = new NamePlate(CSG, 1, RES).namePlatePart(5, name);
			assertDrawnPointsFit(plate, new NamePlate(CSG, 1, 128).namePlatePart(5, name), namePlatePoints(5),
					"NamePlateP1S_" + i);
		}
	}

	@Test
	@Timeout(600)
	void namePlate_latticeScan_findsExactlyTheDeclaredPoints()
	{
		// the shortest and the longest name: the engraving differs, nothing else
		for (String name : List.of("P1S 1", "P1S 11"))
		{
			MadePart plate = new NamePlate(CSG, 1, RES).namePlatePart(5, name);
			assertScanFindsExactly(plate.points(), new Probes(CSG).scanLattice(plate, coreAndMotorKinds()), plate.name());
		}
	}

	// ----------------------------------------------------------------------------------------- the motor adapters

	/** The TT adapter: the clicker's base at the flange plane, 5.2 + 16 = 21.2 mm up, and its tip 4 mm above. */
	private static List<ConnectionPoint> ttMotorAxlePoints()
	{
		return List.of(p(Kind.CLICKER_BASE, 0, 0, 21.2, Direction.Z_PLUS, Turn.HALF),
				p(Kind.CLICKER_TIP, 0, 0, 25.2, Direction.Z_PLUS, Turn.FREE));
	}

	/** The servo clicker: base, tip, and the end of its 4 mm tail. */
	private static List<ConnectionPoint> servoClickerPoints()
	{
		return List.of(p(Kind.CLICKER_BASE, 0, 0, 0, Direction.Z_PLUS, Turn.HALF),
				p(Kind.CLICKER_TIP, 0, 0, 4, Direction.Z_PLUS, Turn.FREE),
				p(Kind.CLICKER_TAIL, 0, 0, -4, Direction.Z_MINUS, Turn.HALF));
	}

	/** The servo adapter: its slot's floor, 5.6 mm up. */
	private static List<ConnectionPoint> servoAdapterPoints()
	{
		return List.of(p(Kind.TAIL_SLOT, 0, 0, 5.6, Direction.Z_PLUS, Turn.HALF));
	}

	/** The ball-bearing clicker, standing along -z: base 9 mm down (the tail's length), tip 4 mm below it. */
	private static List<ConnectionPoint> ballBearingClickerPoints()
	{
		return List.of(p(Kind.CLICKER_BASE, 0, 0, -9, Direction.Z_MINUS, Turn.HALF),
				p(Kind.CLICKER_TIP, 0, 0, -13, Direction.Z_MINUS, Turn.FREE));
	}

	@Test
	@Timeout(120)
	void motorAdapters_declareExactlyTheirDrawnPoints_andEachFits()
	{
		Features f = new Features(CSG, 1, RES);
		Features fine = new Features(CSG, 1, 128);
		assertDrawnPointsFit(f.ttMotorAxleAdapterPart(2), fine.ttMotorAxleAdapterPart(2), ttMotorAxlePoints(), "TTMotorAxle2");
		assertDrawnPointsFit(f.servoMotorClickerPart(), fine.servoMotorClickerPart(), servoClickerPoints(), "ServoMotorClicker");
		assertDrawnPointsFit(f.servoMotorAxleMountPart(), fine.servoMotorAxleMountPart(), servoAdapterPoints(), "ServoMotorAdapter");
		assertDrawnPointsFit(f.servoMotorBallBearingClickerPart(), fine.servoMotorBallBearingClickerPart(),
				ballBearingClickerPoints(), "ServoBallBearingClicker");
	}

	/** The servo clicker's tail and the adapter's slot meet: the tail's end on the slot's floor, facing opposite ways. */
	@Test
	void servoClickerTail_andAdapterSlot_join()
	{
		Features f = new Features(CSG, 1, RES);
		ConnectionPoint tail = f.servoMotorClickerPart().points().stream().filter(c -> c.kind() == Kind.CLICKER_TAIL).findFirst().orElseThrow();
		ConnectionPoint slot = f.servoMotorAxleMountPart().points().getFirst();
		// the clicker stood in the adapter: moved up so its tail's end is on the slot's floor; its base plane is then
		// the adapter's top face (9.6), the tail filling the 4 mm slot
		ConnectionPoint placed = tail.transform(CSG, CSG.translate3DZ(slot.z() - tail.z()));
		assertEquals(new ConnectionPoint(Kind.CLICKER_TAIL, slot.x(), slot.y(), slot.z(), slot.direction().opposite(), Turn.HALF), placed);
		assertEquals(9.6, slot.z() - tail.z(), 1e-9);
	}

	@Test
	@Timeout(300)
	void motorAdapters_scanAtTheirPlanes_findExactlyTheDeclaredPoints()
	{
		Features f = new Features(CSG, 1, RES);
		Probes probes = new Probes(CSG);
		List<Kind> all = List.of(Kind.values());
		MadePart tt = f.ttMotorAxleAdapterPart(2);
		assertScanFindsExactly(tt.points(), probes.scanPlanes(tt, all, 0, 4, 8, 12, 16, 20, 21.2, 24, 25.2, 28, 32, 32.2), tt.name());
		MadePart clicker = f.servoMotorClickerPart();
		assertScanFindsExactly(clicker.points(), probes.scanPlanes(clicker, all, -4, 0, 4, 8, 11), clicker.name());
		MadePart adapter = f.servoMotorAxleMountPart();
		assertScanFindsExactly(adapter.points(), probes.scanPlanes(adapter, all, 0, 4, 5.6, 8, 9.6), adapter.name());
		MadePart bb = f.servoMotorBallBearingClickerPart();
		assertScanFindsExactly(bb.points(), probes.scanPlanes(bb, all, 8, 4, 0, -4, -8, -9, -12, -13, -16, -20), bb.name());
	}

	@Test
	@Timeout(300)
	void motorKinds_findNothingOnABarAPlateOrABaseClicker()
	{
		Probes probes = new Probes(CSG);
		assertScanFindsExactly(List.of(), probes.scanLattice(new BasicBricks(CSG, 1.0, RES).bar(1, 1, 1), MOTOR_KINDS), "bar 1x1x1");
		assertScanFindsExactly(List.of(), probes.scanLattice(new PlatesOld(CSG, 1.0, RES).squarePlatePart(), MOTOR_KINDS), "SquarePlate");
		assertScanFindsExactly(List.of(), probes.scanLattice(new Clickers(CSG, 1.0, RES).baseClicker(), MOTOR_KINDS), "BaseClicker");
	}

	private static void assertDrawnPointsFit(MadePart part, MadePart fine, List<ConnectionPoint> expected, String name)
	{
		assertEquals(name, part.name());
		assertEquals(new HashSet<>(expected), new HashSet<>(part.points()), name + ": the declared points");
		assertEquals(part.points().size(), new HashSet<>(part.points()).size(), name + ": no point twice");
		assertEquals(fine.points(), part.points(), "the points do not depend on the resolution");
		List<String> failures = new Probes(CSG).checkAll(part);
		assertTrue(failures.isEmpty(), String.join("\n", failures));
	}

	private static void assertScanFindsExactly(List<ConnectionPoint> declared, Set<ConnectionPoint> found, String name)
	{
		Set<ConnectionPoint> undeclared = new HashSet<>(found);
		undeclared.removeAll(declared);
		Set<ConnectionPoint> notFound = new HashSet<>(declared);
		notFound.removeAll(found);
		assertTrue(undeclared.isEmpty() && notFound.isEmpty(),
				name + ": found but not declared: " + undeclared + "\ndeclared but not found: " + notFound);
	}
}
