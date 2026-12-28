package io.github.echowaypoint;

import java.util.List;
import java.util.function.Supplier;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Drag the HUD to move it. Buttons cycle through settings. */
public final class WaypointConfigScreen extends Screen {
	private static final List<String> COLORS = List.of("#4AEDD9", "#FF9A1F", "#FFD24A", "#4AD2FF", "#6BE675", "#FFFFFF");

	private boolean dragging;
	private double grabX;
	private double grabY;
	private int count;

	public WaypointConfigScreen() {
		super(Component.literal("Echo Mine Waypoint"));
	}

	@Override
	protected void init() {
		WaypointConfig c = EchoWaypointClient.config;
		count = 0;

		option(() -> "Timer: " + onOff(c.timer), () -> c.timer = !c.timer);
		option(() -> "Waypoint: " + onOff(c.enabled), () -> c.enabled = !c.enabled);
		option(() -> "Scale: " + c.scale, () -> c.scale = c.scale >= 2f ? 0.5f : c.scale + 0.25f);
		option(() -> "Background: " + c.panelOpacity + "%", () -> c.panelOpacity = (c.panelOpacity + 20) % 120);
		option(() -> "Accent " + c.highlightColor, () -> c.highlightColor = next(c.highlightColor));
		option(() -> "Text " + c.textColor, () -> c.textColor = next(c.textColor));
	}

	private void option(Supplier<String> label, Runnable change) {
		int column = count % 2;
		int row = count / 2;
		count++;

		addRenderableWidget(Button.builder(Component.literal(label.get()), button -> {
			change.run();
			button.setMessage(Component.literal(label.get()));
		}).pos(width / 2 - 152 + column * 154, height - 188 + row * 22).size(150, 20).build());
	}

	private static String onOff(boolean value) {
		return value ? "on" : "off";
	}

	private static String next(String color) {
		return COLORS.get((COLORS.indexOf(color) + 1) % COLORS.size());
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		super.extractRenderState(graphics);
		graphics.text(font, "Drag the timer to move it. Esc saves.", width / 2 - 90, height - 202, 0xFFFFFFFF, true);
		TimerHUDRenderer.extract(graphics);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (super.mouseClicked(event, doubleClick)) {
			return true;
		}

		WaypointConfig c = EchoWaypointClient.config;
		double w = TimerHUDRenderer.width * TimerHUDRenderer.scale(c);
		double h = TimerHUDRenderer.height * TimerHUDRenderer.scale(c);
		int x = TimerHUDRenderer.left(c, width);
		int y = TimerHUDRenderer.top(c, height);

		if (event.x() >= x && event.x() <= x + w && event.y() >= y && event.y() <= y + h) {
			dragging = true;
			grabX = event.x() - x;
			grabY = event.y() - y;
			return true;
		}

		return false;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
		if (!dragging) {
			return super.mouseDragged(event, deltaX, deltaY);
		}

		// Stop at the edges, so the saved position is where the HUD is drawn.
		WaypointConfig c = EchoWaypointClient.config;
		c.x = (int) (event.x() - grabX);
		c.y = (int) (event.y() - grabY);
		c.x = TimerHUDRenderer.left(c, width);
		c.y = TimerHUDRenderer.top(c, height);
		return true;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		dragging = false;
		return super.mouseReleased(event);
	}

	@Override
	public void onClose() {
		EchoWaypointClient.config.save();
		minecraft.gui.setScreen(null);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
