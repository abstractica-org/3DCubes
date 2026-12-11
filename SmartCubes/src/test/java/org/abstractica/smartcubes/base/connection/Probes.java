package org.abstractica.smartcubes.base.connection;

import org.abstractica.javacsg.Geometry3D;
import org.abstractica.javacsg.JavaCSG;
import org.abstractica.javacsg.Transform3D;
import org.abstractica.smartcubes.base.MadePart;
import org.abstractica.smartcubes.baseline.ShapeCheck;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Proves declared connection points against the shape (phase 7). For each kind there is a probe in the
 * point's own frame (the point at the origin, its direction along +z): a region that must be <b>empty</b>
 * of the part and a region that must be <b>solid</b> (at least a stated fraction). For a hollow feature the
 * empty region is the feature itself and the solid one the material around it; for a protruding one the
 * solid region is the feature and the empty one the room its mate needs around it. Sizes are from
 * {@code Features}: hole radius 5.5 with a 4.5 ridge, dimple sphere radius 2.1, clicker tip radius at most
 * 5.4 and 7 mm across its flats with a 4 mm slit, clicker base radius 6.5; a plate's pocket radius 6.6 at its
 * flange end (1.5 mm deep) and 5.6 at its narrow end, the cross pocket's slots 7.1 mm wide, plates 4 mm thick,
 * ball radius 2; the bearing joint's (fixed millimetres): the bearing seat radius 8.05 and 2.2 deep, the bearing ring
 * radius 4.2 to 8, the insert pocket's arms 4 mm wide to radius 10 and 1.4 deep, the insert's boss radius 5.4 and
 * 3 long, an axle hole radius 4.5 at most, its wall solid 1 to 1.3 mm in (the thin spacer is 1.4 mm thick); the
 * axle's shaft radius 4.05, head 5.05, lip 4.65 and its end slit 2.4 wide; the axle lock 2 mm thin, its prongs 2 to
 * 4.05 from the axis, barbs 4.65; the 200 mm wheel's rim radius 84 to 88 along the groove (8 mm wide) and to 92 at its
 * 4 mm edges, the tyre its complement out to 100, the wheel's spokes every 45° from the x axis; the servo clicker's tail
 * radius 6.4 with flats 7 mm apart across y and 4 mm long, its adapter's slot radius 6.5, 7 mm wide across y and 4 mm
 * deep (both drawn with their flats across y, as {@code Features} makes them). All are nominal sizes
 * at {@code scale} 1; a probe made for another scale multiplies every size by it, so a point whose feature ignores
 * the scale is rejected.
 * <p>
 * {@link #scan} runs the hollow probes at every 4 mm lattice point of every face of the part's bounding box,
 * so an undeclared hole or dimple is found too. Its limits: it sees only the kinds it is given, and only
 * features on the faces of the bounding box; a feature of another kind or size, or on an inner or slanted
 * face, is invisible to it. Enough for the bars (every feature they cut is a hole or dimple on a box face).
 * {@link #scanLattice} runs the probes at every 4 mm lattice point inside the bounding box, facing each of the
 * six ways, so it also sees features on inner faces (the corner plates) and features whose point is not on a
 * bounding-box face (a ball's centre is on the plate's face, 2 mm inside the box). Neither scan sees a feature
 * whose point is off the lattice or on a slanted face; {@link #scanPlanes} scans chosen heights for parts whose
 * features are off the lattice in z (the bearing parts). Inside a bar's cell, where three holes and the centre
 * sphere meet, the clicker tip's probe fits where no tip is: scan such parts without that kind (the braces).
 * The turn rule is not probed: it follows from the kind.
 */
final class Probes
{
	/** Allowed volume, mm³, in a region that must be empty (Manifold leaves slivers of about 1e-9). */
	static final double EMPTY_MM3 = 1e-3;
	static final double LATTICE = 4.0;
	/**
	 * The kinds a bar, clicker, plate or brace can have: their full-lattice scans look for these. The bearing joint's
	 * ten kinds (six, the axle's two ends, the housing ring and the axle lock) are scanned on the bearing parts, axles and housing parts
	 * and, to show their probes fit nowhere else, on a sample of the others ({@code BearingConnectionsTest}): scanning
	 * every plate and brace for all thirteen kinds (as they were then) nearly doubled verify's time.
	 */
	static final List<Kind> CORE_KINDS = List.of(Kind.HOLE, Kind.DIMPLE, Kind.CLICKER_TIP, Kind.CLICKER_BASE,
			Kind.CROSS_POCKET, Kind.ROUND_POCKET, Kind.BALL);
	/** The kinds whose probe empties a core of radius at least 1 from 0.2 to 1 mm inside the face. */
	private static final Set<Kind> HOLLOW = EnumSet.of(Kind.HOLE, Kind.DIMPLE, Kind.CROSS_POCKET, Kind.ROUND_POCKET,
			Kind.INSERT_POCKET, Kind.AXLE_HOLE, Kind.AXLE_SNAP, Kind.RING);
	/** The kinds whose probe empties a core of radius at least 1 from 0.2 to 1 mm beyond the point (outward). */
	private static final Set<Kind> CLEAR_BEYOND = EnumSet.of(Kind.HOLE, Kind.AXLE_HOLE, Kind.BEARING_SEAT, Kind.BEARING, Kind.AXLE_SNAP, Kind.RING,
			Kind.CLICKER_TAIL, Kind.TAIL_SLOT);
	/**
	 * The kinds whose probe reaches far from its point (the wheel's rim and the tyre: about 97 mm): the scans check them
	 * on the whole part, not on the 20 mm cube cut out around the lattice point.
	 */
	private static final Set<Kind> WIDE = EnumSet.of(Kind.RIM, Kind.TYRE);
	private static final int RES = 32;

	private final JavaCSG csg;
	private final double s;

	Probes(JavaCSG csg)
	{
		this(csg, 1.0);
	}

	/** Probes for parts made at {@code scale}: every probe size and the lattice step are multiplied by it. */
	Probes(JavaCSG csg, double scale)
	{
		this.csg = csg;
		this.s = scale;
	}

	/** The lattice step at this scale: 4 mm times the scale. */
	double lattice()
	{
		return LATTICE * s;
	}

	/** A region in the point's frame, and the fraction of it that must be part (0: none of it may be). */
	record Region(Geometry3D shape, double solidFraction)
	{
	}

	/** The regions of one kind's probe: each must be empty, or solid to at least its fraction. */
	List<Region> probe(Kind kind)
	{
		return switch (kind)
		{
			// inward is -z: the hole's first click section is empty past its 4.5 mm ridge; around it, beyond the
			// dimples (2.1 mm deep) and before the perpendicular holes (6.5 mm deep), is wall, and so is the face
			// right around the opening (the dimples are farther out); and just beyond the opening is room, so the
			// blind inner end of a hole (a brace's end-face holes end inside it) is not taken for an opening; that room
			// reaches 2 mm out, so the 45° cone closing a blind hole (the printer stand's, singleClickHole(true): still
			// 4.5 mm in radius 1 mm past its last section) is not taken for room either
			case HOLE -> List.of(empty(cylinder(4.3, -7.8, -0.2)), new Region(annulus(6, 7, -6, -5), 0.99),
					new Region(annulus(6, 7, -1, -0.2), 0.99), empty(cylinder(4.3, 0.2, 2)));
			// the dimple's sphere (radius 2.1) is empty; a ring just outside it, just under the face, is solid
			case DIMPLE -> List.of(empty(csg.sphere3D(s * 2 * 1.8, RES, true)), new Region(annulus(2.6, 3.4, -1, -0.2), 0.99));
			// the tip sticks out along +z: its core is part (flats and slit leave about 40 % of a 4.2 disc);
			// beyond radius 5.8 is the room for the hole's wall; behind the plane, at radius 5.8 to 6.3, is the
			// flange of the clicker's own base (a tip's plane is where its base ends), and just behind the plane, at the
			// same radius, is the room around the base's 1.5 mm neck (radius 5.4), so a plane inside the neck of a
			// clicker whose base goes on below its flange (the TT motor adapter's long tail) is not taken for the tip's
			case CLICKER_TIP -> List.of(empty(annulus(5.8, 7, 0.5, 6.5)), new Region(cylinder(4.2, 0.5, 6.5), 0.3),
					new Region(annulus(5.8, 6.3, -3.7, -2.8), 0.3), empty(annulus(5.8, 6.3, -1.3, -0.2)));
			// the base fills a 4 mm pocket from its flange (radius 6.5 from the plane to 1.5) to its neck (radius
			// 5.5 from 2.5 to 4): its core is part (flats leave about 95 %), and so is the flange ring (about 40
			// %, between the flats) but not the same ring at the neck; beyond radius 7.5 is the plate
			case CLICKER_BASE -> List.of(empty(annulus(7.5, 9, 0.5, 3.5)), new Region(cylinder(4, 0.3, 3.7), 0.9),
					new Region(annulus(5.8, 6.3, 0.3, 1.2), 0.3), empty(annulus(5.8, 6.3, 2.8, 3.7)));
			// inward is -z: the pocket goes through the 4 mm plate (its core is empty all the way); at its flange
			// end (radius 6.6, 1.5 deep) the four slot ends at radius 6 are empty, which the narrow end (5.6) is
			// not; between the slots (45°, radius 5.8) the cross pocket leaves plate, which is how it differs
			// from a round one; around it, to the plate's far face, is plate
			case CROSS_POCKET -> List.of(empty(cylinder(3, -3.8, -0.2)), empty(pocketSlotEnds()),
					new Region(pocketDiagonals(), 0.9), new Region(annulus(7, 7.8, -3.8, -0.2), 0.99));
			case ROUND_POCKET -> List.of(empty(cylinder(3, -3.8, -0.2)), empty(pocketSlotEnds()),
					empty(pocketDiagonals()), new Region(annulus(7, 7.8, -3.8, -0.2), 0.99));
			// the ball (radius 2) stands out along +z from its centre on the face: its core is part, around it (out
			// to where the next ball or wall could be) and above its top is room for the dimple's part, and just
			// under the face around it is plate
			case BALL -> List.of(new Region(cylinder(1, 0.2, 1.2), 0.9), empty(annulus(2.3, 3.2, 0.2, 1.5)),
					empty(cylinder(1.5, 2.2, 3.5)), new Region(annulus(2.4, 3.4, -1, -0.2), 0.99));
			// the bearing joint's kinds (fixed millimetres: the bought 16 mm thrust bearing and 8 mm axle)
			// the seat's point is on its floor and outward (+z) is toward its opening: the 16.1 mm seat (radius 8.05)
			// is empty for its 2.2 mm depth and walled around; under the floor the cone (radius 7.85 or less) leaves a
			// ledge the ring rests on (an insert pocket's arms cut about 30 % of it), and so does the housing's flat
			// floor; the ledge reaches in past radius 8.1, so a plane inside the housing's 16.2 mm bore, which is wall
			// only from 8.1 out, is not taken for a floor; past the opening is room
			case BEARING_SEAT -> List.of(empty(cylinder(7.8, 0.2, 2.0)), new Region(annulus(8.4, 9.4, 0.2, 2.0), 0.99),
					new Region(annulus(7.9, 8.4, -1.2, -0.2), 0.5), new Region(annulus(7.9, 8.1, -1.2, -0.2), 0.5),
					empty(cylinder(7.8, 2.4, 3.2)));
			// the bearing's ring (radius 4.2 to 8) is part behind its face; around it is room for the seat's wall,
			// and beyond its face is room
			case BEARING -> List.of(new Region(annulus(5, 7.5, -2, -0.2), 0.99), empty(annulus(8.2, 9, -2, -0.2)),
					empty(cylinder(7.5, 0.2, 1.2)));
			// inward is -z: the pocket's four arms (to radius 10) are empty at their ends and its middle (the bearing
			// seat's 13.3 mm opening) is empty; between the arms (45°, radius 8) is plate, and so is the floor under
			// the arm ends, 1.4 mm down
			case INSERT_POCKET -> List.of(empty(axisCylinders(9, 0.4, -1.2, -0.2)), empty(cylinder(6.4, -1.2, -0.2)),
					new Region(diagonalCylinders(8, 0.5, -1.2, -0.2), 0.9), new Region(axisCylinders(9.2, 0.4, -2.2, -1.6), 0.9));
			// the key's arm ends stick out along +z for 1.4 mm; between them (45°, radius 8) and past the key is room
			// for the plate; behind the plane is the insert's boss (radius 5.4) around its axle hole
			case INSERT_KEY -> List.of(new Region(axisCylinders(9, 0.4, 0.2, 1.2), 0.9),
					empty(diagonalCylinders(8, 0.5, 0.2, 1.2)), empty(cylinder(9.5, 1.6, 2.4)),
					new Region(annulus(4.8, 5.2, -1.2, -0.2), 0.9));
			// the boss (radius 5.4, 3 mm) sticks out along +z around its axle hole (radius 4.5 at most); around it
			// and past its end is room for the bar's hole; behind the plane is the insert's 13.1 mm disc
			case INSERT_BOSS -> List.of(new Region(annulus(4.7, 5.2, 0.2, 1.8), 0.9), empty(annulus(5.6, 6.5, 0.2, 2.8)),
					empty(cylinder(5.6, 3.2, 4)), new Region(annulus(6.0, 6.4, -1.2, -0.2), 0.9));
			// inward is -z: the axle's core is empty (a lock's ridge reaches in to 2.6 mm from the axis); 1 to 1.3 mm in,
			// the wall at radius 4.6 to 5 is solid (a clicker hole is 5.5 wide there; the band ends inside the 1.4 mm
			// spacer, and starts below the inserts' coned top, whose wall thins to nothing at the opening); past the
			// opening is room out to that wall's radius, so a plane inside the hole is not taken for an opening; between
			// the flats and the ridge (45°, radius 3.3) the 8 mm axle's room is empty too, so a narrower hole (the servo
			// adapter's 5.8 mm spline hole) is not taken for an axle's
			case AXLE_HOLE -> List.of(empty(cylinder(2.4, -3.5, -0.2)), new Region(annulus(4.6, 5.0, -1.3, -1.0), 0.99),
					empty(cylinder(5.0, 0.2, 1.0)), empty(diagonalCylinders(3.3, 0.3, -1.2, -0.2)));
			// the axle's ends (shaft radius 4.05 with flats 7 mm apart; head radius 5.05, 1.8 thick; lip radius 4.65 for
			// 1 mm, then a cone to 3.45 at 2.2; a 2.4 mm slit splits the snap end 9 mm deep): +z is along the shaft.
			// The head is solid behind the plane, core and flange past the shaft's radius, with nothing behind it; the
			// shaft's core is solid beyond it, and around the shaft is room for the hole's wall
			case AXLE_HEAD -> List.of(new Region(cylinder(1, -1.6, -0.2), 0.99), new Region(annulus(4.3, 4.9, -1.6, -0.2), 0.4),
					empty(cylinder(5.5, -3, -2.0)), new Region(cylinder(2, 0.5, 3), 0.9), empty(annulus(4.3, 5.5, 0.2, 2)));
			// the lip is solid behind the plane past the shaft's radius, its slit empty through the core both ways,
			// nothing past its tip; the shaft's wall is solid beyond it, and around the shaft is room for the hole's wall
			case AXLE_SNAP -> List.of(empty(cylinder(1, -2, 3)), new Region(annulus(4.2, 4.5, -0.8, -0.2), 0.4),
					empty(cylinder(5, -3.5, -2.4)), new Region(annulus(2, 3.5, 0.5, 3), 0.4), empty(annulus(4.3, 5.5, 0.2, 2)));
			// a housing ring (radius 5.5 to 8.05, at least 1.4 mm tall) is part behind its face; its 11 mm hole is empty
			// there (the bearing's ring, from radius 4.2, is not), and so is the room around it and beyond its face
			case RING -> List.of(new Region(annulus(6, 7.6, -1.2, -0.2), 0.99), empty(cylinder(5.2, -1.2, -0.2)),
					empty(annulus(8.4, 9.4, -1.2, -0.2)), empty(cylinder(7.8, 0.2, 1.2)));
			// the axle lock, 2 mm thin in y, its prongs at x = 2 to 4.05 split by a 4 mm gap, the barbs (radius 4.65,
			// 1 mm long, then a cone) behind the plane, the head 5.2 to 7 mm beyond it: +z is along the prongs towards
			// the head. The gap is empty through the barbs and the prongs; the barbs are solid behind the plane past the
			// prongs' radius, with room there beyond it; the prongs are solid; beside the slice (y = 1.7) is room, so an
			// axle's round snap end is not taken for a lock; the head is solid
			case AXLE_LOCK -> List.of(empty(cylinder(1, -2.5, 4.8)), new Region(cylindersAt(new double[][]{{4.35, 0}, {-4.35, 0}}, 0.25, -0.8, -0.2), 0.9),
					empty(cylindersAt(new double[][]{{4.4, 0}, {-4.4, 0}}, 0.2, 0.2, 2)),
					new Region(cylindersAt(new double[][]{{3, 0}, {-3, 0}}, 0.5, 0.5, 4.5), 0.99),
					empty(cylindersAt(new double[][]{{3, 1.7}, {-3, 1.7}, {3, -1.7}, {-3, -1.7}}, 0.4, -0.8, 4.5)),
					new Region(cylinder(0.8, 5.4, 6.8), 0.99));
			// the wheel's rim and the tyre (fixed millimetres, the 200 mm wheel), the point on the axis at the groove's
			// mid-plane: each region is eight small cylinders round the axis, between the wheel's spokes, and the same
			// both ways along the axis, so either point direction fits. The rim is solid at radius 86 beside the groove,
			// the groove (radius 89 to 91, 3 mm either side of the mid-plane) is empty, the rim's edges at radius 90,
			// 8.5 to 11.5 mm either side, are solid, and out at radius 96 is room for the tyre
			case RIM -> List.of(new Region(aroundAxis(86, 0.8, -3, 3), 0.99), empty(aroundAxis(90, 1, -3, 3)),
					new Region(aroundAxis(90, 1, -11.5, -8.5), 0.99), new Region(aroundAxis(90, 1, 8.5, 11.5), 0.99),
					empty(aroundAxis(96, 1, -11, 11)));
			// the tyre is its complement: the ridge (radius 89 to 91, 3 mm either side) is solid, inside it is room for
			// the rim, beside the ridge at radius 90 is room for the rim's edges, and the tyre's body at radius 96 is solid
			case TYRE -> List.of(new Region(aroundAxis(90, 1, -3, 3), 0.99), empty(aroundAxis(86, 0.8, -3, 3)),
					empty(aroundAxis(90, 1, -11.5, -8.5)), empty(aroundAxis(90, 1, 8.5, 11.5)),
					new Region(aroundAxis(96, 1, -11, 11), 0.99));
			// the servo clicker's tail (fixed millimetres: the base's radius 6.4 with flats 7 mm apart across y, 4 mm
			// long), the point at its end, +z out of it: behind the plane the core is part, and so are the round sides
			// between the flats (about 40 % of the ring) for 3.4 mm, so a clicker's 1.5 mm flange is not taken for a
			// tail; beside the flats (y = ±5) and around the round sides (radius 6.8 to 7.6) is room for the slot's walls,
			// so a bar's wall beside its hole is not taken for a tail; beyond the end is room for the slot's floor
			case CLICKER_TAIL -> List.of(new Region(cylinder(4, -3.7, -0.3), 0.9), new Region(annulus(5.8, 6.2, -3.7, -0.3), 0.3),
					empty(cylindersAt(new double[][]{{0, 5}, {0, -5}}, 0.8, -3.7, -0.3)), empty(annulus(6.8, 7.6, -3.7, -0.3)),
					empty(cylinder(6.6, 0.2, 1.5)));
			// the servo adapter's slot for that tail (13 mm across, 7 mm wide across y, 4 mm deep), the point on its
			// floor, +z out of it: the slot is empty, out to its round ends at (±6, 0); beside its flats (y = ±4.5) is
			// the adapter's wall, which is how it differs from a hole or a pocket; under the floor is part
			case TAIL_SLOT -> List.of(empty(cylinder(3, 0.2, 3.8)), empty(cylindersAt(new double[][]{{6, 0}, {-6, 0}}, 0.3, 0.2, 3.8)),
					new Region(cylindersAt(new double[][]{{0, 4.5}, {0, -4.5}}, 0.5, 0.2, 3.8), 0.99),
					new Region(cylinder(2.5, -1.2, -0.2), 0.99));
		};
	}

	/** Eight small cylinders of radius r about z at distance d from the axis, at 22.5° + k · 45° (between a wheel's spokes), from z0 to z1. */
	private Geometry3D aroundAxis(double d, double r, double z0, double z1)
	{
		double[][] xys = new double[8][];
		for (int k = 0; k < 8; k++)
		{
			double a = Math.toRadians(22.5 + 45 * k);
			xys[k] = new double[]{d * Math.cos(a), d * Math.sin(a)};
		}
		return cylindersAt(xys, r, z0, z1);
	}

	/** Four small cylinders at the pocket's slot ends (radius 6 on the x and y axes), in its flange end. */
	private Geometry3D pocketSlotEnds()
	{
		List<Geometry3D> c = new ArrayList<>();
		for (double[] xy : new double[][]{{6, 0}, {-6, 0}, {0, 6}, {0, -6}})
		{
			c.add(csg.translate3D(s * xy[0], s * xy[1], 0).transform(cylinder(0.4, -1.3, -0.2)));
		}
		return csg.union3D(c);
	}

	/** Four small cylinders between the slots (radius 5.8 at 45°), in the pocket's flange end. */
	private Geometry3D pocketDiagonals()
	{
		double d = 5.8 / Math.sqrt(2);
		List<Geometry3D> c = new ArrayList<>();
		for (double[] xy : new double[][]{{d, d}, {-d, d}, {d, -d}, {-d, -d}})
		{
			c.add(csg.translate3D(s * xy[0], s * xy[1], 0).transform(cylinder(0.3, -1.3, -0.2)));
		}
		return csg.union3D(c);
	}

	/** Small cylinders of radius r about z at the given (x, y), from z0 to z1. */
	private Geometry3D cylindersAt(double[][] xys, double r, double z0, double z1)
	{
		List<Geometry3D> c = new ArrayList<>();
		for (double[] xy : xys)
		{
			c.add(csg.translate3D(s * xy[0], s * xy[1], 0).transform(cylinder(r, z0, z1)));
		}
		return csg.union3D(c);
	}

	/** Four small cylinders of radius r on the x and y axes at distance d from the axis, from z0 to z1. */
	private Geometry3D axisCylinders(double d, double r, double z0, double z1)
	{
		List<Geometry3D> c = new ArrayList<>();
		for (double[] xy : new double[][]{{d, 0}, {-d, 0}, {0, d}, {0, -d}})
		{
			c.add(csg.translate3D(s * xy[0], s * xy[1], 0).transform(cylinder(r, z0, z1)));
		}
		return csg.union3D(c);
	}

	/** Four small cylinders of radius r at 45° between the axes, at distance d from the axis, from z0 to z1. */
	private Geometry3D diagonalCylinders(double d, double r, double z0, double z1)
	{
		return csg.rotate3DZ(csg.degrees(45)).transform(axisCylinders(d, r, z0, z1));
	}

	private static Region empty(Geometry3D shape)
	{
		return new Region(shape, 0);
	}

	/** The probe of a kind turned to face a direction (still at the origin), and each region's volume: made once. */
	private record Turned(List<Geometry3D> shapes, List<Region> regions, double[] volumes)
	{
	}

	private final Map<String, Turned> turned = new HashMap<>();

	private Turned turned(Kind kind, Direction d)
	{
		return turned.computeIfAbsent(kind + " " + d, key ->
		{
			List<Region> regions = probe(kind);
			List<Geometry3D> shapes = new ArrayList<>();
			double[] volumes = new double[regions.size()];
			for (int i = 0; i < regions.size(); i++)
			{
				shapes.add(turn(d).transform(regions.get(i).shape()));
				volumes[i] = volume(regions.get(i).shape());
			}
			return new Turned(shapes, regions, volumes);
		});
	}

	/** Why the point does not fit the part, or null when it does. */
	String check(Geometry3D part, ConnectionPoint p)
	{
		Turned t = turned(p.kind(), p.direction());
		for (int i = 0; i < t.regions().size(); i++)
		{
			Region r = t.regions().get(i);
			Geometry3D region = csg.translate3D(p.x(), p.y(), p.z()).transform(t.shapes().get(i));
			double inPart = volume(csg.intersection3D(part, region));
			if (r.solidFraction() == 0 && inPart > EMPTY_MM3)
			{
				return String.format(Locale.ROOT, "%s: %.3f mm3 of part where it must be empty", p, inPart);
			}
			if (r.solidFraction() > 0 && inPart / t.volumes()[i] < r.solidFraction())
			{
				return String.format(Locale.ROOT, "%s: only %.1f %% part where at least %.0f %% must be", p,
						100 * inPart / t.volumes()[i], 100 * r.solidFraction());
			}
		}
		return null;
	}

	/** Every failure of the part's declared points; empty when all fit. */
	List<String> checkAll(MadePart part)
	{
		List<String> failures = new ArrayList<>();
		for (ConnectionPoint p : part.points())
		{
			String f = check(part.shape(), p);
			if (f != null)
			{
				failures.add(part.name() + ": " + f);
			}
		}
		return failures;
	}

	/**
	 * Every point of the given hollow kinds that the probes find at a 4 mm lattice point of a face of the
	 * part's bounding box, facing out of that face. Turn rules are not scanned: they are taken from the declared
	 * point of the same kind, position and direction (or FREE when none is declared).
	 */
	Set<ConnectionPoint> scan(MadePart part, List<Kind> kinds)
	{
		Geometry3D g = part.shape();
		double[] min = {g.getMin().x(), g.getMin().y(), g.getMin().z()};
		double[] max = {g.getMax().x(), g.getMax().y(), g.getMax().z()};
		Set<ConnectionPoint> found = new LinkedHashSet<>();
		for (Direction d : Direction.values())
		{
			int axis = d.x != 0 ? 0 : d.y != 0 ? 1 : 2;
			int a1 = (axis + 1) % 3, a2 = (axis + 2) % 3;
			double plane = (d.x + d.y + d.z) > 0 ? max[axis] : min[axis];
			for (double u = latticeUp(min[a1]); u <= max[a1] + 1e-9; u += lattice())
			{
				for (double v = latticeUp(min[a2]); v <= max[a2] + 1e-9; v += lattice())
				{
					double[] c = new double[3];
					c[axis] = plane;
					c[a1] = u;
					c[a2] = v;
					for (Kind k : kinds)
					{
						ConnectionPoint candidate = new ConnectionPoint(k, c[0], c[1], c[2], d, Turn.FREE);
						if (check(g, candidate) == null)
						{
							found.add(withDeclaredTurn(part, candidate));
						}
					}
				}
			}
		}
		return found;
	}

	private static ConnectionPoint withDeclaredTurn(MadePart part, ConnectionPoint c)
	{
		for (ConnectionPoint p : part.points())
		{
			if (p.kind() == c.kind() && p.x() == c.x() && p.y() == c.y() && p.z() == c.z() && p.direction() == c.direction())
			{
				return p;
			}
		}
		return c;
	}

	private double latticeUp(double v)
	{
		return Math.ceil(v / lattice() - 1e-9) * lattice();
	}

	/**
	 * Every point of the given kinds that the probes find at any 4 mm lattice point inside the part's bounding
	 * box (faces included), facing any of the six ways: unlike {@link #scan}, it also sees features on inner
	 * faces and features whose point lies inside the box (a ball's centre). To keep it quick, each lattice point
	 * is first cut out of the part with a cube that holds every probe but the wide ones (20 mm across; the wheel's rim
	 * and the tyre are checked on the whole part); where that is empty or all solid no probe
	 * can fit, and the probes run on the cut piece, which gives the same volumes. Turn rules as in {@link #scan}.
	 */
	Set<ConnectionPoint> scanLattice(MadePart part, List<Kind> kinds)
	{
		Geometry3D g = part.shape();
		List<Double> zs = new ArrayList<>();
		for (double z = latticeUp(g.getMin().z()); z <= g.getMax().z() + 1e-9; z += lattice())
		{
			zs.add(z);
		}
		return scanAt(part, kinds, zs);
	}

	/**
	 * {@link #scanLattice} at the 4 mm lattice in x and y but at the given heights in z: for the bearing parts, whose
	 * faces and seats (z = 2.2, 3.6, …) are off the lattice in z while their features are on it in x and y.
	 */
	Set<ConnectionPoint> scanPlanes(MadePart part, List<Kind> kinds, double... zs)
	{
		List<Double> list = new ArrayList<>();
		for (double z : zs)
		{
			list.add(z);
		}
		return scanAt(part, kinds, list);
	}

	/**
	 * {@link #scanPlanes}, but only at lattice points with x and y within {@code halfWidth} of the axis: for the wheel
	 * (200 mm across), whose hub and rim points are on its axis.
	 */
	Set<ConnectionPoint> scanPlanesNearAxis(MadePart part, List<Kind> kinds, double halfWidth, double... zs)
	{
		List<Double> list = new ArrayList<>();
		for (double z : zs)
		{
			list.add(z);
		}
		return scanAt(part, kinds, list, halfWidth);
	}

	private Set<ConnectionPoint> scanAt(MadePart part, List<Kind> kinds, List<Double> zs)
	{
		return scanAt(part, kinds, zs, Double.POSITIVE_INFINITY);
	}

	private Set<ConnectionPoint> scanAt(MadePart part, List<Kind> kinds, List<Double> zs, double halfWidth)
	{
		Geometry3D g = part.shape();
		double half = s * 10; // every probe but the wide ones lies within 9.6 mm (nominal) of its point
		Geometry3D cube = csg.box3D(2 * half, 2 * half, 2 * half, true);
		double cubeVolume = volume(cube);
		List<Kind> wide = kinds.stream().filter(WIDE::contains).toList();
		Set<ConnectionPoint> found = new LinkedHashSet<>();
		for (double x = latticeUp(Math.max(g.getMin().x(), -halfWidth)); x <= Math.min(g.getMax().x(), halfWidth) + 1e-9; x += lattice())
		{
			for (double y = latticeUp(Math.max(g.getMin().y(), -halfWidth)); y <= Math.min(g.getMax().y(), halfWidth) + 1e-9; y += lattice())
			{
				for (double z : zs)
				{
					// the wide kinds reach past the cube: they are checked on the whole part, at every point
					for (Kind k : wide)
					{
						for (Direction d : Direction.values())
						{
							ConnectionPoint candidate = new ConnectionPoint(k, x, y, z, d, Turn.FREE);
							if (check(g, candidate) == null)
							{
								found.add(withDeclaredTurn(part, candidate));
							}
						}
					}
					Geometry3D local = csg.intersection3D(g, csg.translate3D(x, y, z).transform(cube));
					double v = volume(local);
					if (v <= EMPTY_MM3 || v >= cubeVolume - EMPTY_MM3)
					{
						continue;
					}
					for (Direction d : Direction.values())
					{
						// every hollow kind's probe needs this small core just inside the face empty: one test for all of them
						boolean hollowCoreEmpty = volume(csg.intersection3D(local,
								csg.translate3D(x, y, z).transform(turn(d).transform(cylinder(1, -1, -0.2))))) <= EMPTY_MM3;
						// and these need the same core just beyond the point empty: a shortcut only, as the one above
						boolean beyondCoreEmpty = volume(csg.intersection3D(local,
								csg.translate3D(x, y, z).transform(turn(d).transform(cylinder(1, 0.2, 1))))) <= EMPTY_MM3;
						for (Kind k : kinds)
						{
							if (WIDE.contains(k) || (HOLLOW.contains(k) && !hollowCoreEmpty) || (CLEAR_BEYOND.contains(k) && !beyondCoreEmpty))
							{
								continue;
							}
							ConnectionPoint candidate = new ConnectionPoint(k, x, y, z, d, Turn.FREE);
							if (check(local, candidate) == null)
							{
								found.add(withDeclaredTurn(part, candidate));
							}
						}
					}
				}
			}
		}
		return found;
	}

	/** The turn that takes a shape drawn facing +z to face {@code d}. */
	private Transform3D turn(Direction d)
	{
		return switch (d)
		{
			case Z_PLUS -> csg.identity3D();
			case Z_MINUS -> csg.rotate3DX(csg.degrees(180));
			case X_PLUS -> csg.rotate3DY(csg.degrees(90));
			case X_MINUS -> csg.rotate3DY(csg.degrees(-90));
			case Y_PLUS -> csg.rotate3DX(csg.degrees(-90));
			case Y_MINUS -> csg.rotate3DX(csg.degrees(90));
		};
	}

	/** A cylinder about z of radius r from z0 to z1, nominal mm (multiplied by the scale). */
	private Geometry3D cylinder(double r, double z0, double z1)
	{
		return csg.translate3DZ(s * z0).transform(csg.cylinder3D(s * 2 * r, s * (z1 - z0), RES, false));
	}

	private Geometry3D annulus(double r0, double r1, double z0, double z1)
	{
		return csg.difference3D(cylinder(r1, z0, z1), cylinder(r0, z0 - 1, z1 + 1));
	}

	/** Volume of a Manifold geometry, 0 when it is empty. */
	static double volume(Geometry3D g)
	{
		return ShapeCheck.volume(g);
	}
}
