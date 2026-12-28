package io.github.echowaypoint.core;

/** The blocks an island covers, all edges included. */
public record Box(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
	public Box union(Box other) {
		return new Box(Math.min(minX, other.minX), Math.min(minY, other.minY), Math.min(minZ, other.minZ),
				Math.max(maxX, other.maxX), Math.max(maxY, other.maxY), Math.max(maxZ, other.maxZ));
	}

	public double centerX() {
		return (minX + maxX + 1) / 2.0;
	}

	public double centerZ() {
		return (minZ + maxZ + 1) / 2.0;
	}

	/** Whether both are the same island. Mining makes the found part smaller, but never moves it out. */
	public boolean sameIsland(Box other) {
		return distance(other.centerX(), other.centerZ()) <= 2 || other.distance(centerX(), centerZ()) <= 2;
	}

	/** Blocks to the nearest edge, ignoring height. 0 inside. */
	public double distance(double x, double z) {
		double dx = Math.max(0, Math.max(minX - x, x - (maxX + 1)));
		double dz = Math.max(0, Math.max(minZ - z, z - (maxZ + 1)));
		return Math.hypot(dx, dz);
	}

	/** Standing on the island, on its edge, or in a hole dug into it. */
	public boolean reached(double x, double y, double z) {
		return distance(x, z) <= 3 && y >= minY - 1 && y <= maxY + 6;
	}

	/** Far enough away, or fallen below it, that the way back is worth showing again. */
	public boolean left(double x, double y, double z) {
		return distance(x, z) > 16 || y < minY - 6;
	}
}
