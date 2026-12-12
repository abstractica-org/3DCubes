package org.abstractica.smartcubes.structure;

import org.abstractica.smartcubes.structure.JointRule.Axis;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Finds turning joints that a loop of turning joints locks (PLAN.md, phase 8). Each pair of bodies in such a loop may
 * turn by the {@link JointRule}, but the loop as a whole cannot: three bars joined in a triangle on three parallel axes are
 * rigid, four in a four-sided frame are not.
 * <p>
 * The question is asked of the motion itself: can the two bodies stand a small angle ({@link #STEP}) away from where they are,
 * with every loop still closed and every other body near its place? It is answered by looking for such a position
 * numerically, from many starting points, near and far (always the same ones). Counting or first-order (velocity) tests are not enough on a
 * grid: three joints in one straight line look loose to first order and are locked, and a crank at its dead point
 * looks locked to first order and turns.
 * <p>
 * A joint found locked makes its two bodies one, and the rest is asked again. Loops can lean on each other: a crank at its
 * dead point turns by d while the rocker it drives needs only about d², which a lock on the rocker hardly notices. Asked all
 * together such joints look loose; with the rocker known to be still, they are seen to be locked. For the same reason,
 * and because it is quicker, each joint is first asked about in its smallest loop alone: what locks it there locks it.
 * <p>
 * Limits. It is a search, not a proof: a joint is called locked when no start reaches a position. Parts are taken as
 * exact, so the small play of real joints, which lets a locked loop wobble, does not count; and bodies that bump into each other on
 * the way are not seen. A joint that moves far slower than another in its loop can be called locked, and the
 * answer spreads to the joints around it, since its two bodies are then taken as one. Slowness multiplies through dead points in
 * a row. Measured: one dead point is answered right up to a rocker 1000 times as long as its crank; two in a row wrongly in 3
 * of 12,000 random cases with bars up to 11 cells (none of 9,000 up to 8 cells); three in a row often wrongly, also with short
 * bars; folded chains with several axes in one place now and then. The other way round, loops that only lock each other, none of them locked in itself, may miss
 * closing by too little to notice, and look loose: seen in about 1 % of locked four-bars held by a stretched pair of bars, short by less
 * than the play of a real joint, and in none of 12,000 mechanisms held by a loop locked in itself. "Can turn" may also mean
 * after another joint of the loop has swung a good way first. Time: under a second for a braced lattice of 161 bars, about 10 s
 * for an unbraced one of 112, which moves.
 */
final class TurningLoops
{
	/** Bodies that turn about one shared axis, joined about it directly or through each other. */
	record Hinge(Axis axis, Set<Integer> bodies)
	{
		Hinge
		{
			bodies = new TreeSet<>(bodies);
		}
	}

	/**
	 * The angle (radians) a joint must be able to turn, about a twentieth of a degree, at least one way. Small, because a long
	 * rocker moves only with the square of a short crank's angle at the crank's dead point, and the crank may not pass
	 * {@link #NEAR} meanwhile.
	 */
	private static final double STEP = 0.001;
	/** How far (radians) any other body may turn about its hinge meanwhile: further off is another way to assemble the loop, not a motion of it. */
	private static final double NEAR = 2.5;
	/** A loop is closed when its ends meet within this (lengths relative to the mechanism's size). A loop locked in itself misses by about STEP² times its own share of that size; loops that lean on each other by less (see above). */
	private static final double CLOSED = 1e-10;
	private static final int STARTS = 90, ITERATIONS = 60;
	/** The widths (radians) of the spread of starting points, used in turn. */
	private static final double[] SPREAD = {0.01, 0.05, 0.15, 0.3, 0.6, 1.0, 1.5};

	/** The hinges between the bodies as they now stand: bodies that cannot turn against each other are one. */
	private List<Hinge> hinges;
	/** For each body given, the body it is now part of. */
	private final Map<Integer, Integer> partOf = new TreeMap<>();

	TurningLoops(List<Hinge> given)
	{
		hinges = List.copyOf(given);
		given.forEach(h -> h.bodies().forEach(b -> partOf.put(b, b)));
		int[] locked = aLockedPair();
		while (locked != null)
		{
			join(locked[0], locked[1]);
			locked = aLockedPair();
		}
	}

	/** Whether bodies {@code a} and {@code b}, which share a hinge, can turn about it against each other. */
	boolean canTurn(int a, int b)
	{
		return !partOf.get(a).equals(partOf.get(b));
	}

	/** Two bodies on one hinge that cannot turn against each other, or null: small loops are asked first, then everything together. */
	private int[] aLockedPair()
	{
		for (boolean whole : new boolean[] {false, true})
		{
			for (Hinge h : hinges)
			{
				List<Integer> on = List.copyOf(h.bodies());
				for (int i = 0; i < on.size(); i++)
				{
					for (int k = i + 1; k < on.size(); k++)
					{
						List<Hinge> ring = shortestRing(h, on.get(i), on.get(k));
						if (ring != null && !new Motion(whole ? loopsAround(h) : ring, h.axis(), on.get(i), on.get(k)).exists())
						{
							return new int[] {on.get(i), on.get(k)};
						}
					}
				}
			}
		}
		return null;
	}

	/** Makes two bodies one; hinges about one axis that now share a body are one hinge. */
	private void join(int a, int b)
	{
		partOf.replaceAll((body, now) -> now == b ? a : now);
		List<Hinge> joined = new ArrayList<>();
		for (Hinge h : hinges)
		{
			Set<Integer> bodies = new TreeSet<>();
			h.bodies().forEach(x -> bodies.add(x == b ? a : x));
			for (Hinge other : List.copyOf(joined))
			{
				if (other.axis().equals(h.axis()) && other.bodies().stream().anyMatch(bodies::contains))
				{
					bodies.addAll(other.bodies());
					joined.remove(other);
				}
			}
			joined.add(new Hinge(h.axis(), bodies));
		}
		joined.removeIf(h -> h.bodies().size() < 2);
		hinges = joined;
	}

	/**
	 * The smallest loop through {@code shared} from {@code a} to {@code b}, each hinge with only the two bodies the loop runs
	 * through; null when no chain of other hinges leads from a to b, so that nothing else ties them.
	 */
	private List<Hinge> shortestRing(Hinge shared, int a, int b)
	{
		Map<Integer, Hinge> by = new HashMap<>();
		Map<Integer, Integer> from = new HashMap<>(Map.of(a, a));
		Deque<Integer> next = new ArrayDeque<>(Set.of(a));
		while (!next.isEmpty() && !from.containsKey(b))
		{
			int body = next.remove();
			for (Hinge h : hinges)
			{
				if (h != shared && h.bodies().contains(body))
				{
					for (int other : h.bodies())
					{
						if (from.putIfAbsent(other, body) == null)
						{
							by.put(other, h);
							next.add(other);
						}
					}
				}
			}
		}
		if (!from.containsKey(b))
		{
			return null;
		}
		List<Hinge> ring = new ArrayList<>(List.of(new Hinge(shared.axis(), Set.of(a, b))));
		for (int body = b; body != a; body = from.get(body))
		{
			ring.add(new Hinge(by.get(body).axis(), Set.of(body, from.get(body))));
		}
		return ring;
	}

	/** The hinges connected to {@code shared}, without the loose ends: a body on one hinge only, or a hinge left with one body, closes no loop. */
	private List<Hinge> loopsAround(Hinge shared)
	{
		List<Hinge> left = new ArrayList<>(List.of(shared));
		for (int i = 0; i < left.size(); i++)
		{
			for (Hinge h : hinges)
			{
				if (!left.contains(h) && h.bodies().stream().anyMatch(left.get(i).bodies()::contains))
				{
					left.add(h);
				}
			}
		}
		boolean trimmed = true;
		while (trimmed)
		{
			Map<Integer, Integer> uses = new LinkedHashMap<>();
			left.forEach(h -> h.bodies().forEach(b -> uses.merge(b, 1, Integer::sum)));
			List<Hinge> trim = new ArrayList<>();
			for (Hinge h : left)
			{
				Set<Integer> bodies = new TreeSet<>(h.bodies());
				bodies.removeIf(b -> uses.get(b) < 2);
				if (bodies.size() > 1)
				{
					trim.add(new Hinge(h.axis(), bodies));
				}
			}
			trimmed = !trim.equals(left);
			left = trim;
		}
		return left;
	}

	/**
	 * The search for a position. Every hinge has a pose of its own; a body on it stands at an angle to that pose, one number per
	 * body and hinge. One body per hinge is kept at angle 0 (turning the hinge's own pose changes nothing), and of the
	 * bodies asked about, {@code a} is at 0 and {@code b} at the wanted step. The poses follow along a tree through
	 * hinges and bodies; each body and hinge the tree leaves out closes a loop, and the two ways to that body must agree.
	 */
	private static final class Motion
	{
		/** A body on a hinge; {@code unknown} is the index of its angle among the unknowns, or one of the two below. */
		private record Link(int hinge, int body, int unknown)
		{
		}

		private static final int ZERO = -1, WANTED = -2;

		/** Each hinge's direction (0, 1, 2 for x, y, z) and a point on it, centred and scaled to the mechanism's size. */
		private final int[] along;
		private final double[][] through;
		/** The tree, in an order where each link starts from a pose already known, and the links that close loops. */
		private final List<Link> tree = new ArrayList<>(), closing = new ArrayList<>();
		private final int hinges, unknowns, bodies;

		Motion(List<Hinge> loop, Axis axis, int a, int b)
		{
			hinges = loop.size();
			along = new int[hinges];
			through = new double[hinges][3];
			placeAxes(loop);
			List<Integer> names = new ArrayList<>();
			List<Link> links = new ArrayList<>();
			int count = 0, first = 0;
			for (int h = 0; h < hinges; h++)
			{
				boolean asked = loop.get(h).axis().equals(axis) && loop.get(h).bodies().containsAll(Set.of(a, b));
				first = asked ? h : first;
				boolean free = false;
				for (int body : loop.get(h).bodies())
				{
					if (!names.contains(body))
					{
						names.add(body);
					}
					int unknown = asked ? (body == a ? ZERO : body == b ? WANTED : count++) : free ? count++ : ZERO;
					free = true;
					links.add(new Link(h, names.indexOf(body), unknown));
				}
			}
			unknowns = count;
			bodies = names.size();
			span(links, first);
		}

		private void placeAxes(List<Hinge> loop)
		{
			double[] low = new double[3], high = new double[3];
			Arrays.fill(low, Double.POSITIVE_INFINITY);
			Arrays.fill(high, Double.NEGATIVE_INFINITY);
			for (Hinge h : loop)
			{
				int w = h.axis().along();
				double[] c = {h.axis().u(), h.axis().v()};
				for (int i = 0; i < 2; i++)
				{
					int k = (w + 1 + i) % 3;
					low[k] = Math.min(low[k], c[i]);
					high[k] = Math.max(high[k], c[i]);
				}
			}
			double size = 0;
			for (int k = 0; k < 3; k++)
			{
				size = Math.max(size, high[k] - low[k]);
			}
			size = size > 0 ? size : 1; // every axis through one point
			for (int h = 0; h < hinges; h++)
			{
				Axis x = loop.get(h).axis();
				int u = (x.along() + 1) % 3, v = (x.along() + 2) % 3;
				along[h] = x.along();
				through[h][u] = (x.u() - (low[u] + high[u]) / 2) / size;
				through[h][v] = (x.v() - (low[v] + high[v]) / 2) / size;
			}
		}

		private void span(List<Link> links, int first)
		{
			boolean[] hingeKnown = new boolean[hinges], bodyKnown = new boolean[bodies];
			hingeKnown[first] = true;
			List<Link> left = new ArrayList<>(links);
			boolean grown = true;
			while (grown)
			{
				grown = false;
				for (Link l : List.copyOf(left))
				{
					if (hingeKnown[l.hinge()] != bodyKnown[l.body()])
					{
						hingeKnown[l.hinge()] = true;
						bodyKnown[l.body()] = true;
						tree.add(l);
						left.remove(l);
						grown = true;
					}
				}
			}
			closing.addAll(left);
		}

		boolean exists()
		{
			Random random = new Random(20);
			for (int start = 0; start < STARTS; start++)
			{
				double spread = SPREAD[start % SPREAD.length];
				double[] from = new double[unknowns];
				for (int i = 0; start > 0 && i < unknowns; i++)
				{
					from[i] = spread * (2 * random.nextDouble() - 1);
				}
				if (reaches(from, STEP) || reaches(from, -STEP))
				{
					return true;
				}
			}
			return false;
		}

		/** Levenberg–Marquardt from {@code from}: whether it closes every loop at a position near the starting one. */
		private boolean reaches(double[] from, double wanted)
		{
			double[] x = from.clone();
			double[] gap = gaps(x, wanted);
			double miss = norm(gap), damping = 1;
			for (int step = 0; step < ITERATIONS && miss > CLOSED; step++)
			{
				double[][] slope = new double[unknowns][];
				for (int i = 0; i < unknowns; i++)
				{
					double keep = x[i], h = 1e-6;
					x[i] = keep + h;
					double[] up = gaps(x, wanted);
					x[i] = keep - h;
					double[] down = gaps(x, wanted);
					x[i] = keep;
					for (int k = 0; k < up.length; k++)
					{
						up[k] = (up[k] - down[k]) / (2 * h);
					}
					slope[i] = up;
				}
				boolean better = false;
				for (int attempt = 0; attempt < 12 && !better; attempt++)
				{
					double[] to = add(x, towards(slope, gap, Math.max(1e-12, damping * miss * miss)));
					double[] toGap = gaps(to, wanted);
					double toMiss = norm(toGap);
					better = toMiss < miss;
					if (better)
					{
						boolean stuck = toMiss > 0.9999 * miss;
						x = to;
						gap = toGap;
						miss = toMiss;
						damping = Math.max(1e-6, damping / 4);
						if (stuck)
						{
							return miss <= CLOSED && near(x);
						}
					}
					else
					{
						damping *= 8;
					}
				}
				if (!better)
				{
					break;
				}
			}
			return miss <= CLOSED && near(x);
		}

		private static boolean near(double[] x)
		{
			return Arrays.stream(x).allMatch(v -> Math.abs(v) <= NEAR);
		}

		private static double norm(double[] v)
		{
			return Math.sqrt(Arrays.stream(v).map(d -> d * d).sum());
		}

		private static double[] add(double[] x, double[] d)
		{
			double[] r = x.clone();
			for (int i = 0; i < r.length; i++)
			{
				r[i] += d[i];
			}
			return r;
		}

		/** Solves (SSᵀ + damping) d = −S gap by Cholesky; {@code slope[i]} is how the gaps change with unknown i. */
		private static double[] towards(double[][] slope, double[] gap, double damping)
		{
			int n = slope.length;
			double[][] m = new double[n][n];
			double[] d = new double[n];
			for (int i = 0; i < n; i++)
			{
				for (int j = 0; j <= i; j++)
				{
					double sum = dot(slope[i], slope[j]) + (i == j ? damping : 0);
					for (int k = 0; k < j; k++)
					{
						sum -= m[i][k] * m[j][k];
					}
					m[i][j] = i == j ? Math.sqrt(Math.max(sum, 1e-14)) : sum / m[j][j];
				}
				d[i] = -dot(slope[i], gap);
				for (int k = 0; k < i; k++)
				{
					d[i] -= m[i][k] * d[k];
				}
				d[i] /= m[i][i];
			}
			for (int i = n - 1; i >= 0; i--)
			{
				for (int k = i + 1; k < n; k++)
				{
					d[i] -= m[k][i] * d[k];
				}
				d[i] /= m[i][i];
			}
			return d;
		}

		private static double dot(double[] a, double[] b)
		{
			double sum = 0;
			for (int i = 0; i < a.length; i++)
			{
				sum += a[i] * b[i];
			}
			return sum;
		}

		/** How far each closing link's two ways to its body disagree: 12 numbers each (a 3 by 4 pose). */
		private double[] gaps(double[] x, double wanted)
		{
			double[][] hinge = new double[hinges][], body = new double[bodies][];
			hinge[tree.get(0).hinge()] = new double[] {1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0};
			for (Link l : tree)
			{
				double angle = angle(l, x, wanted);
				if (hinge[l.hinge()] != null)
				{
					body[l.body()] = turned(hinge[l.hinge()], l.hinge(), angle);
				}
				else
				{
					hinge[l.hinge()] = turned(body[l.body()], l.hinge(), -angle);
				}
			}
			double[] gaps = new double[12 * closing.size()];
			for (int i = 0; i < closing.size(); i++)
			{
				Link l = closing.get(i);
				double[] there = turned(hinge[l.hinge()], l.hinge(), angle(l, x, wanted));
				for (int k = 0; k < 12; k++)
				{
					gaps[12 * i + k] = there[k] - body[l.body()][k];
				}
			}
			return gaps;
		}

		private static double angle(Link l, double[] x, double wanted)
		{
			return l.unknown() == ZERO ? 0 : l.unknown() == WANTED ? wanted : x[l.unknown()];
		}

		/** The pose (3 by 4, by rows) times the turn by {@code angle} about hinge {@code h}'s axis where it stands at the start. */
		private double[] turned(double[] pose, int h, double angle)
		{
			int u = (along[h] + 1) % 3, v = (along[h] + 2) % 3;
			double c = Math.cos(angle), s = Math.sin(angle), pu = through[h][u], pv = through[h][v];
			double du = pu - c * pu + s * pv, dv = pv - s * pu - c * pv;
			double[] r = pose.clone();
			for (int row = 0; row < 12; row += 4)
			{
				double mu = pose[row + u], mv = pose[row + v];
				r[row + u] = c * mu + s * mv;
				r[row + v] = c * mv - s * mu;
				r[row + 3] = pose[row + 3] + mu * du + mv * dv;
			}
			return r;
		}
	}
}
