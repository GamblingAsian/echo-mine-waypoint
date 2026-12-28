package io.github.echowaypoint;

import io.github.echowaypoint.core.Box;
import io.github.echowaypoint.core.IslandFinder;
import io.github.echowaypoint.core.ShiftMessage;
import io.github.echowaypoint.core.Tracker;
import io.github.echowaypoint.core.Versions;
import java.util.HashMap;
import java.util.Map;

/** Dependency-free checks, run by "gradle build". */
public final class CoreCheck {
	private static final Box EIGHT = new Box(100, 20, 100, 139, 29, 139);
	private static final Box NINE = new Box(100, 20, 160, 139, 29, 199);
	private static final Box TEN = new Box(160, 20, 160, 199, 29, 199);

	public static void main(String[] args) {
		messages();
		finder();
		tracker();
		check(Versions.isNewer("1.10.0", "1.9.2") && !Versions.isNewer("1.0.0", "1.0.0") && !Versions.isNewer("x", "1"));
		System.out.println("Core checks passed");
	}

	private static void messages() {
		// Copied from a game log.
		equal(ShiftMessage.activeIsland("          Echo 9 is now active."), 9);
		equal(ShiftMessage.activeIsland("          Echo 8 is now sealed, and"), 0);
		equal(ShiftMessage.activeIsland("\n  Echo Mine has shifted!\n  Echo 8 is now sealed, and\n  Echo 16 is now active.\n"), 16);
		equal(ShiftMessage.activeIsland("[head] Steve: Echo 3 is now active."), 0);
	}

	private static void finder() {
		IslandFinder finder = new IslandFinder();
		check(finder.largest() == null);
		fill(finder, new Box(-20, 5, -20, -18, 5, -18));
		check(finder.largest() == null);
		// A small group elsewhere is ignored, and negative coordinates work.
		fill(finder, new Box(-20, 5, -20, 9, 7, 9));
		fill(finder, new Box(60, 5, 60, 70, 5, 70));
		equal(finder.largest(), new Box(-20, 5, -20, 9, 7, 9));
	}

	private static void fill(IslandFinder finder, Box box) {
		for (int x = box.minX(); x <= box.maxX(); x++) {
			for (int y = box.minY(); y <= box.maxY(); y++) {
				for (int z = box.minZ(); z <= box.maxZ(); z++) {
					finder.add(x, y, z);
				}
			}
		}
	}

	private static void tracker() {
		Map<Integer, Box> known = new HashMap<>();
		Tracker tracker = new Tracker(known);
		Tracker.Loaded all = (x, z) -> true;
		Tracker.Loaded none = (x, z) -> false;
		long now = 1_000_000_000L;

		tracker.scanned(EIGHT, all, now);
		equal(tracker.target(), EIGHT);
		equal(tracker.name(), "Echo Mine");
		// Came before we were listening, so the time is not known.
		equal(tracker.timeLeft(now), "");

		// Hidden at the edge, still hidden after a few steps off, back after a fall.
		tracker.moved(98, 30, 120);
		check(tracker.target() == null);
		tracker.moved(90, 30, 120);
		check(tracker.target() == null);
		tracker.moved(98, 5, 120);
		equal(tracker.target(), EIGHT);
		tracker.moved(120, 30, 120);

		// Mining shrinks what is seen, but it stays the same island.
		tracker.scanned(new Box(100, 20, 100, 110, 25, 139), all, now += 1_000);
		check(tracker.target() == null);

		// It moves. The old blocks are still there at first and are not learned as island 9.
		tracker.shifted(9, now += 1_000);
		equal(tracker.timeLeft(now), "4:00");
		equal(tracker.timeLeft(now + 1), "4:00");
		equal(tracker.timeLeft(now + 115_000), "2:05");
		equal(tracker.timeLeft(now + 239_999), "0:01");
		equal(tracker.timeLeft(now + 250_000), "0:00");
		check(!tracker.scanned(EIGHT, all, now += 1_000) && tracker.target() == null && !tracker.arrived());
		check(!tracker.scanned(NINE, all, now += 1_000));
		equal(tracker.target(), NINE);
		equal(tracker.name(), "Echo 9");
		check(tracker.scanned(NINE, all, now += 2_000));
		equal(known, Map.of(9, NINE));

		// Too far away to see: kept for as long as it can be active.
		tracker.scanned(null, none, now += 60_000);
		equal(tracker.target(), NINE);
		tracker.scanned(null, none, now += 260_000);
		check(tracker.target() == null);

		// Announced but never seen before, then one whose place is known.
		tracker.shifted(10, now += 1_000);
		tracker.scanned(null, none, now += 4_000);
		equal(tracker.unknownIsland(now), 10);
		tracker.shifted(9, now += 1_000);
		tracker.scanned(null, none, now += 4_000);
		equal(tracker.target(), NINE);
		equal(tracker.unknownIsland(now), 0);
		// Close enough to look, and it is not there.
		tracker.scanned(null, all, now += 1_000);
		check(tracker.target() == null);

		// Found long after the last message: the old number is dropped and nothing is learned.
		check(!tracker.scanned(TEN, all, now += 60_000));
		equal(tracker.name(), "Echo Mine");
		equal(tracker.timeLeft(now), "");
		equal(known, Map.of(9, NINE));
	}

	private static void equal(Object actual, Object expected) {
		if (!expected.equals(actual)) {
			throw new AssertionError("Expected " + expected + " but got " + actual);
		}
	}

	private static void check(boolean ok) {
		if (!ok) {
			throw new AssertionError();
		}
	}
}
