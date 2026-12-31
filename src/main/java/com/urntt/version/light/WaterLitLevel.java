package com.urntt.version.light;

/** A level that knows how much light its water takes away right now. {@link Relighting} changes it when no light is being worked out. */
public interface WaterLitLevel {
	/** Whether light in water is worked out as in 1.8.9. */
	boolean version$hasOlderWater();

	void version$setOlderWater(boolean isOlder);
}
