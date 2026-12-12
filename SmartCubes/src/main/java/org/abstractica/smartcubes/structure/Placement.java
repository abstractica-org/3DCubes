package org.abstractica.smartcubes.structure;

import org.abstractica.smartcubes.base.MadePart;

/**
 * A structural part (a bar, a brace, ...) placed in the structure's grid: in whole cells, at one of the 24
 * {@link Rotation}s. The part is made in the bars' frame: its cell (0, 0, 0) is centred on (12, 12, 12) · scale mm
 * (a bar's first hole crossing; {@code BasicBricks.bar}), its next cells 16 · scale mm on. The placement turns the
 * part about the centre of that first cell, then moves it by {@code cell} whole cells: so the part's cell
 * (i, j, k) lands in the structure's cell {@code cell + rotation(i, j, k)}, and the structure's cell c is centred on
 * (16 · c + 12) · scale mm.
 */
public record Placement(String name, MadePart part, Vec3i cell, Rotation rotation)
{
	/** The centre of a part's first cell, in quarter cells: (12, 12, 12) · scale mm. */
	public static final Vec3i FIRST_CELL_CENTRE = new Vec3i(3, 3, 3);

	/**
	 * The same placement on the quarter-cell lattice, turned about the part's own origin: the offset is
	 * {@code 4 · cell + c − rotation(c)}, c the first cell's centre.
	 */
	public PlacedPart placed()
	{
		Vec3i offset = cell.times(4).plus(FIRST_CELL_CENTRE).minus(rotation.apply(FIRST_CELL_CENTRE));
		return new PlacedPart(name, part, rotation, offset);
	}
}
