package io.github.echowaypoint;

import io.github.echowaypoint.core.Box;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.phys.Vec3;

/** Draws the waypoint over the island, or at the edge of the screen when the island is out of view. */
public final class WaypointRenderer implements HudElement {
	private static final int OUTLINE = 0xFF0A1428;
	private static final int TEXT = 0xFFFFFFFF;
	/** Space for the marker, the text above it and the hotbar below it. */
	private static final int EDGE_X = 30;
	private static final int EDGE_TOP = 46;
	private static final int EDGE_BOTTOM = 50;

	/** Where the marker was last drawn, for the in-game test. Null when nothing was drawn. */
	static Marker last;

	/** The line of text last drawn without a marker, for the in-game test. Null when nothing was drawn. */
	static String lastLine;

	record Marker(int x, int y, boolean onIsland, String name, String distance, String time) { }

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		last = null;
		lastLine = null;
		Minecraft client = Minecraft.getInstance();

		if (!EchoWaypointClient.config.enabled || !EchoWaypointClient.inside || client.player == null) {
			return;
		}

		Box island = EchoWaypointClient.tracker.target();

		String time = EchoWaypointClient.tracker.timeLeft(System.currentTimeMillis());

		if (island != null) {
			last = place(client, island, time, graphics.guiWidth(), graphics.guiHeight());
			draw(graphics, client.font, last);
			return;
		}

		int unknown = EchoWaypointClient.tracker.unknownIsland(System.currentTimeMillis());

		if (unknown != 0) {
			line(graphics, client.font, "Echo " + unknown + " is active for " + time + ". Get closer to find it.");
		} else if (EchoWaypointClient.tracker.arrived() && !time.isEmpty()) {
			// The marker is gone on the island, but this is where the time matters most.
			line(graphics, client.font, EchoWaypointClient.tracker.name() + " moves in " + time);
		}
	}

	private static void line(GuiGraphicsExtractor graphics, Font font, String text) {
		lastLine = text;
		graphics.text(font, text, (graphics.guiWidth() - font.width(text)) / 2, 60, EchoWaypointClient.config.argb(), true);
	}

	private static Marker place(Minecraft client, Box island, String time, int width, int height) {
		Vec3 target = new Vec3(island.centerX(), island.maxY() + 3, island.centerZ());
		var camera = client.gameRenderer.mainCamera();
		Vec3 toTarget = target.subtract(camera.position());
		boolean ahead = toTarget.dot(new Vec3(camera.forwardVector())) > 0;
		// -1 to 1 across the screen, up is positive. Mirrored for points behind the camera.
		Vec3 projected = client.gameRenderer.projectPointToScreen(target);
		double x = (ahead ? projected.x : -projected.x) * width / 2;
		double y = (ahead ? -projected.y : projected.y) * height / 2;

		double left = -width / 2.0 + EDGE_X;
		double top = -height / 2.0 + EDGE_TOP;
		double right = -left;
		double bottom = height / 2.0 - EDGE_BOTTOM;
		boolean onIsland = ahead && x >= left && x <= right && y >= top && y <= bottom;

		if (!onIsland) {
			// Along the line from the middle of the screen to the island, up to the edge.
			double toEdge = Math.min(x == 0 ? Double.MAX_VALUE : (x < 0 ? left : right) / x,
					y == 0 ? Double.MAX_VALUE : (y < 0 ? top : bottom) / y);
			x = Math.clamp(x * toEdge, left, right);
			y = Math.clamp(y * toEdge, top, bottom);
		}

		int distance = (int) Math.round(island.distance(client.player.getX(), client.player.getZ()));
		return new Marker((int) Math.round(width / 2.0 + x), (int) Math.round(height / 2.0 + y), onIsland,
				EchoWaypointClient.tracker.name(), distance + "m", time);
	}

	private static void draw(GuiGraphicsExtractor graphics, Font font, Marker marker) {
		graphics.pose().pushMatrix();
		graphics.pose().translate(marker.x(), marker.y());
		graphics.pose().pushMatrix();
		graphics.pose().rotate((float) Math.PI / 4);
		graphics.fill(-6, -6, 6, 6, OUTLINE);
		graphics.fill(-5, -5, 5, 5, EchoWaypointClient.config.argb());
		graphics.fill(-2, -2, 2, 2, TEXT);
		graphics.pose().popMatrix();
		int top = marker.time().isEmpty() ? -29 : -39;
		graphics.text(font, marker.name(), -font.width(marker.name()) / 2, top, EchoWaypointClient.config.argb(), true);
		graphics.text(font, marker.distance(), -font.width(marker.distance()) / 2, top + 10, TEXT, true);
		graphics.text(font, marker.time(), -font.width(marker.time()) / 2, top + 20, TEXT, true);
		graphics.pose().popMatrix();
	}
}
