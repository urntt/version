package com.urntt.version.gametest;

import com.urntt.version.VersionMod;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import net.fabricmc.api.ModInitializer;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.Logger;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;

/**
 * Looks for problems that the game only writes to its log, such as exceptions in what a packet does, so that they fail
 * the tests. Other people's problems do not count: the mod has to be the one that complains, or be named in the message,
 * or run when the exception is thrown. {@link VersionLogGameTest} checks what this found.
 */
public final class LogWatch implements ModInitializer {
	private static final Pattern NAMED = Pattern.compile("\\b" + VersionMod.MOD_ID + ":[a-z]|com\\.urntt\\.");
	private static final String CODE = VersionMod.class.getPackageName() + ".";
	private static final String TEST_CODE = LogWatch.class.getPackageName() + ".";
	/** What Mixin puts into the names of the methods that it adds to the game's classes. */
	private static final String ADDED_CODE = VersionMod.MOD_ID + "$";

	/** Guarded by the class, as are the expected ones. */
	private static final List<String> PROBLEMS = new ArrayList<>();
	/** The problems that a test causes on purpose, and whether they have happened. */
	private static final Map<Pattern, Boolean> EXPECTED = new LinkedHashMap<>();

	/** Starts watching, before any test. */
	@Override
	public void onInitialize() {
		AbstractAppender appender = new AbstractAppender("version game tests", null, null, true, Property.EMPTY_ARRAY) {
			@Override
			public void append(final LogEvent event) {
				if (event.getLevel().isMoreSpecificThan(Level.WARN)) {
					look(event.getMessage().getFormattedMessage(), event.getThrown(), event.getLoggerName().equals(VersionMod.MOD_ID));
				}
			}
		};
		appender.start();
		((Logger) LogManager.getRootLogger()).addAppender(appender);
	}

	/** Says that the running test makes the mod log something in which {@code regex} is found. */
	static synchronized void expect(final String regex) {
		EXPECTED.put(Pattern.compile(regex), false);
	}

	/** The mod's problems so far, and the expected ones that have not happened. */
	static synchronized List<String> problems() {
		List<String> problems = new ArrayList<>(PROBLEMS);
		EXPECTED.forEach((pattern, happened) -> {
			if (!happened) {
				problems.add("missing: " + pattern);
			}
		});
		return problems;
	}

	private static synchronized void look(final String message, final Throwable thrown, final boolean isOwn) {
		if (!isOwn && !NAMED.matcher(message).find() && !isRunning(thrown)) {
			return;
		}
		String problem = thrown == null ? message : message + " (" + root(thrown) + ")";
		boolean isExpected = false;
		for (Map.Entry<Pattern, Boolean> entry : EXPECTED.entrySet()) {
			if (entry.getKey().matcher(problem).find()) {
				entry.setValue(true);
				isExpected = true;
			}
		}
		if (!isExpected) {
			PROBLEMS.add(problem);
		}
	}

	/** Whether the mod's code runs where {@code thrown} or one of its causes was thrown. */
	private static boolean isRunning(final Throwable thrown) {
		for (Throwable cause = thrown; cause != null; cause = cause.getCause()) {
			for (StackTraceElement element : cause.getStackTrace()) {
				boolean isTest = element.getClassName().startsWith(TEST_CODE);
				if (!isTest && (element.getClassName().startsWith(CODE) || element.getMethodName().contains(ADDED_CODE))) {
					return true;
				}
			}
		}
		return false;
	}

	private static String root(final Throwable thrown) {
		Throwable root = thrown;
		while (root.getCause() != null) {
			root = root.getCause();
		}
		StackTraceElement[] trace = root.getStackTrace();
		return trace.length == 0 ? root.toString() : root + " at " + trace[0];
	}
}
