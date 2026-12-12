package org.abstractica.smartcubes.structure;

import org.abstractica.javacsg.JavaCSG;
import org.abstractica.javacsg.Transform3D;
import org.abstractica.smartcubes.base.MadePart;
import org.abstractica.smartcubes.base.connection.ConnectionPoint;
import org.abstractica.smartcubes.base.connection.Direction;
import org.abstractica.smartcubes.base.connection.Kind;
import org.abstractica.smartcubes.base.connection.Turn;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * A small evaluator of the joint rule (PLAN.md, "The model behind phases 7–9", layer 4; Tog's ruling in
 * decisions/2026-12-11-should-a-connection-point-s-turn-rule-describe.md), working from declared points only.
 * Written as test code in run 9 for Tog's three assemblies; main code since phase 8, so a {@link Structure} can be
 * judged by it.
 * <p>
 * Parts are placed by a transform, or given with their points already moved. Two placed parts touch where a point of
 * one and a point of the other sit at the same position, face opposite ways and are of kinds that go together (a
 * clicker's tip in a hole, a ball in a dimple, a clicker's base in a pocket). The rule: two parts can turn about an
 * axis only if every contact between them lies on that axis and lets it turn; a contact on the axis lets it turn if
 * either side is {@link Turn#FREE}. So a contact off the axis (a ball in a dimple, beside the clicker) holds.
 * <p>
 * Applied to a structure: parts that hold each other are one rigid body, and a rigid body acts as one part, so
 * the rule is applied again between bodies (their contacts together) until no two bodies hold each other. Two
 * parts in the same body are rigid; two bodies that touch turn about the axis their contacts share.
 * <p>
 * A rotating joint that another join holds still (its two parts end up in one body, through a third part or a
 * second joint) is reported by {@link Structure#check}. Not found yet: a loop of rotating joints that locks (each
 * pair of bodies may turn, the loop as a whole cannot).
 */
public final class JointRule
{
	/** A part placed in the structure, and its points moved there. */
	public record Placed(String name, List<ConnectionPoint> points)
	{
		public Placed
		{
			points = List.copyOf(points);
		}
	}

	/** Two points of two parts that join. */
	public record Contact(int a, int b, ConnectionPoint pa, ConnectionPoint pb)
	{
		public boolean letsTurn()
		{
			return pa.turn() == Turn.FREE || pb.turn() == Turn.FREE;
		}
	}

	/** An axis line: its direction (one of three) and the two coordinates across it. */
	public record Axis(int along, double u, double v)
	{
		public static Axis of(ConnectionPoint p)
		{
			Direction d = p.direction();
			int along = d.x != 0 ? 0 : d.y != 0 ? 1 : 2;
			double[] c = {p.x(), p.y(), p.z()};
			return new Axis(along, c[(along + 1) % 3], c[(along + 2) % 3]);
		}

		@Override
		public String toString()
		{
			String[] n = {"x", "y", "z"};
			return "the " + n[along] + " axis through " + n[(along + 1) % 3] + " = " + u + ", " + n[(along + 2) % 3] + " = " + v;
		}
	}

	private static final Set<Set<Kind>> MATES = Set.of(Set.of(Kind.HOLE, Kind.CLICKER_TIP), Set.of(Kind.DIMPLE, Kind.BALL),
			Set.of(Kind.CROSS_POCKET, Kind.CLICKER_BASE), Set.of(Kind.ROUND_POCKET, Kind.CLICKER_BASE));

	private final JavaCSG csg;
	private final List<Placed> parts = new ArrayList<>();

	/** A rule whose parts are placed by transforms ({@link #place(String, MadePart, Transform3D...)}). */
	public JointRule(JavaCSG csg)
	{
		this.csg = csg;
	}

	/** A rule whose parts come with their points already moved ({@link #place(String, List)}). */
	public JointRule()
	{
		this(null);
	}

	/** Places a part, moved by the steps in order; returns its index. */
	public int place(String name, MadePart part, Transform3D... steps)
	{
		List<ConnectionPoint> moved = new ArrayList<>();
		for (ConnectionPoint p : part.points())
		{
			for (Transform3D t : steps)
			{
				p = p.transform(csg, t);
			}
			moved.add(p);
		}
		return place(name, moved);
	}

	/** Places a part whose points are already where it sits; returns its index. */
	public int place(String name, List<ConnectionPoint> points)
	{
		parts.add(new Placed(name, points));
		return parts.size() - 1;
	}

	public String name(int i)
	{
		return parts.get(i).name();
	}

	/** The index of the part of that name; fails if there is none. */
	public int index(String name)
	{
		for (int i = 0; i < parts.size(); i++)
		{
			if (parts.get(i).name().equals(name))
			{
				return i;
			}
		}
		throw new IllegalArgumentException("No part named " + name);
	}

	private static boolean mates(Kind a, Kind b)
	{
		return a != b && MATES.contains(Set.of(a, b));
	}

	/** Every contact between two different parts. */
	public List<Contact> contacts()
	{
		List<Contact> all = new ArrayList<>();
		for (int a = 0; a < parts.size(); a++)
		{
			for (int b = a + 1; b < parts.size(); b++)
			{
				for (ConnectionPoint pa : parts.get(a).points())
				{
					for (ConnectionPoint pb : parts.get(b).points())
					{
						if (pa.x() == pb.x() && pa.y() == pb.y() && pa.z() == pb.z()
								&& pa.direction() == pb.direction().opposite() && mates(pa.kind(), pb.kind()))
						{
							all.add(new Contact(a, b, pa, pb));
						}
					}
				}
			}
		}
		return all;
	}

	/** The axis the contacts let turn about, or null when they hold (or there are none). */
	public static Axis turnAxis(List<Contact> contacts)
	{
		if (contacts == null || contacts.isEmpty())
		{
			return null;
		}
		Axis axis = Axis.of(contacts.get(0).pa());
		for (Contact c : contacts)
		{
			if (!Axis.of(c.pa()).equals(axis) || !c.letsTurn())
			{
				return null;
			}
		}
		return axis;
	}

	/** The rigid bodies: for each part, the index of its body (the smallest part index in it). */
	public int[] bodies()
	{
		int[] body = new int[parts.size()];
		for (int i = 0; i < body.length; i++)
		{
			body[i] = i;
		}
		List<Contact> contacts = contacts();
		boolean merged = true;
		while (merged)
		{
			merged = false;
			for (Map.Entry<List<Integer>, List<Contact>> e : between(body, contacts).entrySet())
			{
				if (turnAxis(e.getValue()) == null)
				{
					int keep = Math.min(e.getKey().get(0), e.getKey().get(1));
					int drop = Math.max(e.getKey().get(0), e.getKey().get(1));
					for (int i = 0; i < body.length; i++)
					{
						if (body[i] == drop)
						{
							body[i] = keep;
						}
					}
					merged = true;
					break;
				}
			}
		}
		return body;
	}

	/** The contacts between each pair of different bodies, keyed by the pair (smaller body first). */
	public Map<List<Integer>, List<Contact>> between(int[] body, List<Contact> contacts)
	{
		Map<List<Integer>, List<Contact>> m = new LinkedHashMap<>();
		for (Contact c : contacts)
		{
			int ba = body[c.a()], bb = body[c.b()];
			if (ba != bb)
			{
				m.computeIfAbsent(List.of(Math.min(ba, bb), Math.max(ba, bb)), k -> new ArrayList<>()).add(c);
			}
		}
		return m;
	}

	/** The axis two parts turn about against each other, or null when they are in one rigid body or do not touch. */
	public Axis turnAxisBetween(int a, int b)
	{
		int[] body = bodies();
		if (body[a] == body[b])
		{
			return null;
		}
		return turnAxis(between(body, contacts()).get(List.of(Math.min(body[a], body[b]), Math.max(body[a], body[b]))));
	}

	/** A readable account of the bodies and how they move against each other. */
	public String describe()
	{
		int[] body = bodies();
		StringBuilder sb = new StringBuilder();
		Map<Integer, List<String>> members = new LinkedHashMap<>();
		for (int i = 0; i < body.length; i++)
		{
			members.computeIfAbsent(body[i], k -> new ArrayList<>()).add(name(i));
		}
		sb.append("rigid bodies: ").append(members.values()).append('\n');
		for (Map.Entry<List<Integer>, List<Contact>> e : between(body, contacts()).entrySet())
		{
			sb.append(members.get(e.getKey().get(0))).append(" and ").append(members.get(e.getKey().get(1)))
					.append(" turn about ").append(turnAxis(e.getValue())).append('\n');
		}
		return sb.toString();
	}
}
