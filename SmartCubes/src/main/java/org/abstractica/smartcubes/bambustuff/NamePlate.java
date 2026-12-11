package org.abstractica.smartcubes.bambustuff;

import org.abstractica.javacsg.Geometry2D;
import org.abstractica.javacsg.Geometry3D;
import org.abstractica.javacsg.JavaCSG;
import org.abstractica.javacsg.JavaCSGFactory;
import org.abstractica.smartcubes.base.Features;
import org.abstractica.smartcubes.base.MadePart;
import org.abstractica.smartcubes.base.connection.Feature;

import java.util.ArrayList;
import java.util.List;

public class NamePlate
{
	private final JavaCSG csg;
	private final double scale;
	private final int angularResolution;
	private final Features features;

	public NamePlate(JavaCSG csg, double scale, int angularResolution)
	{
		this.csg = csg;
		this.scale = scale;
		this.angularResolution = angularResolution;
		this.features = new Features(csg, scale, angularResolution);
	}

	/**
	 * {@code NamePlates/P1S_n/NamePlateP1S_n.stl} ({@code textOnly} false: {@link #namePlatePart}'s shape) and
	 * {@code TextP1S_n.stl} ({@code textOnly} true): the text alone, 0.4 mm thin, the multicolour inlay printed in the
	 * same print as the plate, fused into the plate's engraving. It joins nothing but its own plate, in the print, so
	 * it declares no points.
	 */
	public Geometry3D namePlate(int length, String name, boolean textOnly)
	{
		if(textOnly) return namePlateText(length, name, true);
		return namePlatePart(length, name).printShape();
	}

	/**
	 * The name plate: a plate 16 · {@code length} + 48 mm long (x), 24 mm wide (y), 4 mm thick (z = 0 to 4), printed as
	 * it is made, the name engraved 0.4 mm into its bottom face (mirrored, for the multicolour inlay). Points: a row of
	 * {@code length} + 3 balls along each long edge on the top face, at (8 + 16 i, 4) and (8 + 16 i, 20), each a
	 * {@link Kind#BALL} at z = 4 facing +z; and two cross pockets at (16, 12) and (16 · ({@code length} + 2), 12), each
	 * a {@link Kind#CROSS_POCKET} at z = 0 facing -z, quarter, as a plate's.
	 */
	public MadePart namePlatePart(int length, String name)
	{
		double l = scale*length*16 + 48;
		double letterWidth = 12;
		double letterHeight = 20;
		double textWidth = name.length()*letterWidth;
		List<Geometry3D> cutouts = new ArrayList<>();
		Geometry2D text2D = csg.text2D(name, scale*letterWidth, scale*letterHeight, angularResolution);
		text2D = csg.mirror2D(1, 0).transform(text2D);
		text2D = csg.translate2DX(textWidth*scale).transform(text2D);
		Geometry3D text3D = csg.linearExtrude(0.4,false, text2D);
		text3D = csg.translate3D(0.5*l-0.5*scale*textWidth, scale*6, 0).transform(text3D);
		cutouts.add(text3D);
		Geometry3D plate = csg.box3D(l, scale*24, scale*4, false);
		plate = csg.translate3D(0.5*l, scale*12, 0).transform(plate);
		Feature balls = features.ballGrid(3+length, 2).transform(csg, csg.translate3D(scale*4, 0, scale*4));
		plate = csg.union3D(plate, balls.shape());

		Feature pocket = features.crossPocket();
		Feature pocketA = pocket.transform(csg, csg.translate3D(scale*16, scale*12, 0));
		Feature pocketB = pocket.transform(csg, csg.translate3D(scale*16*(length+2), scale*12, 0));
		cutouts.add(pocketA.shape());
		cutouts.add(pocketB.shape());
		Geometry3D res = csg.difference3D(plate, cutouts);
		String partName = "NamePlate" + name.replace(' ', '_');
		return new MadePart(partName, res, Feature.pointsOf(List.of(balls, pocketA, pocketB)), csg.identity3D());
	}

	private Geometry3D namePlateText(int length, String name, boolean textOnly)
	{
		double l = scale*length*16 + 48;
		double letterWidth = 12;
		double letterHeight = 20;
		double textWidth = name.length()*letterWidth;
		double adjust = textOnly ? -0.4 : 0;
		Geometry2D text2D = csg.text2D(name, scale*letterWidth, scale*letterHeight, angularResolution);
		text2D = csg.mirror2D(1, 0).transform(text2D);
		text2D = csg.translate2DX(textWidth*scale+adjust).transform(text2D);
		Geometry3D text3D = csg.linearExtrude(0.4,false, text2D);
		text3D = csg.translate3D(0.5*l-0.5*scale*textWidth, scale*6, 0).transform(text3D);
		return text3D;
	}

	public static void main(String[] args)
	{
		JavaCSG csg = JavaCSGFactory.createDefault();
		NamePlate namePlate = new NamePlate(csg, 1, 128);
		Geometry3D geometry = namePlate.namePlate(5, "P1S 11", false);
		csg.view(geometry);
	}
}
