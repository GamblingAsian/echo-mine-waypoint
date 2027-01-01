package io.github.echowaypoint;

import static io.github.echowaypoint.MenuHook.choice;
import static io.github.echowaypoint.MenuHook.number;
import static io.github.echowaypoint.MenuHook.toggle;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** This mod's page in the MineBounds Mod Menu. Only loaded when that mod is installed. */
public final class MenuEntry implements Supplier<Map<String, Object>> {
	private static final List<String> COLORS = List.of("#4AEDD9", "#FF9A1F", "#FFD24A", "#4AD2FF", "#6BE675", "#FFFFFF");
	private static final List<String> COLOR_NAMES = List.of("Aqua", "Orange", "Gold", "Blue", "Green", "White");

	@Override
	public Map<String, Object> get() {
		return MenuHook.page(() -> c().save(), MenuHook.hud(() -> c().timer, MenuEntry::draw, MenuEntry::move,
				steps -> c().scale = MenuHook.resized(c().scale, steps, 0.5f, 3f)), List.of(
				toggle("Show timer", () -> c().timer, value -> c().timer = value),
				toggle("Show waypoint", () -> c().enabled, value -> c().enabled = value),
				number("Size", 50, 300, 5, "%", () -> Math.round(c().scale * 100), value -> c().scale = value / 100f),
				number("Background", 0, 100, 5, "%", () -> c().panelOpacity, value -> c().panelOpacity = value),
				choice("Accent color", COLOR_NAMES, () -> COLORS.indexOf(c().highlightColor),
						value -> c().highlightColor = COLORS.get(value)),
				choice("Text color", COLOR_NAMES, () -> COLORS.indexOf(c().textColor),
						value -> c().textColor = COLORS.get(value))));
	}

	private static WaypointConfig c() {
		return EchoWaypointClient.config;
	}

	private static float[] draw(GuiGraphicsExtractor graphics) {
		TimerHUDRenderer.extract(graphics);
		float scale = TimerHUDRenderer.scale(c());
		return new float[] {TimerHUDRenderer.left(c(), graphics.guiWidth()), TimerHUDRenderer.top(c(), graphics.guiHeight()),
				TimerHUDRenderer.width * scale, TimerHUDRenderer.height * scale};
	}

	/** Stops at the edges, so the saved position is where the HUD is drawn. */
	private static void move(double x, double y) {
		var window = Minecraft.getInstance().getWindow();
		c().x = (int) Math.round(x);
		c().y = (int) Math.round(y);
		c().x = TimerHUDRenderer.left(c(), window.getGuiScaledWidth());
		c().y = TimerHUDRenderer.top(c(), window.getGuiScaledHeight());
	}
}
