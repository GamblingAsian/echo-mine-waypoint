package io.github.echowaypoint.core;

/**
 * The 16 islands of the Echo Mine: four rows of four, numbered from the far left as seen from the waystone.
 * Worked out from seven islands the mod found on Minebounds on 2026-12-28, which all fit this grid.
 */
public final class Islands {
	public static final int COUNT = 16;
	private static final int FIRST_X = -16;
	private static final int FIRST_Z = -240;
	private static final int STEP = 70;
	private static final int SIZE = 37;

	/** Everything the islands cover together. */
	public static final Box ALL = box(1).union(box(COUNT));

	private Islands() { }

	/** The island with this number, or null if there is none. */
	public static Box box(int number) {
		if (number < 1 || number > COUNT) {
			return null;
		}

		int x = FIRST_X + (number - 1) % 4 * STEP;
		int z = FIRST_Z + (number - 1) / 4 * STEP;
		return new Box(x, -40, z, x + SIZE - 1, 11, z + SIZE - 1);
	}

	/** The number of the island these blocks are on, or 0 if it is none of them. */
	public static int numberOf(Box blocks) {
		for (int number = 1; number <= COUNT; number++) {
			if (box(number).distance(blocks.centerX(), blocks.centerZ()) == 0) {
				return number;
			}
		}

		return 0;
	}
}
