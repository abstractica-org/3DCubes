package org.abstractica.smartcubes.structure;

import org.abstractica.javacsg.JavaCSG;
import org.abstractica.javacsg.Transform3D;
import org.abstractica.smartcubes.base.MadePart;
import org.abstractica.smartcubes.base.connection.ConnectionPoint;
import org.abstractica.smartcubes.base.connection.Direction;
import org.abstractica.smartcubes.base.connection.Kind;
import org.abstractica.smartcubes.base.connection.Turn;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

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
 * The thrust bearing has a little play between its two seats: kinds may be up to a stated play apart along their
 * shared axis ({@link #MATES}); across it they must agree as the others do.
 * <p>
 * Applied to a structure: parts that hold each other are one rigid body, and a rigid body acts as one part, so
 * the rule is applied again between bodies (their contacts together) until no two bodies hold each other. Two
 * parts in the same body are rigid; two bodies that touch turn about the axis their contacts share. Turns about one
 * axis add up to a turn about that axis, so two bodies joined through others (the two sides of a bearing joint, which
 * meet only through the bearing) turn about it too. Two bodies joined that way about two different axes
 * could only do both by not moving at all: they hold each other.
 * <p>
 * A rotating joint that another join holds still (its two parts end up in one body, through a third part or a
 * second joint) is reported by {@link Structure#check}. A loop of rotating joints that locks (each pair of bodies may
 * turn, the loop as a whole cannot) does not make one body here: {@link #lockedByLoop} finds it.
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

	/**
	 * The kinds that go together, and how far apart along their axis (mm) the two points may be. 0 means at the same
	 * position. The bearing has 0.1 mm of play to each plate's seat (see {@link JointRecipes}). A bearing joint's axle rests
	 * its head on a bearing and has its snap lip {@link JointRecipes#AXLE_PLAY} past the other ({@link JointRecipes#axleParts}).
	 */
	private static final Map<Set<Kind>, Double> MATES = Map.of(Set.of(Kind.HOLE, Kind.CLICKER_TIP), 0.0,
			Set.of(Kind.DIMPLE, Kind.BALL), 0.0, Set.of(Kind.CROSS_POCKET, Kind.CLICKER_BASE), 0.0,
			Set.of(Kind.ROUND_POCKET, Kind.CLICKER_BASE), 0.0, Set.of(Kind.HOLE, Kind.INSERT_BOSS), 0.0,
			Set.of(Kind.INSERT_POCKET, Kind.INSERT_KEY), 0.0, Set.of(Kind.BEARING_SEAT, Kind.BEARING), 0.1,
			Set.of(Kind.AXLE_HEAD, Kind.BEARING), 0.0, Set.of(Kind.AXLE_SNAP, Kind.BEARING), JointRecipes.AXLE_PLAY);

	private final JavaCSG csg;
	private final List<Placed> parts = new ArrayList<>();
	private List<Contact> contacts;   // contacts(), kept until a part is placed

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
		contacts = null;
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

	static boolean mates(ConnectionPoint a, ConnectionPoint b)
	{
		if (a.kind() == b.kind() || a.direction() != b.direction().opposite())
		{
			return false;
		}
		Double play = MATES.get(Set.of(a.kind(), b.kind()));
		if (play == null || !Axis.of(a).equals(Axis.of(b)))
		{
			return false;
		}
		Direction d = a.direction();
		double apart = Math.abs((a.x() - b.x()) * d.x + (a.y() - b.y()) * d.y + (a.z() - b.z()) * d.z);
		return play == 0 ? apart == 0 : apart <= play + 1e-5;
	}

	/**
	 * Every contact between two different parts, in the order of a pair-by-pair search: by {@code a}, then {@code b}, then
	 * {@code a}'s point, then {@code b}'s. Points mate only on the same axis line ({@link #mates}), so only points on one
	 * line are compared; the list is kept until a part is placed (a click's check asks for it several times, and on the
	 * printer stand the plain search took seconds).
	 */
	public List<Contact> contacts()
	{
		if (contacts != null)
		{
			return contacts;
		}
		// each point, with its part and its place among that part's points, by the axis line it lies on
		Map<Axis, List<int[]>> onLine = new LinkedHashMap<>();
		for (int a = 0; a < parts.size(); a++)
		{
			List<ConnectionPoint> points = parts.get(a).points();
			for (int i = 0; i < points.size(); i++)
			{
				onLine.computeIfAbsent(Axis.of(points.get(i)), k -> new ArrayList<>()).add(new int[] {a, i});
			}
		}
		List<int[]> found = new ArrayList<>();
		for (List<int[]> line : onLine.values())
		{
			for (int[] p : line)
			{
				for (int[] q : line)
				{
					if (p[0] < q[0] && mates(parts.get(p[0]).points().get(p[1]), parts.get(q[0]).points().get(q[1])))
					{
						found.add(new int[] {p[0], q[0], p[1], q[1]});
					}
				}
			}
		}
		found.sort(Comparator.<int[]>comparingInt(f -> f[0]).thenComparingInt(f -> f[1]).thenComparingInt(f -> f[2])
				.thenComparingInt(f -> f[3]));
		List<Contact> all = new ArrayList<>(found.size());
		for (int[] f : found)
		{
			all.add(new Contact(f[0], f[1], parts.get(f[0]).points().get(f[2]), parts.get(f[1]).points().get(f[3])));
		}
		contacts = Collections.unmodifiableList(all);
		return contacts;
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
			Map<List<Integer>, List<Contact>> between = between(body, contacts);
			for (Map.Entry<List<Integer>, List<Contact>> e : between.entrySet())
			{
				if (turnAxis(e.getValue()) == null)
				{
					merge(body, e.getKey());
					merged = true;
					break;
				}
			}
			if (!merged)
			{
				List<Integer> held = heldByTwoAxes(between);
				if (held != null)
				{
					merge(body, held);
					merged = true;
				}
			}
		}
		return body;
	}

	private static void merge(int[] body, List<Integer> pair)
	{
		int keep = Math.min(pair.get(0), pair.get(1)), drop = Math.max(pair.get(0), pair.get(1));
		for (int i = 0; i < body.length; i++)
		{
			if (body[i] == drop)
			{
				body[i] = keep;
			}
		}
	}

	/**
	 * For each axis some bodies turn about, the bodies joined by such turns: each body's group, named by its smallest
	 * body. Every pair in {@code between} must turn (none hold).
	 */
	private static Map<Axis, Map<Integer, Integer>> turningGroups(Map<List<Integer>, List<Contact>> between)
	{
		Map<Axis, Map<Integer, Integer>> groups = new LinkedHashMap<>();
		for (Map.Entry<List<Integer>, List<Contact>> e : between.entrySet())
		{
			Map<Integer, Integer> group = groups.computeIfAbsent(turnAxis(e.getValue()), k -> new TreeMap<>());
			int a = e.getKey().get(0), b = e.getKey().get(1);
			int ga = group.getOrDefault(a, a), gb = group.getOrDefault(b, b);
			group.put(a, ga);
			group.put(b, gb);
			int to = Math.min(ga, gb);
			group.replaceAll((k, g) -> g == ga || g == gb ? to : g);
		}
		return groups;
	}

	/** Two bodies joined about two different axes, directly or through others, so neither turn can happen; or null. */
	private static List<Integer> heldByTwoAxes(Map<List<Integer>, List<Contact>> between)
	{
		Set<List<Integer>> joined = new HashSet<>();
		for (Map<Integer, Integer> group : turningGroups(between).values())
		{
			List<Integer> bodies = List.copyOf(group.keySet());
			for (int i = 0; i < bodies.size(); i++)
			{
				for (int k = i + 1; k < bodies.size(); k++)
				{
					if (group.get(bodies.get(i)).equals(group.get(bodies.get(k))) && !joined.add(List.of(bodies.get(i), bodies.get(k))))
					{
						return List.of(bodies.get(i), bodies.get(k));
					}
				}
			}
		}
		return null;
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

	/**
	 * The axis two parts turn about against each other, directly or through others turning about the same axis; null when
	 * they are in one rigid body or no one axis joins them.
	 */
	public Axis turnAxisBetween(int a, int b)
	{
		int[] body = bodies();
		if (body[a] == body[b])
		{
			return null;
		}
		for (Map.Entry<Axis, Map<Integer, Integer>> e : turningGroups(between(body, contacts())).entrySet())
		{
			Integer ga = e.getValue().get(body[a]);
			if (ga != null && ga.equals(e.getValue().get(body[b])))
			{
				return e.getKey();
			}
		}
		return null;
	}

	/**
	 * For each pair of parts: whether they turn about a shared axis by the rule above but a loop of turning joints locks
	 * them all the same ({@link TurningLoops}). False for a pair in one rigid body, or with no shared axis.
	 */
	public List<Boolean> lockedByLoop(List<int[]> pairs)
	{
		int[] body = bodies();
		List<TurningLoops.Hinge> hinges = new ArrayList<>();
		for (Map.Entry<Axis, Map<Integer, Integer>> e : turningGroups(between(body, contacts())).entrySet())
		{
			Map<Integer, Set<Integer>> members = new TreeMap<>();
			e.getValue().forEach((b, group) -> members.computeIfAbsent(group, k -> new HashSet<>()).add(b));
			members.values().forEach(m -> hinges.add(new TurningLoops.Hinge(e.getKey(), m)));
		}
		TurningLoops loops = new TurningLoops(hinges);
		List<Boolean> locked = new ArrayList<>();
		for (int[] pair : pairs)
		{
			int a = body[pair[0]], b = body[pair[1]];
			boolean share = a != b && hinges.stream().anyMatch(h -> h.bodies().contains(a) && h.bodies().contains(b));
			locked.add(share && !loops.canTurn(a, b));
		}
		return locked;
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
