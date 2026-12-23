package org.abstractica.smartcubes.structure;

import org.abstractica.javacsg.Geometry3D;
import org.abstractica.javacsg.JavaCSG;
import org.abstractica.smartcubes.base.Clickers;
import org.abstractica.smartcubes.base.Features;
import org.abstractica.smartcubes.base.MadePart;
import org.abstractica.smartcubes.base.connection.Direction;
import org.abstractica.smartcubes.base.connection.Kind;
import org.abstractica.smartcubes.base.plates.PlatesOld;
import org.abstractica.smartcubes.base.plates.SimplePlates;
import org.abstractica.smartcubes.base.plates.Vector2i;
import org.abstractica.smartcubes.baseline.ShapeCheck;
import org.abstractica.smartcubes.scale1.ballbearings.BBAxlesAndPlates;
import org.abstractica.smartcubes.scale1.ballbearings.BBAxlesAndPlatesOld;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;

/**
 * The recipes (PLAN.md, "The model behind phases 7–9", layer 3): each kind of joint becomes real parts, placed on
 * the quarter-cell lattice in the half cell between the two parts' faces.
 * <ul>
 * <li>{@link JointKind#FIXED}: double clicker + square plate + square plate (Tog's first assembly,
 * {@code ThreeAssembliesTest} case 1). Each plate's balls sit in the dimples round the hole of the part it lies on,
 * and its cross pocket holds the clicker's base: both parts are held to the clicker, so the joint is rigid.</li>
 * <li>{@link JointKind#ROTATING_PLAIN}: double clicker + square plate on {@code a} + turn plate on {@code b} (case 2).
 * The clicker is held to {@code a}; {@code b} turns on the clicker's round tip, the turn plate between them.</li>
 * <li>{@link JointKind#ROTATING_BEARING}: {@code BBPlate} on each part, the 16 mm thrust bearing between them, and a
 * free insert ({@code BBPlateAxelFree}) in each plate's cross pocket with its boss in the part's hole. Each plate's balls
 * hold it to its part; the two parts turn on the bearing.</li>
 * </ul>
 * The double clicker ({@code Clickers.doubleBaseClicker(1, 1)}) has its two bases in the middle of the half cell
 * and its tips in the two parts' holes. The square plate is the catalogue's {@code SinglePlate}
 * ({@code PlatesOld.simplePlatePart(1, 1, false, null)}: as made 24 by 24 by 4 · scale mm from the origin, its cross
 * pocket at (12, 12, 0) facing -z, four balls on top), the turn plate {@code TurnPlate} ({@code turnPlatePart}: a
 * 24 · scale mm disc on the axis, z = 0 to 4 · scale, its round pocket at z = 4 facing +z).
 * <p>
 * The bearing joint's parts are fixed millimetres (the bearing is bought), so this recipe is for the 16 mm grid only
 * ({@link #BEARING_SCALE}). Its stack by the code's numbers: the plates' seats are 5.2 mm apart and the bearing is 5 mm,
 * so the bearing has 0.1 mm of play on each side.
 * <p>
 * The axle that holds a bearing joint together along its axis ({@link #axleParts}, Tog's ruling of 2026-12-13,
 * {@code decisions/2026-12-12-what-holds-the-ends-of-the-axle.md}): it cannot end inside the joint, since a part's
 * hole narrows to 9 mm from 3 mm in and the axle's head is wider (10.1 mm). So it runs through both parts, and a
 * {@code BBPlate} and a thrust bearing lie on each part's far face, where the axle leaves it: the head rests on one of
 * those bearings and the snap end catches on the other. Its length comes from the parts ({@link #axleLength}), so the
 * structure finds the far faces ({@link Structure#axles}); bearing joints in a line on one axis share one axle. Not
 * yet: the driven bearing joint (a lock insert on the side that passes the turning force).
 * <p>
 * A joint's stiffening plates ({@link Stiffener}) are added by {@link #stiffenerParts}: the catalogue's plate and a base
 * clicker ({@code BaseClicker}) per tile. Where a tile lies on the face of another joint, the tile takes the place of
 * that joint's own plate and the joint's double clicker goes through it, so no base clicker is needed there. It can
 * when its pocket is the one that plate has ({@link #plateOn}): a flat plate's tile is the square plate with
 * something at its edges, and a bent corner's has the turn plate's round pocket.
 */
public final class JointRecipes
{
	/** The square plate's pocket as made, in quarter cells: (12, 12, 0) · scale mm. */
	private static final Vec3i SQUARE_POCKET = new Vec3i(3, 3, 0);

	/** The one scale the bearing joint is made for: the 16 mm grid. */
	public static final double BEARING_SCALE = 1;

	/** As made: the bearing plate's face that lies on the bar, the insert's plane on that face, the bearing's middle. */
	private static final double PLATE_FACE = 3.6, INSERT_FACE = 1.4, BEARING_MIDDLE = 2.5;

	/**
	 * For the axle (mm): the bearing plate's seat lies 1.4 out from the face the plate is on (its face at z = 3.6 as made,
	 * the seat at 2.2), the bearing is 5 thick, and the axle's head top is at z = 1.8 as made. Head to snap lip, axle
	 * {@code n} is {@code 8n - 2.8} long ({@code BBAxlesAndPlates.axlePart}).
	 */
	private static final double SEAT = 1.4, BEARING_HEIGHT = 5, AXLE_HEAD_TOP = 1.8;

	/** How far the axle's snap lip lies past the far bearing (mm): the play along the axle, as the printed axles have it. */
	public static final double AXLE_PLAY = 0.4;

	/** Where a bearing joint's axle leaves its two parts: {@code a}'s far face and {@code b}'s, in quarter cells, on the joint's axis. */
	public record AxleEnds(Vec3i a, Vec3i b)
	{
	}

	private final JavaCSG csg;
	private final double scale;
	private final MadePart clicker;
	private final MadePart squarePlate;
	private final MadePart turnPlate;
	private final MadePart bearingPlate;
	private final MadePart freeInsert;
	private final MadePart bearing;
	private final MadePart baseClicker;
	private final Map<Stiffener.Shape, MadePart> stiffenerPlates;
	private final int angularResolution;
	/** The flat plates ({@link FlatPlate}), made when first asked for. */
	private final Map<FlatPlate.Shape, MadePart> flatPlates = new EnumMap<>(FlatPlate.Shape.class);
	/** The axles by length, made when first asked for. */
	private final Map<Integer, MadePart> axles = new HashMap<>();
	/** A placed solid and its bounding box, by what it is made from: see {@link #placedSolid}. */
	public record PlacedSolid(Geometry3D solid, double[] box) {}
	private record SolidKey(Geometry3D shape, Rotation rotation, Vec3i offset, double lift, double quarter) {}
	/** Solids kept beyond one for each part of the largest structure measured, for undoing the last clicks fast. */
	private static final int SPARE_SOLIDS = 64;
	private int solidsKept = SPARE_SOLIDS;
	/** Placed solids last asked for, the oldest dropped past {@link #solidsKept}: a bar's holds megabytes outside Java's heap. */
	private final Map<SolidKey, PlacedSolid> solids = new LinkedHashMap<>(256, 0.75f, true)
	{
		@Override
		protected boolean removeEldestEntry(Map.Entry<SolidKey, PlacedSolid> eldest)
		{
			return size() > solidsKept;
		}
	};

	public JointRecipes(JavaCSG csg, double scale, int angularResolution)
	{
		this.csg = csg;
		this.scale = scale;
		this.angularResolution = angularResolution;
		PlatesOld plates = new PlatesOld(csg, scale, angularResolution);
		this.clicker = new Clickers(csg, scale, angularResolution).doubleBaseClicker(1, 1);
		MadePart square = plates.simplePlatePart(1, 1, false, null);
		// under the catalogue's name for it, which a parts list shows
		this.squarePlate = new MadePart("SinglePlate", square.shape(), square.points(), square.printTurn());
		this.turnPlate = plates.turnPlatePart();
		this.baseClicker = new Clickers(csg, scale, angularResolution).baseClicker();
		MadePart sideCorner = plates.sidePlatePart(0, 1, 0, 1);
		this.stiffenerPlates = Map.of(Stiffener.Shape.LONG, plates.longPlatePart(2, false),
				Stiffener.Shape.SIDE_CORNER, new MadePart("SideCornerPlate2x2", sideCorner.shape(), sideCorner.points(), sideCorner.printTurn()),
				Stiffener.Shape.INSIDE_CORNER, plates.insideCornerPart(1, 1), Stiffener.Shape.OUTSIDE_CORNER, plates.outsideCornerPart(2, 2));
		BBAxlesAndPlates bearings = new BBAxlesAndPlates(csg, angularResolution);
		this.bearingPlate = bearings.bbPlatePart();
		this.freeInsert = bearings.bbPlateAxleFreePart();
		this.bearing = new BBAxlesAndPlatesOld(csg, angularResolution).bbDummyPart();
	}

	/**
	 * {@code p}'s solid where it sits ({@link PlacedPart#solid}) and its bounding box, made once for each shape (the very
	 * object), turn, offset, lift and lattice step, and kept: the editor's check after a click measures one part against
	 * its neighbours, and making all 600 of the printer stand's solids again took seconds per click (2026-12-16).
	 */
	public synchronized PlacedSolid placedSolid(PlacedPart p, double quarter)
	{
		return solids.computeIfAbsent(new SolidKey(p.part().shape(), p.rotation(), p.offset(), p.lift(), quarter), k ->
		{
			Geometry3D g = p.solid(csg, quarter);
			return new PlacedSolid(g, ShapeCheck.boundingBox(g));
		});
	}

	/** Makes room to keep the solids of a structure of {@code parts} parts ({@link #placedSolid}). */
	synchronized void keepSolidsOf(int parts)
	{
		solidsKept = Math.max(solidsKept, parts + SPARE_SOLIDS);
	}

	/** How many placed solids are kept now. */
	synchronized int solidsKeptNow()
	{
		return solids.size();
	}

	/** What the recipes' parts were made with; a structure's placed parts must come from the same backend. */
	public JavaCSG csg()
	{
		return csg;
	}

	public double scale()
	{
		return scale;
	}

	/** Whether a part is only the stand-in for something bought: the thrust bearing's. */
	public boolean bought(MadePart part)
	{
		return part.name().equals(bearing.name());
	}

	/** The two faces the joint takes: a's toward b and b's back at a. */
	public static List<Stiffener.Face> faces(Joint j)
	{
		return List.of(new Stiffener.Face(j.faceA(), j.toward()), new Stiffener.Face(j.faceB(), j.toward().opposite()));
	}

	/**
	 * The pocket of the plate the joint has on one of its two {@link #faces}: {@code CROSS_POCKET} for a square plate,
	 * {@code ROUND_POCKET} for the turn plate, null for a bearing joint, whose plates nothing else can stand in for.
	 */
	public static Kind plateOn(Joint j, Stiffener.Face face)
	{
		return switch (j.kind())
		{
			case FIXED -> Kind.CROSS_POCKET;
			case ROTATING_PLAIN -> face.equals(faces(j).get(0)) ? Kind.CROSS_POCKET : Kind.ROUND_POCKET;
			case ROTATING_BEARING -> null;
		};
	}

	/**
	 * The joint's own {@link #parts(Joint)} but for the plates that a stiffening plate's tile stands in for:
	 * {@code tiles} holds each face under such a tile with the tile's pocket.
	 */
	public List<PlacedPart> parts(Joint j, Map<Stiffener.Face, Kind> tiles)
	{
		List<PlacedPart> all = new ArrayList<>(parts(j));
		List<Stiffener.Face> faces = faces(j);
		for (int i = 0; i < 2; i++)
		{
			Kind own = plateOn(j, faces.get(i));
			if (own != null && own == tiles.get(faces.get(i)))
			{
				String end = " plate on " + (i == 0 ? j.a() : j.b());
				all.removeIf(p -> p.name().equals("square" + end) || p.name().equals("turn" + end));
			}
		}
		return all;
	}

	/**
	 * The stiffening plate {@code s} of joint {@code j} and a base clicker through each tile, but for the tiles on
	 * {@code jointFaces}, the faces joints take, where a joint's double clicker goes through. Named by the plate and its place.
	 */
	public List<PlacedPart> stiffenerParts(Joint j, Stiffener s, Set<Stiffener.Face> jointFaces)
	{
		List<PlacedPart> all = new ArrayList<>();
		Vec3i at = s.offset(j);
		String name = s.shape().label + " at " + at;
		all.add(new PlacedPart(name, stiffenerPlates.get(s.shape()), s.rotation(j), at));
		for (Stiffener.Tile t : s.tiles(j))
		{
			if (!jointFaces.contains(t.face()))
			{
				all.add(new PlacedPart("base clicker at " + t.face().at() + " in " + t.part(), baseClicker,
						Rotation.zTo(t.face().facing().opposite()), t.face().pocket()));
			}
		}
		return all;
	}

	/** The one scale the flat plates are made for: {@code SimplePlates} gives its squares in millimetres, not through the scale. */
	public static final double FLAT_PLATE_SCALE = 1;

	/**
	 * The flat plate of a shape as made, named {@link FlatPlate.Shape#partName}: a printed one by its printed generator
	 * ({@code PlatesOld}: {@code longPlatePart(2, false)}, {@code longPlatePart(2, true)}, {@code squarePlatePart()},
	 * {@code sidePlatePart(0, 1, 0, 1)}), a new one by {@code SimplePlates.plate}, its outline filled and a cross pocket at
	 * every tile. Made for the 16 mm grid only ({@link #FLAT_PLATE_SCALE}).
	 */
	public MadePart flatPlate(FlatPlate.Shape shape)
	{
		if (scale != FLAT_PLATE_SCALE)
		{
			throw new UnsupportedOperationException("The flat plates are made for the 16 mm grid only (scale 1), not scale " + scale);
		}
		return flatPlates.computeIfAbsent(shape, s ->
		{
			PlatesOld printed = new PlatesOld(csg, scale, angularResolution);
			MadePart made = switch (s)
			{
				case TWO -> printed.longPlatePart(2, false);
				case LONG_EL -> printed.longPlatePart(2, true);
				case SQUARE -> printed.squarePlatePart();
				case SIDE_CORNER -> printed.sidePlatePart(0, 1, 0, 1);
				case THREE, L, T, X -> newFlatPlate(s);
			};
			return new MadePart(s.partName, made.shape(), made.points(), made.printTurn());
		});
	}

	private MadePart newFlatPlate(FlatPlate.Shape s)
	{
		Set<Vector2i> filled = new HashSet<>(), holes = new HashSet<>();
		for (int[] c : s.outline())
		{
			filled.add(new Vector2i(c[0], c[1]));
		}
		for (int[] c : s.tileCells())
		{
			holes.add(new Vector2i(c[0], c[1]));
		}
		return new SimplePlates(csg, new Features(csg, scale, angularResolution)).plate(filled, holes);
	}

	/**
	 * The flat plate placed, and a base clicker through each tile but for the tiles on {@code jointFaces}, where a joint's
	 * double clicker goes through (as {@link #stiffenerParts}).
	 */
	public List<PlacedPart> flatPlateParts(FlatPlate plate, Set<Stiffener.Face> jointFaces)
	{
		List<PlacedPart> all = new ArrayList<>();
		FlatPlate.Placing p = plate.placing();
		all.add(new PlacedPart(p.shape().partName + " at " + p.offset(), flatPlate(p.shape()), p.rotation(), p.offset()));
		for (Stiffener.Tile t : plate.tiles())
		{
			if (!jointFaces.contains(t.face()))
			{
				all.add(new PlacedPart("base clicker at " + t.face().at() + " in " + t.part(), baseClicker,
						Rotation.zTo(t.face().facing().opposite()), t.face().pocket()));
			}
		}
		return all;
	}

	/** The parts that make the joint, named by their role ("double clicker", "square plate on a", ...), without its stiffening plates. */
	public List<PlacedPart> parts(Joint j)
	{
		Direction d = j.toward();
		return switch (j.kind())
		{
			case FIXED -> List.of(doubleClicker(j), squarePlate("square plate on " + j.a(), j, d.opposite()),
					squarePlate("square plate on " + j.b(), j, d));
			case ROTATING_PLAIN -> List.of(doubleClicker(j), squarePlate("square plate on " + j.a(), j, d.opposite()),
					turnPlate("turn plate on " + j.b(), j, d));
			case ROTATING_BEARING -> bearingParts(j);
		};
	}

	private List<PlacedPart> bearingParts(Joint j)
	{
		if (scale != BEARING_SCALE)
		{
			throw new UnsupportedOperationException("The bearing joint is made for the 16 mm grid only (scale 1), not scale " + scale);
		}
		Rotation toA = Rotation.zTo(j.toward().opposite()), toB = Rotation.zTo(j.toward());
		return List.of(new PlacedPart("bearing plate on " + j.a(), bearingPlate, toA, j.faceA(), -PLATE_FACE),
				new PlacedPart("bearing plate on " + j.b(), bearingPlate, toB, j.faceB(), -PLATE_FACE),
				new PlacedPart("free insert in " + j.a(), freeInsert, toA, j.faceA(), -INSERT_FACE),
				new PlacedPart("free insert in " + j.b(), freeInsert, toB, j.faceB(), -INSERT_FACE),
				new PlacedPart("thrust bearing", bearing, toB, j.middle(), -BEARING_MIDDLE));
	}

	/**
	 * The axle for parts {@code stack} mm thick along a bearing joint's axis, far face to far face (both parts and the half
	 * cell between them): the length {@code n} whose axle reaches from the bearing on one far face to the one on the other with
	 * {@link #AXLE_PLAY} to spare, {@code 8n - 2.8 = stack + 2 · (1.4 + 5) + 0.4}. Empty when no whole length does. Two
	 * one-cell bars (56 mm) take the printed Axle9; one cell and three (88 mm), Axle13.
	 */
	public static OptionalInt axleLength(double stack)
	{
		double n = (stack + 2 * (SEAT + BEARING_HEIGHT) + AXLE_PLAY + 2.8) / 8;
		long whole = Math.round(n);
		return Math.abs(n - whole) < 1e-6 && whole >= 2 ? OptionalInt.of((int) whole) : OptionalInt.empty();
	}

	/**
	 * The printed axles made by the older code, whose names count the length differently ({@code Generate}: Axle6, 7, 8 and 11
	 * from {@code BBAxlesAndPlatesOld}): the newer axle of the same number is another length, 16 mm shorter for Axle11.
	 */
	private static final Set<Integer> OLDER_PRINTED = Set.of(6, 7, 8, 11);

	/**
	 * The axle {@code n} units long ({@code BBAxlesAndPlates.axlePart(n, false)}: Axle5, Axle9, ...), standing along +z, its
	 * head at the bottom. Where a printed axle of the older code has its name ({@link #OLDER_PRINTED}), it is named
	 * {@code Axle<n>-newer}, so that a parts list never asks for the printed one of the other length.
	 */
	public MadePart axle(int n)
	{
		return axles.computeIfAbsent(n, k ->
		{
			MadePart made = new BBAxlesAndPlates(csg, angularResolution).axlePart(k, false);
			return OLDER_PRINTED.contains(k) ? new MadePart(made.name() + "-newer", made.shape(), made.points(), made.printTurn()) : made;
		});
	}

	/**
	 * What holds a bearing joint together along its axis (Tog's ruling, 2026-12-13), or a line of them on one axis: a
	 * {@code BBPlate} on the far face of each outermost part ({@code partA}, {@code partB}), its balls in that part's dimples,
	 * a thrust bearing in each of those plates' seats, and the axle through it all along {@code d}, its head on the bearing on
	 * {@code partA}'s side and its snap lip {@link #AXLE_PLAY} past the bearing on {@code partB}'s side. {@code ends} are the
	 * far faces ({@link Structure#axles}).
	 */
	public List<PlacedPart> axleParts(Direction d, String partA, String partB, AxleEnds ends)
	{
		if (scale != BEARING_SCALE)
		{
			throw new UnsupportedOperationException("The bearing joint is made for the 16 mm grid only (scale 1), not scale " + scale);
		}
		double stack = 4 * scale * ends.b().minus(ends.a()).dot(Vec3i.of(d));
		int n = axleLength(stack).orElseThrow(() -> new IllegalArgumentException("No axle fits a stack of " + stack + " mm"));
		String farA = " on " + partA + "'s far face", farB = " on " + partB + "'s far face";
		return List.of(new PlacedPart("bearing plate" + farA, bearingPlate, Rotation.zTo(d), ends.a(), -PLATE_FACE),
				new PlacedPart("thrust bearing" + farA, bearing, Rotation.zTo(d.opposite()), ends.a(), SEAT),
				new PlacedPart("bearing plate" + farB, bearingPlate, Rotation.zTo(d.opposite()), ends.b(), -PLATE_FACE),
				new PlacedPart("thrust bearing" + farB, bearing, Rotation.zTo(d), ends.b(), SEAT),
				new PlacedPart("axle", axle(n), Rotation.zTo(d), ends.a(), -(SEAT + BEARING_HEIGHT + AXLE_HEAD_TOP)));
	}

	/** Standing along the axis, its bases in the middle of the half cell. */
	private PlacedPart doubleClicker(Joint j)
	{
		return new PlacedPart("double clicker", clicker, Rotation.zTo(j.toward()), j.middle());
	}

	/** Its balls facing {@code facing} (into the part on that side), its pocket on the axis in the middle. */
	private PlacedPart squarePlate(String name, Joint j, Direction facing)
	{
		Rotation r = Rotation.zTo(facing);
		return new PlacedPart(name, squarePlate, r, j.middle().minus(r.apply(SQUARE_POCKET)));
	}

	/** Lying on the part on the {@code facing} side, its pocket opening back onto the middle of the half cell. */
	private PlacedPart turnPlate(String name, Joint j, Direction facing)
	{
		// as made the pocket is at z = 4 facing +z: turned so +z faces back, the disc spans the quarter cell behind
		// the origin; moved a quarter past the middle, it spans the middle to the face, its pocket at the middle
		return new PlacedPart(name, turnPlate, Rotation.zTo(facing.opposite()), j.middle().plus(Vec3i.of(facing)));
	}
}
