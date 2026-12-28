package io.github.echowaypoint;

import io.github.echowaypoint.core.Box;
import io.github.echowaypoint.core.IslandFinder;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.NoteBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;

/** Looks for Echo Sculk in the cave of the Echo Mine. */
final class IslandScanner {
	// The Echo Mines waystone is at 107, 23, 59. All islands are in the cave around it.
	private static final int CENTER_X = 107;
	private static final int CENTER_Z = 59;
	private static final int RADIUS = 256;
	private static final int MAX_Y = 100;
	// The cave floor is at about 23. Wardenfall and everything else above the cave is at 87 or higher.
	private static final int CAVE_TOP = 80;

	private IslandScanner() { }

	/** Whether this place is down in the cave. */
	static boolean inCave(double x, double y, double z) {
		return y <= CAVE_TOP && Math.abs(x - CENTER_X) <= RADIUS && Math.abs(z - CENTER_Z) <= RADIUS;
	}

	/** MineBounds shows Echo Sculk as an unpowered note block with note 8. Only the active island has it. */
	static boolean isEchoSculk(BlockState state) {
		return state.is(Blocks.NOTE_BLOCK) && state.getValue(NoteBlock.NOTE) == 8 && !state.getValue(NoteBlock.POWERED);
	}

	static boolean loaded(ClientLevel level, double x, double z) {
		return level.getChunkSource().getChunkNow(SectionPos.blockToSectionCoord(x), SectionPos.blockToSectionCoord(z)) != null;
	}

	static Box scan(ClientLevel level) {
		IslandFinder finder = new IslandFinder();

		for (int chunkX = (CENTER_X - RADIUS) >> 4; chunkX <= (CENTER_X + RADIUS) >> 4; chunkX++) {
			for (int chunkZ = (CENTER_Z - RADIUS) >> 4; chunkZ <= (CENTER_Z + RADIUS) >> 4; chunkZ++) {
				LevelChunk chunk = level.getChunkSource().getChunkNow(chunkX, chunkZ);

				if (chunk != null) {
					scan(chunk, chunkX << 4, chunkZ << 4, finder);
				}
			}
		}

		return finder.largest();
	}

	private static void scan(LevelChunk chunk, int startX, int startZ, IslandFinder finder) {
		LevelChunkSection[] sections = chunk.getSections();

		for (int i = 0; i < sections.length; i++) {
			int startY = chunk.getSectionYFromSectionIndex(i) << 4;

			// maybeHas only reads the section's list of block types, so most sections cost almost nothing.
			if (startY > MAX_Y || sections[i].hasOnlyAir() || !sections[i].maybeHas(IslandScanner::isEchoSculk)) {
				continue;
			}

			for (int y = 0; y < 16; y++) {
				for (int z = 0; z < 16; z++) {
					for (int x = 0; x < 16; x++) {
						if (isEchoSculk(sections[i].getBlockState(x, y, z))) {
							finder.add(startX + x, startY + y, startZ + z);
						}
					}
				}
			}
		}
	}
}
