package com.urntt.version.gametest;

import static com.urntt.version.gametest.TestSupport.APEX_1_8_9;
import static com.urntt.version.gametest.TestSupport.APEX_CURRENT;
import static com.urntt.version.gametest.TestSupport.bindKey;
import static com.urntt.version.gametest.TestSupport.check;
import static com.urntt.version.gametest.TestSupport.checkApex;
import static com.urntt.version.gametest.TestSupport.configure;

import com.mojang.brigadier.tree.CommandNode;
import com.urntt.version.client.VersionClient;
import com.urntt.version.client.config.ConfigMode;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.server.ServerRules;
import java.util.Set;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.KeyMapping;
import net.minecraft.commands.CommandSourceStack;

/**
 * Checks the first feature in a singleplayer world, the main toggle and its key, disabled mode, the integrated
 * server following its host, and the {@code /version} subcommands merged into vanilla's command.
 */
@SuppressWarnings("UnstableApiUsage")
public final class VersionClientGameTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		TestSupport.resetConfig(context);
		CapturedCommands.listen();
		KeyMapping toggleKey = bindKey(context, VersionClient.TOGGLE_KEY_NAME, "key.keyboard.j");

		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			singleplayer.getConnection().waitForChunksRender();
			TestServerContext server = singleplayer.getServer();
			server.runCommand("gamemode survival @a");

			checkApex(context, APEX_CURRENT, "with the current release's cutoff");
			configure(context, config -> config.setVersion(Features.VELOCITY_CUTOFF, GameVersion.V1_8_9));
			checkApex(context, APEX_1_8_9, "with 1.8.9's cutoff");

			boolean hostedFollows = server.computeOnServer(minecraft -> ServerRules.current().orElseThrow().isHosted()
					&& ServerRules.version(Features.VELOCITY_CUTOFF) == GameVersion.V1_8_9);
			check(hostedFollows, "the integrated server should follow the host's 1.8.9 choice");

			context.getInput().pressKey(toggleKey);
			context.waitTick();
			check(!VersionClient.config().enabled(), "the toggle key should turn the main toggle off");
			context.takeScreenshot("version-toggle-off");
			checkApex(context, APEX_CURRENT, "with the main toggle off");
			check(server.computeOnServer(minecraft -> ServerRules.version(Features.VELOCITY_CUTOFF)) == GameVersion.CURRENT,
					"with the main toggle off the integrated server should apply the current release");
			context.getInput().pressKey(toggleKey);
			context.waitTick();
			check(VersionClient.config().enabled(), "the toggle key should turn the main toggle on again");
			checkApex(context, APEX_1_8_9, "with the main toggle on again");

			configure(context, config -> config.setMode(ConfigMode.DISABLED));
			checkApex(context, APEX_CURRENT, "in disabled mode");
			context.getInput().pressKey(toggleKey);
			context.waitTick();
			check(VersionClient.config().enabled(), "in disabled mode the toggle key should change nothing");
			configure(context, config -> config.setMode(ConfigMode.CUSTOM));

			checkCommandTree(server);
		}

		TestSupport.resetConfig(context);
		TestSupport.unbindKey(context, toggleKey);
	}

	/** The subcommands are merged into vanilla's {@code /version}, which keeps its own output. */
	private static void checkCommandTree(final TestServerContext server) {
		server.runOnServer(minecraft -> {
			CommandNode<CommandSourceStack> version = CapturedCommands.latest().getRoot().getChild("version");
			check(version != null, "the version command should exist");
			check(version.getCommand() != null, "vanilla's /version should still run without arguments");
			Set<String> children = version.getChildren().stream().map(CommandNode::getName).collect(Collectors.toSet());
			check(children.equals(Set.of("rules", "set", "preset", "reload")), "unexpected subcommands " + children);
		});
	}
}
