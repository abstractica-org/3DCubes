package org.abstractica.smartcubes.base;

import org.abstractica.javacsg.JavaCSG;
import org.abstractica.smartcubes.base.connection.Feature;

/**
 * The clickers, the split snap pins that join parts, as {@link MadePart}s: used standing along +z, printed
 * lying down (turned 90° about x, as the committed STLs were exported).
 */
public class Clickers
{
	private final JavaCSG csg;
	private final Features features;

	public Clickers(JavaCSG csg, double scale, int angularResolution)
	{
		this.csg = csg;
		this.features = new Features(csg, scale, angularResolution);
	}

	/** {@code Clickers/BaseClicker.stl}: one base, a tip of one section. */
	public MadePart baseClicker()
	{
		Feature f = features.baseClickerFeature(1);
		return new MadePart("BaseClicker", f.shape(), f.points(), csg.rotate3DX(csg.degrees(90)));
	}

	/**
	 * Two clickers base to base: {@code Clickers/DoubleBaseClicker.stl} is (1, 1),
	 * {@code Clickers/DoubleBaseClicker3x3.stl} is (3, 3).
	 */
	public MadePart doubleBaseClicker(int lengthA, int lengthB)
	{
		Feature f = features.doubleBaseClickerFeature(lengthA, lengthB);
		String name = lengthA == 1 && lengthB == 1 ? "DoubleBaseClicker" : "DoubleBaseClicker" + lengthA + "x" + lengthB;
		return new MadePart(name, f.shape(), f.points(), csg.rotate3DX(csg.degrees(90)));
	}
}
