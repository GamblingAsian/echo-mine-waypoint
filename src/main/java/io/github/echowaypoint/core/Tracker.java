package io.github.echowaypoint.core;

/** Keeps the active island and when the echo moves on, from the server's messages and the Echo Sculk that is seen. */
public final class Tracker {
	/** Blocks of the old island may still be there for a moment after the message. */
	public static final long SETTLE_MS = 3_000;
	/**
	 * Time between moves. In a game log with 18 moves over 2 hours and 44 minutes (2026-12-28), all came
	 * 4 minutes apart plus about a fifth of a second. The wiki says that mining 60% of an island moves it sooner.
	 */
	static final long CYCLE_MS = 240_220;
	/** After this long, a server restart is likely enough that the last message says nothing about the next move. */
	private static final long FORGET_MS = 6 * 60 * 60_000L;

	/** Whether the player's game has the chunk at this place. */
	public interface Loaded {
		boolean at(double x, double z);
	}

	private Box island;
	private int number;
	private long seenAt;
	private int previous;
	private boolean arrived;
	/** When the last message came, or 0. */
	private long shiftedAt;

	public Tracker(long shiftedAt) {
		this.shiftedAt = shiftedAt;
	}

	/** Forgets the island, for example in another world. The time of the last move stays. */
	public void reset() {
		point(0, null);
		previous = 0;
	}

	/** The server announced a new active island. */
	public void shifted(int newNumber, long now) {
		previous = number;
		point(newNumber, Islands.box(newNumber));
		seenAt = now;
		shiftedAt = now;
	}

	/** Takes the result of a scan, null if no Echo Sculk was seen. */
	public void scanned(Box found, Loaded loaded, long now) {
		boolean settling = now - shiftedAt < SETTLE_MS;

		if (found == null) {
			// Gone if we can see the place, or if the echo has moved on since.
			if (island != null && !settling
					&& (loaded.at(island.centerX(), island.centerZ()) || movedSince(seenAt, now))) {
				point(0, null);
			}

			return;
		}

		int foundNumber = Islands.numberOf(found);

		if (settling && foundNumber == previous) {
			return;
		}

		if (island == null || foundNumber != number) {
			// An island that is not in the list is still shown, at the blocks that were found.
			point(foundNumber, foundNumber == 0 ? found : Islands.box(foundNumber));
		}

		seenAt = now;
	}

	private void point(int newNumber, Box newIsland) {
		number = newNumber;
		island = newIsland;
		arrived = false;
	}

	private boolean movedSince(long then, long now) {
		if (!timeKnown(now)) {
			return now - then > CYCLE_MS;
		}

		// A few seconds late, because a message may be on its way.
		return Math.floorDiv(now - 5_000 - shiftedAt, CYCLE_MS) > Math.floorDiv(then - shiftedAt, CYCLE_MS);
	}

	private boolean timeKnown(long now) {
		return shiftedAt != 0 && now >= shiftedAt && now - shiftedAt < FORGET_MS;
	}

	/** Updates whether the player is there. */
	public void moved(double x, double y, double z) {
		if (island == null) {
			return;
		}

		if (island.reached(x, y, z)) {
			arrived = true;
		} else if (island.left(x, y, z)) {
			arrived = false;
		}
	}

	/** The island to point to, or null if there is none or the player is there. */
	public Box target() {
		return arrived ? null : island;
	}

	/** The number of the active island, or 0 if it is not known. */
	public int number() {
		return number;
	}

	public String name() {
		return number == 0 ? "Echo Mine" : "Echo " + number;
	}

	/**
	 * Time until the echo moves, such as "2:05". With a "~" if it is counted on from an older message,
	 * and empty if there was none.
	 */
	public String timeLeft(long now) {
		if (!timeKnown(now)) {
			return "";
		}

		long passed = now - shiftedAt;
		long seconds = Math.min(240, Math.ceilDiv(CYCLE_MS - passed % CYCLE_MS, 1000L));
		return (passed < CYCLE_MS ? "" : "~") + seconds / 60 + ":" + (seconds % 60 < 10 ? "0" : "") + seconds % 60;
	}
}
