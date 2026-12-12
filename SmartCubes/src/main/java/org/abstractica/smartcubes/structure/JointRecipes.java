package org.abstractica.smartcubes.structure;

import org.abstractica.javacsg.JavaCSG;
import org.abstractica.smartcubes.base.Clickers;
import org.abstractica.smartcubes.base.MadePart;
import org.abstractica.smartcubes.base.connection.Direction;
import org.abstractica.smartcubes.base.plates.PlatesOld;
import org.abstractica.smartcubes.scale1.ballbearings.BBAxlesAndPlates;
import org.abstractica.smartcubes.scale1.ballbearings.BBAxlesAndPlatesOld;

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
 * Not here yet: the axle that holds a bearing joint together along its axis. Nothing in this recipe does. The axle cannot
 * end inside the joint: a part's hole narrows to 9 mm from 3 mm in, and the axle's head is wider (10.1 mm). It runs through
 * both parts, so its length comes from them and not from the joint; how its ends are held waits on Tog
 * ({@code decisions/2026-12-12-what-holds-the-ends-of-the-axle.md}). Also not yet: the driven bearing joint (a lock
 * insert on the side that passes the turning force), and the stiffening plates round a fixed joint (corner and side
 * plates where the layout allows).
 */
public final class JointRecipes
{
	/** The square plate's pocket as made, in quarter cells: (12, 12, 0) · scale mm. */
	private static final Vec3i SQUARE_POCKET = new Vec3i(3, 3, 0);

	/** The one scale the bearing joint is made for: the 16 mm grid. */
	public static final double BEARING_SCALE = 1;

	/** As made: the bearing plate's face that lies on the bar, the insert's plane on that face, the bearing's middle. */
	private static final double PLATE_FACE = 3.6, INSERT_FACE = 1.4, BEARING_MIDDLE = 2.5;

	private final JavaCSG csg;
	private final double scale;
	private final MadePart clicker;
	private final MadePart squarePlate;
	private final MadePart turnPlate;
	private final MadePart bearingPlate;
	private final MadePart freeInsert;
	private final MadePart bearing;

	public JointRecipes(JavaCSG csg, double scale, int angularResolution)
	{
		this.csg = csg;
		this.scale = scale;
		PlatesOld plates = new PlatesOld(csg, scale, angularResolution);
		this.clicker = new Clickers(csg, scale, angularResolution).doubleBaseClicker(1, 1);
		MadePart square = plates.simplePlatePart(1, 1, false, null);
		// under the catalogue's name for it, which a parts list shows
		this.squarePlate = new MadePart("SinglePlate", square.shape(), square.points(), square.printTurn());
		this.turnPlate = plates.turnPlatePart();
		BBAxlesAndPlates bearings = new BBAxlesAndPlates(csg, angularResolution);
		this.bearingPlate = bearings.bbPlatePart();
		this.freeInsert = bearings.bbPlateAxleFreePart();
		this.bearing = new BBAxlesAndPlatesOld(csg, angularResolution).bbDummyPart();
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
