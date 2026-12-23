package org.abstractica.smartcubes.structure;

import org.abstractica.javacsg.Geometry3D;
import org.abstractica.javacsg.Vector3D;
import org.abstractica.smartcubes.base.connection.ConnectionPoint;
import org.abstractica.smartcubes.base.connection.Direction;
import org.abstractica.smartcubes.base.connection.Kind;
import org.abstractica.smartcubes.baseline.ShapeCheck;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Chooses a structure's stiffening plates as a whole (Tog's ruling, 2026-12-15,
 * {@code decisions/2026-12-15-how-should-a-structure-s-stiffening-plates-be-chosen.md}), preferring the plates Tog has
 * printed (his ruling of 2026-12-15, {@code decisions/2026-12-15-should-the-saved-printer-stand-use-the.md}), in three steps.
 * <ol>
 * <li>Candidates ({@link #candidates}): every {@link FlatPlate} (printed: TWO, SQUARE, LONG_EL, SIDE_CORNER; new: THREE, L,
 * T, X) at every place where all its tiles lie on faces with a hole and four dimples, each two neighbouring tiles on one part
 * or on the two parts of a fixed joint along that way (the plate spans the joint), at least one joint spanned or the own
 * small plates of at least two fixed joints replaced by its tiles (Tog's ruling of 2026-12-23,
 * {@code decisions/2026-12-15-should-a-plate-that-takes-the-place.md}: the square plate on a foot's own faces), every filled
 * cell over a part's face or over a spanned joint's gap or amid such cells on all four sides (Tog's rule 2, no plate past
 * its beam), each 4 mm extra edge (LONG_EL, SIDE_CORNER) over the next cell's face of a part (rule 2, "only where the beam
 * goes on"), and all its parts fixed to each other through fixed joints (no plate crosses or locks a turning joint). Plus
 * each fixed joint's inside and outside corner ({@link Stiffener}) where each of its 4 mm extra edges lies over the next
 * cell's face of a part. Each alone adds no {@link Structure#jointProblems} and overlaps nothing.</li>
 * <li>Collisions between every two candidates: a shared tile face, shared volume, or together a joint problem.</li>
 * <li>The exact choice ({@link #choose}): the set of candidates, no two colliding, that has, first, the most fixed joints
 * with a plate (spanned, or its own small plate replaced by a tile; one the structure's plates hold already counts for
 * none), then the most (joint, side) pairs covered (a side of a joint a plate lies across; standing in covers none, so it
 * wins over a plate across a joint only where it plates more joints), then the fewest plates not printed (THREE, L, T, X),
 * then the largest sum of shape weights (SQUARE 4, SIDE_CORNER 3, LONG_EL 2, TWO 1, corners 1; X 5, T 4, L 3, THREE 2).
 * Branch and bound over independent groups.</li>
 * </ol>
 * Left out: {@code Stiffener} LONG and SIDE_CORNER (the flat TWO and SIDE_CORNER are the same printed plates), the printed
 * {@code LongPlate3_el} and {@code LongPlate4_el}, and a 4 mm extra edge that another plate meets rather than a part. Flat
 * plates are made for the 16 mm grid only; at other scales only corners are offered.
 */
public final class PlateChooser
{
	private static final double OVERLAP_LIMIT = 1e-6;

	/** One plate the chooser may pick: a flat plate, or a corner ({@code stiffener}) of joint {@code joint}. */
	public static final class Candidate
	{
		private final FlatPlate plate;
		private final int joint;
		private final Stiffener stiffener;
		private final List<Integer> joints;
		private final List<Integer> sides;
		private final int weight;
		private final boolean printed;
		private final Set<Stiffener.Face> faces = new HashSet<>();
		private final List<Geometry3D> solids = new ArrayList<>();
		private final List<double[]> boxes = new ArrayList<>();

		private Candidate(FlatPlate plate, int joint, Stiffener stiffener, List<Integer> joints, List<Integer> sides, List<Stiffener.Tile> tiles)
		{
			this.plate = plate;
			this.joint = joint;
			this.stiffener = stiffener;
			this.joints = List.copyOf(joints);
			this.sides = List.copyOf(sides);
			this.weight = plate != null ? plate.shape().weight : 1;
			this.printed = plate == null || plate.shape().printed;
			for (Stiffener.Tile t : tiles)
			{
				faces.add(t.face());
			}
		}

		/** The flat plate, or null for a corner. */
		public FlatPlate plate()
		{
			return plate;
		}

		/** The corner's joint, or -1 for a flat plate. */
		public int joint()
		{
			return joint;
		}

		/** The corner, or null for a flat plate. */
		public Stiffener stiffener()
		{
			return stiffener;
		}

		/** The fixed joints it plates: those it spans and those whose own small plate a tile stands in for, or a corner's own. */
		public List<Integer> joints()
		{
			return joints;
		}

		/**
		 * The (joint, side) pairs it covers, each as 6 · joint + the side's ordinal: of the joints it spans, or a corner's; none
		 * for a joint it only stands in for.
		 */
		public List<Integer> sides()
		{
			return sides;
		}

		/** The shape's weight ({@link FlatPlate.Shape#weight}: SQUARE 4, SIDE_CORNER 3, LONG_EL 2, TWO 1; X 5, T 4, L 3, THREE 2); corners 1. */
		public int weight()
		{
			return weight;
		}

		/** Whether it is a plate Tog has printed: the printed flat plates and the corners. */
		public boolean printed()
		{
			return printed;
		}

		/** A candidate described only by what it covers, weighs and whether it is printed, to try the choice on its own. */
		static Candidate abstractOne(List<Integer> joints, List<Integer> sides, int weight, boolean printed)
		{
			return new Candidate(joints, sides, weight, printed);
		}

		private Candidate(List<Integer> joints, List<Integer> sides, int weight, boolean printed)
		{
			this.plate = null;
			this.joint = -1;
			this.stiffener = null;
			this.joints = List.copyOf(joints);
			this.sides = List.copyOf(sides);
			this.weight = weight;
			this.printed = printed;
		}

		@Override
		public String toString()
		{
			return plate != null ? plate.toString() : stiffener != null ? "joint " + joint + "'s " + stiffener
					: "candidate on joints " + joints + ", sides " + sides + ", weight " + weight + (printed ? ", printed" : ", new");
		}
	}

	/** A fixed joint no chosen plate covers, and why. */
	public record Bare(int joint, String why)
	{
	}

	/** The choice: the candidates picked, the fixed joints left bare, and what it took. */
	public record Choice(List<Candidate> chosen, List<Bare> bare, int groups, int largestGroup, long nodes)
	{
		/** Adds the chosen plates and corners to {@code s}. */
		public void applyTo(Structure s)
		{
			for (Candidate c : chosen)
			{
				if (c.plate() != null)
				{
					s.addPlate(c.plate());
				}
				else
				{
					s.stiffen(c.joint(), c.stiffener());
				}
			}
		}
	}

	private record Point(Kind kind, Vec3i at, Direction facing)
	{
	}

	private final Structure structure;
	private final JointRecipes recipes;
	private final double q;
	/** Every hole and dimple of every placed part, by kind, place (quarter cells) and direction, with the part's name. */
	private final Map<Point, String> points = new HashMap<>();
	private final int[] fixedRoot;
	private final Map<String, Integer> partIndex = new HashMap<>();
	private final Map<String, Geometry3D> baseSolids = new HashMap<>();
	private final Map<String, double[]> baseBoxes = new HashMap<>();
	private final int baseProblems;
	private List<Candidate> candidates;
	private List<BitSet> collisions;

	public PlateChooser(Structure structure, JointRecipes recipes)
	{
		this.structure = structure;
		this.recipes = recipes;
		this.q = structure.quarter();
		List<Placement> placements = structure.placements();
		for (int i = 0; i < placements.size(); i++)
		{
			Placement p = placements.get(i);
			partIndex.put(p.name(), i);
			for (ConnectionPoint c : p.placed().points(q))
			{
				if (c.kind() == Kind.HOLE || c.kind() == Kind.DIMPLE)
				{
					Vec3i at = onLattice(c);
					if (at != null)
					{
						points.put(new Point(c.kind(), at, c.direction()), p.name());
					}
				}
			}
		}
		fixedRoot = new int[placements.size()];
		for (int i = 0; i < fixedRoot.length; i++)
		{
			fixedRoot[i] = i;
		}
		for (Joint j : structure.joints())
		{
			if (!j.rotating())
			{
				fixedRoot[root(partIndex.get(j.a()))] = root(partIndex.get(j.b()));
			}
		}
		for (PlacedPart p : structure.parts(recipes))
		{
			Geometry3D g = p.solid(recipes.csg(), q);
			baseSolids.put(p.name(), g);
			baseBoxes.put(p.name(), box(g));
		}
		baseProblems = structure.jointProblems().size();
	}

	private Vec3i onLattice(ConnectionPoint c)
	{
		long x = Math.round(c.x() / q), y = Math.round(c.y() / q), z = Math.round(c.z() / q);
		if (Math.abs(x * q - c.x()) > 1e-6 || Math.abs(y * q - c.y()) > 1e-6 || Math.abs(z * q - c.z()) > 1e-6)
		{
			return null;
		}
		return new Vec3i((int) x, (int) y, (int) z);
	}

	private int root(int i)
	{
		while (fixedRoot[i] != i)
		{
			fixedRoot[i] = fixedRoot[fixedRoot[i]];
			i = fixedRoot[i];
		}
		return i;
	}

	/** The part with a hole opening on the face, or null. */
	private String holeAt(Stiffener.Face f)
	{
		return points.get(new Point(Kind.HOLE, f.at(), f.facing()));
	}

	/** The part a tile could lie on at this face (a hole and its four dimples), or null. */
	private String tileAt(Stiffener.Face f)
	{
		String part = holeAt(f);
		if (part == null)
		{
			return null;
		}
		Rotation r = Rotation.zTo(f.facing());
		for (int u : new int[] {-2, 2})
		{
			for (int v : new int[] {-2, 2})
			{
				if (!part.equals(points.get(new Point(Kind.DIMPLE, f.at().plus(r.apply(new Vec3i(u, v, 0))), f.facing()))))
				{
					return null;
				}
			}
		}
		return part;
	}

	/** The candidates, each fitting alone; listed once and kept. */
	public List<Candidate> candidates()
	{
		if (candidates == null)
		{
			candidates = new ArrayList<>();
			if (structure.scale() == JointRecipes.FLAT_PLATE_SCALE)
			{
				flatCandidates();
			}
			cornerCandidates();
		}
		return candidates;
	}

	private void flatCandidates()
	{
		List<Joint> joints = structure.joints();
		Set<List<Object>> seen = new HashSet<>();
		Set<Stiffener.Face> anchors = new TreeSetOfFaces();
		for (Map.Entry<Point, String> e : points.entrySet())
		{
			if (e.getKey().kind() == Kind.HOLE)
			{
				anchors.add(new Stiffener.Face(e.getKey().at(), e.getKey().facing()));
			}
		}
		for (Stiffener.Face anchor : anchors)
		{
			if (tileAt(anchor) == null)
			{
				continue;
			}
			Direction f = anchor.facing();
			for (FlatPlate.Shape shape : FlatPlate.Shape.values())
			{
				for (Rotation r : Rotation.all())
				{
					if (r.apply(Direction.Z_PLUS) != f.opposite())
					{
						continue;
					}
					List<int[]> cells = shape.tileCells();
					List<Stiffener.Tile> tiles = new ArrayList<>();
					Set<Stiffener.Face> faces = new HashSet<>();
					for (int[] c : cells)
					{
						Vec3i d = r.apply(new Vec3i(4 * (c[0] - cells.get(0)[0]), 4 * (c[1] - cells.get(0)[1]), 0));
						Stiffener.Face face = new Stiffener.Face(anchor.at().plus(d), f);
						String part = tileAt(face);
						if (part == null)
						{
							break;
						}
						tiles.add(new Stiffener.Tile(part, face));
						faces.add(face);
					}
					if (tiles.size() != cells.size() || !seen.add(List.of(shape, faces)))
					{
						continue;
					}
					FlatPlate plate = new FlatPlate(shape, f, tiles);
					List<Integer> spanned = spans(plate, joints);
					if (spanned.contains(-1))
					{
						continue;
					}
					// one joint's small plate made longer on the same part holds nothing more; one plate over several joints does
					if ((spanned.isEmpty() && standsInFor(plate.tiles(), joints).size() < 2) || !onItsBeams(plate, spanned, joints) || !extraEdgesOnBeams(plate)
							|| !allFixed(plate.tiles()))
					{
						continue;
					}
					List<Integer> sides = new ArrayList<>();
					for (int j : spanned)
					{
						sides.add(6 * j + f.ordinal());
					}
					Candidate c = new Candidate(plate, -1, null, platedBy(plate, joints), sides, plate.tiles());
					Structure with = structure.copy();
					int k = with.addPlate(plate);
					if (fitsAlone(c, with, Structure.platePrefix(k)))
					{
						candidates.add(c);
					}
				}
			}
		}
	}

	/** Faces in a fixed order, so the candidates come out the same every time. */
	private static final class TreeSetOfFaces extends TreeSet<Stiffener.Face>
	{
		TreeSetOfFaces()
		{
			super(Comparator.comparing((Stiffener.Face f) -> f.at().x()).thenComparing(f -> f.at().y()).thenComparing(f -> f.at().z())
					.thenComparing(Stiffener.Face::facing));
		}
	}

	/**
	 * The fixed joint under each two neighbouring tiles on different parts, or -1 where none joins the parts at their two
	 * cells (never so for a candidate; a plate in a structure keeps its place when a joint under it is taken apart).
	 */
	private static List<Integer> spans(FlatPlate plate, List<Joint> joints)
	{
		List<Integer> spanned = new ArrayList<>();
		List<Stiffener.Tile> tiles = plate.tiles();
		Vec3i out = Vec3i.of(plate.facing()).times(3);
		for (int[] pair : plate.neighbours())
		{
			Stiffener.Tile s = tiles.get(pair[0]), t = tiles.get(pair[1]);
			if (s.part().equals(t.part()))
			{
				continue;
			}
			Set<Vec3i> cells = Set.of(s.face().at().minus(out), t.face().at().minus(out));
			int found = -1;
			for (int i = 0; i < joints.size(); i++)
			{
				Joint j = joints.get(i);
				if (!j.rotating() && Set.of(j.a(), j.b()).equals(Set.of(s.part(), t.part()))
						&& Set.of(j.centre(), j.centre().plus(Vec3i.of(j.toward()).times(8))).equals(cells))
				{
					found = i;
				}
			}
			spanned.add(found);
		}
		return spanned;
	}

	/**
	 * The fixed joints whose own small plate one of the tiles stands in for: the tile lies on the joint's face. The tiles must
	 * have a cross pocket, as every flat plate's do; ask {@link Stiffener.Shape#pocket} for a stiffening plate's.
	 */
	private static List<Integer> standsInFor(List<Stiffener.Tile> tiles, List<Joint> joints)
	{
		Set<Stiffener.Face> under = new HashSet<>();
		tiles.forEach(t -> under.add(t.face()));
		List<Integer> found = new ArrayList<>();
		for (int i = 0; i < joints.size(); i++)
		{
			if (!joints.get(i).rotating() && JointRecipes.faces(joints.get(i)).stream().anyMatch(under::contains))
			{
				found.add(i);
			}
		}
		return found;
	}

	/**
	 * The fixed joints a flat plate plates: those it spans, and those whose own small plate one of its tiles stands in for
	 * (Tog's ruling of 2026-12-23).
	 */
	private static List<Integer> platedBy(FlatPlate plate, List<Joint> joints)
	{
		List<Integer> plated = new ArrayList<>(spans(plate, joints));
		plated.removeIf(j -> j < 0);
		plated.addAll(standsInFor(plate.tiles(), joints));
		return plated.stream().distinct().toList();
	}

	/**
	 * The fixed joints of {@code s} that a plate stiffens, as the choice counts them: those with a {@link Stiffener} of their
	 * own, those a flat plate spans, and those whose own small plate a tile of either stands in for (Tog's ruling of
	 * 2026-12-23).
	 */
	public static Set<Integer> platedJoints(Structure s)
	{
		Set<Integer> plated = new HashSet<>();
		List<Joint> joints = s.joints();
		for (int i = 0; i < joints.size(); i++)
		{
			for (Stiffener st : joints.get(i).stiffeners())
			{
				if (!joints.get(i).rotating())
				{
					plated.add(i);
				}
				if (st.shape().pocket == Kind.CROSS_POCKET)
				{
					plated.addAll(standsInFor(st.tiles(joints.get(i)), joints));
				}
			}
		}
		for (FlatPlate f : s.plates())
		{
			plated.addAll(platedBy(f, joints));
		}
		return plated;
	}

	/**
	 * Rule 2: every filled cell lies over a part's face (a hole there) or over the gap of a joint the plate spans, or is
	 * amid such cells on all four sides in the plane (the square plate's centre, which reaches past no beam). Under a plate
	 * that spans no joint, a face without a hole will do as well, if the part is solid there (a foot's, between its holes).
	 */
	private boolean onItsBeams(FlatPlate plate, List<Integer> spanned, List<Joint> joints)
	{
		Set<Stiffener.Face> gaps = new HashSet<>();
		for (int i : spanned)
		{
			Joint j = joints.get(i);
			gaps.add(Stiffener.Face.of(j.middle(), plate.facing()));
		}
		Set<Stiffener.Face> onBeams = new HashSet<>();
		List<Stiffener.Face> amid = new ArrayList<>();
		for (Stiffener.Face f : plate.outlineFaces())
		{
			if (holeAt(f) != null || gaps.contains(f) || (spanned.isEmpty() && solidBetweenTiles(plate, f)))
			{
				onBeams.add(f);
			}
			else
			{
				amid.add(f);
			}
		}
		for (Stiffener.Face f : amid)
		{
			for (Direction d : Direction.values())
			{
				if (d != plate.facing() && d != plate.facing().opposite()
						&& !onBeams.contains(new Stiffener.Face(f.at().plus(Vec3i.of(d).times(4)), f.facing())))
				{
					return false;
				}
			}
		}
		return true;
	}

	/**
	 * Whether a filled cell between two tiles on one part has that part's face under it: the strip the two tiles leave
	 * between them (a tile is a cell and a half wide, so half a cell), as wide as the plate and half a millimetre deep, is
	 * solid. Measured, because the points only say where the holes and dimples are.
	 */
	private boolean solidBetweenTiles(FlatPlate plate, Stiffener.Face f)
	{
		Map<Vec3i, String> tiles = new HashMap<>();
		plate.tiles().forEach(t -> tiles.put(t.face().at(), t.part()));
		for (Direction d : Direction.values())
		{
			Vec3i step = Vec3i.of(d);
			String part = tiles.get(f.at().plus(step.times(4)));
			if (part == null || !part.equals(tiles.get(f.at().minus(step.times(4)))))
			{
				continue;
			}
			Vec3i out = Vec3i.of(f.facing());
			double deep = 0.5;
			// half a cell along d, a tile across, half a millimetre into the part
			double x = extent(step.x(), out.x(), deep), y = extent(step.y(), out.y(), deep), z = extent(step.z(), out.z(), deep);
			Geometry3D strip = recipes.csg().translate3D(q * f.at().x() - out.x() * deep / 2, q * f.at().y() - out.y() * deep / 2,
					q * f.at().z() - out.z() * deep / 2 - z / 2).transform(recipes.csg().box3D(x, y, z, false));
			return ShapeCheck.volume(recipes.csg().intersection3D(strip, baseSolids.get(part))) > x * y * z - 1e-3;
		}
		return false;
	}

	private double extent(int along, int out, double deep)
	{
		return along != 0 ? 2 * q : out != 0 ? deep : 6 * q;
	}

	/** Rule 2 for a plate with 4 mm extra edges: each lies over the next cell's face of a part (a hole there), where the beam goes on. */
	private boolean extraEdgesOnBeams(FlatPlate plate)
	{
		for (Stiffener.Face f : plate.extraEdgeFaces())
		{
			if (holeAt(f) == null)
			{
				return false;
			}
		}
		return true;
	}

	private boolean allFixed(List<Stiffener.Tile> tiles)
	{
		int r = root(partIndex.get(tiles.get(0).part()));
		for (Stiffener.Tile t : tiles)
		{
			if (root(partIndex.get(t.part())) != r)
			{
				return false;
			}
		}
		return true;
	}

	private void cornerCandidates()
	{
		List<Joint> joints = structure.joints();
		for (int i = 0; i < joints.size(); i++)
		{
			Joint j = joints.get(i);
			if (j.rotating())
			{
				continue;
			}
			for (Stiffener s : Stiffener.around(j.toward()))
			{
				if (s.shape() != Stiffener.Shape.INSIDE_CORNER && s.shape() != Stiffener.Shape.OUTSIDE_CORNER)
				{
					continue;
				}
				if (!extraEdgesOnBeams(j, s))
				{
					continue;
				}
				Direction side = s.shape() == Stiffener.Shape.INSIDE_CORNER ? s.along() : s.along().opposite();
				Candidate c = new Candidate(null, i, s, List.of(i), List.of(6 * i + side.ordinal()), s.tiles(j));
				Structure with = structure.copy();
				with.stiffen(i, s);
				Set<String> before = new HashSet<>();
				for (PlacedPart p : structure.jointParts(i, recipes))
				{
					before.add(p.name());
				}
				if (fitsAlone(c, with, Structure.jointPrefix(i), before))
				{
					candidates.add(c);
				}
			}
		}
	}

	/**
	 * Rule 2 for a corner: its two 4 mm extra edges, past its last tile on each part, lie over the next cell's face of a
	 * part (a hole there). For the inside corner (c the corner's cell, o the other part's, n out of the corner's part toward
	 * o): the cell c + 3 · along facing n, and o + n facing along; for the outside corner c + 3 · along facing -n, and o + n
	 * facing -along. Where they are: {@code StiffenerTest.eachPlateLiesWhereTheDrawingSays}.
	 */
	private boolean extraEdgesOnBeams(Joint j, Stiffener s)
	{
		Direction n = s.cornerOnB() ? j.toward().opposite() : j.toward();
		Vec3i c = s.cornerOnB() ? j.centre().plus(Vec3i.of(j.toward()).times(8)) : j.centre();
		Vec3i o = c.plus(Vec3i.of(n).times(8));
		Vec3i past = c.plus(Vec3i.of(s.along()).times(12)), up = o.plus(Vec3i.of(n).times(4));
		boolean inside = s.shape() == Stiffener.Shape.INSIDE_CORNER;
		Stiffener.Face e1 = Stiffener.Face.of(past, inside ? n : n.opposite());
		Stiffener.Face e2 = Stiffener.Face.of(up, inside ? s.along() : s.along().opposite());
		return holeAt(e1) != null && holeAt(e2) != null;
	}

	private boolean fitsAlone(Candidate c, Structure with, String prefix)
	{
		return fitsAlone(c, with, prefix, Set.of());
	}

	/**
	 * Whether the candidate, added in {@code with}, adds no joint problem and its own parts (named with {@code prefix} and
	 * not in {@code before}) overlap nothing. Keeps its parts' solids and boxes for the collisions.
	 */
	private boolean fitsAlone(Candidate c, Structure with, String prefix, Set<String> before)
	{
		if (with.jointProblems().size() > baseProblems)
		{
			return false;
		}
		List<PlacedPart> all = with.parts(recipes);
		List<String> others = new ArrayList<>();
		for (PlacedPart p : all)
		{
			if (p.name().startsWith(prefix) && !before.contains(p.name()) && !baseSolids.containsKey(p.name()))
			{
				Geometry3D g = p.solid(recipes.csg(), q);
				c.solids.add(g);
				c.boxes.add(box(g));
			}
			else
			{
				others.add(p.name());
			}
		}
		for (int i = 0; i < c.solids.size(); i++)
		{
			for (int k = i + 1; k < c.solids.size(); k++)
			{
				if (overlap(c.solids.get(i), c.boxes.get(i), c.solids.get(k), c.boxes.get(k)))
				{
					return false;
				}
			}
			for (String o : others)
			{
				Geometry3D g = baseSolids.get(o);
				if (g == null)
				{
					throw new IllegalStateException("A part that was not there before: " + o);
				}
				if (overlap(c.solids.get(i), c.boxes.get(i), g, baseBoxes.get(o)))
				{
					return false;
				}
			}
		}
		return true;
	}

	private double[] box(Geometry3D g)
	{
		Vector3D min = g.getMin(), max = g.getMax();
		return new double[] {min.x(), min.y(), min.z(), max.x(), max.y(), max.z()};
	}

	private static boolean boxesMeet(double[] a, double[] b)
	{
		for (int i = 0; i < 3; i++)
		{
			if (a[i] >= b[i + 3] - 1e-9 || b[i] >= a[i + 3] - 1e-9)
			{
				return false;
			}
		}
		return true;
	}

	private boolean overlap(Geometry3D a, double[] boxA, Geometry3D b, double[] boxB)
	{
		return boxesMeet(boxA, boxB) && ShapeCheck.volume(recipes.csg().intersection3D(a, b)) > OVERLAP_LIMIT;
	}

	/** For each candidate, the candidates it collides with (by index into {@link #candidates}). */
	public List<BitSet> collisions()
	{
		if (collisions == null)
		{
			List<Candidate> cs = candidates();
			collisions = new ArrayList<>();
			for (int i = 0; i < cs.size(); i++)
			{
				collisions.add(new BitSet());
			}
			for (int i = 0; i < cs.size(); i++)
			{
				for (int k = i + 1; k < cs.size(); k++)
				{
					if (collide(cs.get(i), cs.get(k)))
					{
						collisions.get(i).set(k);
						collisions.get(k).set(i);
					}
				}
			}
		}
		return collisions;
	}

	private boolean collide(Candidate a, Candidate b)
	{
		for (Stiffener.Face f : a.faces)
		{
			if (b.faces.contains(f))
			{
				return true;
			}
		}
		boolean near = false;
		for (int i = 0; i < a.solids.size(); i++)
		{
			for (int k = 0; k < b.solids.size(); k++)
			{
				if (boxesMeet(a.boxes.get(i), b.boxes.get(k)))
				{
					near = true;
					if (ShapeCheck.volume(recipes.csg().intersection3D(a.solids.get(i), b.solids.get(k))) > OVERLAP_LIMIT)
					{
						return true;
					}
				}
			}
		}
		if (!near)
		{
			return false;
		}
		Structure both = structure.copy();
		for (Candidate c : List.of(a, b))
		{
			if (c.plate != null)
			{
				both.addPlate(c.plate);
			}
			else
			{
				both.stiffen(c.joint, c.stiffener);
			}
		}
		return both.jointProblems().size() > baseProblems;
	}

	/** The best set to add (see the class comment), and the fixed joints left bare by it and the plates there before. */
	public Choice choose()
	{
		List<Candidate> cs = candidates();
		Set<Integer> already = platedJoints(structure);
		Choice best = best(cs, collisions(), already);
		List<Candidate> chosen = best.chosen();
		Set<Integer> plated = new HashSet<>(already);
		for (Candidate c : chosen)
		{
			plated.addAll(c.joints());
		}
		List<Bare> bare = new ArrayList<>();
		List<Joint> joints = structure.joints();
		for (int j = 0; j < joints.size(); j++)
		{
			if (joints.get(j).rotating() || plated.contains(j))
			{
				continue;
			}
			final int jj = j;
			List<Candidate> could = cs.stream().filter(c -> c.joints().contains(jj)).toList();
			bare.add(new Bare(j, could.isEmpty() ? "no candidate at all: no plate fits there alone"
					: "every candidate (" + could.size() + ") is taken by a better set: each collides with a chosen plate"));
		}
		return new Choice(chosen, List.copyOf(bare), best.groups(), best.largestGroup(), best.nodes());
	}

	/** The exact best set of {@code cs}, no two colliding by {@code coll}; no bare joints named. */
	static Choice best(List<Candidate> cs, List<BitSet> coll)
	{
		return best(cs, coll, Set.of());
	}

	/**
	 * {@link #best(List, List)} where the joints {@code already} have a plate, so plating them again gains nothing: without it
	 * a second choice on a structure would add plates the first one had weighed and left out.
	 */
	static Choice best(List<Candidate> cs, List<BitSet> coll, Set<Integer> already)
	{
		int n = cs.size();
		// groups: candidates joined by a collision or by plating the same joint
		int[] group = new int[n];
		for (int i = 0; i < n; i++)
		{
			group[i] = i;
		}
		Map<Integer, Integer> firstOnJoint = new HashMap<>();
		for (int i = 0; i < n; i++)
		{
			for (int k = coll.get(i).nextSetBit(0); k >= 0; k = coll.get(i).nextSetBit(k + 1))
			{
				union(group, i, k);
			}
			for (int j : cs.get(i).joints())
			{
				Integer other = firstOnJoint.putIfAbsent(j, i);
				if (other != null)
				{
					union(group, i, other);
				}
			}
		}
		Map<Integer, List<Integer>> groups = new LinkedHashMap<>();
		for (int i = 0; i < n; i++)
		{
			groups.computeIfAbsent(find(group, i), g -> new ArrayList<>()).add(i);
		}
		List<Candidate> chosen = new ArrayList<>();
		long nodes = 0;
		int largest = 0;
		for (List<Integer> g : groups.values())
		{
			largest = Math.max(largest, g.size());
			Search s = new Search(cs, coll, g, already);
			s.run();
			nodes += s.nodes;
			for (int i = 0; i < g.size(); i++)
			{
				if (s.best.get(i))
				{
					chosen.add(cs.get(g.get(i)));
				}
			}
		}
		chosen.sort(Comparator.comparingInt(cs::indexOf));
		return new Choice(List.copyOf(chosen), List.of(), groups.size(), largest, nodes);
	}

	private static int find(int[] p, int i)
	{
		while (p[i] != i)
		{
			p[i] = p[p[i]];
			i = p[i];
		}
		return i;
	}

	private static void union(int[] p, int a, int b)
	{
		p[find(p, a)] = find(p, b);
	}

	/**
	 * Branch and bound over one group: take or leave each candidate in turn, the printed ones first, the heaviest first. The
	 * score is (joints plated, sides covered, minus the plates not printed, weight) read as one number. The bound: the free
	 * candidates are split greedily into cliques of candidates that all collide with each other, so at most one of each can
	 * be taken; the joints, the sides and the weight can then grow by no more than the sum over the cliques of the most any
	 * one member adds, nor more than all of them together add; a plate not printed only takes away, so that part grows by
	 * at most 0. No choice among them can exceed it, so the search is exact.
	 */
	private static final class Search
	{
		private final int n;
		private final int[][] joints, sides;
		private final int[] weight;
		/** Whether each is a plate not printed. */
		private final boolean[] fresh;
		private final BitSet[] coll;
		/** The score's place values: a plate not printed, a side, a joint (a unit of weight is 1). */
		private final long mNew, m1, m2;
		private final int[] jointCount, sideCount;
		private final BitSet[] byJoint, bySide;
		private final List<Integer> order;
		private BitSet best = new BitSet();
		private long bestScore = -1;
		private long nodes;

		Search(List<Candidate> all, List<BitSet> collisions, List<Integer> members, Set<Integer> already)
		{
			order = new ArrayList<>(members);
			order.sort(Comparator.comparing((Integer i) -> !all.get(i).printed()).thenComparingInt(i -> -all.get(i).weight())
					.thenComparingInt(i -> -all.get(i).sides().size()).thenComparingInt(i -> i));
			n = order.size();
			joints = new int[n][];
			sides = new int[n][];
			weight = new int[n];
			fresh = new boolean[n];
			coll = new BitSet[n];
			Map<Integer, Integer> local = new HashMap<>(), jointId = new HashMap<>(), sideId = new HashMap<>();
			for (int i = 0; i < n; i++)
			{
				local.put(order.get(i), i);
			}
			long weights = 0;
			for (int i = 0; i < n; i++)
			{
				Candidate c = all.get(order.get(i));
				joints[i] = c.joints().stream().filter(j -> !already.contains(j)).distinct().mapToInt(j -> jointId.computeIfAbsent(j, x -> jointId.size())).toArray();
				sides[i] = c.sides().stream().distinct().mapToInt(j -> sideId.computeIfAbsent(j, x -> sideId.size())).toArray();
				weight[i] = c.weight();
				fresh[i] = !c.printed();
				weights += weight[i];
				coll[i] = new BitSet(n);
				BitSet b = collisions.get(order.get(i));
				for (int k = b.nextSetBit(0); k >= 0; k = b.nextSetBit(k + 1))
				{
					Integer l = local.get(k);
					if (l != null)
					{
						coll[i].set(l);
					}
				}
			}
			jointCount = new int[jointId.size()];
			sideCount = new int[sideId.size()];
			byJoint = new BitSet[jointId.size()];
			bySide = new BitSet[sideId.size()];
			for (int i = 0; i < jointId.size(); i++)
			{
				byJoint[i] = new BitSet(n);
			}
			for (int i = 0; i < sideId.size(); i++)
			{
				bySide[i] = new BitSet(n);
			}
			for (int i = 0; i < n; i++)
			{
				for (int j : joints[i])
				{
					byJoint[j].set(i);
				}
				for (int k : sides[i])
				{
					bySide[k].set(i);
				}
			}
			// the weight is 0 to weights, less mNew per plate not printed: together within (n + 1) · mNew, a side's place
			mNew = weights + 1;
			m1 = (n + 1) * mNew;
			m2 = (sideId.size() + 1) * m1;
		}

		void run()
		{
			// a first set, the heaviest first, to prune from the start
			BitSet free = new BitSet(n);
			free.set(0, n);
			BitSet greedy = new BitSet(n);
			for (int i = free.nextSetBit(0); i >= 0; i = free.nextSetBit(i + 1))
			{
				greedy.set(i);
				free.andNot(coll[i]);
			}
			free.set(0, n);
			BitSet found = new BitSet(n);
			long value = solve(free, score(greedy) - 1, found);
			best = value >= score(greedy) ? found : greedy;
			bestScore = Math.max(value, score(greedy));
			// back to the group's own order
			BitSet byMember = new BitSet();
			List<Integer> sorted = new ArrayList<>(order);
			sorted.sort(Integer::compareTo);
			for (int i = best.nextSetBit(0); i >= 0; i = best.nextSetBit(i + 1))
			{
				byMember.set(sorted.indexOf(order.get(i)));
			}
			best = byMember;
		}

		private long score(BitSet set)
		{
			Set<Integer> js = new HashSet<>(), ss = new HashSet<>();
			long w = 0;
			for (int i = set.nextSetBit(0); i >= 0; i = set.nextSetBit(i + 1))
			{
				for (int j : joints[i])
				{
					js.add(j);
				}
				for (int k : sides[i])
				{
					ss.add(k);
				}
				w += weight[i] - (fresh[i] ? mNew : 0);
			}
			return js.size() * m2 + ss.size() * m1 + w;
		}

		/** The most the free candidates could add to the score (see the class comment). */
		private long bound(BitSet free)
		{
			List<BitSet> common = new ArrayList<>();
			List<int[]> most = new ArrayList<>(); // per clique: joints, sides, weight
			BitSet moreJoints = new BitSet(), moreSides = new BitSet();
			long moreW = 0;
			for (int i = free.nextSetBit(0); i >= 0; i = free.nextSetBit(i + 1))
			{
				int nj = 0, ns = 0;
				for (int j : joints[i])
				{
					if (jointCount[j] == 0)
					{
						nj++;
						moreJoints.set(j);
					}
				}
				for (int k : sides[i])
				{
					if (sideCount[k] == 0)
					{
						ns++;
						moreSides.set(k);
					}
				}
				moreW += weight[i];
				int at = -1;
				for (int c = 0; c < common.size() && at < 0; c++)
				{
					if (common.get(c).get(i))
					{
						at = c;
					}
				}
				if (at < 0)
				{
					common.add((BitSet) coll[i].clone());
					most.add(new int[] {nj, ns, weight[i]});
				}
				else
				{
					common.get(at).and(coll[i]);
					int[] m = most.get(at);
					m[0] = Math.max(m[0], nj);
					m[1] = Math.max(m[1], ns);
					m[2] = Math.max(m[2], weight[i]);
				}
			}
			long bj = 0, bs = 0, bw = 0;
			for (int[] m : most)
			{
				bj += m[0];
				bs += m[1];
				bw += m[2];
			}
			return Math.min(bj, moreJoints.cardinality()) * m2 + Math.min(bs, moreSides.cardinality()) * m1 + Math.min(bw, moreW);
		}

		/**
		 * The best the free candidates can add to the score, its set into {@code chosen}. If it is no more than {@code alpha}
		 * it may return any value no more than {@code alpha}, and {@code chosen} means nothing: the caller has better.
		 * Free candidates that share no collision and no joint or side still uncovered are solved apart and added up.
		 */
		private long solve(BitSet free, long alpha, BitSet chosen)
		{
			nodes++;
			if (free.isEmpty())
			{
				return 0;
			}
			long bound = bound(free);
			if (bound <= alpha)
			{
				return bound;
			}
			List<BitSet> parts = split(free);
			if (parts.size() > 1)
			{
				// each part must beat what the others leave of alpha at their best, or the whole cannot
				long[] bounds = new long[parts.size()];
				long rest = 0;
				for (int i = 0; i < bounds.length; i++)
				{
					bounds[i] = bound(parts.get(i));
					rest += bounds[i];
				}
				long total = 0;
				for (int i = 0; i < bounds.length; i++)
				{
					rest -= bounds[i];
					long need = alpha - total - rest;
					BitSet c = new BitSet(n);
					long got = solve(parts.get(i), need, c);
					if (got <= need)
					{
						return total + got + rest;
					}
					total += got;
					chosen.or(c);
				}
				return total;
			}
			int v = free.nextSetBit(0);
			// take it
			long gain = weight[v] - (fresh[v] ? mNew : 0);
			for (int j : joints[v])
			{
				if (jointCount[j]++ == 0)
				{
					gain += m2;
				}
			}
			for (int k : sides[v])
			{
				if (sideCount[k]++ == 0)
				{
					gain += m1;
				}
			}
			BitSet freeIf = (BitSet) free.clone();
			freeIf.andNot(coll[v]);
			freeIf.clear(v);
			BitSet takeSet = new BitSet(n);
			long best = gain + solve(freeIf, alpha - gain, takeSet);
			takeSet.set(v);
			for (int j : joints[v])
			{
				jointCount[j]--;
			}
			for (int k : sides[v])
			{
				sideCount[k]--;
			}
			// leave it
			BitSet freeNot = (BitSet) free.clone();
			freeNot.clear(v);
			BitSet leaveSet = new BitSet(n);
			long left = solve(freeNot, Math.max(alpha, best), leaveSet);
			if (left > best)
			{
				chosen.or(leaveSet);
				return left;
			}
			chosen.or(takeSet);
			return best;
		}

		/** The free candidates in groups that share no collision and no joint or side not yet covered. */
		private List<BitSet> split(BitSet free)
		{
			List<BitSet> parts = new ArrayList<>();
			BitSet rest = (BitSet) free.clone();
			int[] queue = new int[n];
			while (!rest.isEmpty())
			{
				BitSet part = new BitSet(n);
				int head = 0, tail = 0;
				int first = rest.nextSetBit(0);
				rest.clear(first);
				part.set(first);
				queue[tail++] = first;
				while (head < tail)
				{
					int i = queue[head++];
					BitSet near = (BitSet) coll[i].clone();
					for (int j : joints[i])
					{
						if (jointCount[j] == 0)
						{
							near.or(byJoint[j]);
						}
					}
					for (int k : sides[i])
					{
						if (sideCount[k] == 0)
						{
							near.or(bySide[k]);
						}
					}
					near.and(rest);
					for (int k = near.nextSetBit(0); k >= 0; k = near.nextSetBit(k + 1))
					{
						rest.clear(k);
						part.set(k);
						queue[tail++] = k;
					}
				}
				parts.add(part);
			}
			return parts;
		}
	}
}
