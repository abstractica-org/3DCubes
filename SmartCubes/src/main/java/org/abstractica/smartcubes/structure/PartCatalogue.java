package org.abstractica.smartcubes.structure;

import org.abstractica.javacsg.JavaCSG;
import org.abstractica.smartcubes.bambustuff.PrinterStand;
import org.abstractica.smartcubes.base.MadePart;
import org.abstractica.smartcubes.base.bricks.BasicBricks;
import org.abstractica.smartcubes.base.bricks.CrossBricks;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The structural parts a saved structure ({@link StructureFile}) can name, made again from their name at one scale and
 * angular resolution: the bars ({@code Cube<x>x<y>x<z>}, {@code BasicBricks.bar}), the diagonal braces
 * ({@code CrossBrick<l>x<w>x<h>}, {@code CrossBricks.crossBrickPart}) and the printer stand's foot ({@code PrinterStand}).
 * Each name is made once and then handed out again, so a structure of many alike bars holds one part for them. The
 * joints' and plates' own parts are not here: the recipes make those.
 */
public final class PartCatalogue
{
	private static final Pattern BAR = Pattern.compile("Cube(\\d+)x(\\d+)x(\\d+)"), BRACE = Pattern.compile("CrossBrick(\\d+)x(\\d+)x(\\d+)");
	private static final String FOOT = "PrinterStand";

	private final JavaCSG csg;
	private final double scale;
	private final int angularResolution;
	private final Map<String, MadePart> made = new HashMap<>();

	public PartCatalogue(JavaCSG csg, double scale, int angularResolution)
	{
		this.csg = csg;
		this.scale = scale;
		this.angularResolution = angularResolution;
	}

	/** Whether a part of this name can be made again from it. */
	public static boolean knows(String name)
	{
		return BAR.matcher(name).matches() || BRACE.matcher(name).matches() || name.equals(FOOT);
	}

	/** The part of this name; fails for a name the catalogue does not know ({@link #knows}). */
	public MadePart part(String name)
	{
		MadePart p = made.get(name);
		if (p == null)
		{
			p = make(name);
			made.put(name, p);
		}
		return p;
	}

	private MadePart make(String name)
	{
		Matcher m = BAR.matcher(name);
		if (m.matches())
		{
			return new BasicBricks(csg, scale, angularResolution).bar(i(m, 1), i(m, 2), i(m, 3));
		}
		m = BRACE.matcher(name);
		if (m.matches())
		{
			return new CrossBricks(csg, scale, angularResolution).crossBrickPart(i(m, 1), i(m, 2), i(m, 3));
		}
		if (name.equals(FOOT))
		{
			return new PrinterStand(csg, scale, angularResolution).printerStandPart();
		}
		throw new IllegalArgumentException("No part named " + name + " in the catalogue: bars (Cube<x>x<y>x<z>), braces (CrossBrick<l>x<w>x<h>) and "
				+ FOOT + " only");
	}

	private static int i(Matcher m, int group)
	{
		return Integer.parseInt(m.group(group));
	}
}
