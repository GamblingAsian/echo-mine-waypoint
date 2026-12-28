package io.github.echowaypoint.core;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;

/** Collects Echo Sculk blocks and returns the largest group of them. */
public final class IslandFinder {
	/** Fewer blocks than this are not an island. */
	public static final int MIN_BLOCKS = 64;
	private static final int CELL = 4;
	// Groups may have mined gaps of up to about this many cells.
	private static final int REACH = 2;

	private record Cell(int x, int z) { }

	private static final class Group {
		private Box box;
		private int count;

		private void add(Box other, int blocks) {
			box = box == null ? other : box.union(other);
			count += blocks;
		}
	}

	private final Map<Cell, Group> cells = new HashMap<>();

	public void add(int x, int y, int z) {
		cells.computeIfAbsent(new Cell(Math.floorDiv(x, CELL), Math.floorDiv(z, CELL)), cell -> new Group())
				.add(new Box(x, y, z, x, y, z), 1);
	}

	/** The largest group, or null if there is no island. Empties the finder. */
	public Box largest() {
		Group best = null;

		while (!cells.isEmpty()) {
			Group group = new Group();
			ArrayDeque<Cell> open = new ArrayDeque<>();
			Cell first = cells.keySet().iterator().next();
			Group firstCell = cells.remove(first);
			group.add(firstCell.box, firstCell.count);
			open.add(first);

			while (!open.isEmpty()) {
				Cell cell = open.remove();

				for (int dx = -REACH; dx <= REACH; dx++) {
					for (int dz = -REACH; dz <= REACH; dz++) {
						Cell next = new Cell(cell.x + dx, cell.z + dz);
						Group found = cells.remove(next);

						if (found != null) {
							group.add(found.box, found.count);
							open.add(next);
						}
					}
				}
			}

			if (best == null || group.count > best.count) {
				best = group;
			}
		}

		return best == null || best.count < MIN_BLOCKS ? null : best.box;
	}
}
