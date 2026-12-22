package com.urntt.version.client.mixin.animation;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.FishingHookRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/**
 * {@link Features#ROD_LINE}: where a fishing line starts ({@code FishingBobberRenderer.render} in both older versions).
 * In first person they took a fixed point next to the eyes, turned it with the head, and swung it with the arm. Vanilla
 * takes a point of the near plane and scales it with the field of view, so that it stays at the rod's tip. In third
 * person only 1.7.10 differs. Neither older version had left-handed players; theirs is mirrored here.
 */
@Mixin(FishingHookRenderer.class)
public abstract class FishingHookRendererMixin {
	@Unique
	private static final Vec3 FIRST_PERSON_1_7_10 = new Vec3(-0.5, 0.03, 0.8);
	@Unique
	private static final Vec3 FIRST_PERSON_1_8_9 = new Vec3(-0.36, 0.03, 0.35);
	/** 1.7.10's start in third person, in blocks to the side, below the eyes, and ahead. */
	@Unique
	private static final Vec3 THIRD_PERSON_1_7_10 = new Vec3(-0.35, -0.45, 0.85);

	@WrapMethod(method = "getPlayerHandPos")
	private Vec3 version$legacyStart(final Player owner, final float swing, final float partialTicks,
			final Operation<Vec3> original) {
		GameVersion version = VersionRules.client(Features.ROD_LINE);
		Minecraft minecraft = Minecraft.getInstance();
		boolean firstPerson = owner == minecraft.player && minecraft.options.getCameraType().isFirstPerson();
		if (version == GameVersion.CURRENT || version == GameVersion.V1_8_9 && !firstPerson) {
			return original.call(owner, swing, partialTicks);
		}
		float side = FishingHookRenderer.getHoldingArm(owner) == HumanoidArm.RIGHT ? 1.0F : -1.0F;
		Vec3 start;
		if (firstPerson) {
			start = (version == GameVersion.V1_7_10 ? FIRST_PERSON_1_7_10 : FIRST_PERSON_1_8_9).multiply(side, 1.0, 1.0)
					.xRot(-owner.getViewXRot(partialTicks) * Mth.DEG_TO_RAD).yRot(-owner.getViewYRot(partialTicks) * Mth.DEG_TO_RAD)
					.yRot(swing * 0.5F).xRot(-swing * 0.7F);
		} else {
			float bodyRotation = Mth.lerp(partialTicks, owner.yBodyRotO, owner.yBodyRot);
			start = THIRD_PERSON_1_7_10.multiply(side, 1.0, 1.0).yRot(-bodyRotation * Mth.DEG_TO_RAD).scale(owner.getScale());
		}
		return owner.getEyePosition(partialTicks).add(start);
	}
}
