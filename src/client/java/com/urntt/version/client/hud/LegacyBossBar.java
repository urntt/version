package com.urntt.version.client.hud;

import com.urntt.version.feature.Features;
import java.util.Collection;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;

/**
 * {@link Features#BOSS_BARS}: 1.8.9's one bar ({@code BossBar}, {@code InGameHud.renderBossBar}). Servers did not tell of
 * bosses; the renderers of withers and dragons noted the one they drew. Bars that the server sends for something else, such
 * as a raid, have nothing like it in 1.8.9. They take the place when no boss does.
 */
public final class LegacyBossBar {
	private static final Identifier BACKGROUND = Identifier.withDefaultNamespace("boss_bar/pink_background");
	private static final Identifier PROGRESS = Identifier.withDefaultNamespace("boss_bar/pink_progress");
	private static final int LASTING_FRAMES = 100;
	private static final int WIDTH = 182;
	private static final int HEIGHT = 5;
	private static final int TOP = 12;
	private static final int NAME_TOP = 2;

	private static @Nullable Component name;
	private static float health;
	private static int frames;

	private LegacyBossBar() {
	}

	/** Remembers a boss that is drawn. */
	public static void note(final LivingEntity boss) {
		name = boss.getDisplayName();
		health = boss.getHealth() / boss.getMaxHealth();
		frames = LASTING_FRAMES;
	}

	public static void forget() {
		name = null;
		frames = 0;
	}

	/** Draws the bar of the boss that was drawn last, or else of the last of {@code events} that is not of a boss. */
	public static void draw(final GuiGraphicsExtractor graphics, final Font font, final Collection<? extends BossEvent> events) {
		if (name != null && frames > 0) {
			frames--;
			draw(graphics, font, name, health);
			return;
		}
		events.stream().filter(event -> !isOfBoss(event)).reduce((first, second) -> second)
				.ifPresent(event -> draw(graphics, font, event.getName(), event.getProgress()));
	}

	/** Whether {@code event} looks like those of a wither ({@code WitherBoss}) and the dragon ({@code EnderDragonFight}). */
	private static boolean isOfBoss(final BossEvent event) {
		return event.shouldDarkenScreen() || event.shouldPlayBossMusic() && event.shouldCreateWorldFog();
	}

	private static void draw(final GuiGraphicsExtractor graphics, final Font font, final Component text, final float progress) {
		graphics.nextStratum();
		int left = graphics.guiWidth() / 2 - WIDTH / 2;
		graphics.blitSprite(GuiPipeline.TEXTURED, BACKGROUND, left, TOP, WIDTH, HEIGHT);
		int filled = Math.min((int) (progress * (WIDTH + 1)), WIDTH);
		if (filled > 0) {
			graphics.blitSprite(GuiPipeline.TEXTURED, PROGRESS, WIDTH, HEIGHT, 0, 0, left, TOP, filled, HEIGHT);
		}
		graphics.text(font, text, graphics.guiWidth() / 2 - font.width(text) / 2, NAME_TOP, -1);
	}
}
