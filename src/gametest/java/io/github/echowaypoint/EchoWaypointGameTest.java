package io.github.echowaypoint;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.echowaypoint.core.Box;
import io.github.echowaypoint.core.Islands;
import java.util.Arrays;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.KeyMapping;

/** Builds two islands where the Echo Mine is and moves the echo between them, with the server's own messages. */
public final class EchoWaypointGameTest implements FabricClientGameTest {
	private static final String ECHO_SCULK = "minecraft:note_block[note=8,instrument=harp,powered=false]";
	/** Side by side in the row closest to the waystone. */
	private static final Box ISLAND_13 = Islands.box(13);
	private static final Box ISLAND_14 = Islands.box(14);
	/** In the farthest row. */
	private static final Box ISLAND_2 = Islands.box(2);
	/** 30 blocks from island 14, looking at it. */
	private static final String IN_FRONT = "tp @a 72 14 36 ";

	private ClientGameTestContext context;
	private TestSingleplayerContext world;

	@Override
	public void runTest(ClientGameTestContext context) {
		this.context = context;

		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			world = singleplayer;
			run("gamemode creative @a");
			run("time set night");
			run("forceload add -20 -245 95 40");
			context.waitTicks(40);
			// Places to stand, so the player does not fall.
			run("setblock 72 13 36 minecraft:stone");
			run("setblock 72 13 15 minecraft:stone");
			run("setblock 72 116 36 minecraft:stone");
			run(IN_FRONT + "180 10");
			context.waitTicks(40);
			world.getConnection().waitForChunksRender();
			fill(ISLAND_13, "minecraft:sculk");
			fill(ISLAND_14, "minecraft:sculk");
			context.waitTicks(40);
			keys();
			check("dark islands get no waypoint", marker() == null);
			appears();
			hidesOnArrival();
			shifts();
			farRow();
			settings();
			toggle();
		}
	}

	/** The key must be free in Minecraft and in Ryan's other mods. */
	private void keys() {
		// Debug keys only work while F3 is held.
		List<String> taken = context.computeOnClient(client -> Stream.concat(
				Arrays.stream(client.options.keyMappings)
						.filter(key -> !key.getName().startsWith("key.echowaypoint.") && !key.getName().startsWith("key.debug."))
						.map(KeyMapping::getDefaultKey),
				Stream.of(InputConstants.KEY_H, InputConstants.KEY_J, InputConstants.KEY_M, InputConstants.KEY_K,
						InputConstants.KEY_N, InputConstants.KEY_I, InputConstants.KEY_B, InputConstants.KEY_Y)
						.map(InputConstants.Type.KEYBOARD::getOrCreate))
				.map(InputConstants.Key::getName).toList());
		List<String> ours = context.computeOnClient(client -> Arrays.stream(client.options.keyMappings)
				.filter(key -> key.getName().startsWith("key.echowaypoint."))
				.map(key -> key.getDefaultKey().getName()).toList());
		check("keys " + ours + " are not in " + taken, ours.size() == 2 && ours.stream().noneMatch(taken::contains));
	}

	private void appears() {
		fill(ISLAND_14, ECHO_SCULK);
		until("waypoint appears on the active island", () -> marker() != null);
		var marker = marker();
		check("it is in view, in the middle: " + marker, marker.onIsland() && Math.abs(marker.x() - width() / 2) < 15
				&& marker.name().equals("Echo 14") && marker.distance().equals("30m"));
		check("no time yet: " + timer(), timer().equals(List.of("Echo 14 is active", "Timer starts at the next move")));
		context.takeScreenshot("active-island");
		run(IN_FRONT + "-90 10");
		context.waitTicks(5);
		marker = marker();
		check("island on the left: " + marker, !marker.onIsland() && marker.x() < width() / 4);
		context.takeScreenshot("island-on-the-left");
		run(IN_FRONT + "0 10");
		context.waitTicks(5);
		check("island behind: " + marker(), !marker().onIsland());
		run(IN_FRONT + "90 10");
		context.waitTicks(5);
		marker = marker();
		check("island on the right: " + marker, !marker.onIsland() && marker.x() > width() * 3 / 4);
	}

	private void hidesOnArrival() {
		run("tp @a 72 12 -12 90 10");
		context.waitTicks(5);
		check("gone on the island", marker() == null);
		run("tp @a 72 14 15 180 10");
		context.waitTicks(30);
		check("still gone 8 blocks away", marker() == null);
		run(IN_FRONT + "180 10");
		context.waitTicks(5);
		check("back after leaving", marker() != null);
		run("tp @a 72 12 -12 90 10");
		context.waitTicks(5);
	}

	private void shifts() {
		fill(ISLAND_14, "minecraft:sculk");
		fill(ISLAND_13, ECHO_SCULK);
		run("tellraw @a \"          Echo Mine has shifted!\"");
		run("tellraw @a \"          Echo 14 is now sealed, and\"");
		run("tellraw @a \"          Echo 13 is now active.\"");
		until("waypoint moves to the next island", () -> marker() != null);
		var marker = marker();
		check("it names the island: " + marker, marker.name().equals("Echo 13") && marker.onIsland());
		check("timer " + timer(), timer().size() == 2 && timer().get(0).equals("Echo 13 is active")
				&& timer().get(1).matches("Moves in (3:5\\d|4:00)"));
		context.takeScreenshot("next-island");
		check("time of the move is saved", Math.abs(System.currentTimeMillis() - WaypointConfig.load().lastShift) < 30_000);
		run("tp @a 2 12 -12 90 10");
		context.waitTicks(5);
		check("hidden on the next island", marker() == null);
		until("timer counts down on the island", () -> timer().get(1).matches("Moves in 3:[45]\\d"));
		context.takeScreenshot("timer-on-the-island");
	}

	/** Version 1.1.0 did not work this far back in the cave. */
	private void farRow() {
		fill(ISLAND_13, "minecraft:sculk");
		run("tellraw @a \"          Echo 2 is now active.\"");
		context.waitTicks(3);
		check("points to a far island right away: " + marker(), marker() != null && marker().name().equals("Echo 2"));
		run("setblock 72 13 -190 minecraft:stone");
		run("tp @a 72 14 -190 180 10");
		fill(ISLAND_2, ECHO_SCULK);
		context.waitTicks(100);
		check("still there up close: " + marker(), marker() == null || marker().name().equals("Echo 2"));
		check("found by its blocks: " + timer(), timer().get(0).equals("Echo 2 is active"));
		run("tp @a 72 12 -230 180 10");
		context.waitTicks(30);
		check("gone on the far island, with the timer: " + timer(), marker() == null && timer().size() == 2);
		fill(ISLAND_2, "minecraft:sculk");
	}

	private void settings() {
		key(InputConstants.KEY_Z);
		context.waitForScreen(WaypointConfigScreen.class);
		WaypointConfig config = EchoWaypointClient.config;
		drag(config.x + 10, config.y + 10, 210, 40);
		check("timer dragged to " + config.x + "," + config.y, Math.abs(config.x - 200) <= 2 && Math.abs(config.y - 30) <= 2);
		context.takeScreenshot("settings");
		context.getInput().pressKey(InputConstants.KEY_ESCAPE);
		context.waitForScreen(null);
		check("position saved", WaypointConfig.load().x == config.x && WaypointConfig.load().y == config.y);
		context.waitTicks(3);
		context.takeScreenshot("timer-moved");
	}

	private void toggle() {
		run(IN_FRONT + "180 10");
		fill(ISLAND_14, ECHO_SCULK);
		until("waypoint is back", () -> marker() != null);
		key(InputConstants.KEY_V);
		check("V hides it, but not the timer", marker() == null && !timer().isEmpty());
		key(InputConstants.KEY_V);
		check("V shows it again", marker() != null);
		// As high as Wardenfall, right above the cave.
		run("tp @a 72 117 36 180 60");
		context.waitTicks(30);
		check("nothing above the Echo Mine", marker() == null && timer().isEmpty());
		run(IN_FRONT + "180 10");
		context.waitTicks(30);
		check("back in the Echo Mine", marker() != null && !timer().isEmpty());
		// The Warden's Sanctum.
		run("tp @a 259 23 -116");
		context.waitTicks(10);
		check("nothing in the Warden's Sanctum", marker() == null && timer().isEmpty());
	}

	private WaypointRenderer.Marker marker() {
		return context.computeOnClient(client -> WaypointRenderer.last);
	}

	private List<String> timer() {
		return context.computeOnClient(client -> TimerHUDRenderer.last);
	}

	private int width() {
		return context.computeOnClient(client -> client.getWindow().getGuiScaledWidth());
	}

	/** The top layers are enough, and one command cannot fill a whole island. */
	private void fill(Box box, String block) {
		run("fill " + box.minX() + " " + (box.maxY() - 4) + " " + box.minZ() + " " + box.maxX() + " " + box.maxY() + " "
				+ box.maxZ() + " " + block);
	}

	private void run(String command) {
		world.getServer().runCommand(command);
		context.waitTicks(2);
	}

	private void drag(double fromX, double fromY, double toX, double toY) {
		double scale = context.computeOnClient(client -> (double) client.getWindow().getGuiScale());
		context.getInput().setCursorPos(fromX * scale, fromY * scale);
		context.waitTick();
		context.getInput().holdMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTick();
		context.getInput().setCursorPos((fromX + toX) / 2 * scale, (fromY + toY) / 2 * scale);
		context.waitTick();
		context.getInput().setCursorPos(toX * scale, toY * scale);
		context.waitTick();
		context.getInput().releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTick();
	}

	private void key(int key) {
		context.getInput().pressKey(key);
		context.waitTicks(3);
	}

	private void until(String what, BooleanSupplier done) {
		long end = System.currentTimeMillis() + 15_000;

		while (!done.getAsBoolean() && System.currentTimeMillis() < end) {
			context.waitTick();
		}

		check(what, done.getAsBoolean());
	}

	private static void check(String what, boolean ok) {
		if (!ok) {
			throw new AssertionError(what);
		}

		EchoWaypointClient.LOGGER.info("[test] {} OK", what);
	}
}
