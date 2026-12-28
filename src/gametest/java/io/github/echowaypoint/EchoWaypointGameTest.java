package io.github.echowaypoint;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.echowaypoint.core.Box;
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
	private static final Box ISLAND_8 = new Box(90, 20, 80, 114, 23, 104);
	private static final Box ISLAND_9 = new Box(140, 20, 80, 164, 23, 104);

	private ClientGameTestContext context;
	private TestSingleplayerContext world;

	@Override
	public void runTest(ClientGameTestContext context) {
		this.context = context;

		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			world = singleplayer;
			run("gamemode creative @a");
			run("time set night");
			// Places to stand, so the player does not fall.
			run("forceload add 80 40 170 110");
			context.waitTicks(20);
			run("setblock 102 25 50 minecraft:stone");
			run("setblock 102 25 72 minecraft:stone");
			run("setblock 102 116 50 minecraft:stone");
			run("tp @a 102 26 50 0 10");
			context.waitTicks(40);
			world.getConnection().waitForChunksRender();
			fill(ISLAND_8, "minecraft:sculk");
			fill(ISLAND_9, "minecraft:sculk");
			context.waitTicks(40);
			keys();
			check("dark islands get no waypoint", marker() == null);
			appears();
			hidesOnArrival();
			shifts();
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
		fill(ISLAND_8, ECHO_SCULK);
		until("waypoint appears on the active island", () -> marker() != null);
		var marker = marker();
		check("it is in view, in the middle: " + marker, marker.onIsland() && Math.abs(marker.x() - width() / 2) < 15
				&& marker.name().equals("Echo Mine") && marker.distance().equals("30m"));
		context.takeScreenshot("active-island");
		run("tp @a 102 26 50 90 10");
		context.waitTicks(5);
		marker = marker();
		check("island on the left: " + marker, !marker.onIsland() && marker.x() < width() / 4);
		context.takeScreenshot("island-on-the-left");
		run("tp @a 102 26 50 180 10");
		context.waitTicks(5);
		check("island behind: " + marker(), !marker().onIsland());
		run("tp @a 102 26 50 -90 10");
		context.waitTicks(5);
		marker = marker();
		check("island on the right: " + marker, !marker.onIsland() && marker.x() > width() * 3 / 4);
	}

	private void hidesOnArrival() {
		run("tp @a 102 24 90 -90 10");
		context.waitTicks(5);
		check("gone on the island", marker() == null);
		check("no time yet, because it was not announced", timer().equals(List.of("Starts at the next shift")));
		context.takeScreenshot("arrived");
		run("tp @a 102 26 72 0 10");
		context.waitTicks(30);
		check("still gone 8 blocks away", marker() == null);
		run("tp @a 102 26 50 0 10");
		context.waitTicks(5);
		check("back after leaving", marker() != null);
		run("tp @a 102 24 90 -90 10");
		context.waitTicks(5);
	}

	private void shifts() {
		fill(ISLAND_8, "minecraft:sculk");
		fill(ISLAND_9, ECHO_SCULK);
		run("tellraw @a \"          Echo Mine has shifted!\"");
		run("tellraw @a \"          Echo 8 is now sealed, and\"");
		run("tellraw @a \"          Echo 9 is now active.\"");
		until("waypoint moves to the next island", () -> marker() != null);
		var marker = marker();
		check("it names the island: " + marker, marker.name().equals("Echo 9") && marker.onIsland());
		check("timer " + timer(), timer().size() == 2 && timer().get(0).equals("Echo 9 is active")
				&& timer().get(1).matches("Moves in (3:5\\d|4:00)"));
		context.takeScreenshot("next-island");
		until("its place is remembered", () -> EchoWaypointClient.config.islands.containsKey(9));
		Box place = EchoWaypointClient.config.islands.get(9);
		check("remembered place " + place, place.equals(ISLAND_9));
		run("tp @a 152 24 90 -90 10");
		context.waitTicks(5);
		check("timer on the island: " + timer(), marker() == null && timer().get(1).matches("Moves in 3:[45]\\d"));
		context.takeScreenshot("time-on-the-island");
		run("tellraw @a \"          Echo 12 is now active.\"");
		fill(ISLAND_9, "minecraft:sculk");
		until("an island out of sight is announced", () -> context.computeOnClient(client ->
				EchoWaypointClient.tracker.unknownIsland(System.currentTimeMillis())) == 12);
		context.waitTicks(3);
		check("timer without a place: " + timer(), timer().get(0).equals("Echo 12 is active"));
		context.takeScreenshot("island-not-found-yet");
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
		run("tp @a 102 24 90 -90 10");
		fill(ISLAND_9, ECHO_SCULK);
		until("waypoint is back", () -> marker() != null);
		key(InputConstants.KEY_V);
		check("V hides it", marker() == null);
		key(InputConstants.KEY_V);
		check("V shows it again", marker() != null);
		// As high as Wardenfall, right above the island.
		run("tp @a 102 117 50 0 60");
		context.waitTicks(30);
		check("nothing above the Echo Mine", marker() == null && timer().isEmpty());
		context.takeScreenshot("above-the-mine");
		run("tp @a 102 26 50 0 10");
		context.waitTicks(30);
		check("back in the Echo Mine", marker() != null);
		run("tp @a 2000 100 2000");
		context.waitTicks(40);
		check("nothing far from the Echo Mine", marker() == null);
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

	private void fill(Box box, String block) {
		run("fill " + box.minX() + " " + box.minY() + " " + box.minZ() + " " + box.maxX() + " " + box.maxY() + " "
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
