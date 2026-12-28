package io.github.echowaypoint.core;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** The server's "Echo 9 is now active." line. */
public final class ShiftMessage {
	// The whole line has to match, so a player who types it in chat does not count.
	private static final Pattern ACTIVE = Pattern.compile("^\\s*Echo (\\d{1,2}) is now active\\.?\\s*$", Pattern.MULTILINE);

	private ShiftMessage() { }

	/** The number of the new active island, or 0 if this is another message. */
	public static int activeIsland(String message) {
		Matcher matcher = ACTIVE.matcher(message);
		return matcher.find() ? Integer.parseInt(matcher.group(1)) : 0;
	}
}
