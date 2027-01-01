package io.github.echowaypoint;

import io.github.echowaypoint.core.Tracker;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** How long the island stays active. Same look as Elder Mine Timer: icon and accent title, then plain lines. */
public final class TimerHUDRenderer implements HudElement {
	private static final String TITLE = "Echo Mine";
	private static final int LINE = 10;
	private static final int PAD = 4;
	private static ItemStack icon;

	/** Size of the panel in unscaled pixels, used by the drag screen. */
	static int width = 100;
	static int height = 40;

	/** The lines last drawn, for the in-game test. Empty when nothing was drawn. */
	static List<String> last = List.of();

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		last = List.of();

		// The settings screen draws it itself, on top of the blurred game.
		if (EchoWaypointClient.inside && !(Minecraft.getInstance().gui.screen() instanceof WaypointConfigScreen)
				&& !MenuHook.moving()) {
			extract(graphics);
		}
	}

	static void extract(GuiGraphicsExtractor graphics) {
		WaypointConfig config = EchoWaypointClient.config;

		if (config.timer) {
			last = lines(EchoWaypointClient.tracker, System.currentTimeMillis());
			draw(graphics, config, last);
		}
	}

	private static List<String> lines(Tracker tracker, long now) {
		String time = tracker.timeLeft(now);
		List<String> lines = new ArrayList<>();

		if (tracker.number() != 0) {
			lines.add(tracker.name() + " is active");
		}

		lines.add(time.isEmpty() ? "Timer starts at the next move" : "Moves in " + time);
		return lines;
	}

	/** Where the HUD is really drawn: a saved position past the edge is pulled back in. */
	static int left(WaypointConfig config, int screenWidth) {
		return Math.clamp(config.x, 0, Math.max(0, screenWidth - (int) (width * scale(config))));
	}

	static int top(WaypointConfig config, int screenHeight) {
		return Math.clamp(config.y, 0, Math.max(0, screenHeight - (int) (height * scale(config))));
	}

	static float scale(WaypointConfig config) {
		return Math.clamp(config.scale, 0.5f, 3f);
	}

	private static void draw(GuiGraphicsExtractor graphics, WaypointConfig config, List<String> lines) {
		Font font = Minecraft.getInstance().font;
		int text = WaypointConfig.argb(config.textColor, 0xFFFFFFFF);
		int background = (Math.clamp(config.panelOpacity, 0, 100) * 255 / 100) << 24 | 0x141414;
		int inner = font.width(TITLE) + 11;

		for (String line : lines) {
			inner = Math.max(inner, font.width(line));
		}

		width = inner + PAD * 2;
		height = PAD + 11 + lines.size() * LINE + PAD;

		float scale = scale(config);
		graphics.pose().pushMatrix();
		graphics.pose().translate(left(config, graphics.guiWidth()), top(config, graphics.guiHeight()));
		graphics.pose().scale(scale, scale);
		graphics.fill(0, 0, width, height, background);

		if (icon == null) {
			icon = new ItemStack(Items.ECHO_SHARD);
		}

		// Echo shard icon at half size.
		graphics.pose().pushMatrix();
		graphics.pose().translate(PAD, PAD);
		graphics.pose().scale(0.5f, 0.5f);
		graphics.item(icon, 0, 0);
		graphics.pose().popMatrix();
		graphics.text(font, TITLE, PAD + 11, PAD, WaypointConfig.argb(config.highlightColor, 0xFF4AD2FF), true);

		int y = PAD + 11;

		for (String line : lines) {
			graphics.text(font, line, PAD, y, text, true);
			y += LINE;
		}

		graphics.pose().popMatrix();
	}
}
