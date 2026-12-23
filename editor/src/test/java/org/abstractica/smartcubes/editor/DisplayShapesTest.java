package org.abstractica.smartcubes.editor;

import org.abstractica.javacsg.Geometry3D;
import org.abstractica.javacsg.JavaCSG;
import org.abstractica.javacsg.JavaCSGFactory;
import org.abstractica.javacsg.impl.baseimpl.manifold.JavaCSGBaseManifoldImpl;
import org.abstractica.javacsg.impl.baseimpl.manifold.ffm.Manifold;
import org.abstractica.smartcubes.base.MadePart;
import org.abstractica.smartcubes.base.bricks.BasicBricks;
import org.abstractica.smartcubes.base.connection.ConnectionPoint;
import org.abstractica.smartcubes.base.connection.Direction;
import org.abstractica.smartcubes.base.connection.Kind;
import org.abstractica.smartcubes.baseline.ShapeCheck;
import org.abstractica.smartcubes.structure.FlatPlate;
import org.abstractica.smartcubes.structure.JointKind;
import org.abstractica.smartcubes.structure.JointRecipes;
import org.abstractica.smartcubes.structure.PartCatalogue;
import org.abstractica.smartcubes.structure.PlacedPart;
import org.abstractica.smartcubes.structure.Rotation;
import org.abstractica.smartcubes.structure.Stiffener;
import org.abstractica.smartcubes.structure.Structure;
import org.abstractica.smartcubes.structure.StructureFile;
import org.abstractica.smartcubes.structure.Vec3i;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.lang.ref.Reference;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The simplified shapes the page draws ({@link DisplayShapes}): few triangles, the part's outside in its place, and nothing of them in a print file. */
class DisplayShapesTest
{
	private static final JavaCSG CSG = JavaCSGFactory.createManifold();
	private static final Path STAND = Path.of("../SmartCubes/structures/printer-stand.txt");

	/** Each distinct part of {@code s} exact, by name, with the shape drawn for it. */
	private static Map<MadePart, Geometry3D> drawn(Structure s)
	{
		DisplayShapes display = new DisplayShapes(CSG, s.scale());
		List<PlacedPart> exact = s.parts(new JointRecipes(CSG, s.scale(), EditorStructure.ANGULAR_RESOLUTION)), coarse = display.coarseParts(s);
		Map<String, MadePart> byName = new LinkedHashMap<>();
		Map<MadePart, Geometry3D> all = new LinkedHashMap<>();
		for (int i = 0; i < exact.size(); i++)
		{
			assertEquals(exact.get(i).name(), coarse.get(i).name());
			MadePart part = exact.get(i).part();
			if (byName.putIfAbsent(part.name(), part) == null)
			{
				all.put(part, display.of(coarse.get(i).part()));
			}
		}
		return all;
	}

	/** The box of the shape drawn is the exact part's, but for balls left out and circles of fewer corners. */
	private static void sameOutside(MadePart part, Geometry3D shape)
	{
		double[] exact = ShapeCheck.boundingBox(part.shape()), box = ShapeCheck.boundingBox(shape);
		for (ConnectionPoint p : part.points())
		{
			if (p.kind() == Kind.BALL)
			{
				// the ball's 2 mm past the plate's face
				int k = p.direction().x != 0 ? 0 : p.direction().y != 0 ? 1 : 2;
				double face = k == 0 ? p.x() : k == 1 ? p.y() : p.z();
				boolean up = p.direction().x + p.direction().y + p.direction().z > 0;
				int side = up ? k + 3 : k;
				if (Math.abs(box[side] - face) < 1e-6 && Math.abs(exact[side] - face) < 2.5)
				{
					exact[side] = face;
				}
			}
		}
		assertArrayEquals(exact, box, 0.7, part.name());
	}

	/** The whole printer stand is under a tenth of the triangles its exact shapes are, and each part keeps its outside. */
	@Test
	void theStandIsATenthOfItsTriangles() throws Exception
	{
		Structure s = StructureFile.read(Files.readString(STAND), CSG, EditorStructure.ANGULAR_RESOLUTION);
		Map<MadePart, Geometry3D> drawn = drawn(s);
		Map<String, long[]> triangles = new HashMap<>();
		drawn.forEach((part, shape) ->
		{
			sameOutside(part, shape);
			triangles.put(part.name(), new long[] {TriangleMesh.of(CSG, part.shape()).triangleCount(), TriangleMesh.of(CSG, shape).triangleCount()});
		});
		long exact = 0, simple = 0;
		for (PlacedPart p : s.parts(new JointRecipes(CSG, s.scale(), EditorStructure.ANGULAR_RESOLUTION)))
		{
			exact += triangles.get(p.part().name())[0];
			simple += triangles.get(p.part().name())[1];
		}
		assertTrue(simple * 10 < exact, simple + " triangles drawn, " + exact + " exact");
		assertTrue(simple < 200_000, simple + " triangles drawn");

		// and it is these the page is sent
		EditorStructure e = EditorStructure.load(STAND);
		for (String id : e.meshIds())
		{
			assertEquals(triangles.get(id)[1] * 3, GlbFiles.read(e.glb(id)).json().get("accessors").get(1).get("count").asLong(), id);
		}
	}

	/**
	 * A plate is drawn with the same triangles whether or not the garbage collector has freed the plate it was cut from. JavaCSG
	 * frees a solid when nothing holds it any more, and Manifold, which works a shape out only when asked, then took another way
	 * to it: the same solid in 374 triangles or 372, by chance. Here the plate is freed by hand.
	 */
	@Test
	void aPlateIsDrawnTheSameWhenThePlateItWasCutFromIsFreed()
	{
		for (FlatPlate.Shape shape : FlatPlate.Shape.values())
		{
			MadePart held = new JointRecipes(CSG, 1.0, DisplayShapes.RESOLUTION).flatPlate(shape);
			byte[] whileHeld = TriangleMesh.of(CSG, new DisplayShapes(CSG, 1.0).of(held)).glb();
			MadePart freed = new JointRecipes(CSG, 1.0, DisplayShapes.RESOLUTION).flatPlate(shape);
			Geometry3D drawn = new DisplayShapes(CSG, 1.0).of(freed);
			assertNotSame(manifold(freed.shape()), manifold(drawn), "the plate itself is drawn: freeing it would free the drawing");
			manifold(freed.shape()).close();
			assertArrayEquals(whileHeld, TriangleMesh.of(CSG, drawn).glb(), shape.partName);
			Reference.reachabilityFence(held); // held until its drawing was worked out, above
		}
	}

	private static Manifold manifold(Geometry3D g)
	{
		return ((JavaCSGBaseManifoldImpl.Geometry3DImpl) g).getManifold();
	}

	/** Every kind of joint and stiffening plate, and an axle: parts the stand lacks have a shape too, in their place. */
	@Test
	void theOtherJointsPartsAreDrawnInTheirPlace()
	{
		BasicBricks bricks = new BasicBricks(CSG, 1.0, EditorStructure.ANGULAR_RESOLUTION);
		for (JointKind kind : JointKind.values())
		{
			Structure s = new Structure(1.0);
			s.place("lower", bricks.bar(3, 1, 1), Vec3i.ZERO, Rotation.IDENTITY);
			s.place("upper", bricks.bar(3, 1, 1), new Vec3i(0, 0, 2), Rotation.IDENTITY);
			s.join("lower", "upper", Vec3i.ZERO, Direction.Z_PLUS, kind);
			if (kind == JointKind.FIXED)
			{
				JointRecipes recipes = new JointRecipes(CSG, 1.0, EditorStructure.ANGULAR_RESOLUTION);
				List<Stiffener> fit = s.stiffenersThatFit(0, recipes);
				assertTrue(!fit.isEmpty());
				s.stiffen(0, fit.get(0));
			}
			Map<MadePart, Geometry3D> drawn = drawn(s);
			assertTrue(drawn.size() >= 3, kind + ": " + drawn.keySet());
			drawn.forEach(DisplayShapesTest::sameOutside);
		}
	}

	/** A hole is open where the exact part's is: a 6 mm pin along each hole's axis, 10 mm in from its opening, meets nothing. */
	@Test
	void theHolesOfBarsAndBracesAreOpen()
	{
		DisplayShapes display = new DisplayShapes(CSG, 1.0);
		PartCatalogue exact = new PartCatalogue(CSG, 1.0, EditorStructure.ANGULAR_RESOLUTION);
		for (String name : List.of("Cube1x1x1", "Cube4x1x1", "Cube3x2x2", "CrossBrick2x1x1", "CrossBrick5x1x1"))
		{
			MadePart part = exact.part(name);
			Geometry3D shape = display.of(part);
			sameOutside(part, shape);
			double all = volume(shape);
			for (ConnectionPoint p : part.points())
			{
				if (p.kind() == Kind.HOLE)
				{
					Direction d = p.direction();
					Geometry3D pin = CSG.box3D(d.x != 0 ? 20 : 4, d.y != 0 ? 20 : 4, d.z != 0 ? 20 : 4, true);
					pin = CSG.translate3D(p.x(), p.y(), p.z()).transform(pin);
					assertEquals(all, volume(CSG.difference3D(shape, pin)), 0.01, name + "'s hole at " + p);
				}
			}
		}
	}

	private static double volume(Geometry3D g)
	{
		TriangleMesh m = TriangleMesh.of(CSG, g);
		float[] v = m.positions();
		double six = 0;
		for (int t = 0; t < m.triangleCount(); t++)
		{
			int a = 3 * m.indices()[3 * t], b = 3 * m.indices()[3 * t + 1], c = 3 * m.indices()[3 * t + 2];
			six += v[a] * ((double) v[b + 1] * v[c + 2] - (double) v[b + 2] * v[c + 1])
					- v[a + 1] * ((double) v[b] * v[c + 2] - (double) v[b + 2] * v[c])
					+ v[a + 2] * ((double) v[b] * v[c + 1] - (double) v[b + 1] * v[c]);
		}
		return six / 6;
	}

	/** The print files hold the generators' own parts at the print resolution, byte for byte, whatever the page was sent. */
	@Test
	void thePrintFilesAreTheExactParts(@TempDir Path dir) throws Exception
	{
		BasicBricks bricks = new BasicBricks(CSG, 1.0, EditorStructure.ANGULAR_RESOLUTION);
		Structure s = new Structure(1.0);
		s.place("lower", bricks.bar(2, 1, 1), Vec3i.ZERO, Rotation.IDENTITY);
		s.place("upper", bricks.bar(2, 1, 1), new Vec3i(0, 0, 2), Rotation.IDENTITY);
		s.join("lower", "upper", Vec3i.ZERO, Direction.Z_PLUS, JointKind.FIXED);
		Path file = dir.resolve("two.txt");
		StructureFile.save(s, file);
		EditorStructure e = EditorStructure.load(file);
		for (String id : e.meshIds())
		{
			e.glb(id);
		}
		e.printFiles(dir.resolve("print"));
		Structure fine = StructureFile.read(Files.readString(file), CSG, EditorStructure.PRINT_RESOLUTION);
		int compared = 0;
		for (PlacedPart p : fine.parts(new JointRecipes(CSG, 1.0, EditorStructure.PRINT_RESOLUTION)))
		{
			Path own = dir.resolve("own.stl");
			CSG.saveSTL(own.toString(), p.part().printShape());
			assertArrayEquals(Files.readAllBytes(own), Files.readAllBytes(dir.resolve("print").resolve(p.part().name() + ".stl")), p.part().name());
			compared++;
		}
		assertEquals(5, compared, "two bars, a clicker and two plates");
	}
}
