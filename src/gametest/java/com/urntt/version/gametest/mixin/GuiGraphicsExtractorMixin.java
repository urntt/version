package com.urntt.version.gametest.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.urntt.version.gametest.TooltipRecorder;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import org.joml.Vector2ic;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Test only: records where vanilla places each tooltip it draws. */
@Mixin(GuiGraphicsExtractor.class)
public abstract class GuiGraphicsExtractorMixin {
	@WrapOperation(method = "tooltip", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipPositioner;positionTooltip(IIIIII)Lorg/joml/Vector2ic;"))
	private Vector2ic versionTest$recordTooltip(final ClientTooltipPositioner positioner, final int screenWidth,
			final int screenHeight, final int x, final int y, final int width, final int height,
			final Operation<Vector2ic> original) {
		Vector2ic position = original.call(positioner, screenWidth, screenHeight, x, y, width, height);
		TooltipRecorder.record(position.x(), position.y(), width, height, screenWidth, screenHeight);
		return position;
	}
}
