package com.urntt.version.feature;

import java.util.List;
import java.util.Optional;

/**
 * Every feature the mod offers. This list is the single source of the features: the settings, the screen, the
 * network sync, the command, and the tests all read it. {@code docs/behavior.md} records how each one behaves in each
 * version and where that behavior lives in the game's code.
 */
public final class Features {
	/**
	 * When a small velocity counts as zero: each axis below 0.005 in 1.8.9, a horizontal speed below 0.003 now. It sets
	 * the highest jump (1.24919 blocks in 1.8.9, 1.25220 now) and how far the player slides after letting go.
	 */
	public static final Feature VELOCITY_CUTOFF = Feature.of("velocity_cutoff", Category.MOVEMENT, Kind.CLIENT_FEEL);

	/**
	 * The order in which a player's movement is resolved against blocks: always Y, X, Z in 1.8.9; Y and then the larger
	 * horizontal axis first now. It decides where a player ends up after moving diagonally into a corner.
	 */
	public static final Feature COLLISION_ORDER = Feature.of("collision_order", Category.MOVEMENT, Kind.CLIENT_FEEL);

	/**
	 * How a player steps up: 1.8.9 raised the whole box from where it was before the move by the step height, which
	 * lets a player who lands next to a full block step onto it; now the tops of nearby blocks are tried from the
	 * position after the vertical collision. 1.7.10 raised the box too, but only by 0.5 blocks instead of 0.6.
	 */
	public static final Feature STEP_UP = Feature.ofAll("step_up", Category.MOVEMENT, Kind.CLIENT_FEEL);

	/**
	 * How sneaking keeps a player on an edge: 1.8.9 only checked on the ground, with the whole box lowered by one block;
	 * now a thin layer below the feet is checked down to the step height, also just after leaving the ground.
	 */
	public static final Feature SNEAK_EDGE = Feature.of("sneak_edge", Category.MOVEMENT, Kind.CLIENT_FEEL);

	/**
	 * The block whose friction slows a player on the ground: in 1.8.9 the one under the player's center, now the one
	 * that actually supports the player's box.
	 */
	public static final Feature MOVEMENT_BLOCK = Feature.of("movement_block", Category.MOVEMENT, Kind.CLIENT_FEEL);

	/** Whether holding jump climbs a ladder: only pressing into it climbed in 1.8.9; now jumping does too. */
	public static final Feature LADDER_JUMP = Feature.of("ladder_jump", Category.MOVEMENT, Kind.CLIENT_FEEL);

	/**
	 * How far the player moves before the client tells the server: 0.03 blocks in 1.8.9, 0.0002 now (or after 20 ticks
	 * in both).
	 */
	public static final Feature POSITION_PACKETS = Feature.of("position_packets", Category.MOVEMENT, Kind.CLIENT_FEEL);

	/**
	 * Whether brushing a wall stops sprinting: any horizontal collision did in 1.8.9; now only one that is not minor
	 * (since 1.18).
	 */
	public static final Feature SPRINT_WALLS = Feature.of("sprint_walls", Category.MOVEMENT, Kind.CLIENT_FEEL);

	/**
	 * Whether sneaking or using an item stops sprinting: both slowed the forward input below 0.8 in 1.8.9, which
	 * stopped it; now they only keep it from starting.
	 */
	public static final Feature SPRINT_SLOW_INPUT = Feature.of("sprint_slow_input", Category.MOVEMENT, Kind.CLIENT_FEEL);

	/**
	 * Whether blindness and shallow water stop sprinting: neither did in 1.8.9, where blindness only kept it from
	 * starting and water did not matter; now both stop it and keep it from starting.
	 */
	public static final Feature SPRINT_BLIND_WATER = Feature.of("sprint_blind_water", Category.MOVEMENT, Kind.CLIENT_FEEL);

	/**
	 * Starting to sprint by double-tapping forward: in 1.8.9 only on the ground, and only using an item cancelled a first
	 * tap; now also in the air, and walking backward or sneaking cancels it too. Letting go of a used item counts as a tap
	 * in 1.8.9 while forward is held; in 1.7.10, letting go of the sneak key does too.
	 */
	public static final Feature SPRINT_START = Feature.ofAll("sprint_start", Category.MOVEMENT, Kind.CLIENT_FEEL);

	/**
	 * How long a sprint lasts: 600 ticks in 1.8.9, after which only a held sprint key starts the next one; now there is no
	 * limit.
	 */
	public static final Feature SPRINT_LIMIT = Feature.of("sprint_limit", Category.MOVEMENT, Kind.CLIENT_FEEL);

	/**
	 * When sneaking slows the player: in 1.8.9 exactly while the sneak key was held, also while flying; now while the player
	 * crouches, which starts and ends a tick after the key, and never while flying.
	 */
	public static final Feature SNEAK_SLOWDOWN = Feature.of("sneak_slowdown", Category.MOVEMENT, Kind.CLIENT_FEEL);

	/**
	 * The eye height while sneaking: 1.54 in 1.8.9 (1.62 minus 0.08), 1.27 now. In 1.7.10 only the client lowered the eyes
	 * to 1.54; on the server they stayed at 1.62, so arrows started above the crosshair.
	 */
	public static final Feature SNEAK_EYE = Feature.ofAll("sneak_eye", Category.MOVEMENT, Kind.SERVER_RULE);

	/** The player's box while sneaking: 0.6 x 1.8 in 1.8.9, where sneaking did not change it, 0.6 x 1.5 now. */
	public static final Feature SNEAK_BOX = Feature.of("sneak_box", Category.MOVEMENT, Kind.SERVER_RULE);

	/**
	 * Whether players swim and crawl: 1.8.9 had neither, so a player sprinting under water or squeezed into a gap one
	 * block high keeps the standing pose.
	 */
	public static final Feature POSES = Feature.of("poses", Category.MOVEMENT, Kind.SERVER_RULE);

	/**
	 * How the camera follows the eye height, for example when sneaking: at once in 1.8.9, which placed the camera at the
	 * eye height itself; now it moves halfway there each tick. 1.7.10 lowered it within a tick, and raised it again over a
	 * few ticks.
	 */
	public static final Feature SNEAK_CAMERA = Feature.ofAll("sneak_camera", Category.CAMERA, Kind.DISPLAY);

	/**
	 * 1.8.9's view bobbing also tilted the camera up or down with the vertical speed while in the air; now it does not.
	 */
	public static final Feature BOB_PITCH = Feature.of("bob_pitch", Category.CAMERA, Kind.DISPLAY);

	/**
	 * Which way the camera tilts when the player is hurt: always the same way in 1.8.9, where the client never learned the
	 * direction of the hit; now it depends on where the hit came from.
	 */
	public static final Feature HURT_TILT = Feature.of("hurt_tilt", Category.CAMERA, Kind.DISPLAY);

	/**
	 * The direction the client picks the targeted block or entity in: in 1.8.9 the head's yaw, which only follows the
	 * camera once per tick, so a click right after turning still aims where the player looked before; now the camera's.
	 */
	public static final Feature TARGET_LAG = Feature.of("target_lag", Category.CAMERA, Kind.CLIENT_FEEL)
			.likeCurrentIn(GameVersion.V1_7_10);

	/**
	 * How the game reads the mouse while it is grabbed: in 1.8.9 (LWJGL 2 on Windows) from the cursor's position, moved
	 * back to the window's center every frame, so the system's pointer settings apply; now from the mouse's own movement
	 * (SDL3's relative mode).
	 */
	public static final Feature MOUSE_INPUT = Feature.of("mouse_input", Category.CAMERA, Kind.DISPLAY);

	/**
	 * Whether the system's pointer speed and acceleration apply to the mouse in relative mode: 1.8.9 had no raw input, so
	 * they did; now they do not. SDL only has such a scale on Windows and macOS.
	 */
	public static final Feature RAW_INPUT = Feature.of("raw_input", Category.CAMERA, Kind.DISPLAY);

	/** Whether a hit's damage depends on how long the attacker waited: not in 1.8.9, which had no attack cooldown. */
	public static final Feature ATTACK_COOLDOWN = Feature.of("attack_cooldown", Category.SERVER_RULES, Kind.SERVER_RULE);

	/** Whether sword hits also damage the mobs around the target: not in 1.8.9. */
	public static final Feature SWEEP = Feature.of("sweep", Category.SERVER_RULES, Kind.SERVER_RULE);

	/** Whether a sprinting player can land a critical hit: yes in 1.8.9, no now. */
	public static final Feature CRITS = Feature.of("crits", Category.SERVER_RULES, Kind.SERVER_RULE);

	/**
	 * How hits push their target: in 1.8.9 also upwards in the air, with knockback resistance as a chance to ignore it,
	 * and the extra knockback of sprinting and the Knockback enchantment added with a little lift on top.
	 * 1.7.10 did the same, but the server kept a hit player's new speed, so that the next hit added to it.
	 */
	public static final Feature KNOCKBACK = Feature.ofAll("knockback", Category.SERVER_RULES, Kind.SERVER_RULE);

	/** The exhaustion a hit costs the attacker: 0.3 in 1.8.9, 0.1 now. */
	public static final Feature ATTACK_EXHAUSTION = Feature.of("attack_exhaustion", Category.SERVER_RULES, Kind.SERVER_RULE);

	/**
	 * What jumping, swimming, walking, mining, damage, and the Hunger effect cost: a fraction of it since 1.11, and walking
	 * nothing.
	 */
	public static final Feature EXHAUSTION = Feature.of("exhaustion", Category.SERVER_RULES, Kind.SERVER_RULE);

	/**
	 * The damage of swords, axes, pickaxes and shovels: in 1.8.9, 4, 3, 2 and 1 plus the material's bonus (0 to 3), on top
	 * of the wielder's own.
	 */
	public static final Feature WEAPONS = Feature.of("weapons", Category.SERVER_RULES, Kind.SERVER_RULE);

	/** Sharpness's damage: 1.25 per level in 1.8.9, 1 + 0.5 per level above the first now. */
	public static final Feature SHARPNESS = Feature.of("sharpness", Category.SERVER_RULES, Kind.SERVER_RULE);

	/**
	 * Strength and Weakness: in 1.8.9, Strength multiplied the attack damage by 1 + 1.3 per level and Weakness took 0.5
	 * per level; now Strength adds 3 per level and Weakness takes 4.
	 */
	public static final Feature STRENGTH = Feature.of("strength", Category.SERVER_RULES, Kind.SERVER_RULE);

	/** How armor reduces damage: by 4 percent per point in 1.8.9, without toughness; now the share depends on the damage. */
	public static final Feature ARMOR = Feature.of("armor", Category.SERVER_RULES, Kind.SERVER_RULE);

	/** How the armor's protection enchantments add up: with a random part in 1.8.9, a fixed amount per level now. */
	public static final Feature PROTECTION = Feature.of("protection", Category.SERVER_RULES, Kind.SERVER_RULE);

	/**
	 * Natural regeneration: in 1.8.9, 1 health every 80 ticks from 18 food for 3 exhaustion, and no quick healing from
	 * saturation with full food; now the quick healing exists and the slow one costs 6.
	 */
	public static final Feature REGEN = Feature.of("regen", Category.SERVER_RULES, Kind.SERVER_RULE);

	/** The enchanted golden apple's effects: Regeneration V and Absorption I in 1.8.9, Regeneration II and Absorption IV now. */
	public static final Feature NOTCH_APPLE = Feature.of("notch_apple", Category.SERVER_RULES, Kind.SERVER_RULE);

	/**
	 * How long splash potions last and whom they reach: three quarters of the time in 1.8.9, by how far the feet are; now
	 * all of it, by how far the body is.
	 */
	public static final Feature SPLASH_POTIONS = Feature.of("splash_potions", Category.SERVER_RULES, Kind.SERVER_RULE);

	/** How long Poison II and the extended Poison and Regeneration last: shorter since 1.9. */
	public static final Feature POTION_TIMES = Feature.of("potion_times", Category.SERVER_RULES, Kind.SERVER_RULE);

	/** Whether a sword can block: in 1.8.9, using it held it up and halved the damage taken (plus a half), now it cannot. */
	public static final Feature SWORD_BLOCK = Feature.of("sword_block", Category.SERVER_RULES, Kind.SERVER_RULE);

	/** What a fishing bobber does to the mob it hits: in 1.8.9, 0 damage with knockback before hooking it; now it only hooks it. */
	public static final Feature ROD_HIT = Feature.of("rod_hit", Category.SERVER_RULES, Kind.SERVER_RULE);

	/** Whether a fishing bobber hooks dropped items: not in 1.8.9, where it flew through them. */
	public static final Feature HOOK_ITEMS = Feature.of("hook_items", Category.SERVER_RULES, Kind.SERVER_RULE);

	/**
	 * Where fishing rods catch treasure: in any water in 1.8.9, only with open water around the bobber since 1.16.
	 */
	public static final Feature OPEN_WATER = Feature.of("open_water", Category.SERVER_RULES, Kind.SERVER_RULE);

	/** Whether knockback resistance weakens the push of Punch: not in 1.8.9. */
	public static final Feature PUNCH_RESISTANCE = Feature.of("punch_resistance", Category.SERVER_RULES, Kind.SERVER_RULE);

	/** Whether what a player shoots or throws also has the player's own speed: not in 1.8.9, since 1.9 it does. */
	public static final Feature SHOOTER_MOTION = Feature.of("shooter_motion", Category.SERVER_RULES, Kind.SERVER_RULE);

	/**
	 * By how much arrows and thrown items miss: normally distributed in 1.8.9, so without a limit; within a fixed range
	 * since 1.19.
	 */
	public static final Feature PROJECTILE_SPREAD = Feature.of("projectile_spread", Category.SERVER_RULES, Kind.SERVER_RULE);

	/**
	 * How soon a player can throw another ender pearl: at once in 1.8.9; now after a second. In 1.8.9, creative players
	 * could not throw any.
	 */
	public static final Feature PEARL_COOLDOWN = Feature.of("pearl_cooldown", Category.SERVER_RULES, Kind.SERVER_RULE);

	/**
	 * How slime blocks throw back what lands on them: in 1.8.9 as fast as it fell, except for dropped items, which stayed;
	 * now by where in the tick it landed, items too.
	 */
	public static final Feature SLIME_BOUNCE = Feature.of("slime_bounce", Category.SERVER_RULES, Kind.SERVER_RULE);

	/** Whether beds throw players and mobs back up: not in 1.8.9; now they do, unless one sneaks. */
	public static final Feature BED_BOUNCE = Feature.of("bed_bounce", Category.SERVER_RULES, Kind.SERVER_RULE);

	/**
	 * Whether water only passed through during a tick takes away a player's fall: not in 1.8.9, where only being in water
	 * at the start of a tick did, so landing fast in shallow water still hurt; now it does.
	 */
	public static final Feature WATER_FALL = Feature.of("water_fall", Category.SERVER_RULES, Kind.SERVER_RULE);

	/**
	 * How fall damage is rounded: in 1.8.9 the fall distance less the safe 3 blocks was rounded up, so any fall past 3
	 * blocks hurt; now it is rounded down.
	 */
	public static final Feature FALL_DAMAGE = Feature.of("fall_damage", Category.SERVER_RULES, Kind.SERVER_RULE);

	/**
	 * How far one falls onto beds and hay: as onto any block in 1.8.9; now beds halve the fall, and hay takes 80 percent of
	 * the damage.
	 */
	public static final Feature SOFT_LANDING = Feature.of("soft_landing", Category.SERVER_RULES, Kind.SERVER_RULE);

	/**
	 * For how long nothing hurts a player who has just appeared: three seconds in 1.8.9, only while the world loads since
	 * 1.21.4.
	 */
	public static final Feature RESPAWN_PROTECTION = Feature.of("respawn_protection", Category.SERVER_RULES, Kind.SERVER_RULE);

	/** When a bed becomes the place to respawn: after sleeping in it in 1.8.9; now with a click at any time. */
	public static final Feature BED_SPAWN = Feature.of("bed_spawn", Category.SERVER_RULES, Kind.SERVER_RULE);

	/**
	 * Who turns farmland into dirt by falling on it: any mob or player in 1.8.9, none as small as a chicken since 1.9.
	 */
	public static final Feature TRAMPLING = Feature.of("trampling", Category.SERVER_RULES, Kind.SERVER_RULE);

	/** How much bigger an entity is than its box when the player aims at it: 0.1 on every side in 1.8.9, nothing now. */
	public static final Feature TARGET_MARGIN = Feature.of("target_margin", Category.COMBAT_FEEL, Kind.CLIENT_FEEL);

	/** How far a player in creative mode reaches entities: 6 blocks in 1.8.9, 5 now. */
	public static final Feature CREATIVE_REACH = Feature.of("creative_reach", Category.COMBAT_FEEL, Kind.CLIENT_FEEL);

	/** Whether the first-person hand dips after every swing: not in 1.8.9, which had no attack cooldown to show. */
	public static final Feature HAND_DIP = Feature.of("hand_dip", Category.COMBAT_FEEL, Kind.DISPLAY);

	/** How fast a player sinks in water: in 1.8.9, 0.02 per tick after the drag; now a sixteenth of the gravity, 0.005. */
	public static final Feature WATER_SINKING = Feature.of("water_sinking", Category.MOVEMENT, Kind.CLIENT_FEEL);

	/** Whether the sneak key pulls the player down in water: not in 1.8.9. */
	public static final Feature WATER_DESCEND = Feature.of("water_descend", Category.MOVEMENT, Kind.CLIENT_FEEL);

	/** The water's drag on a sprinting player: 0.8 as for walking in 1.8.9; now 0.9, so sprinting is faster in water. */
	public static final Feature WATER_SPRINT_DRAG = Feature.of("water_sprint_drag", Category.MOVEMENT, Kind.CLIENT_FEEL);

	/**
	 * How water currents push a player: in 1.8.9 always with the full 0.014 along the sum of the currents; now with
	 * their average, weaker where the water is shallow or the currents disagree.
	 */
	public static final Feature WATER_CURRENT = Feature.of("water_current", Category.MOVEMENT, Kind.CLIENT_FEEL);

	/** Whether ladders climb in water: not in 1.8.9, where climbing only happened out of water. */
	public static final Feature WATER_LADDER = Feature.of("water_ladder", Category.MOVEMENT, Kind.CLIENT_FEEL);

	/**
	 * Whether an open trapdoor above a ladder can be climbed like the ladder: not in 1.8.9, where players stopped below it.
	 */
	public static final Feature TRAPDOOR_LADDER = Feature.of("trapdoor_ladder", Category.MOVEMENT, Kind.CLIENT_FEEL);

	/**
	 * Which fluid blocks a player counts as being in. In 1.8.9, any water block that the box shrunk by 0.4 at the top and
	 * bottom touches, whatever the water's height, and any lava block that the box shrunk by 0.4 at the top and bottom
	 * and 0.1 at the sides touches; now any fluid that reaches above the bottom of the whole box. Both sides apply it:
	 * the server decides falling into water and burning in lava with it.
	 */
	public static final Feature FLUID_BOX = Feature.of("fluid_box", Category.MOVEMENT, Kind.CLIENT_FEEL);

	/** Jumping in a fluid: in 1.8.9 always swimming up; now a jump from the ground where the fluid is 0.4 blocks deep or less. */
	public static final Feature FLUID_JUMP = Feature.of("fluid_jump", Category.MOVEMENT, Kind.CLIENT_FEEL);

	/** The lift of 0.3 out of a fluid at a wall with room above: in 1.8.9 without jumping; now only while jumping or swimming. */
	public static final Feature FLUID_LEDGE = Feature.of("fluid_ledge", Category.MOVEMENT, Kind.CLIENT_FEEL);

	/** The drag in lava: 0.5 in every direction in 1.8.9; now 0.8 up and down where the lava is 0.4 blocks deep or less. */
	public static final Feature LAVA_MOVEMENT = Feature.of("lava_movement", Category.MOVEMENT, Kind.CLIENT_FEEL);

	/** Whether flowing lava pushes a player: not in 1.8.9. */
	public static final Feature LAVA_CURRENT = Feature.of("lava_current", Category.MOVEMENT, Kind.CLIENT_FEEL);

	/**
	 * How soul sand slows a player: in 1.8.9, every soul sand block the box touches multiplied the horizontal speed by
	 * 0.4, so walking on a seam slowed twice; now only the block the player stands on counts, once.
	 */
	public static final Feature SOUL_SAND = Feature.of("soul_sand", Category.MOVEMENT, Kind.CLIENT_FEEL);

	/**
	 * Which blocks a move touches: in 1.8.9 only the blocks the box is in after the tick's movement, so a fast move
	 * through a cobweb, a vine, or a ladder passes them by; now every block along the move. Both sides apply it: the
	 * server clears the fall distance and deals block damage with it.
	 */
	public static final Feature BLOCK_PATH = Feature.of("block_path", Category.MOVEMENT, Kind.CLIENT_FEEL);

	/** A ladder's thickness: 2/16 of a block in 1.8.9; now 3/16. */
	public static final Feature LADDER_SHAPE = Feature.of("ladder_shape", Category.BLOCKS, Kind.SERVER_RULE);

	/**
	 * A lily pad's shape: in 1.8.9 the whole block wide and 0.25/16 high, and boats passed through it; now 14/16 wide and
	 * 1.5/16 high.
	 */
	public static final Feature LILY_PAD_SHAPE = Feature.of("lily_pad_shape", Category.BLOCKS, Kind.SERVER_RULE);

	/** Farmland's collision: a whole block in 1.8.9, although it looks 15/16 high as now. */
	public static final Feature FARMLAND_SHAPE = Feature.of("farmland_shape", Category.BLOCKS, Kind.SERVER_RULE);

	/**
	 * The shape of glass panes and iron bars: in 1.8.9 a pane that connects to nothing was a cross the whole block wide, and
	 * a pane with one arm ended at the center; now a lone pane is a post, and every pane has one.
	 */
	public static final Feature PANE_SHAPE = Feature.of("pane_shape", Category.BLOCKS, Kind.SERVER_RULE);

	/** The eye on an end portal frame: 6/16 of a block wide in 1.8.9, and not part of the outline; now 8/16. */
	public static final Feature END_PORTAL_FRAME_SHAPE = Feature.of("end_portal_frame_shape", Category.BLOCKS,
			Kind.SERVER_RULE);

	/** A brewing stand's shape: in 1.8.9 its base was the whole block wide, and its outline only the base; now 14/16 wide. */
	public static final Feature BREWING_STAND_SHAPE = Feature.of("brewing_stand_shape", Category.BLOCKS, Kind.SERVER_RULE);

	/** A cauldron's shape: in 1.8.9 its floor was 5/16 high, without legs, and its outline the whole block; now 4/16. */
	public static final Feature CAULDRON_SHAPE = Feature.of("cauldron_shape", Category.BLOCKS, Kind.SERVER_RULE);

	/**
	 * A hopper's shape: in 1.8.9 a base 10/16 high and the whole block wide, and its outline the whole block; now a bowl
	 * with its floor at 11/16 on a narrow funnel.
	 */
	public static final Feature HOPPER_SHAPE = Feature.of("hopper_shape", Category.BLOCKS, Kind.SERVER_RULE);

	/** An anvil's shape: one box 12/16 wide in 1.8.9; now a base, a waist, and a top 10/16 wide. */
	public static final Feature ANVIL_SHAPE = Feature.of("anvil_shape", Category.BLOCKS, Kind.SERVER_RULE);

	/**
	 * How much Mining Fatigue slows breaking: by 0.3 to the power of its level now; in 1.8.9 the levels III and IV took
	 * 0.0027 and 0.00081, ten times as slow. In 1.7.10 each level took away 0.2 of the speed, all of it from level V on.
	 */
	public static final Feature MINING_FATIGUE = Feature.ofAll("mining_fatigue", Category.BLOCKS, Kind.SERVER_RULE);

	/**
	 * Where the server learns a block was clicked when the player uses an item on it: in 1.8.9 in sixteenths of a block,
	 * rounded down, which decides for example which half of a block a slab goes to; now exactly.
	 */
	public static final Feature CLICK_PRECISION = Feature.of("click_precision", Category.BLOCKS, Kind.CLIENT_FEEL);

	/** The sounds of attacking: none in 1.8.9; now strong, weak, sweeping, critical, knockback, and no damage. */
	public static final Feature ATTACK_SOUNDS = Feature.of("attack_sounds", Category.BLOCKS, Kind.DISPLAY);

	/** The sound of putting on armor: none in 1.8.9; now one for each material. */
	public static final Feature ARMOR_SOUNDS = Feature.of("armor_sounds", Category.BLOCKS, Kind.DISPLAY);

	/**
	 * The cinematic camera's smoothing: in 1.8.9, once per tick, with the turn spread over the tick's frames, so the
	 * mouse only moves the view from the next tick; now every frame, by the frame's time.
	 */
	public static final Feature CINEMATIC_CAMERA = Feature.of("cinematic_camera", Category.CAMERA, Kind.DISPLAY);

	/** When view bobbing follows the speed: in 1.8.9 after the tick's movement; now before it, one tick later. */
	public static final Feature BOB_TIMING = Feature.of("bob_timing", Category.CAMERA, Kind.DISPLAY);

	/** How much the water in front of the camera hides while the player's eyes are under water: half in 1.8.9; now a tenth. */
	public static final Feature WATER_OVERLAY = Feature.of("water_overlay", Category.CAMERA, Kind.DISPLAY);

	/**
	 * How far the player sees under water: a few blocks in 1.8.9, more with Respiration and Water Breathing; now 24 blocks
	 * at first and up to 96 as the eyes get used to it. In 1.7.10, Water Breathing helped less than in 1.8.9.
	 */
	public static final Feature WATER_FOG = Feature.ofAll("water_fog", Category.CAMERA, Kind.DISPLAY);

	/**
	 * The fog that hides where the world ends: over the last quarter of the view distance in 1.8.9, over the last tenth of
	 * it now, with a little haze before.
	 */
	public static final Feature DISTANCE_FOG = Feature.of("distance_fog", Category.CAMERA, Kind.DISPLAY);

	/**
	 * Whether rain makes the air foggy: not in 1.8.9; now a little over all of the view, as long as the player sees the sky.
	 */
	public static final Feature RAIN_FOG = Feature.of("rain_fog", Category.CAMERA, Kind.DISPLAY);

	/**
	 * The fog of the Nether and the End: from the camera to at most 96 blocks away in 1.8.9; now from 10 to 96 blocks in the
	 * Nether, and none in the End unless its dragon lives.
	 */
	public static final Feature NETHER_FOG = Feature.of("nether_fog", Category.CAMERA, Kind.DISPLAY);

	/**
	 * How far the player sees in lava: about a block in 1.8.9, whatever protects them; now 1 block, 5 with Fire Resistance,
	 * and far for spectators.
	 */
	public static final Feature LAVA_FOG = Feature.of("lava_fog", Category.CAMERA, Kind.DISPLAY);

	/**
	 * Whether the light around the player darkens the fog: in 1.8.9 it does, the more the shorter the view distance; less in
	 * 1.7.10, and not at all now.
	 */
	public static final Feature DARK_FOG = Feature.ofAll("dark_fog", Category.CAMERA, Kind.DISPLAY);

	/**
	 * Whether fog closes in on players near the bottom of the world where no light comes from the sky: in 1.7.10 it did,
	 * except in creative mode and superflat worlds; not since 1.8.
	 */
	public static final Feature VOID_FOG = Feature.of("void_fog", Category.CAMERA, Kind.DISPLAY, GameVersion.V1_7_10);

	/** Whether gray specks float in the lowest seven blocks of the world: in 1.7.10 they did; not since 1.8. */
	public static final Feature VOID_PARTICLES = Feature.of("void_particles", Category.CAMERA, Kind.DISPLAY, GameVersion.V1_7_10);

	/**
	 * The colors of light: yellowish light of blocks and gray nights in 1.8.9; now warmer light of blocks, and nights that
	 * are darker and bluer.
	 */
	public static final Feature LIGHTMAP = Feature.of("lightmap", Category.CAMERA, Kind.DISPLAY);

	/** How high the clouds are: 128 blocks in 1.8.9, 192 since 1.17. */
	public static final Feature CLOUD_HEIGHT = Feature.of("cloud_height", Category.CAMERA, Kind.DISPLAY);

	/**
	 * What the sky is like below the horizon: a dark blue plane, and black for those below sea level, in 1.8.9; now the
	 * color of the fog, which also hides the sun and the stars there.
	 */
	public static final Feature SKY_BELOW = Feature.of("sky_below", Category.CAMERA, Kind.DISPLAY);

	/**
	 * How items sit in the hand in first person: as now in 1.8.9, except fishing rods and the like, which 1.8.9 held
	 * like other items, 0.1 blocks higher, and trapdoors and daylight detectors, 0.0125 blocks lower. 1.7.10 held flat
	 * items at a slightly different place, size, and angle, a sword's handle 0.15 blocks away, turned blocks by 90
	 * degrees, so that furnaces, pumpkins, and chests showed their backs, and stretched a drawn bow another way.
	 */
	public static final Feature FIRST_PERSON_ITEMS = Feature.ofAll("first_person_items", Category.ANIMATIONS, Kind.DISPLAY);

	/**
	 * How items sit in the hand in third person: in 1.8.9 flat items faced the other way, bows were larger, and fishing
	 * rods, fences, fence gates, buttons, anvils, carpets, and blaze rods sat differently; slim arms held items half a
	 * pixel further out. In 1.7.10 every item sat differently, for example swords up to 0.3 blocks away, and a fishing rod
	 * that was cast looked like a stick. An arm that blocks with a sword did not follow the head in either version, and
	 * 1.7.10 turned the sword instead of the arm.
	 */
	public static final Feature THIRD_PERSON_ITEMS = Feature.ofAll("third_person_items", Category.ANIMATIONS, Kind.DISPLAY);

	/**
	 * Where a sneaking player's item sits in third person: in 1.8.9 it did not move down with the arm but 0.2 blocks
	 * along it, about half a pixel from the hand; now it stays in the hand.
	 */
	public static final Feature SNEAK_HELD_ITEM = Feature.of("sneak_held_item", Category.ANIMATIONS, Kind.DISPLAY)
			.likeCurrentIn(GameVersion.V1_7_10);

	/**
	 * How low sneaking players are drawn: now 2/16 of a block lower; 1.8.9 did not lower the player's own body, in third
	 * person and in the inventory. 1.7.10 did neither, and bent the body over without lowering it, 3/16 higher.
	 */
	public static final Feature OWN_SNEAK_OFFSET = Feature.ofAll("own_sneak_offset", Category.ANIMATIONS, Kind.DISPLAY);

	/**
	 * When the first-person hand dips as an item is used: in 1.8.9 only when the use changed the item or its count, so not
	 * for blocking, eating, drawing a bow, or casting a rod; now at every use.
	 */
	public static final Feature USE_DIP = Feature.of("use_dip", Category.ANIMATIONS, Kind.DISPLAY);

	/**
	 * Whether the arm swings when the player uses an item in the air or interacts with an entity: in 1.8.9 only when
	 * casting a fishing rod or lighting a creeper, besides clicks on blocks; now for most uses.
	 */
	public static final Feature USE_SWING = Feature.of("use_swing", Category.ANIMATIONS, Kind.DISPLAY);

	/** Whether the arm swings when the player drops an item: not in 1.8.9; now it does. */
	public static final Feature DROP_SWING = Feature.of("drop_swing", Category.ANIMATIONS, Kind.DISPLAY);

	/**
	 * Whether the first-person hand goes down and up again when the item in it changes but stays the same kind: in 1.7.10
	 * not for a different count, name, or enchantment, for example after picking up more of a block; since 1.8 it does.
	 */
	public static final Feature HELD_COUNT = Feature.of("held_count", Category.ANIMATIONS, Kind.DISPLAY, GameVersion.V1_7_10);

	/**
	 * Where a fishing line starts: in first person, 1.7.10 and 1.8.9 used a fixed point near the eyes that turned with the
	 * head, 0.8 and 0.35 blocks ahead; now it follows the rod on the screen, at any field of view. In third person,
	 * 1.7.10's started 0.05 blocks further ahead and did not move down with a sneaking player.
	 */
	public static final Feature ROD_LINE = Feature.ofAll("rod_line", Category.ANIMATIONS, Kind.DISPLAY);

	/** How red hurt and dying mobs and players turn: 40% in 1.7.10; 30% since 1.8. */
	public static final Feature HURT_TINT = Feature.of("hurt_tint", Category.ANIMATIONS, Kind.DISPLAY, GameVersion.V1_7_10);

	/**
	 * The shimmer of enchanted items and armor: upright stripes in two layers that move against each other in 1.8.9, which
	 * 1.7.10 drew twice as wide and dimmer on held items, and brighter in screens; now one slow pattern of crossed stripes.
	 */
	public static final Feature GLINT = Feature.ofAll("glint", Category.ANIMATIONS, Kind.DISPLAY);

	/**
	 * Whether potions glint as if they were enchanted: those with an effect did until 1.19.3; now only enchanted items do.
	 */
	public static final Feature POTION_GLINT = Feature.of("potion_glint", Category.ANIMATIONS, Kind.DISPLAY);

	/** The colors of potions and of the particles around whoever has an effect: 12 of them changed in 1.19.4. */
	public static final Feature POTION_COLORS = Feature.of("potion_colors", Category.ANIMATIONS, Kind.DISPLAY);

	/**
	 * The particles around someone with several effects: all in the mix of their colors in 1.8.9, each in one of them now.
	 */
	public static final Feature EFFECT_PARTICLES = Feature.of("effect_particles", Category.ANIMATIONS, Kind.DISPLAY);

	/** The textures of blocks and items, which were drawn anew for 1.14. */
	public static final Feature BLOCK_ITEM_TEXTURES = Feature.of("block_item_textures", Category.ANIMATIONS, Kind.DISPLAY);

	/**
	 * The textures of mobs, arrows, and players without a skin of their own, which were drawn anew for 1.14 and later.
	 */
	public static final Feature MOB_TEXTURES = Feature.of("mob_textures", Category.ANIMATIONS, Kind.DISPLAY);

	/**
	 * Whether a player can mine and use an item at the same time: in 1.7.10 holding attack kept breaking a block during an
	 * item's use, swinging the arm, and an item could be used while a block was being broken, so blocking with a sword
	 * and mining went together; 1.8 stopped both, as now.
	 */
	public static final Feature MINING_WHILE_USING = Feature.of("mining_while_using", Category.BLOCKS, Kind.CLIENT_FEEL,
			GameVersion.V1_7_10);

	/**
	 * Whether the first-person swing shows while the player blocks, eats, drinks, or draws a bow: in 1.7.10 the item
	 * turned with the swing in its pose, the look of block-hitting; 1.8 kept the pose still, as now.
	 */
	public static final Feature SWING_WHILE_USING = Feature.of("swing_while_using", Category.ANIMATIONS, Kind.DISPLAY,
			GameVersion.V1_7_10);

	/**
	 * The status effect icons in the top right corner of the HUD: added in 1.9; 1.8.9 only listed effects in the
	 * inventory.
	 */
	public static final Feature HUD_EFFECTS = Feature.of("hud_effects", Category.HUD, Kind.DISPLAY);

	/**
	 * Where the inventory lists status effects: in 1.8.9 the inventory moved right and the list took its left side, with
	 * boxes 140 wide; now the inventory stays in the middle and the list takes the right side, shortened when narrow.
	 */
	public static final Feature INVENTORY_EFFECTS = Feature.of("inventory_effects", Category.HUD, Kind.DISPLAY);

	/** The recipe book and its button in the inventory, the crafting table, and furnaces: added in 1.12. */
	public static final Feature RECIPE_BOOK = Feature.of("recipe_book", Category.HUD, Kind.DISPLAY);

	/** The offhand's slot next to the hotbar: added in 1.9, with the offhand itself. */
	public static final Feature OFFHAND_SLOT = Feature.of("offhand_slot", Category.HUD, Kind.DISPLAY);

	/**
	 * The air bubbles above the hunger bar: in 1.8.9 only underwater, without empty bubbles or a sound when one bursts;
	 * now also while the air refills, with empty bubbles and a popping sound.
	 */
	public static final Feature AIR_BUBBLES = Feature.of("air_bubbles", Category.HUD, Kind.DISPLAY);

	/**
	 * The color of a damaged item's durability bar: in 1.8.9 mixed from red to green, olive halfway, over a dark track;
	 * now by hue, yellow halfway.
	 */
	public static final Feature DURABILITY_BAR = Feature.of("durability_bar", Category.HUD, Kind.DISPLAY);

	/**
	 * How tooltips list an item's attributes: in 1.8.9 "+N" lines in blue, the modifier's own amount with Sharpness, and
	 * nothing about attributes it did not have, such as the attack speed; now under a heading for the slot, in dark green
	 * with the attribute's base value.
	 */
	public static final Feature TOOLTIP_ATTRIBUTES = Feature.of("tooltip_attributes", Category.HUD, Kind.DISPLAY);

	/**
	 * The color of the name that shows when the player switches items: white in 1.8.9; now that of the rarity, as in the
	 * tooltip.
	 */
	public static final Feature ITEM_NAME_COLOR = Feature.of("item_name_color", Category.HUD, Kind.DISPLAY);

	/** Whether messages above the hotbar, such as what a jukebox plays, have a shadow: not in 1.8.9; now they do. */
	public static final Feature ACTION_BAR_SHADOW = Feature.of("action_bar_shadow", Category.HUD, Kind.DISPLAY);

	/**
	 * The health bars of bosses: in 1.8.9 one, of the wither or dragon drawn last; now one for each that the server tells
	 * of.
	 */
	public static final Feature BOSS_BARS = Feature.of("boss_bars", Category.HUD, Kind.DISPLAY);

	/** The textures of the title, the background of menus, buttons, and some icons. */
	public static final Feature SCREEN_TEXTURES = Feature.of("screen_textures", Category.HUD, Kind.DISPLAY);

	/**
	 * What the middle mouse button does without creative mode: 1.8.9 only selected a block in the hotbar; now the rest of
	 * the inventory counts, too.
	 */
	public static final Feature PICK_INVENTORY = Feature.of("pick_inventory", Category.HUD, Kind.CLIENT_FEEL);

	/** What using armor does while the player wears another piece: nothing in 1.8.9; now the two change places. */
	public static final Feature ARMOR_SWAP = Feature.of("armor_swap", Category.HUD, Kind.CLIENT_FEEL);

	/**
	 * How the hearts flash: in 1.7.10 twice within 10 ticks after damage, never after healing, and without the hearts
	 * just lost; now for 20 ticks after damage and 10 after healing, with the lost hearts shown.
	 */
	public static final Feature HEART_FLASH = Feature.of("heart_flash", Category.HUD, Kind.DISPLAY, GameVersion.V1_7_10);

	/** The hunger bar in a vehicle: in 1.8.9 hidden in every one; now only where it gives way to a mount's health. */
	public static final Feature BOAT_FOOD = Feature.of("boat_food", Category.HUD, Kind.DISPLAY);

	/** The crosshair in third person: 1.8.9 drew it; now it is only drawn in first person. */
	public static final Feature CROSSHAIR_F5 = Feature.of("crosshair_f5", Category.HUD, Kind.DISPLAY);

	/** How far the chat ends above the bottom of the screen: 28 pixels in 1.8.9; now 40, above the armor bar. */
	public static final Feature CHAT_POSITION = Feature.of("chat_position", Category.HUD, Kind.DISPLAY);

	/**
	 * The player list: in 1.7.10 a grid with a slot for every player the server has room for, without heads, a header, or
	 * a footer; since 1.8 only the players who are there, sorted, with all of these.
	 */
	public static final Feature TAB_LIST = Feature.of("tab_list", Category.HUD, Kind.DISPLAY, GameVersion.V1_7_10);

	/**
	 * How a spawner draws its spinning mob: in 1.8.9 every mob at a scale of 0.4375, tilted around a point 0.4 above the
	 * spawner's bottom, so lower in the cage; now at 0.53125 divided by the mob's largest size.
	 */
	public static final Feature SPAWNER_MOB = Feature.of("spawner_mob", Category.BLOCKS, Kind.DISPLAY);

	/**
	 * How a beacon draws its beam: in 1.8.9 a glow 0.6 wide turning at 2.149 degrees a tick, the same width from any
	 * distance, up to the top of the world; now a glow 0.5 wide at 2.25 degrees a tick, wider from afar, 2048 blocks up.
	 */
	public static final Feature BEACON_BEAM = Feature.of("beacon_beam", Category.BLOCKS, Kind.DISPLAY);

	/**
	 * How an end portal draws its surface: in 1.8.9 sixteen layers on its top, whose texture moves with the camera's
	 * height and position as if they lay deeper below; now a pattern fixed on the screen, on its top and its bottom.
	 */
	public static final Feature END_PORTAL = Feature.of("end_portal", Category.BLOCKS, Kind.DISPLAY);

	/** Whether sprinting doubles the speed of flying: not in 1.7.10; since 1.8 it does. */
	public static final Feature FLY_SPRINT = Feature.of("fly_sprint", Category.MOVEMENT, Kind.CLIENT_FEEL,
			GameVersion.V1_7_10);

	/**
	 * What follows a click that hits nothing: since 1.8, the game ignores the attack key for 10 ticks or until it is let
	 * go, so mining a block after a miss starts late and a second click within the same tick is lost; 1.7.10 went on.
	 */
	public static final Feature MISS_DELAY = Feature.of("miss_delay", Category.COMBAT_FEEL, Kind.CLIENT_FEEL,
			GameVersion.V1_7_10);

	/**
	 * What the player targets when an entity too far away to hit stands in front of a block within reach: in 1.7.10 the
	 * block, because entities were only looked for within reach; since 1.8 nothing.
	 */
	public static final Feature TARGET_BEHIND = Feature.of("target_behind", Category.COMBAT_FEEL, Kind.CLIENT_FEEL,
			GameVersion.V1_7_10);

	/**
	 * Whether the client moves mobs by their speed itself: in 1.7.10 it did, with gravity, friction and collisions, and
	 * the server's positions corrected it, so a mob flew off at once when it was hit; since 1.8 it only follows the
	 * server's positions.
	 */
	public static final Feature MOB_MOTION = Feature.of("mob_motion", Category.COMBAT_FEEL, Kind.CLIENT_FEEL,
			GameVersion.V1_7_10);

	/**
	 * What carpets and cakes collide as: in 1.7.10 carpets had no height, so that players stood in them, and cakes were
	 * 7/16 high; since 1.8 as they look, 1/16 and 8/16.
	 */
	public static final Feature CARPET_SHAPE = Feature.of("carpet_shape", Category.BLOCKS, Kind.SERVER_RULE,
			GameVersion.V1_7_10);

	/** How water slows arrows: to 0.8 of their speed each tick in 1.7.10; since 1.8 to 0.6. */
	public static final Feature ARROW_WATER = Feature.of("arrow_water", Category.SERVER_RULES, Kind.SERVER_RULE,
			GameVersion.V1_7_10);

	/**
	 * How entities that touch push each other apart: in 1.8.9 mobs pushed each other from 0.2 blocks away, also on
	 * ladders and while dying, and nothing pushed a player; now they have to touch, and mobs and other players push the
	 * player too.
	 */
	public static final Feature ENTITY_PUSH = Feature.of("entity_push", Category.MOVEMENT, Kind.SERVER_RULE);

	/** How air comes back above the water: all of it at once in 1.8.9, within 75 ticks now. */
	public static final Feature AIR_REFILL = Feature.of("air_refill", Category.SERVER_RULES, Kind.SERVER_RULE);

	/**
	 * In which light monsters spawn: in 1.8.9 up to 7 from blocks and the sky; now light from blocks keeps them away
	 * entirely.
	 */
	public static final Feature SPAWN_DARK = Feature.of("spawn_dark", Category.SERVER_RULES, Kind.SERVER_RULE);

	/**
	 * How skeletons fight with their bows: from where they stand in 1.8.9, walking around their target and at full power
	 * since 1.9.
	 */
	public static final Feature SKELETON_FIGHT = Feature.of("skeleton_fight", Category.SERVER_RULES, Kind.SERVER_RULE);

	/** Whether baby zombies burn in daylight: not in 1.8.9, since 1.13 they do. */
	public static final Feature BABY_ZOMBIE_SUN = Feature.of("baby_zombie_sun", Category.SERVER_RULES, Kind.SERVER_RULE);

	/**
	 * Whether experience orbs of the same value become one: not in 1.8.9; now they do, and are still collected one by one.
	 */
	public static final Feature ORB_MERGE = Feature.of("orb_merge", Category.SERVER_RULES, Kind.SERVER_RULE);

	/** Whether a sign's text can be changed later: not in 1.8.9; now with a click. */
	public static final Feature SIGN_EDIT = Feature.of("sign_edit", Category.SERVER_RULES, Kind.SERVER_RULE);

	/** How long a chat message or command can be: 100 characters in 1.8.9, 256 now. */
	public static final Feature CHAT_LENGTH = Feature.of("chat_length", Category.SERVER_RULES, Kind.SERVER_RULE);

	/**
	 * How boats move, how many they carry, and whether they break: 1.8.9's carried one, turned to where they went, and broke
	 * at walls.
	 */
	public static final Feature BOATS = Feature.of("boats", Category.SERVER_RULES, Kind.SERVER_RULE);

	/** Whether peaceful difficulty fills up the food bar: not in 1.7.10, where it only healed; since 1.8 it does both. */
	public static final Feature PEACEFUL_FOOD = Feature.of("peaceful_food", Category.SERVER_RULES, Kind.SERVER_RULE,
			GameVersion.V1_7_10);

	/**
	 * How players and mobs follow the positions the server sends: in 1.7.10 and 1.8.9 straight to the newest one within 3
	 * ticks; now along every step they took, one after the other.
	 */
	public static final Feature ENTITY_LERP = Feature.of("entity_lerp", Category.COMBAT_FEEL, Kind.CLIENT_FEEL);

	/**
	 * How exactly the server tells the players where others are: in 1.7.10 and 1.8.9 to a 32nd of a block, once they moved
	 * by an eighth along an axis or every 60 ticks; now to a 4096th, at almost any move.
	 */
	public static final Feature ENTITY_PRECISION = Feature.of("entity_precision", Category.SERVER_RULES, Kind.SERVER_RULE);

	/**
	 * Where an item flies when it is picked up: in 1.7.10 1.12 blocks above the player's own feet, and half a block below
	 * others'; in 1.8.9 half a block above the feet; now halfway up to the eyes.
	 */
	public static final Feature PICKUP_ANIM = Feature.ofAll("pickup_anim", Category.ANIMATIONS, Kind.DISPLAY);

	/**
	 * How thrown items look: in 1.8.9 with their middle where they are, seen from the back; now, as in 1.7.10, an eighth of
	 * a block higher and seen from the front.
	 */
	public static final Feature THROWN_ITEMS = Feature.of("thrown_items", Category.ANIMATIONS, Kind.DISPLAY)
			.likeCurrentIn(GameVersion.V1_7_10);

	/**
	 * How fireballs look: in 1.8.9 2 blocks wide, those of blazes half a block, without depth, and as bright from every
	 * side; now three quarters of that, and darker from some sides.
	 */
	public static final Feature FIREBALLS = Feature.of("fireballs", Category.ANIMATIONS, Kind.DISPLAY);

	/**
	 * How dropped items look: in 1.7.10 they sank up to an eighth of a block into the ground, and stacks showed more or
	 * fewer copies; in 1.8.9 flat items touched the ground, blocks hovered an eighth above it, and a stack's flat copies
	 * were lined up; now everything hovers a 16th above the ground, and all copies are shifted at random.
	 */
	public static final Feature DROPPED_ITEMS = Feature.ofAll("dropped_items", Category.ANIMATIONS, Kind.DISPLAY);

	/**
	 * Whether dropped flat items are sprites that face the player, as 1.7.10 drew them with fast graphics; otherwise they
	 * spin and have depth. 1.7.10 only did so with that option, which was off by default, so its preset leaves this alone.
	 */
	public static final Feature FLAT_DROPPED_ITEMS = Feature.of("flat_dropped_items", Category.ANIMATIONS, Kind.DISPLAY,
			GameVersion.V1_7_10).likeCurrentIn(GameVersion.V1_7_10);

	/**
	 * Where the bits of a broken block come from: from all of the cube around it in 1.8.9, from its own shape now.
	 */
	public static final Feature BREAK_PARTICLES = Feature.of("break_particles", Category.ANIMATIONS, Kind.DISPLAY);

	/**
	 * Whether dark hearts jump out of whom a player hits hard: not in 1.8.9, one for each heart of damage since 1.9.
	 */
	public static final Feature DAMAGE_HEARTS = Feature.of("damage_hearts", Category.ANIMATIONS, Kind.DISPLAY);

	/**
	 * How far players turn their heads before the body follows: up to 75 degrees in 1.8.9, 50 since 1.9, and 15 while
	 * blocking.
	 */
	public static final Feature BODY_TURN = Feature.of("body_turn", Category.ANIMATIONS, Kind.DISPLAY);

	/**
	 * How capes hang: in 1.8.9 they swing as far as they like, cut into chestplates, and stay behind when their wearer
	 * sneaks.
	 */
	public static final Feature CAPE = Feature.of("cape", Category.ANIMATIONS, Kind.DISPLAY);

	/**
	 * How names above players and mobs are drawn: larger and hardly seen through blocks in 1.8.9, and lower for those who
	 * sneak.
	 */
	public static final Feature NAME_TAGS = Feature.of("name_tags", Category.ANIMATIONS, Kind.DISPLAY);

	/**
	 * How much of a crop the player aims at: in 1.8.9 the lowest 4/16 of the block at any age, and stems 4/16 wide; now as
	 * high as the crop looks, and stems 2/16 wide.
	 */
	public static final Feature CROP_OUTLINE = Feature.of("crop_outline", Category.BLOCKS, Kind.CLIENT_FEEL);

	/**
	 * What of fences and walls the player aims at: in 1.8.9 one box around the post and everything it connects to, with
	 * the empty corners between them; now only the post and the parts it connects with.
	 */
	public static final Feature FENCE_OUTLINE = Feature.of("fence_outline", Category.BLOCKS, Kind.CLIENT_FEEL);

	/** What of redstone wire the player aims at: in 1.8.9 the whole block's floor; now the middle and the connections. */
	public static final Feature WIRE_OUTLINE = Feature.of("wire_outline", Category.BLOCKS, Kind.CLIENT_FEEL);

	/**
	 * Where the player aims at small blocks: in 1.8.9 flowers in the middle of the block although they are drawn beside it,
	 * and bigger torches, levers, tripwire hooks, vines on several sides, and rails on slopes, but lower tripwire on the
	 * ground; now closer to how they look.
	 */
	public static final Feature SMALL_OUTLINE = Feature.of("small_outline", Category.BLOCKS, Kind.CLIENT_FEEL);

	/** The outline drawn around stairs: in 1.8.9 the whole block, although the player aimed at their shape; now that shape. */
	public static final Feature STAIR_OUTLINE = Feature.of("stair_outline", Category.BLOCKS, Kind.DISPLAY);

	/** Where trapdoors can be placed: only at the side of a block that holds them in 1.8.9; now anywhere. */
	public static final Feature FREE_TRAPDOOR = Feature.of("free_trapdoor", Category.BLOCKS, Kind.SERVER_RULE);

	/** Whether fence gates, pumpkins, flower pots, and beds need a block below them: they did in 1.8.9. */
	public static final Feature FREE_PLACING = Feature.of("free_placing", Category.BLOCKS, Kind.SERVER_RULE);

	/**
	 * What holds torches, rails, doors, and the like: in 1.8.9 a few opaque blocks; now every whole face, such as that of
	 * glass.
	 */
	public static final Feature ATTACHING = Feature.of("attaching", Category.BLOCKS, Kind.SERVER_RULE);

	/** Which chests go together: in 1.8.9 all that are next to each other; now only those that players place so. */
	public static final Feature CHEST_PAIRS = Feature.of("chest_pairs", Category.BLOCKS, Kind.SERVER_RULE);

	/** What a full bucket aims at: in 1.8.9 only blocks that players cannot walk through, now what the crosshair is on. */
	public static final Feature BUCKET_AIM = Feature.of("bucket_aim", Category.BLOCKS, Kind.SERVER_RULE);

	/**
	 * Whether blocks can have water in them: not in 1.8.9, where they took its place, and water washed rails away.
	 */
	public static final Feature WATERLOGGING = Feature.of("waterlogging", Category.BLOCKS, Kind.SERVER_RULE);

	/** How much light a block of water or ice takes away: 3 levels in 1.8.9, 1 since 1.13. */
	public static final Feature WATER_LIGHT = Feature.of("water_light", Category.BLOCKS, Kind.SERVER_RULE);

	/**
	 * What the water above soul sand and magma blocks does: nothing in 1.8.9; now its bubbles push up or pull down.
	 */
	public static final Feature BUBBLE_COLUMNS = Feature.of("bubble_columns", Category.BLOCKS, Kind.SERVER_RULE);

	public static final List<Feature> ALL = List.of(VELOCITY_CUTOFF, COLLISION_ORDER, STEP_UP, SNEAK_EDGE,
			MOVEMENT_BLOCK, LADDER_JUMP, POSITION_PACKETS, SPRINT_WALLS, SPRINT_SLOW_INPUT, SPRINT_BLIND_WATER,
			SPRINT_START, SPRINT_LIMIT, SNEAK_SLOWDOWN, SNEAK_EYE, SNEAK_BOX, POSES, SNEAK_CAMERA, BOB_PITCH, HURT_TILT,
			TARGET_LAG, MOUSE_INPUT, RAW_INPUT, ATTACK_COOLDOWN, SWEEP, CRITS, KNOCKBACK, ATTACK_EXHAUSTION, EXHAUSTION, WEAPONS,
			SHARPNESS, STRENGTH, ARMOR, PROTECTION, REGEN, NOTCH_APPLE, SPLASH_POTIONS, POTION_TIMES, SWORD_BLOCK, ROD_HIT, HOOK_ITEMS, OPEN_WATER, PUNCH_RESISTANCE, SHOOTER_MOTION, PROJECTILE_SPREAD, PEARL_COOLDOWN, SLIME_BOUNCE, BED_BOUNCE,
			WATER_FALL, FALL_DAMAGE, SOFT_LANDING, RESPAWN_PROTECTION, BED_SPAWN, TRAMPLING, AIR_REFILL, SPAWN_DARK, SKELETON_FIGHT, BABY_ZOMBIE_SUN, ORB_MERGE, SIGN_EDIT, CHAT_LENGTH, BOATS,
			TARGET_MARGIN, CREATIVE_REACH, HAND_DIP, WATER_SINKING, WATER_DESCEND, WATER_SPRINT_DRAG, WATER_CURRENT, WATER_LADDER, TRAPDOOR_LADDER, FLUID_BOX,
			FLUID_JUMP, FLUID_LEDGE, LAVA_MOVEMENT, LAVA_CURRENT, SOUL_SAND, BLOCK_PATH, ENTITY_PUSH, LADDER_SHAPE, LILY_PAD_SHAPE,
			FARMLAND_SHAPE, PANE_SHAPE, END_PORTAL_FRAME_SHAPE, BREWING_STAND_SHAPE, CAULDRON_SHAPE, HOPPER_SHAPE,
			ANVIL_SHAPE, CROP_OUTLINE, FENCE_OUTLINE, WIRE_OUTLINE, SMALL_OUTLINE, STAIR_OUTLINE, FREE_TRAPDOOR, FREE_PLACING, ATTACHING, CHEST_PAIRS, BUCKET_AIM, WATERLOGGING, WATER_LIGHT, BUBBLE_COLUMNS, MINING_FATIGUE,
			CLICK_PRECISION, ATTACK_SOUNDS, ARMOR_SOUNDS, CINEMATIC_CAMERA, BOB_TIMING, WATER_OVERLAY, WATER_FOG, DISTANCE_FOG, RAIN_FOG, NETHER_FOG, LAVA_FOG, DARK_FOG, VOID_FOG, VOID_PARTICLES, LIGHTMAP, CLOUD_HEIGHT, SKY_BELOW, FIRST_PERSON_ITEMS,
			THIRD_PERSON_ITEMS, SNEAK_HELD_ITEM, OWN_SNEAK_OFFSET, USE_DIP, USE_SWING, DROP_SWING, HELD_COUNT, ROD_LINE,
			HURT_TINT, GLINT, POTION_GLINT, POTION_COLORS, EFFECT_PARTICLES, BLOCK_ITEM_TEXTURES, MOB_TEXTURES, PICKUP_ANIM, THROWN_ITEMS, FIREBALLS, DROPPED_ITEMS, FLAT_DROPPED_ITEMS, BREAK_PARTICLES, DAMAGE_HEARTS, BODY_TURN, CAPE, NAME_TAGS, MINING_WHILE_USING,
			SWING_WHILE_USING, HUD_EFFECTS, INVENTORY_EFFECTS, RECIPE_BOOK, OFFHAND_SLOT, HEART_FLASH, BOAT_FOOD,
			AIR_BUBBLES, CROSSHAIR_F5, CHAT_POSITION, TAB_LIST, DURABILITY_BAR, TOOLTIP_ATTRIBUTES, ITEM_NAME_COLOR, ACTION_BAR_SHADOW, BOSS_BARS, SCREEN_TEXTURES, PICK_INVENTORY, ARMOR_SWAP, SPAWNER_MOB,
			BEACON_BEAM, END_PORTAL, FLY_SPRINT, MISS_DELAY, TARGET_BEHIND, MOB_MOTION, ENTITY_LERP, ENTITY_PRECISION,
			CARPET_SHAPE, ARROW_WATER, PEACEFUL_FOOD);

	private Features() {
	}

	public static Optional<Feature> byId(final String id) {
		return ALL.stream().filter(feature -> feature.id().equals(id)).findFirst();
	}
}
