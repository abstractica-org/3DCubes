package org.abstractica.smartcubes;

import org.abstractica.javacsg.Geometry3D;
import org.abstractica.javacsg.JavaCSG;
import org.abstractica.javacsg.JavaCSGFactory;
import org.abstractica.smartcubes.bambustuff.NamePlate;
import org.abstractica.smartcubes.bambustuff.PrinterStand;
import org.abstractica.smartcubes.base.Clickers;
import org.abstractica.smartcubes.base.Features;
import org.abstractica.smartcubes.base.bricks.BasicBricks;
import org.abstractica.smartcubes.base.bricks.CrossBricks;
import org.abstractica.smartcubes.base.plates.PlatesOld;
import org.abstractica.smartcubes.scale1.ballbearings.BBAxlesAndPlates;
import org.abstractica.smartcubes.scale1.ballbearings.BBAxlesAndPlatesOld;
import org.abstractica.smartcubes.scale1.motorbricks.dc.ttmotor.TTMotorBrick8x1x1Bolts;
import org.abstractica.smartcubes.scale1.motorbricks.servo.mg996r.MG996RBrick;
import org.abstractica.smartcubes.wheels.Wheels;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

/**
 * Makes every SmartCubes part that had a committed STL in {@code FinalParts/}
 * into {@code build/parts/<same relative path>}. It never writes into
 * {@code FinalParts/}. The printed STLs themselves are no longer in git (PLAN.md,
 * phase 5): they are kept, byte for byte, in the GitHub release
 * {@code printed-baseline-2026-12}, and their numbers in {@code baseline/parts.tsv}.
 * Run from {@code SmartCubes/}:
 *
 * <pre>
 * mvn -q -o compile org.codehaus.mojo:exec-maven-plugin:3.5.0:java \
 *     -Dexec.mainClass=org.abstractica.smartcubes.Generate [-Dexec.args="[--backend openscad] [Cube1x1x1]"]
 * </pre>
 *
 * (The pom does not declare the exec plugin, so the short {@code exec:java} cannot
 * resolve its version offline; the full coordinates work.)
 *
 * The optional argument is a substring of the part's path; only matching parts
 * are made. {@code --list} prints the parts and their sources without making them.
 * <p>
 * Each entry calls only existing public methods of the part classes, with the
 * parameters found for the committed file (the mains and {@code git log -p}
 * around the date the STL was committed). Where a hand export was turned for
 * printing in the OpenSCAD view (e.g. {@code rotate3DX(90)} in a main), the
 * same turn is applied here, so the bounding boxes can be compared. Parts that
 * the current code cannot make are listed with the reason; see
 * {@code baseline/README.md}.
 * <p>
 * Backend (PLAN.md, phase 6): JavaCSG {@code main} with Manifold, in-process, so
 * nothing needs to be installed. {@code --backend openscad} makes the parts with
 * JavaCSG's OpenSCAD backend instead (the path that made the printed parts) into
 * {@code build/parts-openscad/}, for {@code Backends}, which compares the two. That
 * backend needs OpenSCAD, found from the environment variable or system property
 * {@code OPENSCAD}, else {@code openscad} on PATH, else
 * {@code ~/.local/opt/openscad/openscad}.
 */
public final class Generate
{
	public static final String OUT_DIR = "build/parts";
	public static final String OPENSCAD_OUT_DIR = "build/parts-openscad";

	/** The two JavaCSG backends: Manifold (the default since phase 6) and OpenSCAD (the one that made the printed parts). */
	public enum Backend
	{
		MANIFOLD, OPENSCAD;

		public JavaCSG create()
		{
			return this == MANIFOLD ? JavaCSGFactory.createManifold() : JavaCSGFactory.createOpenSCAD();
		}

		public String outDir()
		{
			return this == MANIFOLD ? OUT_DIR : OPENSCAD_OUT_DIR;
		}
	}

	/** One committed part: how to make it, or why it cannot be made. */
	public record Part(String path, String source, Function<JavaCSG, Geometry3D> make, String cannot)
	{
		public boolean generable()
		{
			return make != null;
		}
	}

	private Generate()
	{
	}

	private static Part part(String path, String source, Function<JavaCSG, Geometry3D> make)
	{
		return new Part(path, source, make, null);
	}

	private static Part cannot(String path, String source, String reason)
	{
		return new Part(path, source, null, reason);
	}

	private static Geometry3D rotX90(JavaCSG csg, Geometry3D g)
	{
		return csg.rotate3DX(csg.degrees(90)).transform(g);
	}

	/** Every part that had a committed STL under FinalParts/ (a row of baseline/parts.tsv), in path order. */
	public static List<Part> parts()
	{
		List<Part> p = new ArrayList<>();

		// --- BBAndAxles ---------------------------------------------------------------------------------------
		// Axle1 (6c35762, 2024-01-26): the committed mesh is the older BBAxlesAndPlatesOld.axle(1) (length 8n+17.2,
		// no long slit), turned, at 256; since phase 3 BBAxlesAndPlates.axle(1,false) makes exactly that.
		p.add(part("BBAndAxles/Axle1.stl", "BBAxlesAndPlates(csg,256).axle(1,false)",
				csg -> new BBAxlesAndPlates(csg, 256).axle(1, false)));
		// 2023-10-25 axles (a688bcc) come from the code that is now BBAxlesAndPlatesOld, at 128.
		p.add(part("BBAndAxles/Axle11.stl", "BBAxlesAndPlatesOld(csg,128).axle(11), rotate3DX(90)",
				csg -> rotX90(csg, new BBAxlesAndPlatesOld(csg, 128).axle(11))));
		// Axle5 (6c35762), Axle9 and Axle13 (004501f): the committed meshes have the double-slit end profile (they
		// start at y=+0.4) but no bottom slit, and Axle5 has no long slit either: states of the code that were never
		// committed. axle(n,false) is the nearest the current code makes; reported as differing
		// from the printed files, and pinned to this output (baseline/code-pins.tsv) by Tog's ruling of 2026-12-10.
		p.add(part("BBAndAxles/Axle13.stl", "BBAxlesAndPlates(csg,256).axle(13,false)",
				csg -> new BBAxlesAndPlates(csg, 256).axle(13, false)));
		p.add(part("BBAndAxles/Axle5.stl", "BBAxlesAndPlates(csg,256).axle(5,false)",
				csg -> new BBAxlesAndPlates(csg, 256).axle(5, false)));
		p.add(part("BBAndAxles/Axle6.stl", "BBAxlesAndPlatesOld(csg,128).axle(6), rotate3DX(90)",
				csg -> rotX90(csg, new BBAxlesAndPlatesOld(csg, 128).axle(6))));
		p.add(part("BBAndAxles/Axle7.stl", "BBAxlesAndPlatesOld(csg,128).axle(7), rotate3DX(90)",
				csg -> rotX90(csg, new BBAxlesAndPlatesOld(csg, 128).axle(7))));
		p.add(part("BBAndAxles/Axle8.stl", "BBAxlesAndPlatesOld(csg,128).axle(8), rotate3DX(90)",
				csg -> rotX90(csg, new BBAxlesAndPlatesOld(csg, 128).axle(8))));
		p.add(part("BBAndAxles/Axle9.stl", "BBAxlesAndPlates(csg,256).axle(9,false)",
				csg -> new BBAxlesAndPlates(csg, 256).axle(9, false)));
		p.add(part("BBAndAxles/AxleLock.stl", "BBAxlesAndPlates(csg,256).axleLock()",
				csg -> new BBAxlesAndPlates(csg, 256).axleLock()));
		// BBDummy and BBSpacer (a688bcc) were exported before small edits that were committed with them: the committed
		// BBDummy has a ~8.3 mm bore (code: 8.4) and BBSpacer is 10 mm wide (code: 10.4). Reported as differing; pinned to the code (code-pins.tsv).
		p.add(part("BBAndAxles/BBDummy.stl", "BBAxlesAndPlatesOld(csg,128).bbDummy()",
				csg -> new BBAxlesAndPlatesOld(csg, 128).bbDummy()));
		p.add(part("BBAndAxles/BBExtension.stl", "BBAxlesAndPlatesOld(csg,128).bbExtension()",
				csg -> new BBAxlesAndPlatesOld(csg, 128).bbExtension()));
		p.add(part("BBAndAxles/BBExtensionRingA.stl", "BBAxlesAndPlates(csg,256).bbExtensionRingA()",
				csg -> new BBAxlesAndPlates(csg, 256).bbExtensionRingA()));
		p.add(part("BBAndAxles/BBExtensionRingB.stl", "BBAxlesAndPlates(csg,256).bbExtensionRingB()",
				csg -> new BBAxlesAndPlates(csg, 256).bbExtensionRingB()));
		p.add(part("BBAndAxles/BBExtensionRingC.stl", "BBAxlesAndPlates(csg,256).bbExtensionRingC()",
				csg -> new BBAxlesAndPlates(csg, 256).bbExtensionRingC()));
		p.add(part("BBAndAxles/BBExtensionRingD.stl", "BBAxlesAndPlates(csg,256).bbExtensionRingD()",
				csg -> new BBAxlesAndPlates(csg, 256).bbExtensionRingD()));
		p.add(part("BBAndAxles/BBPlate.stl", "BBAxlesAndPlates(csg,256).bbPlate()",
				csg -> new BBAxlesAndPlates(csg, 256).bbPlate()));
		p.add(part("BBAndAxles/BBPlateAxelFree.stl", "BBAxlesAndPlates(csg,256).bbPlateAxleFree()",
				csg -> new BBAxlesAndPlates(csg, 256).bbPlateAxleFree()));
		// BBPlateAxelLock (6c35762) predates the long slit in the axle cutout (004501f); the old cutout lives on
		// in BBAxlesAndPlatesOld.bbPlate2AxleLock().
		p.add(part("BBAndAxles/BBPlateAxelLock.stl", "BBAxlesAndPlatesOld(csg,256).bbPlate2AxleLock()",
				csg -> new BBAxlesAndPlatesOld(csg, 256).bbPlate2AxleLock()));
		p.add(part("BBAndAxles/BBSimplePlate.stl", "BBAxlesAndPlates(csg,256).bbSimplePlate()",
				csg -> new BBAxlesAndPlates(csg, 256).bbSimplePlate()));
		p.add(part("BBAndAxles/BBSingleSupportPlate.stl", "BBAxlesAndPlatesOld(csg,128).bbExtensionSingleSupportPlate()",
				csg -> new BBAxlesAndPlatesOld(csg, 128).bbExtensionSingleSupportPlate()));
		p.add(part("BBAndAxles/BBSpacer.stl", "BBAxlesAndPlatesOld(csg,128).bbThinSpacer()",
				csg -> new BBAxlesAndPlatesOld(csg, 128).bbThinSpacer()));
		p.add(part("BBAndAxles/SlittedAxle9.stl", "BBAxlesAndPlates(csg,256).axle(9,true)",
				csg -> new BBAxlesAndPlates(csg, 256).axle(9, true)));
		p.add(part("BBAndAxles/SlittedBBPlateAxelLock.stl", "BBAxlesAndPlates(csg,256).bbPlateAxleLock()",
				csg -> new BBAxlesAndPlates(csg, 256).bbPlateAxleLock()));

		// --- BambuLab -----------------------------------------------------------------------------------------
		p.add(part("BambuLab/PrinterStand.stl", "PrinterStand(csg,1,128).printerStand()",
				csg -> new PrinterStand(csg, 1, 128).printerStand()));

		// --- Clickers (a688bcc, Features main at 128, turned with rotate3DX(90): the print turn of Clickers) ---
		p.add(part("Clickers/BaseClicker.stl", "Clickers(csg,1,128).baseClicker().printShape()",
				csg -> new Clickers(csg, 1, 128).baseClicker().printShape()));
		p.add(part("Clickers/DoubleBaseClicker.stl", "Clickers(csg,1,128).doubleBaseClicker(1,1).printShape()",
				csg -> new Clickers(csg, 1, 128).doubleBaseClicker(1, 1).printShape()));
		p.add(part("Clickers/DoubleBaseClicker3x3.stl", "Clickers(csg,1,128).doubleBaseClicker(3,3).printShape()",
				csg -> new Clickers(csg, 1, 128).doubleBaseClicker(3, 3).printShape()));

		// --- CrossBricks (CrossBricks main: 128) --------------------------------------------------------------
		for (int i = 2; i <= 12; i++)
		{
			int n = i;
			p.add(part("CrossBricks/CrossBrick" + n + "x1x1.stl", "CrossBricks(csg,1,128).crossBrick(" + n + ",1,1)",
					csg -> new CrossBricks(csg, 1.0, 128).crossBrick(n, 1, 1)));
		}

		// --- Cubes (BasicBricks main: 128) --------------------------------------------------------------------
		for (int i = 1; i <= 12; i++)
		{
			int n = i;
			p.add(part("Cubes/Cube" + n + "x1x1.stl", "BasicBricks(csg,1,128).bar(" + n + ",1,1).printShape()",
					csg -> new BasicBricks(csg, 1.0, 128).bar(n, 1, 1).printShape()));
		}

		// --- Motors -------------------------------------------------------------------------------------------
		p.add(part("Motors/MG996R/ServoBallBearingClicker.stl", "Features(csg,1,128).getServoMotorBallBearingClicker()",
				csg -> new Features(csg, 1, 128).getServoMotorBallBearingClicker()));
		p.add(part("Motors/MG996R/ServoBrick.stl", "MG996RBrick().getGeometry(csg,1,128)",
				csg -> new MG996RBrick().getGeometry(csg, 1, 128)));
		p.add(part("Motors/MG996R/ServoMotorAdapter.stl", "Features(csg,1,128).getServoMotorAxelMount()",
				csg -> new Features(csg, 1, 128).getServoMotorAxelMount()));
		p.add(part("Motors/MG996R/ServoMotorClicker.stl", "Features(csg,1,128).getServoMotorClicker()",
				csg -> new Features(csg, 1, 128).getServoMotorClicker()));
		p.add(part("Motors/TTMotor/TTMotorAxle2.stl", "Features(csg,1,128).getTTMotorAxleAdapter(2)",
				csg -> new Features(csg, 1, 128).getTTMotorAxleAdapter(2)));
		// TTMotorBrick.stl is the variant with bolt-and-nut cutouts: TTMotorBrick8x1x1Bolts matches it (volume within
		// 0.002 %), the plain TTMotorBrick8x1x1 has 3.7 % more volume.
		p.add(part("Motors/TTMotor/TTMotorBrick.stl", "TTMotorBrick8x1x1Bolts().getGeometry(csg,1,128)",
				csg -> new TTMotorBrick8x1x1Bolts().getGeometry(csg, 1, 128)));

		// --- NamePlates (NamePlate main: length 5, text "P1S n", 128) -----------------------------------------
		for (int i = 1; i <= 11; i++)
		{
			String name = "P1S " + i;
			String dir = "NamePlates/P1S_" + i + "/";
			p.add(part(dir + "NamePlateP1S_" + i + ".stl", "NamePlate(csg,1,128).namePlate(5,\"" + name + "\",false)",
					csg -> new NamePlate(csg, 1, 128).namePlate(5, name, false)));
			p.add(part(dir + "TextP1S_" + i + ".stl", "NamePlate(csg,1,128).namePlate(5,\"" + name + "\",true)",
					csg -> new NamePlate(csg, 1, 128).namePlate(5, name, true)));
		}

		// --- Plates (PlatesOld; main at 128 on 2023-10-25, 256 on 2024-01-26) ----------------------------------
		p.add(part("Plates/InsideCornerPlate1x1.stl", "PlatesOld(csg,1,128).insideCorner(1,1)",
				csg -> new PlatesOld(csg, 1.0, 128).insideCorner(1, 1)));
		p.add(part("Plates/LongPlate2.stl", "PlatesOld(csg,1,256).longPlate(2,false)",
				csg -> new PlatesOld(csg, 1.0, 256).longPlate(2, false)));
		p.add(part("Plates/LongPlate2_el.stl", "PlatesOld(csg,1,128).longPlate(2,true)",
				csg -> new PlatesOld(csg, 1.0, 128).longPlate(2, true)));
		p.add(part("Plates/LongPlate3_el.stl", "PlatesOld(csg,1,128).longPlate(3,true)",
				csg -> new PlatesOld(csg, 1.0, 128).longPlate(3, true)));
		p.add(part("Plates/LongPlate4_el.stl", "PlatesOld(csg,1,128).longPlate(4,true)",
				csg -> new PlatesOld(csg, 1.0, 128).longPlate(4, true)));
		p.add(part("Plates/OutsideCornerPlate2x2.stl", "PlatesOld(csg,1,128).outsideCorner(2,2)",
				csg -> new PlatesOld(csg, 1.0, 128).outsideCorner(2, 2)));
		p.add(part("Plates/PlateOfCorners.stl", "PlatesOld(csg,1,128).printPlateOfCorners()",
				csg -> new PlatesOld(csg, 1.0, 128).printPlateOfCorners()));
		// An L of three tiles (centre, +x, +y), moved so its corner is at the origin as in the committed file.
		p.add(part("Plates/SideCornerPlate2x2.stl", "PlatesOld(csg,1,128).sidePlate(0,1,0,1), translate(12,12,0)",
				csg -> csg.translate3D(12, 12, 0).transform(new PlatesOld(csg, 1.0, 128).sidePlate(0, 1, 0, 1))));
		p.add(part("Plates/SinglePlate.stl", "PlatesOld(csg,1,128).simplePlate(1,1,false), translate(-12,-12,0)",
				csg -> csg.translate3D(-12, -12, 0).transform(new PlatesOld(csg, 1.0, 128).simplePlate(1, 1, false))));
		p.add(part("Plates/SquarePlate.stl", "PlatesOld(csg,1,128).squarePlate()",
				csg -> new PlatesOld(csg, 1.0, 128).squarePlate()));
		p.add(part("Plates/TurnPlate.stl", "PlatesOld(csg,1,128).turnPlate()",
				csg -> new PlatesOld(csg, 1.0, 128).turnPlate()));

		// --- Wheels (Wheels main: 128; wheel(24,200,8,4,8)) ----------------------------------------------------
		p.add(part("Wheels/Tire.stl", "Wheels(csg,128).tire(24,200,8,4,8)",
				csg -> new Wheels(csg, 128).tire(24, 200, 8, 4, 8)));
		p.add(part("Wheels/Wheel.stl", "Wheels(csg,128).wheel(24,200,8,4,8)",
				csg -> new Wheels(csg, 128).wheel(24, 200, 8, 4, 8)));
		return p;
	}

	public static void main(String[] args) throws Exception
	{
		boolean list = false;
		String filter = null;
		Backend backend = Backend.MANIFOLD;
		for (int i = 0; i < args.length; i++)
		{
			String a = args[i];
			if (a.equals("--list"))
			{
				list = true;
			}
			else if (a.equals("--backend"))
			{
				if (i + 1 >= args.length)
				{
					System.err.println("--backend needs a value: manifold or openscad");
					System.exit(2);
				}
				String b = args[++i];
				switch (b)
				{
					case "manifold" -> backend = Backend.MANIFOLD;
					case "openscad" -> backend = Backend.OPENSCAD;
					default ->
					{
						System.err.println("Unknown backend \"" + b + "\": manifold or openscad");
						System.exit(2);
					}
				}
			}
			else
			{
				filter = a;
			}
		}
		List<Part> selected = new ArrayList<>();
		for (Part part : parts())
		{
			if (filter == null || part.path().contains(filter))
			{
				selected.add(part);
			}
		}
		if (selected.isEmpty())
		{
			System.err.println("No part matches \"" + filter + "\"");
			System.exit(2);
		}
		if (list)
		{
			for (Part part : selected)
			{
				System.out.println(part.path() + "\t" + (part.generable() ? part.source() : "CANNOT: " + part.cannot()));
			}
			return;
		}
		if (!new File("baseline/parts.tsv").isFile())
		{
			System.err.println("Run Generate from SmartCubes/ (no baseline/parts.tsv in " + new File("").getAbsolutePath() + ")");
			System.exit(2);
		}
		if (backend == Backend.OPENSCAD)
		{
			try
			{
				setUpOpenSCAD();
			}
			catch (IllegalStateException e)
			{
				System.err.println(e.getMessage());
				System.exit(2);
			}
		}
		String outDir = backend.outDir();
		int ok = 0, failed = 0, skipped = 0;
		for (Part part : selected)
		{
			if (!part.generable())
			{
				System.out.println("SKIP " + part.path() + ": " + part.cannot());
				skipped++;
				continue;
			}
			long t0 = System.nanoTime();
			try
			{
				make(part, Path.of(outDir, part.path()), backend);
				System.out.printf(Locale.ROOT, "OK   %s (%.1f s)%n", part.path(), (System.nanoTime() - t0) / 1e9);
				ok++;
			}
			catch (Throwable t)
			{
				System.out.printf(Locale.ROOT, "FAIL %s (%.1f s): %s%n", part.path(), (System.nanoTime() - t0) / 1e9, t);
				failed++;
			}
			System.out.flush();
		}
		System.out.println("Generated " + ok + ", failed " + failed + ", not generable " + skipped + " (" + backend.name().toLowerCase(Locale.ROOT)
				+ ", into " + outDir + "/)");
		if (failed > 0)
		{
			System.exit(1);
		}
	}

	/**
	 * Makes one part and saves it as an STL at {@code out} (the folders are created). A file left from
	 * an earlier run is deleted first, and on failure, so a stale or half-written file never stays behind.
	 * Uses the Manifold backend, which needs nothing installed.
	 */
	public static void make(Part part, Path out) throws Exception
	{
		make(part, out, Backend.MANIFOLD);
	}

	/**
	 * As {@link #make(Part, Path)}, with the given backend. For {@link Backend#OPENSCAD}, call
	 * {@link #setUpOpenSCAD()} once before.
	 */
	public static void make(Part part, Path out, Backend backend) throws Exception
	{
		if (!part.generable())
		{
			throw new IllegalArgumentException(part.path() + " cannot be generated: " + part.cannot());
		}
		Files.createDirectories(out.toAbsolutePath().getParent());
		Files.deleteIfExists(out);
		try
		{
			JavaCSG csg = backend.create();
			Geometry3D g = part.make().apply(csg);
			csg.saveSTL(out.toString(), g);
		}
		catch (Throwable t)
		{
			Files.deleteIfExists(out);
			throw t;
		}
		if (!Files.isRegularFile(out))
		{
			throw new IllegalStateException("No STL written for " + part.path() + " at " + out);
		}
	}

	/**
	 * Points the CmdLine shadow at an OpenSCAD executable; only {@link Backend#OPENSCAD} needs one.
	 *
	 * @throws IllegalStateException with a message saying what to set, when none is found
	 */
	public static void setUpOpenSCAD()
	{
		String p = System.getProperty("OPENSCAD");
		if (p == null || p.isBlank())
		{
			p = System.getenv("OPENSCAD");
		}
		if (p != null && !p.isBlank())
		{
			if (!new File(p).canExecute())
			{
				throw new IllegalStateException("OPENSCAD is set to " + p + ", which is not an executable file.");
			}
			return;
		}
		for (String dir : System.getenv().getOrDefault("PATH", "").split(File.pathSeparator))
		{
			if (new File(dir, "openscad").canExecute())
			{
				return; // "openscad" on PATH works as is
			}
		}
		File fallback = new File(System.getProperty("user.home"), ".local/opt/openscad/openscad");
		if (fallback.canExecute())
		{
			System.setProperty("OPENSCAD", fallback.getAbsolutePath());
			return;
		}
		throw new IllegalStateException("No OpenSCAD found: set OPENSCAD=/path/to/openscad, or put openscad on PATH.");
	}
}
