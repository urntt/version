package com.urntt.version.mixin.light;

import com.urntt.version.feature.Features;
import com.urntt.version.light.WaterLight;
import com.urntt.version.light.WaterLitLevel;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** {@link Features#WATER_LIGHT}: each level keeps the version of its light, as the light engine may work on another thread. */
@Mixin(Level.class)
public abstract class LevelMixin implements WaterLitLevel {
	/** Not known until the light engine first asks. */
	@Unique
	private volatile @Nullable Boolean version$olderWater;

	@Override
	public boolean version$hasOlderWater() {
		Boolean isOlder = this.version$olderWater;
		if (isOlder == null) {
			isOlder = WaterLight.shouldBeOlder((Level) (Object) this);
			this.version$olderWater = isOlder;
		}
		return isOlder;
	}

	@Override
	public void version$setOlderWater(final boolean isOlder) {
		this.version$olderWater = isOlder;
	}
}
