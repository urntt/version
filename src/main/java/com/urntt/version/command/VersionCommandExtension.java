package com.urntt.version.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.server.ServerRules;
import com.urntt.version.text.Texts;
import java.util.Optional;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

/**
 * Adds subcommands to vanilla's {@code /version}, which takes no arguments:
 * {@code rules}, {@code set <feature> <version>}, {@code preset <version>}, and {@code reload}.
 *
 * <p>Brigadier merges a node registered under an existing name into the existing one: vanilla's {@code /version}
 * keeps its own output and its permission requirement (gamemasters on dedicated servers, everyone in singleplayer and
 * LAN worlds), which the subcommands inherit. The subcommands that change settings also require gamemasters
 * themselves. Feature and version ids are literals, so the client completes them without custom argument types.
 */
public final class VersionCommandExtension {
	private VersionCommandExtension() {
	}

	public static void register(final CommandDispatcher<CommandSourceStack> dispatcher) {
		LiteralArgumentBuilder<CommandSourceStack> set = Commands.literal("set")
				.requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS));
		for (Feature feature : Features.ALL) {
			LiteralArgumentBuilder<CommandSourceStack> featureNode = Commands.literal(feature.id());
			for (GameVersion version : feature.versions()) {
				featureNode.then(Commands.literal(version.id())
						.executes(context -> set(context.getSource(), feature, version)));
			}
			set.then(featureNode);
		}

		LiteralArgumentBuilder<CommandSourceStack> preset = Commands.literal("preset")
				.requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS));
		for (GameVersion version : GameVersion.values()) {
			preset.then(Commands.literal(version.id()).executes(context -> preset(context.getSource(), version)));
		}

		dispatcher.register(Commands.literal("version")
				.then(Commands.literal("rules").executes(context -> showRules(context.getSource())))
				.then(set)
				.then(preset)
				.then(Commands.literal("reload")
						.requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
						.executes(context -> reload(context.getSource()))));
	}

	private static int showRules(final CommandSourceStack source) {
		Optional<ServerRules> rules = ServerRules.current();
		if (rules.isEmpty()) {
			return 0;
		}
		source.sendSuccess(() -> Texts.translatable(rules.get().isHosted()
				? "commands.version.rules.header.hosted"
				: "commands.version.rules.header"), false);
		int listed = 0;
		for (Feature feature : Features.ALL) {
			if (feature.kind().isSuggested()) {
				GameVersion version = rules.get().choices().get(feature);
				source.sendSuccess(() -> Texts.translatable("commands.version.rules.entry",
						Texts.translatable(feature.nameKey()), version.label()), false);
				listed++;
			}
		}
		return listed;
	}

	private static int set(final CommandSourceStack source, final Feature feature, final GameVersion version) {
		Optional<ServerRules> rules = dedicated(source);
		if (rules.isEmpty()) {
			return 0;
		}
		Component name = Texts.translatable(feature.nameKey());
		if (!rules.get().set(feature, version)) {
			source.sendFailure(Texts.translatable("commands.version.set.unchanged", name, version.label()));
			return 0;
		}
		source.sendSuccess(() -> Texts.translatable("commands.version.set.success", name, version.label()), true);
		return 1;
	}

	private static int preset(final CommandSourceStack source, final GameVersion version) {
		Optional<ServerRules> rules = dedicated(source);
		if (rules.isEmpty()) {
			return 0;
		}
		if (!rules.get().preset(version)) {
			source.sendFailure(Texts.translatable("commands.version.preset.unchanged", version.label()));
			return 0;
		}
		source.sendSuccess(() -> Texts.translatable("commands.version.preset.success", version.label()), true);
		return 1;
	}

	private static int reload(final CommandSourceStack source) {
		Optional<ServerRules> rules = dedicated(source);
		if (rules.isEmpty()) {
			return 0;
		}
		boolean changed = rules.get().reload();
		source.sendSuccess(() -> Texts.translatable(changed
				? "commands.version.reload.changed"
				: "commands.version.reload.unchanged"), true);
		return 1;
	}

	/**
	 * The rules of a dedicated server. An integrated server follows its host's settings screen instead, which the
	 * reply says.
	 */
	private static Optional<ServerRules> dedicated(final CommandSourceStack source) {
		Optional<ServerRules> rules = ServerRules.current();
		if (rules.isPresent() && rules.get().isHosted()) {
			source.sendFailure(Texts.translatable("commands.version.hosted"));
			return Optional.empty();
		}
		return rules;
	}
}
