package org.abstractica.smartcubes.base.connection;

import org.abstractica.javacsg.Geometry3D;
import org.abstractica.javacsg.JavaCSG;
import org.abstractica.javacsg.Transform3D;
import org.abstractica.smartcubes.base.MadePart;
import org.abstractica.smartcubes.baseline.ShapeCheck;

import java.util.ArrayList;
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
 * 5.4 and 7 mm across its flats with a 4 mm slit, clicker base radius 6.5.
 * <p>
 * {@link #scan} runs the hollow probes at every 4 mm lattice point of every face of the part's bounding box,
 * so an undeclared hole or dimple is found too. Its limits: it sees only the kinds it is given, and only
 * features on the faces of the bounding box; a feature of another kind or size, or on an inner or slanted
 * face, is invisible to it. Enough for the bars (every feature they cut is a hole or dimple on a box face);
 * extend it as other families declare their points. The turn rule is not probed.
 */
final class Probes
{
	/** Allowed volume, mm³, in a region that must be empty (Manifold leaves slivers of about 1e-9). */
	static final double EMPTY_MM3 = 1e-3;
	static final double LATTICE = 4.0;
	private static final int RES = 32;

	private final JavaCSG csg;

	Probes(JavaCSG csg)
	{
		this.csg = csg;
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
			// right around the opening (the dimples are farther out)
			case HOLE -> List.of(empty(cylinder(4.3, -7.8, -0.2)), new Region(annulus(6, 7, -6, -5), 0.99),
					new Region(annulus(6, 7, -1, -0.2), 0.99));
			// the dimple's sphere (radius 2.1) is empty; a ring just outside it, just under the face, is solid
			case DIMPLE -> List.of(empty(csg.sphere3D(2 * 1.8, RES, true)), new Region(annulus(2.6, 3.4, -1, -0.2), 0.99));
			// the tip sticks out along +z: its core is part (flats and slit leave about 40 % of a 4.2 disc);
			// beyond radius 5.8 is the room for the hole's wall; behind the plane, at radius 5.8 to 6.3, is the
			// flange of the clicker's own base (a tip's plane is where its base ends)
			case CLICKER_TIP -> List.of(empty(annulus(5.8, 7, 0.5, 6.5)), new Region(cylinder(4.2, 0.5, 6.5), 0.3),
					new Region(annulus(5.8, 6.3, -3.7, -2.8), 0.3));
			// the base fills a 4 mm pocket from its flange (radius 6.5 from the plane to 1.5) to its neck (radius
			// 5.5 from 2.5 to 4): its core is part (flats leave about 95 %), and so is the flange ring (about 40
			// %, between the flats) but not the same ring at the neck; beyond radius 7.5 is the plate
			case CLICKER_BASE -> List.of(empty(annulus(7.5, 9, 0.5, 3.5)), new Region(cylinder(4, 0.3, 3.7), 0.9),
					new Region(annulus(5.8, 6.3, 0.3, 1.2), 0.3), empty(annulus(5.8, 6.3, 2.8, 3.7)));
		};
	}

	private static Region empty(Geometry3D shape)
	{
		return new Region(shape, 0);
	}

	/** Why the point does not fit the part, or null when it does. */
	String check(Geometry3D part, ConnectionPoint p)
	{
		for (Region r : probe(p.kind()))
		{
			Geometry3D region = place(p, r.shape());
			double inPart = volume(csg.intersection3D(part, region));
			if (r.solidFraction() == 0 && inPart > EMPTY_MM3)
			{
				return String.format(Locale.ROOT, "%s: %.3f mm3 of part where it must be empty", p, inPart);
			}
			if (r.solidFraction() > 0 && inPart / volume(region) < r.solidFraction())
			{
				return String.format(Locale.ROOT, "%s: only %.1f %% part where at least %.0f %% must be", p,
						100 * inPart / volume(region), 100 * r.solidFraction());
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
			for (double u = latticeUp(min[a1]); u <= max[a1] + 1e-9; u += LATTICE)
			{
				for (double v = latticeUp(min[a2]); v <= max[a2] + 1e-9; v += LATTICE)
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

	private static double latticeUp(double v)
	{
		return Math.ceil(v / LATTICE - 1e-9) * LATTICE;
	}

	/** A shape drawn in the point's frame (the point at the origin, facing +z), moved to the point. */
	private Geometry3D place(ConnectionPoint p, Geometry3D g)
	{
		Transform3D turn = switch (p.direction())
		{
			case Z_PLUS -> csg.identity3D();
			case Z_MINUS -> csg.rotate3DX(csg.degrees(180));
			case X_PLUS -> csg.rotate3DY(csg.degrees(90));
			case X_MINUS -> csg.rotate3DY(csg.degrees(-90));
			case Y_PLUS -> csg.rotate3DX(csg.degrees(-90));
			case Y_MINUS -> csg.rotate3DX(csg.degrees(90));
		};
		return csg.translate3D(p.x(), p.y(), p.z()).transform(turn.transform(g));
	}

	private Geometry3D cylinder(double r, double z0, double z1)
	{
		return csg.translate3DZ(z0).transform(csg.cylinder3D(2 * r, z1 - z0, RES, false));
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
