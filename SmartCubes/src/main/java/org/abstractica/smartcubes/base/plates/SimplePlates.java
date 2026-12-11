package org.abstractica.smartcubes.base.plates;

import org.abstractica.javacsg.Geometry2D;
import org.abstractica.javacsg.Geometry3D;
import org.abstractica.javacsg.JavaCSG;
import org.abstractica.javacsg.JavaCSGFactory;
import org.abstractica.smartcubes.base.Features;
import org.abstractica.smartcubes.base.MadePart;
import org.abstractica.smartcubes.base.connection.ConnectionPoint;
import org.abstractica.smartcubes.base.connection.Direction;
import org.abstractica.smartcubes.base.connection.Feature;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * A plate of any shape on the grid: a 24 mm square per filled cell, a ball at every corner of a filled cell and
 * a cross pocket in the cells asked for. Its sizes are in millimetres, not through {@code scale}: only the
 * pocket and the ball, made by {@link Features}, follow the scale the features were made with.
 */
public class SimplePlates
{
    private final JavaCSG csg;
    private final Features features;

    public SimplePlates(JavaCSG csg, Features features)
    {
        this.csg = csg;
        this.features = features;
    }

    Geometry3D generatePlate(Set<Vector2i> filledPositions, Set<Vector2i> holes)
    {
        return plate(filledPositions, holes).shape();
    }

    /**
     * {@link #generatePlate} with its points: a cross pocket's point facing -z on the bottom face at every hole,
     * and a ball's point facing +z on the top face (z = 4) at every ball. Printed as made.
     */
    public MadePart plate(Set<Vector2i> filledPositions, Set<Vector2i> holes)
    {
        Geometry2D square = csg.rectangle2D(24, 24);
        List<Geometry2D> squares = new ArrayList<>();
        Set<Vector2i> ballPositions = new HashSet<>();
        for(Vector2i pos : filledPositions)
        {
            Geometry2D sq = csg.translate2D(pos.x*16 + 12, pos.y*16 + 12).transform(square);
            squares.add(sq);
            for(int bx = 0; bx <= 1; bx++)
            {
                for(int by = 0; by <= 1; by++)
                {
                    ballPositions.add(new Vector2i(pos.x + bx, pos.y + by));
                }
            }
        }
        Geometry2D plate2D = csg.union2D(squares);
        Geometry3D plate3D = csg.linearExtrude(4, false, plate2D);
        Feature ball3D = features.ball(Direction.Z_PLUS);
        List<Geometry3D> balls = new ArrayList<>();
        List<ConnectionPoint> ballPoints = new ArrayList<>();
        for(Vector2i pos : ballPositions)
        {
            Feature b = ball3D.transform(csg, csg.translate3D(pos.x*16 + 4, pos.y*16 + 4, 4));
            balls.add(b.shape());
            ballPoints.addAll(b.points());
        }
        plate3D = csg.union3D(plate3D, balls);
        Feature holeCutout = features.crossPocket();
        List<Geometry3D> holeCutouts = new ArrayList<>();
        List<ConnectionPoint> points = new ArrayList<>();
        for(Vector2i pos : holes)
        {
            Feature h = holeCutout.transform(csg, csg.translate3D(pos.x*16 + 12, pos.y*16 + 12, 0));
            holeCutouts.add(h.shape());
            points.addAll(h.points());
        }
        plate3D = csg.difference3D(plate3D, holeCutouts);
        points.addAll(ballPoints);
        return new MadePart("SimplePlate", plate3D, points, csg.identity3D());
    }

    public static void main(String[] args) throws IOException
    {
        JavaCSG csg = JavaCSGFactory.createDefault();
        Features features = new Features(csg, 1, 128);
        SimplePlates sp = new SimplePlates(csg, features);
        Set<Vector2i> filledPositions = new HashSet<>();
        for(int x = 0; x < 5; x++)
        {
            filledPositions.add(new Vector2i(x, 0));
        }
        for(int y = 1; y < 3; y++)
        {
            filledPositions.add(new Vector2i(2, y));
        }
        Set<Vector2i> holes = new HashSet<>();
        holes.add(new Vector2i(0, 0));
        holes.add(new Vector2i(2, 0));
        holes.add(new Vector2i(4, 0));
        holes.add(new Vector2i(2, 2));
        Geometry3D geometry = sp.generatePlate(filledPositions, holes);
        csg.save3MF("OpenSCAD/testPlate.3mf", geometry);
    }
}
