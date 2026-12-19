# Behavior reference

This document records, for every feature the mod offers or plans to offer, how each supported Minecraft version behaves, and where in the game's code that behavior lives. It is the reference for implementing features, for adding variants for other versions later, and for a future project that brings newer behavior to older releases.

## Method

- Every entry was read in the decompiled code of both versions. Nothing here is taken from wikis, videos, other mods, or AI answers; those are only hints of where to look.
- Minecraft 1.8.9: Mojang's client jar, remapped with Legacy Fabric's Yarn v2 mappings (`1.8.9+build.568`) and decompiled with Vineflower. Names below are Yarn names; `method_…` and `field_…` names are members Yarn has not named.
- Minecraft 26.4.1: `./gradlew genSources`. Names below are Mojang's.
- Decompiled code is never copied into the mod. Features are reimplemented from the behavior described here.
- Each feature is one low-level change, so that it can be chosen on its own. Each one is proven in a client game test by a measurement that differs between its variants.

Kinds, as defined in `AGENTS.md`: **Display** (only what the client draws or plays, or how the player's own mouse input is scaled), **Client feel** (the local player's movement, input timing, or hit detection), **Server rule** (computed by the server).

## Movement

| Feature | Kind | 1.8.9 | 26.4.1 | Measured by |
| --- | --- | --- | --- | --- |
| Small velocity cutoff | Client feel | At the start of `LivingEntity.tickMovement`, each axis of the velocity below 0.005 in absolute value is set to 0. | At the start of `LivingEntity.aiStep`, a player's horizontal velocity is set to 0 when its squared length is below 9.0E-6 (a circle of radius 0.003, not a square); the vertical velocity is set to 0 below 0.003. | The highest point of a jump from flat ground: 1.24919 blocks with 1.8.9, 1.25220 with 26.4.1. Before the apex the vertical velocity is 0.0030162, which only 1.8.9 sets to 0. Also the distance the player slides after releasing the keys. |
| Collision axis order | Client feel | `Entity.move` resolves the movement against colliders on Y, then X, then Z, always. | `Entity.collideWithShapes` resolves Y first, then the horizontal axis with the larger movement (`Direction.axisStepOrder`: Z before X when \|x\| < \|z\|). | The position after moving diagonally into an outside corner. |
| Step-up | Client feel | `Entity.move` raises the box by the full step height (0.6), moves horizontally, lowers it again, compares two variants of this and keeps the one that got farther; it falls back to the plain move if that got farther. | `Entity.collide` collects the tops of nearby colliders up to the step height (`collectCandidateStepUpHeights`), tries them from the lowest, and takes the first that moves farther horizontally. It starts from the box after its vertical collision, so a player who lands in the same tick can step. | Stepping onto a slab under a low ceiling, and while landing. |
| Sneaking at edges | Client feel | In `Entity.move`, only while on the ground: the horizontal movement is reduced in steps of 0.05 while the box moved by it and lowered by 1.0 touches no collider. | `Player.maybeBackOffFromEdge`: the probe is lowered by the step height (0.6) and shrunk by 1.0E-7; it also applies just after leaving the ground (`isAboveGround`), not while flying or moving up. | Whether a sneaking player walks off a 0.75-block drop (1.8.9: yes; 26.4.1: no). |
| Block that sets ground friction | Client feel | `LivingEntity.method_6091` (travel) reads the slipperiness of the block at the floor of the player's x and z and one below the box's bottom: the block under the player's center. | `LivingEntity.travelInAir` reads the friction of `getBlockPosBelowThatAffectsMyMovement`, which uses `mainSupportingBlockPos`, the block that actually supports the box. The speed and jump factors and bouncing read the same position; they are separate differences and this feature does not change them. | Sliding off the edge of ice with the center over air: 1.050 blocks with 1.8.9, 3.718 with 26.4.1. |
| Climbing ladders by jumping | Client feel | Climbing (vertical velocity 0.2) only happens on a horizontal collision while on a ladder. | Also while the jump key is held (`LivingEntity`, `horizontalCollision \|\| jumping`). | Holding jump on a ladder for two seconds without pressing into it: the player rises 1.252 blocks (the jump) with 1.8.9 and 5.006 with 26.4.1. |
| Sprint: walls | Client feel | Any horizontal collision stops sprinting (`ClientPlayerEntity.tickMovement`). | Only a collision that is not minor stops it (`LocalPlayer.shouldStopRunSprinting`, since 1.18). A collision is minor when the movement is less than 8 degrees from the direction of the input (`LocalPlayer.isHorizontalCollisionMinor`). | Sprinting along a wall at 5 degrees (the minor angle is 8): the player keeps sprinting for all 8 watched ticks with 26.4.1, and stops after 2 with 1.8.9 (the stop rule reads the collision of the tick before). |
| Sprint: slow input | Client feel | Sprinting stops when the forward input is below 0.8, so sneaking (input times 0.3) and using an item (times 0.2) stop it. | Any forward input keeps it; sneaking and using items only keep it from starting (`canStartSprinting`). The mod adds 1.8.9's condition to `shouldStopRunSprinting`: the sneak key held (1.8.9 slowed the input with it even while flying), or an item in use that slows the input (`isSlowDueToUsingItem`) while not riding. | Sneaking, and drawing a bow, while sprinting: 8 of 8 ticks still sprinting with 26.4.1, 0 with 1.8.9. |
| Sprint: blindness and shallow water | Client feel | Neither stops sprinting; blindness only keeps it from starting, and water does not matter at all. | Both stop it (`isSprintingPossible`: `isMobilityRestricted`, `isInShallowWater` unless flying), and both keep it from starting (`canStartSprinting` calls `isSprintingPossible` too). | Sprinting into water one block deep: 26.4.1 stops at once and cannot start in it again, 1.8.9 keeps sprinting and can start. Sprinting while blind: 26.4.1 stops at once, 1.8.9 keeps sprinting; neither can start. |
| Position packet threshold | Client feel | `ClientPlayerEntity.sendMovementPackets` sends the position when it moved more than 0.03 blocks (squared distance above 9.0E-4) or after 20 ticks. | `LocalPlayer.sendPosition` sends it when it moved more than 2.0E-4 blocks or after 20 ticks. | Where the server sees the player after a 0.02-block move: unchanged with 1.8.9, moved with 26.4.1. |
| Sneaking eye height | Server rule | `PlayerEntity.getStandingEyeHeight`: 1.62, minus 0.08 while sneaking (1.54). | The `CROUCHING` pose has an eye height of 1.27 (`Avatar.POSES`). | Eye height while sneaking. |
| Sneaking hitbox | Server rule | The player is always 0.6 x 1.8; sneaking does not change it, so a sneaking player does not fit under 1.5 blocks. | The `CROUCHING` pose is 0.6 x 1.5 (`Avatar.POSES`), chosen when it fits (`Player.updatePlayerPose`). | Box height while sneaking; entering a 1.5-block gap. |
| Swimming and crawling poses | Server rule | There are no poses: the player stays 0.6 x 1.8 in water and in one-block gaps. | `SWIMMING` is 0.6 x 0.6 with an eye height of 0.4. | Pose and box height while sprinting in water. |

Hunger stops sprinting the same way in both versions (food level 6 or less, unless the player may fly), so it is not a feature. urntt's sprint mod changes some of the same expressions: its "Keep Sprinting at Walls" reads `horizontalCollision` as false, which makes the wall condition false whatever `minorHorizontalCollision` is, and its "Sprint While Sneaking" is read by the mod (`SprintCompat`) so that 1.8.9's sneaking rule gives way to it. Its omnidirectional sprint relaxes the forward input, which 1.8.9's slow-input rule does not use, so drawing a bow still stops sprinting with 1.8.9's rule.

The server moves each player again to check a reported position (`ServerGamePacketListenerImpl.handleMovePlayer` calls `move` with `MoverType.PLAYER`, which also applies the sneaking edge rule). The mod applies the server's version of the collision order, step-up, and sneaking edge features to that move too, so the server's own simulation agrees with clients that follow it. Vanilla's check ignores vertical differences altogether (`if (yDist > -0.5 || yDist < 0.5) yDist = 0.0` is always true) and accepts up to 0.25 blocks horizontally (squared distance 0.0625), so these differences alone rarely set a player back, even on a server without the mod.

## Camera and mouse

| Feature | Kind | 1.8.9 | 26.4.1 | Measured by |
| --- | --- | --- | --- | --- |
| Sneaking camera | Display | The camera uses the current eye height directly (`GameRenderer`, camera transform), so it drops at once. | `Camera.tick` moves its eye height halfway to the player's each tick and interpolates it per frame. | The camera height one frame after sneaking starts. |
| View bobbing pitch | Display | `GameRenderer.bobView` also tilts the camera by the camera pitch. `PlayerEntity.tickMovement` sets its target to atan(-vy · 0.2) · 15 degrees in the air and 0 on the ground or when dead, and moves it 0.8 of the way each tick. | `GameRenderer.bobView` has no pitch term. The rest of the bobbing is identical. | The camera's pitch while falling with view bobbing on. |
| Hurt tilt direction | Display | The tilt has the same formula, but the client sets its direction to 0 whenever it receives the hurt status (`LivingEntity.handleStatus`, `animateDamage`), so it always tilts to the same side. | `ClientboundHurtAnimationPacket` carries the direction of the damage, and the tilt follows it (`GameRenderer.bobHurt`), scaled by the damage tilt option. | The roll after being hit from the left and from the right. |
| Mouse input system (Windows) | Display | LWJGL 2.9.4 (`WindowsMouse`) reads the cursor position from `WM_MOUSEMOVE`, accumulates the change in whole pixels, and moves the cursor back to the window's center after each poll. The Windows pointer speed and "Enhance pointer precision" therefore always apply, and a fast flick between two polls stops at the screen's edge. | SDL3's relative mouse mode (`InputConstants`), which reports the mouse's own movement. | Whether relative mode is on and the cursor is moved back to the center while the mouse is grabbed. The real feel can only be checked on Windows. |
| Raw input | Display | No raw input: the system's pointer speed and acceleration apply. | Raw input: SDL3's relative mode reports unscaled movement. SDL's `SDL_MOUSE_RELATIVE_SYSTEM_SCALE` hint applies the system's acceleration curve instead; Minecraft sets SDL hints in `RenderSystem`. | Whether the hint is set. Only matters with the SDL3 input system, since the LWJGL 2 one always follows the system's settings; only Windows and macOS apply a system scale. |
| Target direction ("mouse delay") | Client feel | `GameRenderer.updateTargetedEntity` and `Entity.raycast` use `LivingEntity.getRotationVec`, which interpolates the head yaw. `PlayerEntity.tickNewAi` sets the head yaw to the yaw once per tick, so the targeted block and entity lag the camera's yaw by up to one tick. Pitch does not lag. | `Entity.getViewVector` uses the view rotation, which mouse turning updates together with its previous value (`Entity.turn`), so targets follow the camera. | The targeted block right after turning, before the next tick. |
| Mouse sensitivity | — | (sensitivity · 0.6 + 0.2)³ · 8 | Same. | Not a feature. |
| Field of view effects | — | Flying, speed and bow pulling (`AbstractClientPlayerEntity.getFovMultiplier`). | Same formula (`AbstractClientPlayer.getFieldOfViewModifier`), plus the FOV effects option. | Not a feature. |

## Combat feel

| Feature | Kind | 1.8.9 | 26.4.1 | Measured by |
| --- | --- | --- | --- | --- |
| Entity targeting margin | Client feel | Every entity's box is grown by 0.1 when picking a target (`Entity.getTargetingMargin`). | No margin (`Entity.getPickRadius` is 0). The server accepts hits up to the interaction range plus 3, so vanilla servers do not reject the larger boxes. | The farthest offset at which an entity is still targeted. |
| Creative attack reach | Client feel | 6 blocks (`updateTargetedEntity`, `hasExtendedReach`); block reach 5. | Entity interaction range 3 plus 2 in creative mode: 5 blocks. | Targeting an entity 5.5 blocks away in creative. |
| Hand dip after attacking | Display | The held item's equip progress always aims for 1 (`HeldItemRenderer.updateHeldItems`). | The main hand aims for the attack strength cubed while the item stays the same (`FirstPersonHandsAndItems.tick`), so it dips after every swing. | The first-person hand height right after a swing. |

## Server combat and survival rules

| Feature | Kind | 1.8.9 | 26.4.1 | Measured by |
| --- | --- | --- | --- | --- |
| Attack cooldown | Server rule | None: every hit deals full damage (`PlayerEntity.attack`). | Damage scales with the attack strength (`Player.getAttackStrengthScale`). | Damage of two hits in quick succession on a dedicated server. |
| Sweeping | Server rule | None. | Sword hits can sweep (`Player.isSweepAttack`). | Damage to a second mob next to the target. |
| Critical hits | Server rule | Falling, not on the ground, not climbing, not in water, not blind, not riding, against a living target; sprinting allowed. Only the base damage is multiplied by 1.5, before the enchantment bonus is added. | Also needs nearly full attack strength and no sprinting. | Damage of a sprinting falling hit. |
| Knockback | Server rule | `LivingEntity.takeKnockback`: knockback resistance is a chance to ignore it completely; the velocity is halved on all axes, 0.4 is pushed horizontally away and added vertically, capped at 0.4, also in the air. Extra knockback (sprinting, enchantment) is added with `addVelocity(-sin · k · 0.5, 0.1, cos · k · 0.5)`. | `LivingEntity.knockback`: resistance scales the push; vertical velocity only changes on the ground (at most 0.4). Extra knockback goes through the same method. | Target velocity after a hit on the ground and in the air. |
| Armor | Server rule | Damage times (25 − armor) / 25 (`LivingEntity.applyArmorToDamage`). | `CombatRules.getDamageAfterAbsorb`, with armor toughness. | Damage taken in full iron armor. |
| Weapon damage | Server rule | Swords deal 4 plus the material bonus (wood 0, stone 1, iron 2, diamond 3, gold 0), axes 3 plus it, on top of the player's 1. | Values from the items' attribute modifiers (to be read when implemented). | Damage per weapon. |
| Sharpness and friends | Server rule | Sharpness adds 1.25 per level; Smite and Bane of Arthropods 2.5 per level (`DamageEnchantment`). | Sharpness adds 0.5 + 0.5 per level. | Damage with Sharpness V. |
| Strength and Weakness | Server rule | Strength multiplies attack damage by 1 + 1.3 per level; Weakness subtracts 0.5 per level (`DamageModifierStatusEffect`). | Strength adds 3 per level; Weakness subtracts 4. | Damage under each effect. |
| Natural regeneration | Server rule | With 18 or more food, 1 health every 80 ticks for 3.0 exhaustion (`HungerManager`). | With full food and saturation, saturation heals every 10 ticks; otherwise 1 health every 80 ticks for 6.0 exhaustion (`FoodData`). | Health and food over time. |
| Enchanted golden apple | Server rule | Absorption I for 2400 ticks, Regeneration V for 600, Resistance I and Fire Resistance for 6000. The normal golden apple is the same in both versions. | Regeneration II for 400, Absorption IV for 2400, Resistance and Fire Resistance for 6000. | Effects after eating one. |
| Sword blocking | Server rule | Using a sword blocks (`UseAction.BLOCK`, 72000 ticks). While blocking, damage that armor applies to becomes (1 + damage) · 0.5 before armor (`PlayerEntity.applyDamage`). | Swords cannot block. | Damage taken while holding use with a sword. |
| Fishing rod hits | Server rule | A bobber that hits an entity damages it by 0, which still knocks it back and plays the hurt effect (`FishingBobberEntity`). | The bobber hooks the entity without damaging it. | Target velocity after a bobber hit. |

## Blocks

| Feature | Kind | 1.8.9 | 26.4.1 | Measured by |
| --- | --- | --- | --- | --- |
| Click position precision | Client feel | `PlayerInteractBlockC2SPacket` sends the clicked position inside the block as bytes of sixteenths, rounded down. | Sends it as floats. | Whether clicking a face at height 0.53 places a slab in the top half (1.8.9: bottom). |
| Ladder shape | Server rule | 0.125 thick (`LadderBlock`). | 0.1875 thick (3/16). | Collision box. |
| Lily pad shape | Server rule | 0.015625 high (`LilyPadBlock`). | 0.09375 high (1.5/16). | Collision box. |
| Use and break delays | — | 4 ticks between uses (`MinecraftClient`), 5 between broken blocks (`ClientPlayerInteractionManager`). | Same (`Minecraft.rightClickDelay`, `MultiPlayerGameMode.destroyDelay`). | Not a feature. |

## Still to verify

These are listed in the plan and are verified when their phase starts:

- Movement: the conditions that start sprinting (1.8.9 needs the ground for the double tap, a forward input of at least 0.8, and no sneaking), water and lava movement without swimming, soul sand, ice, slime blocks, cobwebs, item-use and hit slowdowns, the input vector for diagonal and sneaking movement (expected to be equal, to be checked numerically), the miss cooldown order, and the 1.8.9 cinematic camera (per tick) against 26.4.1's (per frame).
- Shapes: glass panes, iron bars, fences, chests, hoppers, and the other blocks whose shapes changed.
- Sounds: the combat sounds added in 1.9.
- First-person and third-person animations: item positions, blocking, eating, drinking, bows, fishing rods, and the sneaking body angle.
- HUD and screens: the offhand slot, the recipe book button, and the debug screen.
