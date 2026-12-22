package com.urntt.version;

import com.urntt.version.feature.Feature;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.server.ServerRules;
import java.util.Objects;
import java.util.function.Function;
import net.minecraft.world.entity.Entity;

/**
 * The one question every mixin asks: which version does a feature follow right now, on this side?
 *
 * <p>On the server, {@link ServerRules} answers. On the client, the client part of the mod installs its controller
 * with {@link #setClient}; until then, and on a dedicated server, every feature follows the current release. Code
 * that runs on both sides, such as movement that the server simulates again to check it, asks with the entity.
 */
public final class VersionRules {
	private static volatile Function<Feature, GameVersion> client = feature -> GameVersion.CURRENT;

	private VersionRules() {
	}

	/** Installs the client's answer. Only the client part of the mod calls this. */
	public static void setClient(final Function<Feature, GameVersion> answer) {
		client = Objects.requireNonNull(answer);
	}

	/** The version {@code feature} follows on the client. */
	public static GameVersion client(final Feature feature) {
		return client.apply(feature);
	}

	/** The version {@code feature} follows on the server. */
	public static GameVersion server(final Feature feature) {
		return ServerRules.version(feature);
	}

	/** Whether {@code feature} follows {@code version} on the client. */
	public static boolean clientIs(final Feature feature, final GameVersion version) {
		return client(feature) == version;
	}

	/** The version {@code feature} follows for {@code entity}, on the side the entity lives on. */
	public static GameVersion version(final Feature feature, final Entity entity) {
		return entity.level().isClientSide() ? client(feature) : server(feature);
	}

	/** Whether {@code feature} follows {@code version} on the client, if {@code clientSide}, or else on the server. */
	public static boolean is(final Feature feature, final GameVersion version, final boolean clientSide) {
		return (clientSide ? client(feature) : server(feature)) == version;
	}

	/** Whether {@code feature} follows a version before the current release for {@code entity}, on its side. */
	public static boolean isOlder(final Feature feature, final Entity entity) {
		return version(feature, entity) != GameVersion.CURRENT;
	}

	/** Whether {@code feature} follows {@code version} for {@code entity}, on the side the entity lives on. */
	public static boolean is(final Feature feature, final GameVersion version, final Entity entity) {
		return version(feature, entity) == version;
	}
}
