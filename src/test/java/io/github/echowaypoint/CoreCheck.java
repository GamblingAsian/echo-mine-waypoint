package io.github.echowaypoint;

import io.github.echowaypoint.core.Box;
import io.github.echowaypoint.core.IslandFinder;
import io.github.echowaypoint.core.Islands;
import io.github.echowaypoint.core.ShiftMessage;
import io.github.echowaypoint.core.Tracker;
import io.github.echowaypoint.core.Versions;

/** Dependency-free checks, run by "gradle build". */
public final class CoreCheck {
	public static void main(String[] args) {
		messages();
		finder();
		islands();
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

	private static void islands() {
		// Saved by version 1.1.0 on Minebounds.
		equal(Islands.box(6), new Box(54, -40, -170, 90, 11, -134));
		equal(Islands.box(7), new Box(124, -40, -170, 160, 11, -134));
		equal(Islands.box(11), new Box(124, -40, -100, 160, 11, -64));
		equal(Islands.box(12), new Box(194, -40, -100, 230, 11, -64));
		equal(Islands.box(14), new Box(54, -40, -30, 90, 11, 6));
		// 1.1.0 only saw the edge of these.
		equal(Islands.numberOf(new Box(124, -40, -208, 160, 11, -204)), 3);
		equal(Islands.numberOf(new Box(194, -40, -208, 230, 11, -204)), 4);
		equal(Islands.numberOf(new Box(300, 0, 0, 310, 0, 10)), 0);
		check(Islands.box(0) == null && Islands.box(17) == null);
	}

	private static void tracker() {
		Tracker tracker = new Tracker(0);
		Tracker.Loaded all = (x, z) -> true;
		Tracker.Loaded none = (x, z) -> false;
		Box six = Islands.box(6);
		Box seven = Islands.box(7);
		long now = 1_000_000_000L;

		// Found by its blocks alone, even when half of it is mined. The time is not known.
		tracker.scanned(new Box(54, -40, -170, 70, 5, -134), all, now);
		equal(tracker.target(), six);
		equal(tracker.name(), "Echo 6");
		equal(tracker.timeLeft(now), "");

		// Hidden at the edge, still hidden after a few steps off, back when sent to the entrance.
		tracker.moved(52, 12, -150);
		check(tracker.target() == null);
		tracker.moved(44, 12, -150);
		check(tracker.target() == null);
		tracker.moved(107, 23, 59);
		equal(tracker.target(), six);
		tracker.moved(70, 12, -150);

		// It moves. The old blocks are still there at first.
		tracker.shifted(7, now += 1_000);
		equal(tracker.target(), seven);
		tracker.scanned(six, all, now + 1_000);
		tracker.scanned(null, all, now + 2_000);
		equal(tracker.target(), seven);
		equal(tracker.timeLeft(now), "4:00");
		equal(tracker.timeLeft(now + 115_220), "2:05");
		equal(tracker.timeLeft(now + 240_219), "0:01");
		// Counted on without a message.
		equal(tracker.timeLeft(now + 3 * 240_220 + 10_220), "~3:50");
		equal(tracker.timeLeft(now + 7 * 60 * 60_000L), "");
		equal(tracker.timeLeft(now - 1), "");

		// Too far away to see: kept until the echo must have moved.
		tracker.scanned(null, none, now + 200_000);
		equal(tracker.target(), seven);
		tracker.scanned(null, none, now + 246_000);
		check(tracker.target() == null);
		equal(tracker.name(), "Echo Mine");

		// Close enough to look, and it is not there.
		tracker.shifted(9, now += 480_440);
		tracker.scanned(null, all, now + 4_000);
		check(tracker.target() == null);

		// The time is kept in another world and after a restart.
		tracker.reset();
		equal(tracker.timeLeft(now + 60_220), "3:00");
		equal(new Tracker(now).timeLeft(now + 60_220), "3:00");

		// The moves in a game log of 2026-12-28, in seconds after 11:26:49.
		Tracker log = new Tracker(now);

		for (int move : new int[] {240, 480, 720, 1201, 1441, 2402, 2642, 2882, 7687, 7927, 8167, 8648, 8888, 9128, 9368, 9608, 9849}) {
			String left = log.timeLeft(now + move * 1000L + 1_500);
			check(left.equals("~4:00") || left.startsWith("~3:5"));
		}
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
