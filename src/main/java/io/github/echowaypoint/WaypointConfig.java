package io.github.echowaypoint;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

/** Saved to config/echowaypoint.json. */
public final class WaypointConfig {
	public boolean enabled = true;
	public String color = "#29B6FF";
	// The timer.
	public boolean timer = true;
	public int x = 6;
	public int y = 6;
	public float scale = 1.0f;
	public String textColor = "#FFFFFF";
	public String highlightColor = "#4AD2FF";
	// 0 is fully transparent.
	public int panelOpacity = 0;
	/** When the server last said that the echo moved, in milliseconds since 1970. Written by the mod. */
	public long lastShift = 0;

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

	private static Path path() {
		return FabricLoader.getInstance().getConfigDir().resolve("echowaypoint.json");
	}

	public static WaypointConfig load() {
		if (Files.exists(path())) {
			try {
				WaypointConfig loaded = GSON.fromJson(Files.readString(path()), WaypointConfig.class);

				if (loaded != null) {
					return loaded;
				}
			} catch (IOException | RuntimeException e) {
				EchoWaypointClient.LOGGER.warn("Could not read the config, using defaults", e);
				return new WaypointConfig(); // leave the broken file in place so it can be fixed
			}
		}

		WaypointConfig config = new WaypointConfig();
		config.save();
		return config;
	}

	public void save() {
		try {
			Files.writeString(path(), GSON.toJson(this));
		} catch (IOException e) {
			EchoWaypointClient.LOGGER.warn("Could not save the config", e);
		}
	}

	/** The waypoint's color as opaque ARGB. */
	public int argb() {
		return argb(color, 0xFF29B6FF);
	}

	/** "#RRGGBB" to opaque ARGB. */
	public static int argb(String hex, int fallback) {
		try {
			return 0xFF000000 | Integer.parseInt(hex.replace("#", ""), 16);
		} catch (RuntimeException e) {
			return fallback;
		}
	}
}
