package io.github.echowaypoint.core;

import java.util.Map;

/**
 * Decides where the waypoint points. The island is where Echo Sculk is seen. For an island too far away
 * to be seen, the place it had when its number was last announced is used.
 */
public final class Tracker {
	/** Blocks of the old island may still be there for a moment after the message. */
	public static final long SETTLE_MS = 3_000;
	/** An island first seen this soon after a message is the one the message named. */
	private static final long NAMED_MS = 20_000;
	/** An island is active for 4 minutes at most. */
	private static final long ACTIVE_MS = 4 * 60_000 + 15_000;

	/** Whether the player's game has the chunk at this place. */
	public interface Loaded {
		boolean at(double x, double z);
	}

	/** Places of islands by number. Kept between sessions. */
	private final Map<Integer, Box> known;
	private Box island;
	private long seenAt;
	private Box previous;
	private int number;
	private long shiftedAt;
	private boolean arrived;

	public Tracker(Map<Integer, Box> known) {
		this.known = known;
	}

	public void reset() {
		island = null;
		previous = null;
		number = 0;
		arrived = false;
	}

	/** The server announced a new active island. */
	public void shifted(int newNumber, long now) {
		previous = island;
		island = null;
		number = newNumber;
		shiftedAt = now;
		arrived = false;
	}

	/** Takes the result of a scan, null if no island was seen. Returns true if a known place changed. */
	public boolean scanned(Box found, Loaded loaded, long now) {
		if (number != 0 && now - shiftedAt > ACTIVE_MS) {
			number = 0;
		}

		if (found != null && previous != null && now - shiftedAt < SETTLE_MS && found.sameIsland(previous)) {
			return false;
		}

		if (found == null) {
			// Gone if we can see the place, or if it must have moved by now.
			if (island != null && (loaded.at(island.centerX(), island.centerZ()) || now - seenAt > ACTIVE_MS)) {
				island = null;
				arrived = false;
			}

			// Too far away to see, but its place is known.
			Box place = known.get(number);

			if (island == null && place != null && !loaded.at(place.centerX(), place.centerZ())) {
				island = place;
				seenAt = shiftedAt;
			}

			return false;
		}

		if (island != null && island.sameIsland(found)) {
			island = island.union(found);
		} else {
			// It moved without a message we heard, so the number is out of date.
			if (now - shiftedAt > NAMED_MS) {
				number = 0;
			}

			island = found;
			arrived = false;
		}

		seenAt = now;

		if (number != 0 && now - shiftedAt >= SETTLE_MS && now - shiftedAt <= NAMED_MS
				&& !island.equals(known.get(number))) {
			known.put(number, island);
			return true;
		}

		return false;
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

	/** The number of the active island if it was announced but its place is not known, otherwise 0. */
	public int unknownIsland(long now) {
		return island == null && now - shiftedAt >= SETTLE_MS ? number : 0;
	}

	public String name() {
		return number == 0 ? "Echo Mine" : "Echo " + number;
	}
}
