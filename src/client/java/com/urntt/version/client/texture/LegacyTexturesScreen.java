package com.urntt.version.client.texture;

import java.util.List;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.MultiLineTextWidget;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.layouts.FrameLayout;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/**
 * Asks whether the mod may download the textures of 1.8.9 that it lacks, and shows how far the download is. When all of
 * them are there, it gives way to the next screen. A player who has allowed downloads before only sees the download.
 */
public final class LegacyTexturesScreen extends Screen {
	private static final String PREFIX = "screen.version.legacy_textures.";
	public static final Component TITLE = Component.translatable(PREFIX + "title");
	public static final Component DOWNLOAD = Component.translatable(PREFIX + "download");
	public static final Component RETRY = Component.translatable(PREFIX + "retry");
	public static final Component DECLINE = Component.translatable(PREFIX + "decline");
	private static final int TEXT_WIDTH = 310;
	private static final int MARGIN = 25;
	private static final int SPACING = 8;
	private static final int BYTES_PER_KILOBYTE = 1024;

	private final @Nullable Screen next;
	private final LegacyFiles files;
	/** The running or failed download, or {@code null} while the player has not started one. */
	private @Nullable Download download;
	private LinearLayout layout = LinearLayout.vertical();

	/** @param next the screen to show afterwards, or {@code null} for the game */
	public LegacyTexturesScreen(final @Nullable Screen next, final LegacyFiles files) {
		super(TITLE);
		this.next = next;
		this.files = files;
		files.setAsked();
	}

	/** Starts the download at once, for a player who has allowed downloads before. */
	LegacyTexturesScreen startIfAllowed() {
		if (this.files.isAllowed()) {
			this.download = this.files.startDownload();
		}
		return this;
	}

	@Override
	protected void init() {
		this.layout = LinearLayout.vertical().spacing(SPACING);
		this.layout.defaultCellSetting().alignHorizontallyCenter();
		this.layout.addChild(new StringWidget(this.title, this.font));
		this.layout.addChild(new MultiLineTextWidget(this.text(), this.font).setMaxWidth(Math.min(TEXT_WIDTH, this.width - 2 * MARGIN))
				.setCentered(true));
		LinearLayout buttons = this.layout.addChild(LinearLayout.horizontal().spacing(SPACING));
		buttons.defaultCellSetting().paddingTop(SPACING);
		if (this.isDownloading()) {
			buttons.addChild(Button.builder(CommonComponents.GUI_CANCEL, button -> this.onClose()).build());
		} else if (this.files.missing().isEmpty()) {
			buttons.addChild(Button.builder(CommonComponents.GUI_DONE, button -> this.onClose()).build());
		} else {
			buttons.addChild(Button.builder(this.download == null ? DOWNLOAD : RETRY, button -> this.allow()).build());
			buttons.addChild(Button.builder(DECLINE, button -> this.decline()).build());
		}
		this.layout.visitWidgets(this::addRenderableWidget);
		this.repositionElements();
	}

	@Override
	protected void repositionElements() {
		this.layout.arrangeElements();
		FrameLayout.centerInRectangle(this.layout, this.getRectangle());
	}

	private boolean isDownloading() {
		return this.download != null && !this.download.isOver();
	}

	private Component text() {
		List<LegacyFile> missing = this.files.missing();
		if (this.isDownloading()) {
			return Component.translatable(PREFIX + "progress", this.download.done(), this.download.total());
		}
		if (missing.isEmpty()) {
			return Component.translatable(PREFIX + "complete", this.files.total());
		}
		int kilobytes = missing.stream().mapToInt(LegacyFile::compressed).sum() / BYTES_PER_KILOBYTE;
		Component question = CommonComponents.joinLines(
				Component.translatable(PREFIX + "question", missing.size(), kilobytes),
				CommonComponents.EMPTY,
				Component.translatable(PREFIX + "otherwise"));
		if (this.download == null || this.download.error() == null) {
			return question;
		}
		return CommonComponents.joinLines(Component.translatable(PREFIX + "failed", String.valueOf(this.download.error().getMessage())),
				CommonComponents.EMPTY, question);
	}

	@Override
	public Component getNarrationMessage() {
		return CommonComponents.joinForNarration(super.getNarrationMessage(), this.text());
	}

	@Override
	public void tick() {
		if (this.download == null) {
			return;
		}
		if (this.files.missing().isEmpty()) {
			this.minecraft.gui.setScreen(this.next);
		} else {
			// Shows how far it is, or the question again after a failure.
			this.rebuildWidgets();
		}
	}

	private void allow() {
		this.files.allow(true);
		this.download = this.files.startDownload();
		this.rebuildWidgets();
	}

	private void decline() {
		this.files.allow(false);
		this.minecraft.gui.setScreen(this.next);
	}

	/** Leaves the question open; a download goes on with the rest of the files the next time. */
	@Override
	public void onClose() {
		if (this.download != null) {
			this.download.cancel();
		}
		this.minecraft.gui.setScreen(this.next);
	}
}
