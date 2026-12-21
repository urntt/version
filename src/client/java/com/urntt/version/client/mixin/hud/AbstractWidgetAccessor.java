package com.urntt.version.client.mixin.hud;

import net.minecraft.client.gui.components.AbstractWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Hides a widget without what its {@code setVisible} does besides, for {@code AbstractRecipeBookScreenMixin}. */
@Mixin(AbstractWidget.class)
public interface AbstractWidgetAccessor {
	@Accessor("visible")
	void version$setVisible(boolean visible);
}
