package org.abstractica.smartcubes.structure;

import org.abstractica.javacsg.JavaCSG;
import org.abstractica.smartcubes.base.Clickers;
import org.abstractica.smartcubes.base.MadePart;
import org.abstractica.smartcubes.base.connection.Direction;
import org.abstractica.smartcubes.base.plates.PlatesOld;

import java.util.List;

/**
 * The recipes (PLAN.md, "The model behind phases 7–9", layer 3): each kind of joint becomes real parts, placed on
 * the quarter-cell lattice in the half cell between the two parts' faces.
 * <ul>
 * <li>{@link JointKind#FIXED}: double clicker + square plate + square plate (Tog's first assembly,
 * {@code ThreeAssembliesTest} case 1). Each plate's balls sit in the dimples round the hole of the part it lies on,
 * and its cross pocket holds the clicker's base: both parts are held to the clicker, so the joint is rigid.</li>
 * <li>{@link JointKind#ROTATING_PLAIN}: double clicker + square plate on {@code a} + turn plate on {@code b} (case 2).
 * The clicker is held to {@code a}; {@code b} turns on the clicker's round tip, the turn plate between them.</li>
 * </ul>
 * The double clicker ({@code Clickers.doubleBaseClicker(1, 1)}) has its two bases in the middle of the half cell
 * and its tips in the two parts' holes. The square plate is the catalogue's {@code SinglePlate}
 * ({@code PlatesOld.simplePlatePart(1, 1, false, null)}: as made 24 by 24 by 4 · scale mm from the origin, its cross
 * pocket at (12, 12, 0) facing -z, four balls on top), the turn plate {@code TurnPlate} ({@code turnPlatePart}: a
 * 24 · scale mm disc on the axis, z = 0 to 4 · scale, its round pocket at z = 4 facing +z).
 * <p>
 * Not here yet: the bearing joint's recipe ({@link JointKind#ROTATING_BEARING}: {@code BBPlate} + 16 mm thrust
 * bearing + {@code BBPlate}, an axle and inserts; made per grid size, as the bearing does not scale), and the
 * stiffening plates round a fixed joint (corner and side plates where the layout allows). Both are later steps of
 * phase 8.
 */
public final class JointRecipes
{
	/** The square plate's pocket as made, in quarter cells: (12, 12, 0) · scale mm. */
	private static final Vec3i SQUARE_POCKET = new Vec3i(3, 3, 0);

	private final double scale;
	private final MadePart clicker;
	private final MadePart squarePlate;
	private final MadePart turnPlate;

	public JointRecipes(JavaCSG csg, double scale, int angularResolution)
	{
		this.scale = scale;
		PlatesOld plates = new PlatesOld(csg, scale, angularResolution);
		this.clicker = new Clickers(csg, scale, angularResolution).doubleBaseClicker(1, 1);
		this.squarePlate = plates.simplePlatePart(1, 1, false, null);
		this.turnPlate = plates.turnPlatePart();
	}

	public double scale()
	{
		return scale;
	}

	/** The parts that make the joint, named by their role ("double clicker", "square plate on a", ...). */
	public List<PlacedPart> parts(Joint j)
	{
		Direction d = j.toward();
		return switch (j.kind())
		{
			case FIXED -> List.of(doubleClicker(j), squarePlate("square plate on " + j.a(), j, d.opposite()),
					squarePlate("square plate on " + j.b(), j, d));
			case ROTATING_PLAIN -> List.of(doubleClicker(j), squarePlate("square plate on " + j.a(), j, d.opposite()),
					turnPlate("turn plate on " + j.b(), j, d));
			case ROTATING_BEARING -> throw new UnsupportedOperationException("The bearing joint's recipe is a later step");
		};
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
