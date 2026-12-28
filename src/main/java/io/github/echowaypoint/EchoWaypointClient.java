package io.github.echowaypoint;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.echowaypoint.core.ShiftMessage;
import io.github.echowaypoint.core.Tracker;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class EchoWaypointClient implements ClientModInitializer {
	public static final Logger LOGGER = LoggerFactory.getLogger("echowaypoint");
	private static final int SCAN_TICKS = 20;

	static WaypointConfig config;
	static Tracker tracker;
	/** Whether the player is in the Echo Mine. The waypoint is hidden everywhere else. */
	static boolean inside;
	private static ClientLevel level;
	private static int ticks;

	@Override
	public void onInitializeClient() {
		config = WaypointConfig.load();
		tracker = new Tracker(config.lastShift);

		// Every launch, with no setting to turn it off. The result is shown once you join a world.
		AutoUpdater.start();

		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("echowaypoint", "waypoint"), new WaypointRenderer());
		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("echowaypoint", "timer"), new TimerHUDRenderer());

		KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("echowaypoint", "main"));
		KeyMapping toggle = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.echowaypoint.toggle", InputConstants.KEY_V, category));
		KeyMapping settings = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.echowaypoint.settings", InputConstants.KEY_Z, category));

		ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
			int island = overlay ? 0 : ShiftMessage.activeIsland(message.getString());

			if (island != 0) {
				config.lastShift = System.currentTimeMillis();
				config.save();
				tracker.shifted(island, config.lastShift);
			}
		});

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (settings.consumeClick()) {
				client.gui.setScreen(new WaypointConfigScreen());
			}

			while (toggle.consumeClick()) {
				config.enabled = !config.enabled;
				config.save();
				say("Waypoint " + (config.enabled ? "on" : "off"), ChatFormatting.GRAY);
			}

			tick(client);
		});

		ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
				dispatcher.register(ClientCommands.literal("updateechowaypoint").executes(context -> {
					say("Checking GitHub for updates...", ChatFormatting.GRAY);
					AutoUpdater.checkNow();
					return 1;
				})));
	}

	private static void tick(Minecraft client) {
		if (client.level != level) {
			level = client.level;
			tracker.reset();
			inside = false;
		}

		if (client.player == null || level == null) {
			return;
		}

		if (AutoUpdater.notice != null) {
			say(AutoUpdater.notice, ChatFormatting.GREEN);
			AutoUpdater.notice = null;
		}

		inside = IslandScanner.inCave(client.player.getX(), client.player.getY(), client.player.getZ());

		if (!inside) {
			return;
		}

		if (++ticks % SCAN_TICKS == 0) {
			tracker.scanned(IslandScanner.scan(level), (x, z) -> IslandScanner.loaded(level, x, z), System.currentTimeMillis());
		}

		tracker.moved(client.player.getX(), client.player.getY(), client.player.getZ());
	}

	private static void say(String text, ChatFormatting color) {
		Minecraft.getInstance().gui.hud.getChat()
				.addClientSystemMessage(Component.literal("[Echo Waypoint] " + text).withStyle(color));
	}
}
