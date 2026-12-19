package com.urntt.version.client.compat;

import com.urntt.version.VersionMod;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Reads the settings of urntt's sprint mod, an optional dependency that changes some of the same sprint rules. Where
 * both mods change the same rule, the sprint mod's setting wins. Most of its handlers already wrap ours, because our
 * sprint mixins have a lower priority; this class covers the one rule that they do not reach: 1.8.9 stops sprinting
 * when the player sneaks, which would undo the sprint mod's "sprint while sneaking".
 *
 * <p>The sprint mod has no API, so this class looks up its {@code SprintRules.isActive(Toggle)} by reflection. If the
 * mod is not installed, or the lookup fails because the mod changed, every setting reads as inactive.
 */
public final class SprintCompat {
	private static final Logger LOGGER = LoggerFactory.getLogger(VersionMod.MOD_ID);
	private static final String MOD_ID = "sprint";
	private static final String RULES_CLASS = "com.urntt.sprint.SprintRules";
	private static final String TOGGLE_CLASS = "com.urntt.sprint.config.Toggle";

	/** {@code SprintRules.isActive(Toggle)} bound to {@code Toggle.SPRINT_WHILE_SNEAKING}, or null if unavailable. */
	private static final MethodHandle SPRINT_WHILE_SNEAKING = lookUp("SPRINT_WHILE_SNEAKING");

	private SprintCompat() {
	}

	/** Returns whether the sprint mod's "sprint while sneaking" is active right now. */
	public static boolean sprintsWhileSneaking() {
		if (SPRINT_WHILE_SNEAKING == null) {
			return false;
		}
		try {
			return (boolean) SPRINT_WHILE_SNEAKING.invokeExact();
		} catch (Throwable error) {
			return false;
		}
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	private static MethodHandle lookUp(final String toggle) {
		if (!FabricLoader.getInstance().isModLoaded(MOD_ID)) {
			return null;
		}
		try {
			Class<?> rules = Class.forName(RULES_CLASS);
			Class<? extends Enum> toggles = Class.forName(TOGGLE_CLASS).asSubclass(Enum.class);
			MethodHandle isActive = MethodHandles.publicLookup()
					.findStatic(rules, "isActive", MethodType.methodType(boolean.class, toggles));
			return MethodHandles.insertArguments(isActive, 0, Enum.valueOf(toggles, toggle))
					.asType(MethodType.methodType(boolean.class));
		} catch (ReflectiveOperationException | RuntimeException error) {
			LOGGER.warn("Could not read the sprint mod's {} setting; this mod's sprint rules ignore it", toggle, error);
			return null;
		}
	}
}
