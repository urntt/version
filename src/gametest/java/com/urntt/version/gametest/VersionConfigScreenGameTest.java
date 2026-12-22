package com.urntt.version.gametest;

import static com.urntt.version.gametest.TestSupport.LOGGER;
import static com.urntt.version.gametest.TestSupport.check;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import com.urntt.version.client.VersionClient;
import com.urntt.version.client.compat.OneConfigBridge;
import com.urntt.version.client.config.ConfigMode;
import com.urntt.version.client.config.MultiplayerMode;
import com.urntt.version.client.config.SceneRules;
import com.urntt.version.client.config.SettingKeys;
import com.urntt.version.client.config.VersionConfig;
import com.urntt.version.client.config.VersionConfigScreen;
import com.urntt.version.client.config.VersionValues;
import com.urntt.version.feature.Choices;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.gametest.mixin.AbstractWidgetAccessor;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.contents.TranslatableContents;

/**
 * Checks the configuration modes and the settings screen. It runs before the tests that join a world, because the
 * run directory starts empty, so no mode has been chosen yet. It leaves custom mode selected.
 */
@SuppressWarnings("UnstableApiUsage")
public final class VersionConfigScreenGameTest implements FabricClientGameTest {
	/** Screenshots of the screen from top to bottom stop after this many, even if it is longer. */
	private static final int MAX_SCREENSHOT_PARTS = 12;
	/** Heights in the list, from its top (0) to its bottom (1), at which each tooltip is checked. */
	private static final double[] HOVER_HEIGHTS = {0.0, 0.25, 0.5, 0.75, 1.0};
	/** Scrolling to a widget stops after this many steps. */
	private static final int MAX_SCROLL_STEPS = 40;
	/** GUI pixels per step when scrolling to a widget. */
	private static final double SCROLL_STEP = 12;
	/** Scroll notches between two screenshots of the screen. */
	private static final int SCROLL_PER_PART = 3;
	/** GUI pixels to scroll down so that the first feature is in view. */
	private static final double FOLLOW_SERVER_SCROLL = 100;
	/** The main toggle, the four default and reset toggles, and the multiplayer mode. */
	private static final int OTHER_SETTING_CYCLES = 1 + 4 + 1;

	@Override
	public void runTest(final ClientGameTestContext context) {
		VersionConfig config = VersionClient.config();
		boolean oneConfigInstalled = FabricLoader.getInstance().isModLoaded(OneConfigBridge.MOD_ID);
		check(OneConfigBridge.isAvailable() == oneConfigInstalled,
				"OneConfig mode should be available exactly when OneConfig is installed (installed: " + oneConfigInstalled + ")");
		// Without a choice, OneConfig mode applies while OneConfig is installed and custom mode otherwise.
		ConfigMode unchosen = oneConfigInstalled ? ConfigMode.ONECONFIG : ConfigMode.CUSTOM;
		check(config.storedMode() == null, "no mode should be chosen yet, was " + config.storedMode());
		check(config.effectiveMode() == unchosen, "without a choice, " + unchosen + " mode should apply, was "
				+ config.effectiveMode());
		VersionValues applied = context.computeOnClient(client -> VersionValues.copyOf(config.effective()));
		VersionValues defaults = oneConfigInstalled ? VersionValues.ONECONFIG_DEFAULTS : VersionValues.DEFAULTS;
		check(applied.equals(defaults), "the defaults of " + unchosen + " mode should apply, was " + applied);

		context.setScreen(() -> new VersionConfigScreen(null));
		parkCursor(context);
		context.takeScreenshot("version-config-default");
		checkSettingWidgets(context, unchosen);

		clickWidget(context, VersionConfigScreenGameTest::isModeButton);
		context.waitForScreen(VersionConfigScreen.class);
		// The option list positions its widgets while rendering, so let the new screen render before the next click.
		context.waitTicks(2);
		check(config.storedMode() == ConfigMode.DISABLED, "the mode button should switch to disabled, was " + config.storedMode());
		check(VersionConfig.load(VersionConfig.defaultPath()).storedMode() == ConfigMode.DISABLED, "the mode should be saved");
		check(VersionValues.copyOf(config.effective()).equals(VersionValues.DISABLED), "disabled mode applies the disabled values");
		checkSettingWidgets(context, ConfigMode.DISABLED);
		parkCursor(context);
		context.takeScreenshot("version-config-disabled");

		clickWidget(context, VersionConfigScreenGameTest::isModeButton);
		context.waitForScreen(VersionConfigScreen.class);
		// The option list positions its widgets while rendering, so let the new screen render before the next click.
		context.waitTicks(2);
		check(config.storedMode() == ConfigMode.CUSTOM, "the mode button should switch back to custom");
		checkSettingWidgets(context, ConfigMode.CUSTOM);
		checkFollowServer(context, config);
		checkSwingOnClicks(context, config);
		if (oneConfigInstalled) {
			checkOneConfigMode(context, config);
		} else {
			checkOneConfigMissing(context, config);
		}

		clickWidget(context, widget -> isPreset(widget, GameVersion.V1_8_9));
		context.waitForScreen(VersionConfigScreen.class);
		// The option list positions its widgets while rendering, so let the new screen render before the next click.
		context.waitTicks(2);
		check(Features.ALL.stream().allMatch(feature -> config.choices().get(feature)
						== (feature.supports(GameVersion.V1_8_9) ? GameVersion.V1_8_9 : GameVersion.CURRENT)),
				"the 1.8.9 preset should set every feature that offers 1.8.9 to it, was " + config.choices());
		context.runOnClient(client -> check(widgets(client).stream()
						.filter(widget -> widget instanceof CycleButton<?> cycle && cycle.getValue() instanceof GameVersion)
						.allMatch(widget -> ((CycleButton<?>) widget).getValue() == GameVersion.V1_8_9
								|| ((CycleButton<?>) widget).getValue() == GameVersion.CURRENT),
				"after the preset every version button should show 1.8.9, or the current release where 1.8.9 is not "
						+ "offered"));
		context.runOnClient(client -> check(widgets(client).stream()
						.filter(widget -> widget instanceof CycleButton<?> cycle && cycle.getValue() instanceof GameVersion)
						.filter(widget -> ((CycleButton<?>) widget).getValue() == GameVersion.V1_8_9).count()
						== Features.ALL.stream().filter(feature -> feature.supports(GameVersion.V1_8_9)).count(),
				"after the preset as many version buttons should show 1.8.9 as features offer it"));
		parkCursor(context);
		context.takeScreenshot("version-config-preset-1.8.9");
		clickWidget(context, widget -> isPreset(widget, GameVersion.V1_7_10));
		context.waitForScreen(VersionConfigScreen.class);
		context.waitTicks(2);
		check(config.choices().equals(Choices.preset(GameVersion.V1_7_10)),
				"the 1.7.10 preset should set every feature to how 1.7.10 behaved, was " + config.choices());
		clickWidget(context, widget -> isPreset(widget, GameVersion.CURRENT));
		context.waitForScreen(VersionConfigScreen.class);
		// The option list positions its widgets while rendering, so let the new screen render before the next click.
		context.waitTicks(2);
		check(Features.ALL.stream().allMatch(feature -> config.choices().get(feature) == GameVersion.CURRENT),
				"the current preset should set every feature to the current release");

		context.runOnClient(client -> {
			config.setMultiplayerMode(MultiplayerMode.WHITELIST);
			config.setServers(List.of("mc.example.com", "192.168.1.5"));
		});
		for (String language : List.of("en_us", "zh_cn")) {
			setLanguage(context, language);
			screenshotAllOptions(context, language);
			checkTooltips(context, widget -> true);
		}
		setLanguage(context, "en_us");
		context.runOnClient(client -> {
			config.setMultiplayerMode(SceneRules.DEFAULTS.multiplayerMode());
			config.setServers(SceneRules.DEFAULTS.servers());
		});
		context.setScreen(() -> null);
	}

	/** A click on a feature's "follow server" checkbox, on the same row as its version button, changes and saves it. */
	private static void checkFollowServer(final ClientGameTestContext context, final VersionConfig config) {
		Feature feature = Features.ALL.stream().filter(candidate -> candidate.kind().isSuggested()).findFirst().orElseThrow();
		context.runOnClient(client -> optionsList(client).setScrollAmount(FOLLOW_SERVER_SCROLL));
		context.waitTicks(2);
		context.runOnClient(client -> {
			AbstractWidget version = widgets(client).stream().filter(widget -> hasKey(widget, feature.nameKey())).findFirst()
					.orElseThrow();
			AbstractWidget checkbox = widgets(client).stream().filter(VersionConfigScreenGameTest::isFollowServer).findFirst()
					.orElseThrow();
			check(checkbox.getX() > version.getRight() && checkbox.getY() < version.getBottom()
							&& checkbox.getBottom() > version.getY(),
					"the checkbox should be on the right of the version button, but they are at " + checkbox.getRectangle()
							+ " and " + version.getRectangle());
		});
		for (boolean follow : new boolean[] {false, true}) {
			clickWidget(context, VersionConfigScreenGameTest::isFollowServer);
			boolean shown = context.computeOnClient(client -> widgets(client).stream()
					.filter(VersionConfigScreenGameTest::isFollowServer).map(widget -> ((Checkbox) widget).selected()).findFirst()
					.orElseThrow());
			check(shown == follow && config.followsServer(feature) == follow
							&& VersionConfig.load(VersionConfig.defaultPath()).followsServer(feature) == follow,
					"a click should turn following the server " + (follow ? "on" : "off") + " for " + feature.id()
							+ " and save it");
		}
		parkCursor(context);
		context.setScreen(() -> new VersionConfigScreen(null));
		context.waitTicks(2);
	}

	/**
	 * The checkbox that adds swings on clicks is on the same row as Swing While Using Items, can only be changed while
	 * that is on 1.7.10, and a click changes and saves it.
	 */
	private static void checkSwingOnClicks(final ClientGameTestContext context, final VersionConfig config) {
		Feature feature = Features.SWING_WHILE_USING;
		Predicate<AbstractWidget> isVersion = widget -> hasKey(widget, feature.nameKey());
		for (int step = 0; step < MAX_SCROLL_STEPS * 5 && !context.computeOnClient(client -> inView(client, first(client, isVersion))); step++) {
			context.runOnClient(client -> optionsList(client).setScrollAmount(optionsList(client).scrollAmount() + SCROLL_STEP * 2));
			context.waitTicks(1);
		}
		context.waitTicks(2);
		context.runOnClient(client -> {
			AbstractWidget version = first(client, isVersion);
			AbstractWidget checkbox = first(client, VersionConfigScreenGameTest::isSwingOnClicks);
			check(checkbox.getX() > version.getRight() && checkbox.getY() < version.getBottom()
							&& checkbox.getBottom() > version.getY(),
					"the checkbox should be on the right of " + feature.id() + ", but they are at " + checkbox.getRectangle()
							+ " and " + version.getRectangle());
		});
		clickWidget(context, VersionConfigScreenGameTest::isSwingOnClicks);
		check(!config.swingOnClicks(), "swings on clicks should not be changed while " + feature.id() + " is on the current "
				+ "release");
		clickWidget(context, isVersion);
		check(config.choices().get(feature) == GameVersion.V1_7_10
						&& context.computeOnClient(client -> first(client, VersionConfigScreenGameTest::isSwingOnClicks).active),
				"swings on clicks should be editable with 1.7.10's " + feature.id());
		parkCursor(context);
		context.takeScreenshot("version-config-swing-on-clicks");
		for (boolean swing : new boolean[] {true, false}) {
			clickWidget(context, VersionConfigScreenGameTest::isSwingOnClicks);
			check(config.swingOnClicks() == swing && VersionConfig.load(VersionConfig.defaultPath()).swingOnClicks() == swing,
					"a click should turn swings on clicks " + (swing ? "on" : "off") + " and save them");
		}
		clickWidget(context, isVersion);
		check(config.choices().get(feature) == GameVersion.CURRENT
						&& !context.computeOnClient(client -> first(client, VersionConfigScreenGameTest::isSwingOnClicks).active),
				"swings on clicks should be greyed out again with the current " + feature.id());
		parkCursor(context);
		context.setScreen(() -> new VersionConfigScreen(null));
		context.waitTicks(2);
	}

	/**
	 * In OneConfig mode, the screen shows OneConfig's settings greyed out without the scene rules and links to
	 * OneConfig's page, and the mode button's tooltip has the multiplayer warning and fits the window in both languages.
	 * The other tooltips are those of custom mode, which are checked there. Leaves custom mode chosen.
	 */
	private static void checkOneConfigMode(final ClientGameTestContext context, final VersionConfig config) {
		clickWidget(context, VersionConfigScreenGameTest::isModeButton);
		context.waitForScreen(VersionConfigScreen.class);
		context.waitTicks(2);
		check(config.storedMode() == ConfigMode.ONECONFIG, "the mode button should switch to OneConfig, was "
				+ config.storedMode());
		VersionValues applied = context.computeOnClient(client -> VersionValues.copyOf(config.effective()));
		check(applied.equals(VersionValues.ONECONFIG_DEFAULTS),
				"OneConfig mode should apply OneConfig's settings, which have no scene rules, was " + applied);
		checkSettingWidgets(context, ConfigMode.ONECONFIG);
		parkCursor(context);
		context.takeScreenshot("version-config-oneconfig");
		for (String language : List.of("zh_cn", "en_us")) {
			setLanguage(context, language);
			context.setScreen(() -> new VersionConfigScreen(null));
			context.waitTicks(2);
			context.runOnClient(client -> {
				AbstractWidget mode = widgets(client).stream().filter(VersionConfigScreenGameTest::isModeButton).findFirst()
						.orElseThrow();
				String tooltip = tooltipText(client, mode);
				check(tooltip.contains(withoutSpaces(I18n.get(SettingKeys.MULTIPLAYER_WARNING))),
						"the tooltip of OneConfig mode should have the multiplayer warning in " + language + ", was " + tooltip);
			});
			checkTooltips(context, VersionConfigScreenGameTest::isModeButton);
		}
		checkDropdowns(context);

		// Checking the tooltips scrolled the list, so start from its top again.
		context.setScreen(() -> new VersionConfigScreen(null));
		context.waitTicks(2);
		clickWidget(context, widget -> widget instanceof Button && hasKey(widget, SettingKeys.OPEN_ONECONFIG));
		context.waitFor(client -> OneConfigScreens.isOneConfigScreen(client.gui.screen()));
		context.waitTicks(20);
		context.takeScreenshot("version-oneconfig-page");
		Screen shown = context.computeOnClient(client -> client.gui.screen());
		LOGGER.info("Open in OneConfig shows {}", shown);
		context.setScreen(() -> null);

		context.runOnClient(client -> config.setMode(ConfigMode.CUSTOM));
		context.setScreen(() -> new VersionConfigScreen(null));
		context.waitTicks(2);
	}

	/**
	 * OneConfig's page offers each feature's versions by their names and stores them by their ids, in the same order, and
	 * keeps a feature's "follow server" checkbox right after its version, where it shares the row.
	 */
	private static void checkDropdowns(final ClientGameTestContext context) {
		context.runOnClient(client -> {
			for (Feature feature : Features.ALL) {
				String property = OneConfigBridge.versionProperty(feature);
				Object names = OneConfigScreens.metadata(property, "options");
				Object ids = OneConfigScreens.metadata(property, "optionValues");
				check(feature.versions().stream().map(GameVersion::displayName).toList().equals(names)
								&& feature.versions().stream().map(GameVersion::id).toList().equals(ids),
						"OneConfig should offer " + feature.versions() + " for " + feature.id() + ", but offers " + names
								+ ", stored as " + ids);
				if (feature.kind().isSuggested()) {
					String after = OneConfigScreens.sharesRowWith(property);
					check(OneConfigBridge.followServerProperty(feature).equals(after), feature.id() + " should share its row on "
							+ "OneConfig's page with its follow server checkbox, but shares it with " + after);
				}
			}
		});
	}

	/**
	 * Without OneConfig, a stored OneConfig mode is kept but applies custom mode, so the screen can be edited and its
	 * mode button shows the note that OneConfig is missing. Leaves custom mode chosen.
	 */
	private static void checkOneConfigMissing(final ClientGameTestContext context, final VersionConfig config) {
		context.runOnClient(client -> config.setMode(ConfigMode.ONECONFIG));
		context.setScreen(() -> new VersionConfigScreen(null));
		context.waitTicks(2);
		check(config.storedMode() == ConfigMode.ONECONFIG && config.effectiveMode() == ConfigMode.CUSTOM,
				"a stored OneConfig mode without OneConfig should apply custom mode");
		checkSettingWidgets(context, ConfigMode.CUSTOM);
		double[] mode = context.computeOnClient(client -> center(client, widgets(client).stream()
				.filter(VersionConfigScreenGameTest::isModeButton)
				.findFirst()
				.orElseThrow()));
		context.getInput().setCursorPos(mode[0], mode[1]);
		context.waitTicks(2);
		context.takeScreenshot("version-config-oneconfig-missing");
		parkCursor(context);
		context.runOnClient(client -> config.setMode(ConfigMode.CUSTOM));
		context.setScreen(() -> new VersionConfigScreen(null));
		context.waitTicks(2);
	}

	/**
	 * Every feature has a version button, every suggested one a follow server checkbox next to it, and the other
	 * settings are there, without the scene rules in OneConfig mode. All of them can only be edited in custom mode.
	 */
	private static void checkSettingWidgets(final ClientGameTestContext context, final ConfigMode mode) {
		boolean editable = mode == ConfigMode.CUSTOM;
		int otherSettings = mode == ConfigMode.ONECONFIG ? 1 : OTHER_SETTING_CYCLES;
		long suggested = Features.ALL.stream().filter(feature -> feature.kind().isSuggested()).count();
		context.runOnClient(client -> {
			List<AbstractWidget> all = widgets(client);
			List<AbstractWidget> versions = all.stream()
					.filter(widget -> widget instanceof CycleButton<?> cycle && cycle.getValue() instanceof GameVersion)
					.toList();
			List<AbstractWidget> follow = all.stream().filter(VersionConfigScreenGameTest::isFollowServer).toList();
			List<AbstractWidget> others = all.stream()
					.filter(widget -> widget instanceof CycleButton<?> cycle
							&& (cycle.getValue() instanceof Boolean || cycle.getValue() instanceof MultiplayerMode))
					.toList();
			check(versions.size() == Features.ALL.size(), "expected a version button per feature, found " + versions.size());
			check(follow.size() == suggested, "expected " + suggested + " follow server checkboxes, found " + follow.size());
			List<AbstractWidget> swing = all.stream().filter(VersionConfigScreenGameTest::isSwingOnClicks).toList();
			check(swing.size() == 1 && !swing.getFirst().active, "one checkbox should add swings on clicks, greyed out while "
					+ "swings during uses are on the current release, found " + swing.size());
			check(others.size() == otherSettings, "expected " + otherSettings + " other settings in " + mode + " mode, found "
					+ others.size());
			boolean linksToOneConfig = all.stream().anyMatch(widget -> widget instanceof Button
					&& hasKey(widget, SettingKeys.OPEN_ONECONFIG));
			check(linksToOneConfig == (mode == ConfigMode.ONECONFIG),
					"only OneConfig mode should show the button that opens OneConfig, in " + mode + " mode");
			List<AbstractWidget> settings = new ArrayList<>(versions);
			settings.addAll(follow);
			settings.addAll(others);
			settings.addAll(all.stream().filter(widget -> widget instanceof Button
					&& (hasKey(widget, SettingKeys.PRESET) || hasKey(widget, SettingKeys.EDIT_SERVERS))).toList());
			check(settings.stream().allMatch(widget -> widget.active == editable),
					"settings should " + (editable ? "be editable" : "be greyed out"));
		});
	}

	/**
	 * Hovers every widget that has a tooltip and passes {@code filter}, top to bottom, and checks that vanilla draws the whole tooltip inside the
	 * window. The tests run in the smallest window the game allows (854 x 480), where a tall tooltip that does not fit
	 * below its widget is placed above it and can run off the top.
	 */
	private static void checkTooltips(final ClientGameTestContext context, final Predicate<AbstractWidget> filter) {
		context.setScreen(() -> new VersionConfigScreen(null));
		parkCursor(context);
		int count = context.computeOnClient(client -> tooltipWidgets(client).size());
		Set<String> checked = new HashSet<>();
		for (int index = 0; index < count; index++) {
			int current = index;
			if (!context.computeOnClient(client -> filter.test(tooltipWidgets(client).get(current)))) {
				continue;
			}
			// The follow server checkboxes share one tooltip and one column, so the first stands for all of them.
			if (!checked.add(context.computeOnClient(client -> {
				AbstractWidget widget = tooltipWidgets(client).get(current);
				return widget.getX() + "," + widget.getWidth() + "," + widget.getHeight() + "," + tooltipText(client, widget);
			}))) {
				continue;
			}
			for (int step = 0; step < MAX_SCROLL_STEPS && !context.computeOnClient(client -> inView(client, tooltipWidgets(client).get(current))); step++) {
				context.runOnClient(client -> optionsList(client).setScrollAmount(optionsList(client).scrollAmount() + SCROLL_STEP));
				context.waitTicks(2);
			}
			String name = context.computeOnClient(client -> tooltipWidgets(client).get(current).getMessage().getString());
			// Where vanilla puts a tooltip depends on where its widget is, so check it at several heights in the list.
			for (double height : HOVER_HEIGHTS) {
				context.runOnClient(client -> {
					AbstractSelectionList<?> list = optionsList(client);
					AbstractWidget widget = tooltipWidgets(client).get(current);
					double target = list.getY() + height * (list.getHeight() - widget.getHeight());
					list.setScrollAmount(list.scrollAmount() + widget.getY() - target);
				});
				context.waitTicks(2);
				if (!context.computeOnClient(client -> inView(client, tooltipWidgets(client).get(current)))) {
					continue;
				}
				double[] position = context.computeOnClient(client -> center(client, tooltipWidgets(client).get(current)));
				TooltipRecorder.clear();
				context.getInput().setCursorPos(position[0], position[1]);
				context.waitTicks(2);
				TooltipRecorder.Drawn drawn = TooltipRecorder.last();
				check(drawn != null, "hovering " + name + " should show its tooltip");
				check(drawn.fits(), "the tooltip of " + name + " does not fit the window at " + height + " of the list: " + drawn);
			}
		}
		parkCursor(context);
	}

	private static boolean isFollowServer(final AbstractWidget widget) {
		return widget instanceof Checkbox && hasKey(widget, SettingKeys.FOLLOW_SERVER);
	}

	private static boolean isSwingOnClicks(final AbstractWidget widget) {
		return widget instanceof Checkbox && hasKey(widget, SettingKeys.SWING_ON_CLICKS);
	}

	private static AbstractWidget first(final Minecraft client, final Predicate<AbstractWidget> matches) {
		return widgets(client).stream().filter(matches).findFirst().orElseThrow();
	}

	private static boolean isModeButton(final AbstractWidget widget) {
		return widget instanceof CycleButton<?> cycle && cycle.getValue() instanceof ConfigMode;
	}

	/** The text of a widget's tooltip without spaces, because wrapping it into lines drops some. */
	private static String tooltipText(final Minecraft client, final AbstractWidget widget) {
		StringBuilder text = new StringBuilder();
		Tooltip tooltip = Objects.requireNonNull(((AbstractWidgetAccessor) widget).versionTest$tooltip().get());
		tooltip.toCharSequence(client).forEach(line -> line.accept((index, style, codePoint) -> {
			text.appendCodePoint(codePoint);
			return true;
		}));
		return withoutSpaces(text.toString());
	}

	private static String withoutSpaces(final String text) {
		return text.replaceAll("\\s", "");
	}

	private static List<AbstractWidget> tooltipWidgets(final Minecraft client) {
		return widgets(client).stream()
				.filter(widget -> !(widget instanceof AbstractSelectionList<?>)
						&& ((AbstractWidgetAccessor) widget).versionTest$tooltip().get() != null)
				.toList();
	}

	private static boolean inView(final Minecraft client, final AbstractWidget widget) {
		AbstractSelectionList<?> list = optionsList(client);
		return widget.getY() >= list.getY() && widget.getBottom() <= list.getBottom();
	}

	/** The center of a widget, in the cursor coordinates the test input uses. */
	private static double[] center(final Minecraft client, final AbstractWidget widget) {
		Window window = client.getWindow();
		double scale = window.getScreenWidth() / (double) window.getGuiScaledWidth();
		return new double[] {(widget.getX() + widget.getWidth() / 2.0) * scale, (widget.getY() + widget.getHeight() / 2.0) * scale};
	}

	private static boolean isPreset(final AbstractWidget widget, final GameVersion version) {
		return widget instanceof Button && widget.getMessage().getContents() instanceof TranslatableContents contents
				&& contents.getKey().equals(SettingKeys.PRESET) && contents.getArgs().length == 1
				&& contents.getArgs()[0] instanceof net.minecraft.network.chat.Component label
				&& label.getString().equals(version.displayName());
	}

	/**
	 * Shows the whole screen from top to bottom, a few rows at a time, and the tooltip of the first version button.
	 */
	private static void screenshotAllOptions(final ClientGameTestContext context, final String language) {
		context.setScreen(() -> new VersionConfigScreen(null));
		parkCursor(context);
		double[] center = context.computeOnClient(client -> {
			Window window = client.getWindow();
			return new double[] {window.getScreenWidth() / 2.0, window.getScreenHeight() / 2.0};
		});
		double previous = -1;
		for (int part = 0; part < MAX_SCREENSHOT_PARTS; part++) {
			double scrolled = context.computeOnClient(client -> optionsList(client).scrollAmount());
			if (scrolled == previous) {
				break;
			}
			previous = scrolled;
			context.takeScreenshot("version-config-" + language + "-part-" + part);
			context.getInput().setCursorPos(center[0], center[1]);
			context.getInput().scroll(-SCROLL_PER_PART);
			parkCursor(context);
		}

		context.setScreen(() -> new VersionConfigScreen(null));
		context.waitTicks(2);
		// A list positions the widgets of a row only while it draws the row, so scroll until the button is drawn in view.
		for (int step = 0; step < MAX_SCROLL_STEPS && !context.computeOnClient(VersionConfigScreenGameTest::firstVersionButtonInView); step++) {
			context.runOnClient(client -> optionsList(client).setScrollAmount(optionsList(client).scrollAmount() + SCROLL_STEP));
			context.waitTicks(2);
		}
		double[] button = context.computeOnClient(client -> {
			AbstractWidget first = widgets(client).stream()
					.filter(widget -> widget instanceof CycleButton<?> cycle && cycle.getValue() instanceof GameVersion)
					.findFirst()
					.orElseThrow();
			Window window = client.getWindow();
			double scale = window.getScreenWidth() / (double) window.getGuiScaledWidth();
			return new double[] {(first.getX() + first.getWidth() / 2.0) * scale, (first.getY() + first.getHeight() / 2.0) * scale};
		});
		context.getInput().setCursorPos(button[0], button[1]);
		context.waitTicks(2);
		context.takeScreenshot("version-config-" + language + "-feature-tooltip");
		parkCursor(context);
		LOGGER.info("Screenshots of the configuration screen in {}", language.toLowerCase(Locale.ROOT));
	}

	private static boolean firstVersionButtonInView(final Minecraft client) {
		AbstractSelectionList<?> list = optionsList(client);
		return widgets(client).stream()
				.filter(widget -> widget instanceof CycleButton<?> cycle && cycle.getValue() instanceof GameVersion)
				.findFirst()
				.map(widget -> widget.getY() >= list.getY() && widget.getBottom() <= list.getBottom() - widget.getHeight() * 2)
				.orElse(false);
	}

	private static AbstractSelectionList<?> optionsList(final Minecraft client) {
		return widgets(client).stream()
				.filter(widget -> widget instanceof AbstractSelectionList<?>)
				.map(widget -> (AbstractSelectionList<?>) widget)
				.findFirst()
				.orElseThrow(() -> new AssertionError("the screen has no option list"));
	}

	private static void setLanguage(final ClientGameTestContext context, final String code) {
		CompletableFuture<Void> reload = context.computeOnClient(client -> {
			client.getLanguageManager().setSelected(code);
			client.options.languageCode = code;
			return client.reloadResourcePacks();
		});
		context.waitFor(client -> reload.isDone() && client.gui.overlay() == null);
	}

	/** Clicks the first widget of the open screen that matches, with the real mouse. */
	private static void clickWidget(final ClientGameTestContext context, final Predicate<AbstractWidget> matches) {
		double[] position = context.computeOnClient(client -> {
			AbstractWidget widget = widgets(client).stream()
					.filter(matches)
					.findFirst()
					.orElseThrow(() -> new AssertionError("widget to click not found"));
			Window window = client.getWindow();
			double scale = window.getScreenWidth() / (double) window.getGuiScaledWidth();
			return new double[] {(widget.getX() + widget.getWidth() / 2.0) * scale, (widget.getY() + widget.getHeight() / 2.0) * scale};
		});
		context.getInput().setCursorPos(position[0], position[1]);
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTick();
	}

	/** Moves the cursor into a corner, so that no tooltip covers the screenshot. */
	private static void parkCursor(final ClientGameTestContext context) {
		context.getInput().setCursorPos(0, 0);
		context.waitTicks(2);
	}

	/** Whether the widget's message, or its caption for a cycle button, is the translation of {@code key}. */
	private static boolean hasKey(final AbstractWidget widget, final String key) {
		if (widget.getMessage().getContents() instanceof TranslatableContents contents) {
			if (contents.getKey().equals(key)) {
				return true;
			}
			// A cycle button's message is "caption: value", built with options.generic_value.
			for (Object arg : contents.getArgs()) {
				if (arg instanceof net.minecraft.network.chat.Component component
						&& component.getContents() instanceof TranslatableContents caption && caption.getKey().equals(key)) {
					return true;
				}
			}
		}
		return false;
	}

	private static List<AbstractWidget> widgets(final Minecraft client) {
		Screen screen = Objects.requireNonNull(client.gui.screen(), "no screen is open");
		List<AbstractWidget> widgets = new ArrayList<>();
		collect(screen.children(), widgets);
		return widgets;
	}

	private static void collect(final List<? extends GuiEventListener> listeners, final List<AbstractWidget> widgets) {
		for (GuiEventListener listener : listeners) {
			if (listener instanceof AbstractWidget widget) {
				widgets.add(widget);
			}
			if (listener instanceof ContainerEventHandler container) {
				collect(container.children(), widgets);
			}
		}
	}
}
