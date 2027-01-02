# version

## English

English | [中文](#中文)

A Fabric mod for Minecraft: Java Edition that lets you choose, for each part of how the game feels, which Minecraft version it behaves like, and combine the choices freely. The first goal is the feel of Minecraft 1.8.9 on the latest release: movement and poses, the camera and the mouse, attacking, placing and breaking blocks, first-person animations, the HUD, the server's combat and survival rules, block collision shapes, and sounds.

- Every [feature](#features) can be set on its own to the behavior of 1.8.9 or of the current release, some also to that of 1.7.10, and [presets](#presets) set all of them at once. [docs/behavior.md](docs/behavior.md) lists every difference, verified in the code of the versions.
- Everything starts on the current release's behavior, so installing the mod changes nothing until you choose.
- The mod works on its own in singleplayer and on servers. [Servers](#servers) can install it too: they then apply the server-side rules to every player and suggest their settings to players who have the mod, who can follow or decline each suggestion.
- For Minecraft 1.8.9, there are two mods for Forge: [version for 1.8.9](https://github.com/urntt/version-forge) brings newer behavior there, and [version-extra](https://github.com/urntt/version-extra) newer blocks and items.

**Contents:** [Risks](#risks) · [Features](#features) · [Installation](#installation) · [Usage](#usage) · [Textures of 1.8.9](#textures-of-189) · [Servers](#servers) · [Development](#development) · [License](#license)

## Risks

**Read this before using the mod in multiplayer.**

- **Anti-cheat.** Many features change how your player moves, when your attacks happen, which entities your hits reach, or how you collide with blocks. Servers that run anti-cheat systems may detect this and set your movement back, kick you, or ban you, and using these features may break a server's rules. The mod does not try to hide itself from or bypass any anti-cheat. Check each server's rules first, and use it in multiplayer at your own risk.
- **Disabled on servers by default.** On servers without the mod, every feature that changes movement, timing, hit detection, or server-side rules stays off until you allow the server in the [multiplayer settings](#usage). Features that only change what you see or hear are not limited. There are two exceptions. In [OneConfig mode](#usage), the mod is off until you turn it on there, and then applies on every server. While [ViaFabricPlus](https://modrinth.com/mod/viafabricplus) connects you to a server of 1.8.x or older, the features follow 1.8.9 there, as [that server expects](#old-servers-with-viafabricplus); turn off **Follow Server** for a feature to keep your own choice.
- **Disagreeing with the server.** If you choose a different version than the server uses, or decline a server's suggestion, your game and the server work by different rules. Expect rubber-banding, blocks that reappear, hits that do not count, or getting stuck.
- **Server-side rules affect everyone.** On a server or in a world where the server-side features are on, they change the rules for every player and every mob, for example combat balance, armor, regeneration, and golden apples.
- **Not the old game.** The old behavior is reproduced inside the current game, not by running old code, so some details cannot be identical. [docs/behavior.md](docs/behavior.md) describes each one.
- **Other mods.** Mods that change the same things, such as combat, animation, or protocol mods, may conflict with this one.

## Features

Each part has a table: [Movement](#movement), [Camera and Mouse](#camera-and-mouse), [Combat Feel](#combat-feel), [Server Combat and Survival](#server-combat-and-survival), [Blocks and Sounds](#blocks-and-sounds), [Animations](#animations), and [HUD and Screens](#hud-and-screens). They are the sections of the settings screen. The columns go from the oldest version to the newest; 26.4.1 is what the game does without the mod. [docs/behavior.md](docs/behavior.md) has the details of every feature.

### Kinds

Each feature has a kind, which decides where it applies:

- **Display** features only change what you see, hear, or how your mouse feels. They apply everywhere.
- **Client feel** features change your movement, timing, or hits. On servers without the mod they follow the [multiplayer mode](#usage); [servers with the mod](#servers) suggest a version.
- **Server rule** features are computed by the server. On a server with the mod, its setting applies to everyone.

### Presets

A preset sets every feature to how one version behaved: **All 1.7.10**, **All 1.8.9**, or **All 26.4.1**. You can still change each feature afterwards. Where two versions behaved the same, a feature only offers the newer of the two, and the older column says so. The preset of the older version then uses the newer one: All 1.8.9, for example, leaves Hurt Tint on 26.4.1.

### Movement

Details: [docs/behavior.md](docs/behavior.md#movement)

| Feature | Kind | 1.7.10 | 1.8.9 | 26.4.1 |
| --- | --- | --- | --- | --- |
| Velocity Cutoff | Client feel | As 1.8.9. | Each axis of your speed is set to 0 on its own below 0.005 blocks per tick, so your highest jump is 1.24919 blocks. | Your horizontal speed is set to 0 below 0.003, and your vertical speed below 0.003, so your highest jump is 1.25220 blocks. |
| Collision Order | Client feel | As 1.8.9. | Blocks stop your movement up and down first, then east and west, then north and south. | Up and down first, then along the axis you move farther along. Moving diagonally into a corner leaves you in a different place. |
| Step-Up | Client feel | As in 1.8.9, but only onto blocks up to 0.5 high. | You are lifted 0.6 blocks from where you were before the move, so landing right next to a full block steps you onto it. | The tops of nearby blocks are tried from where you land, so you stay in front of a full block. |
| Sneak Edge | Client feel | As 1.8.9. | Sneaking only holds you on edges while you are on the ground, and lets you walk down onto anything up to one block below. | You may only walk down 0.6 blocks while sneaking, also just after leaving the ground. |
| Ground Block | Client feel | As 1.8.9. | The block under your center decides how slippery the ground is, even if you stand on another one. On the edge of ice with your center over air, you slide no farther than on other blocks. | The block that actually holds you up decides it. |
| Ladder Jump | Client feel | As 1.8.9. | Only walking into a ladder climbs it. | Holding jump climbs it too. |
| Position Updates | Client feel | As 1.8.9. | Your game tells the server where you are after you move 0.03 blocks, or once a second. | After 0.0002 blocks, or once a second. |
| Sprint: Walls | Client feel | As 1.8.9. | Touching any wall stops sprinting. | Only running into a wall stops it; brushing along one at a small angle does not. |
| Sprint: Slow Input | Client feel | As 1.8.9. | Sneaking or using an item, for example drawing a bow, stops sprinting. | They only keep you from starting to sprint. |
| Sprint: Blindness and Water | Client feel | As 1.8.9. | Neither blindness nor shallow water stops sprinting, and you can start sprinting in shallow water. Blindness only keeps you from starting. | Both stop sprinting and keep you from starting. |
| Sprint: Double Tap | Client feel | As in 1.8.9, and letting go of sneak twice while walking works too. | Double-tapping forward only starts sprinting on the ground, and only using an item cancels the first tap. | It also works in the air, and walking backward or sneaking also cancels the first tap. |
| Sprint: Time Limit | Client feel | As 1.8.9. | Sprinting ends after 30 seconds, and you walk on unless you hold the sprint key. | You can sprint for as long as you like. |
| Sneak Slowdown | Client feel | As 1.8.9. | You are slow exactly while you hold the sneak key, also while flying. | You slow down a tick after you press the key and speed up again a tick after you let go, and sneaking does not slow you while flying. |
| Sneak Eye Height | Server rule | 1.54 blocks for you, but 1.62 on the server, so your arrows start a little higher than you aim. | Your eyes are 1.54 blocks high while sneaking, only 0.08 lower than standing. | 1.27 blocks. |
| Sneak Hitbox | Server rule | As 1.8.9. | Sneaking keeps you 1.8 blocks tall, so you do not fit under 1.5 blocks. | You are 1.5 blocks tall while sneaking. |
| Swimming and Crawling | Server rule | As 1.8.9. | You never swim or crawl: you stay standing when you sprint under water or end up in a gap one block high. | Sprinting under water makes you swim, and you crawl where you fit neither standing nor sneaking. |
| Water Sinking | Client feel | As 1.8.9. | You sink four times as fast, up to 0.1 blocks per tick. | You sink up to 0.025 blocks per tick, and not at all while sprinting. |
| Diving | Client feel | As 1.8.9. | The sneak key does nothing in water; you only sink. | It pulls you down, as strongly as the jump key pulls you up. |
| Sprinting in Water | Client feel | As 1.8.9. | The water slows you as much as when walking, so sprinting does not make you faster in water. | The water slows you less while sprinting, which almost doubles your speed in water. |
| Water Currents | Client feel | As 1.8.9. | Flowing water always pushes you with its full strength along the flow. | It pushes you less where it is shallower than 0.4 blocks or where the flows you touch disagree, for example at the edge of a current. |
| Ladders in Water | Client feel | As 1.8.9. | Walking into a ladder in water does not climb it. | It climbs as on land. |
| Trapdoors on Ladders | Client feel | As 1.8.9. | You stop climbing below the trapdoor. | An open trapdoor that is on the same side as the ladder below can be climbed like it. |
| Fluid Box | Client feel | As 1.8.9. | Water counts only where its block reaches the middle of your body, more than 0.4 blocks from your feet and head, at any depth, even below your feet; lava also only more than 0.1 blocks in from your sides. | Any water or lava that reaches above your feet touches you. |
| Jumping in Fluids | Client feel | As 1.8.9. | Holding jump in water or lava always swims up, also where it is shallow. | You jump from the ground where the water or lava reaches 0.4 blocks above your feet or less. |
| Leaving Fluids | Client feel | As 1.8.9. | At a wall with room above, you are lifted out of water or lava without jumping. | Only while you jump or swim. |
| Shallow Lava | Client feel | As 1.8.9. | Shallow lava slows your falling and rising as much as deep lava. | Lava 0.4 blocks deep or less slows them less, and you sink a little faster. |
| Lava Currents | Client feel | As 1.8.9. | Flowing lava does not push you. | It pushes you slowly along the flow. |
| Soul Sand | Client feel | As 1.8.9. | Every soul sand block you touch slows you, so walking on the seam between two slows you twice. | Only the block you stand on slows you, once. |
| Blocks Along a Move | Client feel | As 1.8.9. | Only the blocks you are in after a move act on you, so a fast move through a cobweb, a ladder, or a vine passes them by. | Every block along the move acts on you: a cobweb you pass through stops you, and it or a climbable block takes away your fall. |
| Entity Pushing | Server rule | As 1.8.9. | Mobs push each other apart from 0.2 blocks away, on ladders too. Nothing pushes you. | Mobs push each other apart when they touch, except on ladders. Mobs and other players also push you. |
| Sprint-Flying | Client feel | Sprinting does not make you fly faster. | As 26.4.1. | Sprinting makes you fly twice as fast. |

With urntt's [sprint](https://github.com/urntt/sprint) mod installed, its settings win where both mods change the same rule: with its Sprint While Sneaking on, sneaking does not stop sprinting, and with its Keep Sprinting at Walls on, walls do not.

### Camera and Mouse

Details: [docs/behavior.md](docs/behavior.md#camera-and-mouse)

| Feature | Kind | 1.7.10 | 1.8.9 | 26.4.1 |
| --- | --- | --- | --- | --- |
| Sneak Camera | Display | The camera moves down within a tick when you sneak, and back up over a few ticks. | The camera moves to your eye height at once, for example when you start sneaking. | It glides there over a few ticks. |
| Bobbing Pitch | Display | As 1.8.9. | View bobbing also tilts the camera up or down while you are in the air, more the faster you rise or fall. | It does not. |
| Hurt Tilt | Display | As 1.8.9. | The camera always tilts the same way when you are hurt. | The tilt depends on where the hit came from. |
| Targeting Delay | Client feel | As 26.4.1. | Your clicks aim where you looked at the last tick, so right after a quick turn you can still hit what you turned away from. | Your clicks aim where the camera looks. |
| Mouse Input System | Display | As 1.8.9. | While the mouse is captured, the game reads the cursor and puts it back in the middle of the window every frame, as LWJGL 2 did on Windows, so Windows' pointer speed and "Enhance pointer precision" apply. | The game reads the mouse's own movement (SDL3's relative mode). |
| Raw Input | Display | As 1.8.9. | With the current input system, the system's pointer speed and acceleration apply too (Windows and macOS). | Raw input: they do not. |
| Cinematic Camera Timing | Display | As 1.8.9. | The cinematic camera follows the mouse once per tick, so the view starts turning up to a tick after you move the mouse. | It follows every frame, from the frame you move the mouse in. |
| Bobbing Timing | Display | As 1.8.9. | View bobbing follows your speed right after you move. | It follows a tick later. |
| Water on the Camera | Display | As 1.8.9. | Under water, a texture of water covers the picture with an opacity of 50%. | Its opacity is 10%. |
| Underwater Fog | Display | As in 1.8.9, but Water Breathing helps less. | You see about 20 blocks far under water, and farther with Respiration or Water Breathing. | You see 24 blocks far at first and up to 96 within 30 seconds, whatever you wear, and a little less in swamps. |
| Fog in the Distance | Display | As 1.8.9. | Hides the last quarter of the view distance. | Hides only the last tenth of it, and gets a little thicker with every block before that, up to a quarter at a view distance of 16 chunks. |
| Fog in the Rain | Display | As 1.8.9. | None. | All around you, and thicker with the distance: a quarter of what is 64 blocks away. It comes and goes within seconds, only where the sky's light reaches you, and half as strong where it never rains. |
| Nether and End Fog | Display | As 1.8.9. | From a few blocks away to half of the view distance, at most 96 blocks, in both. | In the Nether from 10 to 96 blocks, whatever the view distance. The End is as clear as the overworld, except while its dragon is there. |
| Fog in Lava | Display | As 1.8.9. | About a block, dark near the bottom of the world. | One block, or five with Fire Resistance. Spectators see up to half of the view distance. The color is always the same. |
| Fog in the Dark | Display | As in 1.8.9, but less dark: not at all at a view distance of 16 chunks. | In caves the fog gets darker, by up to three quarters at a view distance of 8 chunks and half at 16. | The fog always has the color of the sky. |
| Void Fog | Display | Black fog closes in near the bottom of the world where no light comes from the sky, from about 25 blocks above it on, down to a view of 5 blocks at the bottom. Not in creative mode, superflat worlds, the Nether, and the End. | None. | None. |
| Void Particles | Display | Gray specks float in the air of the lowest 7 blocks of the overworld, except in superflat worlds. | None. | None. |
| Colors of Light | Display | As 1.8.9. | Light of blocks is yellowish where it is weak, and what has no light at all is a dark gray. | Light of blocks is warm where it is weak and white close to it and far away. Nights are darker and bluer, and what has no light at all is nearly black in the overworld, brownish in the Nether, and greenish in the End. |
| Cloud Height | Display | As 1.8.9. | At a height of 128, where mountains and towers reach into them. | At a height of 192. |
| Sky Below the Horizon | Display | As 1.8.9. | A dark blue plane, and black once you are below sea level. The sun, the moon, and the stars shine through until they are behind it. | The color of the fog, which starts 1 degree below the horizon and covers everything from 8 degrees on. |

### Combat Feel

Details: [docs/behavior.md](docs/behavior.md#combat-feel)

| Feature | Kind | 1.7.10 | 1.8.9 | 26.4.1 |
| --- | --- | --- | --- | --- |
| Targeting Margin | Client feel | As 1.8.9. | Every entity counts as 0.1 blocks bigger on each side when you aim at it. | Only the entity's own box counts. |
| Creative Reach | Client feel | As 1.8.9. | In creative mode you reach entities up to where you look into the last block of air within 5 blocks, which is 4 to 5 blocks away. | Always up to 5 blocks. |
| Hand Dip | Display | As 1.8.9. | Your first-person hand stays up after a swing. | It dips and rises again with the attack cooldown. |
| Delay After a Miss | Client feel | A click that hits nothing has no consequences. | As 26.4.1. | After a click that hits nothing, holding attack does nothing for 10 ticks, and a second click within the same tick is lost. |
| Blocks Behind Entities | Client feel | When an entity out of reach is in front of a block within reach, you target the block. | As 26.4.1. | When an entity out of reach is in front of a block within reach, you target nothing. |
| Mob Movement | Client feel | Your game moves mobs by their speed itself, so they fly off at once when they are hit, and the server corrects them. | As 26.4.1. | Mobs only follow the server. |
| Movement of Others | Client feel | As 1.8.9. | Players and mobs move straight to the newest position from the server, in 3 ticks, so stops, turns, and jumps look different. | They follow every step they took, one after the other. |

### Server Combat and Survival

Details: [docs/behavior.md](docs/behavior.md#server-combat-and-survival-rules)

| Feature | Kind | 1.7.10 | 1.8.9 | 26.4.1 |
| --- | --- | --- | --- | --- |
| Attack Cooldown | Server rule | As 1.8.9. | No cooldown and no attack indicator: every hit deals full damage, however quickly you click. | Quick hits deal less damage. |
| Sweeping | Server rule | As 1.8.9. | Sword hits only hurt the target. | Sword hits on the ground at full strength also hurt the mobs next to the target. |
| Critical Hits | Server rule | As 1.8.9. | A falling hit is critical even while sprinting. | Not while sprinting, and only at full strength. |
| Knockback | Server rule | As in 1.8.9, but a player who is hit keeps the speed on the server, so the hits of a combo add up and push further. | Hits push their target up in the air too; knockback resistance is a chance to ignore a push completely; sprinting and the Knockback enchantment add their push on top, with a little lift, at any attack strength. | Hits only lift a target on the ground; resistance weakens every push; the extra push of sprinting needs full strength. |
| Attack Exhaustion | Server rule | As 1.8.9. | A hit costs 0.3 exhaustion. | 0.1 exhaustion. |
| Exhaustion | Server rule | As 1.8.9. | A jump costs 0.2 exhaustion, one while sprinting 0.8, a mined block 0.025, being hurt 0.3, a block of swimming 0.015, and a block of walking 0.01. | 0.05, 0.2, 0.005, 0.1, 0.01, and nothing for walking. The Hunger effect costs a fifth, too. |
| Weapon Damage | Server rule | As 1.8.9. | Swords add 4, axes 3, pickaxes 2 and shovels 1 to your damage, plus 0 for wood and gold, 1 for stone, 2 for iron and 3 for diamond. | The current values, where axes hit hardest. |
| Sharpness | Server rule | As 1.8.9. | Sharpness adds 1.25 damage per level. | 1, plus 0.5 per level above I. |
| Strength and Weakness | Server rule | As 1.8.9. | Strength multiplies your attack damage by 1 + 1.3 per level; Weakness takes 0.5. | Strength adds 3 per level; Weakness takes 4. |
| Armor | Server rule | As 1.8.9. | Each armor point takes 4% of any hit, without toughness. | Armor takes less of a big hit; toughness helps. |
| Protection Enchantments | Server rule | As 1.8.9. | The armor's protection enchantments add up with a random part, to at most 80% less damage. | A fixed amount per level, to at most 80%. |
| Natural Regeneration | Server rule | As 1.8.9. | From 18 food you heal 1 health every 4 seconds for 3 exhaustion; full food does not heal faster. | Full food heals quickly from saturation; the slow healing costs 6 exhaustion. |
| Enchanted Golden Apple | Server rule | As 1.8.9. | Regeneration V for 30 seconds and Absorption I, plus Resistance and Fire Resistance. You can craft it from eight blocks of gold and an apple. | Regeneration II for 20 seconds and Absorption IV, plus the same. You can only find it. |
| Splash Potions | Server rule | As 1.8.9. | They last three quarters as long as when you drink them. Whoever the bottle hits gets all of it, others less the farther away their feet are. | They last just as long. How much you get depends on how close your body is to where the bottle breaks. |
| Potion Durations | Server rule | As 1.8.9. | Poison II lasts 22.5 seconds, and the long Poison and Regeneration last 2 minutes. | 21.6 seconds, and 1.5 minutes. The others last as long in both. |
| Sword Blocking | Server rule | As 1.8.9. | Using a sword blocks: you take about half the damage, before armor. | Swords cannot block. |
| Fishing Rod Hits | Server rule | As 1.8.9. | A bobber hurts the mob it hits by 0, which knocks it back, and then hooks it. Players ignore damage of 0, so they are neither pushed nor hooked, as in vanilla 1.8.9. | The bobber only hooks what it hits. |
| Fishing for Items | Server rule | As 1.8.9. | A bobber flies through dropped items. | It hooks them, and reeling in pulls them to you. |
| Treasure in Open Water | Server rule | As 1.8.9. | You can fish for treasure in any water, even a single block of it. | Only where the bobber has water two blocks around it and one below, and nothing but air and lily pads above. |
| Punch Resistance | Server rule | As 1.8.9. | An arrow from a bow with Punch pushes everyone equally far. | It pushes those who resist knockback less, and iron golems not at all. |
| Throwing on the Move | Server rule | As 1.8.9. | Arrows and thrown items fly as if you stood still. | They also have your own speed, so they fly farther when you run forward, and to the side when you walk sideways. |
| Projectile Spread | Server rule | As 1.8.9. | Arrows and thrown items mostly miss by a little, but once in a while by a lot. | They never miss by more than a fixed amount, which is about twice what they usually do. |
| Ender Pearl Cooldown | Server rule | As 1.8.9. | You can throw the next ender pearl at once. In creative mode you cannot throw any. | You can throw the next one after a second, which a bar on the item shows. Creative mode can throw them too. |
| Slime Block Bounces | Server rule | As 1.8.9; there are no slime blocks. | You bounce as fast as you fell. Dropped items stay on slime blocks. | You bounce a little higher, by where in the tick you landed. Dropped items bounce too. |
| Bouncy Beds | Server rule | As 1.8.9. | You land on a bed as on any block. | Beds throw you back up, lower than slime blocks do, unless you sneak. |
| Falling Through Water | Server rule | As 1.8.9. | Water takes away your fall if you are in it when a tick starts or ends, so a fast fall through a thin layer of it can still hurt. | Water you pass through within a tick takes it away too. |
| Fall Damage | Server rule | As 1.8.9. | The way you fall in the tick you land in does not count, and the damage is rounded up. | The whole fall counts, and the damage is rounded down. |
| Soft Landing | Server rule | As 1.8.9. | Landing on hay bales or beds hurts like landing on any block. | Hay bales take away 80% of the damage, and beds halve the height you fell. |
| Respawn Protection | Server rule | As 1.8.9. | Nothing hurts you for three seconds after you join or respawn. | Only until your game has loaded the world. |
| Bed Respawn Point | Server rule | As 1.8.9. | Once you have slept in it. | As soon as you click it, by day too. |
| Trampling Farmland | Server rule | As 1.8.9. | Every mob and player who falls on farmland may turn it into dirt. | Those as small as chickens, rabbits, and bats do not. |
| Air Refill | Server rule | As 1.8.9. | Above the water, you get all of your air back at once. | You get it back bit by bit, all of it within 3.75 seconds, and under water too with Water Breathing. |
| Monster Spawn Light | Server rule | As 1.8.9. | At most light level 7, so torches protect a small area. | No light from blocks at all, except in the Nether. A torch protects everything it lights. |
| Skeletons with Bows | Server rule | As 1.8.9. | They stand still. The closer you are, the faster they shoot, and the weaker. | They circle around you, back off when you come close, and always shoot at full power, about every three seconds, or two on hard difficulty. |
| Baby Zombies in Sunlight | Server rule | As 1.8.9. | Baby zombies do not burn by day. | They do, like the others. |
| Experience Orb Merging | Server rule | As 1.8.9. | Each orb stays an entity of its own. | Orbs of the same value merge. You still collect them one by one. |
| Editing Signs | Server rule | As 1.8.9. | A sign keeps its text once you are done with it. | A right click lets you change it. Signs that run commands stay as they are. |
| Chat Length | Server rule | As 1.8.9. | 100 characters. Servers hold back longer messages. | 256 characters. |
| Boats | Server rule | As 1.8.9. | One passenger. The boat turns to where they look, and breaks when it hits something fast. | Room for two. The left and right keys each move one oar, and the boat is faster and does not break. The passenger in front rows. |
| Position Precision | Server rule | As 1.8.9. | The server tells you where others are to 1/32 of a block, once they moved by 1/8 along an axis or every 3 seconds, so you see them up to 1/8 of a block off. | To 1/4096 of a block, at almost every move. |
| Arrows in Water | Server rule | Arrows keep 80% of their speed each tick in water, so they go twice as far. | As 26.4.1. | Arrows keep 60% of their speed each tick in water. |
| Food in Peaceful | Server rule | Peaceful difficulty only restores health. | As 26.4.1. | Peaceful difficulty restores health and food. |

Weapon Damage applies from the next time you or a mob take the weapon in hand, and Strength and Weakness from the next time they start; item tooltips show the chosen weapon damage at once.

### Blocks and Sounds

Details: [docs/behavior.md](docs/behavior.md#blocks-and-sounds)

| Feature | Kind | 1.7.10 | 1.8.9 | 26.4.1 |
| --- | --- | --- | --- | --- |
| Ladder Shape | Server rule | As 1.8.9. | Ladders are 2/16 of a block thick. | 3/16 thick. |
| Lily Pad Shape | Server rule | As 1.8.9. | Lily pads are the whole block wide and 0.25/16 high, and boats pass through them. | 14/16 wide and 1.5/16 high. |
| Farmland Shape | Server rule | As 1.8.9. | Farmland collides as a whole block, so you stand 1/16 above it. | You stand on its top, 15/16 high. |
| Pane and Bars Shape | Server rule | As 1.8.9. | A glass pane or iron bars that connect to nothing are a cross the whole block wide. | They are a thin post. |
| End Portal Frame Shape | Server rule | As 1.8.9. | The eye on an end portal frame is 6/16 wide, and the outline leaves it out. | It is 8/16 wide. |
| Brewing Stand Shape | Server rule | As 1.8.9. | A brewing stand's base is the whole block wide, and its outline is only the base. | The base is 14/16 wide. |
| Cauldron Shape | Server rule | As 1.8.9. | A cauldron's floor is 5/16 high, with no gaps under it. | The floor is 4/16 high, on legs. |
| Hopper Shape | Server rule | As 1.8.9. | A hopper has a solid base 10/16 high, with the bowl's floor on it. | It has a narrow funnel below a bowl whose floor is 11/16 up. |
| Anvil Shape | Server rule | As 1.8.9. | An anvil is one box, 12/16 wide. | It has a base, a waist, and a top 10/16 wide. |
| Aiming at Crops | Client feel | As 1.8.9. | Your crosshair only hits the lowest 4/16 of a crop's block, at any age. | It hits crops as high as they look. |
| Aiming at Fences and Walls | Client feel | As 1.8.9. | One box around every connection, so your crosshair also hits the empty corners between them. | Only the post and the parts it connects with. |
| Aiming at Redstone Wire | Client feel | As 1.8.9. | Your crosshair hits redstone wire anywhere on the floor of its block. | Only in the middle and on the sides it connects to. |
| Aiming at Small Blocks | Client feel | As 1.8.9. | Flowers are hit in the middle of the block, even if they are drawn beside it; torches, saplings, levers, tripwire hooks, vines on several sides, and rails on slopes in a bigger box. | Closer to how they look. |
| Outline of Stairs | Display | As 1.8.9. | The outline goes around the whole block, although you aim at the steps. | It follows the steps. |
| Free Trapdoors | Server rule | As 1.8.9. | Only at the side of a block. They fall when that block is gone. | Anywhere, also on the floor, below a ceiling, and in the air next to other blocks. |
| Placing Without Support | Server rule | As 1.8.9. | They need a solid block below to be placed, and flower pots fall without it. | They can be placed anywhere, also in the air next to other blocks. |
| Attaching to Glass | Server rule | As 1.8.9. | Mostly opaque blocks. Glass, ice, sea lanterns, and other see-through blocks do not. | Every block whose face there is whole, such as glass, except leaves. |
| Chests Side by Side | Server rule | As 1.8.9. | All chests next to each other, so there is no place next to a large one. | The ones that you put next to each other without sneaking. Others stay apart, also next to a large one. Sneak and click a chest to put one next to it. |
| Aiming With Full Buckets | Server rule | As 1.8.9. | A full bucket ignores blocks you can walk through, so it pours behind grass and flowers. | It aims at what your crosshair is on, so it pours next to or on top of them. |
| Waterlogged Blocks | Server rule | As 1.8.9. | A block takes the place of water, and rails are washed away. | A block put into a water source keeps the water, which flows out of it. Buckets fill and empty blocks, unless you sneak. Broken ones leave the water behind. |
| Light in Water | Server rule | As 1.8.9. | Each block of water or ice takes away 3 light levels, so it is dark five blocks below the surface. | Each takes away 1, so light reaches 15 blocks down. When you change this, the light around you follows within seconds. |
| Bubble Columns | Server rule | As 1.8.9. | The water above soul sand and magma blocks is like all other water. It neither moves anything nor has bubbles, and you drown in it. | Bubbles lift players, mobs, items, and boats above soul sand and pull them down above magma blocks. Everyone can breathe in them. |
| Mining Fatigue | Server rule | Each level takes away 20% of the breaking speed, all of it from level V on. | Mining Fatigue III and IV slow breaking ten times as much as now. | Each level multiplies the breaking speed by 0.3. |
| Click Precision | Client feel | As 1.8.9. | The server learns where you clicked a block in sixteenths, rounded down, so a slab placed a little above the middle of a side can go to the bottom half. | The server learns the exact point. |
| Attack Sounds | Display | As 1.8.9. | Hitting plays no sound of its own. | Strong, weak, sweeping, critical, and knockback hits each have a sound. |
| Armor Sounds | Display | As 1.8.9. | Putting on armor is silent. | Each armor material has a sound. |
| Mining While Using Items | Client feel | Holding attack keeps breaking blocks while you block, eat, or draw a bow, swinging your arm, and you can start to use an item while mining. | As 26.4.1. | Mining stops while you use an item, and you cannot use one while mining. |
| Spawner Mob | Display | As 1.8.9. | A spawner draws every mob at the same size, lower in the cage. | Large mobs are shrunk to fit. |
| Beacon Beam | Display | As 1.8.9. | A beacon's glow is wider, the beam turns a little slower, keeps its width from afar, and ends at the top of the world. | It widens from afar and reaches far into the sky. |
| End Portal Surface | Display | As 1.8.9. | Sixteen layers on the portal's top only, whose texture shifts as you move, as if they lay deep below. | A pattern fixed on the screen, on the top and the bottom. |
| Carpets and Cakes | Server rule | Carpets have no height to stand on, and cakes are 7/16 high. | As 26.4.1. | Carpets are 1/16 high, and cakes 8/16. |

### Animations

Details: [docs/behavior.md](docs/behavior.md#animations)

| Feature | Kind | 1.7.10 | 1.8.9 | 26.4.1 |
| --- | --- | --- | --- | --- |
| Held Items in First Person | Display | Items sit further left, most of all fishing rods and swords in a block-hit; blocks are turned by 90 degrees, so furnaces, pumpkins, and chests show their backs. | Fishing rods are held like other items, a little higher; trapdoors and daylight detectors a little lower, and pressure plates in the middle of their space. Furnaces, pumpkins, and chests show a side, and fence gates are turned by 90 degrees. | Fishing rods are held lower and further in, and blocks with a front face you. |
| Held Items in Third Person | Display | Every item sits differently, a fishing rod that is cast looks like a stick, and arms that block with a sword do not follow the head. | Flat items in other players' and mobs' hands face the other way, bows are larger, and fishing rods, fences, fence gates, buttons, anvils, carpets, pressure plates, and chests sit differently. Arms that block with a sword do not follow the head. | The positions since 1.9. |
| Sneaking Held Item | Display | As 26.4.1. | A sneaking player's item slides along the arm, about half a pixel out of the hand. | It stays in the hand. |
| Sneaking Bodies | Display | As in 1.8.9, but everyone is drawn 3/16 higher, so other players stand on the ground. | Your sneaking body is not drawn lower in third person and in the inventory; only other players are. | You are drawn 2/16 lower too. |
| Hand Dip on Use | Display | As 1.8.9. | Your hand only dips when a use changes the item or uses it up, so not when you block, eat, draw a bow, or cast a rod. | It dips at every use. |
| Swing on Use | Display | As 1.8.9. | Your arm only swings for clicks on blocks, fishing rods, and lighting creepers, so not when you throw an item, fill a bucket, or feed an animal. Other players still see it swing. | It swings for most uses. |
| Swing on Drop | Display | As 1.8.9. | Your arm does not swing when you drop an item. Other players still see it swing. | It swings. |
| Hand on Item Changes | Display | Your hand stays up when the count, name, or enchantments of the item in it change, such as after picking up more blocks. | As 26.4.1. | Your hand goes down and up again whenever the item in it changes, such as after picking up more blocks. |
| Fishing Line | Display | In first person, the line starts further ahead of your eyes than in 1.8.9; in third person, slightly further from the body. | In first person, the line starts at a fixed point near your eyes, whatever your field of view. | It starts at the tip of the rod on your screen. |
| Hurt Tint | Display | Hurt and dying mobs and players turn 40% red. | As 26.4.1. | Hurt and dying mobs and players turn 30% red. |
| Enchantment Glint | Display | The stripes are wide and dim on held items, and bright in screens. | Two layers of upright stripes move quickly against each other over enchanted items and armor. | One slow pattern of crossed stripes. |
| Potion Glint | Display | As 1.8.9. | Those with an effect do. | Only enchanted ones do. |
| Potion Colors | Display | As 1.8.9. | The older colors, some of which are hard to tell apart. | Brighter colors that differ more. |
| Particles of Several Effects | Display | As 1.8.9. | All particles have one color, mixed from those of the effects. | Each particle has the color of one of the effects, and there are half as many. What others have is only known for sure in singleplayer and on servers with this mod. |
| Block and Item Textures | Display | As 1.8.9. | As they looked then, also chests, signs, beds, and armor. What 1.8.9 did not have is in the same style if Minecraft has such a texture. | The textures drawn anew for 1.14 and later. |
| Mob Textures | Display | As 1.8.9. | As they looked then. Players without a skin of their own are Steve or Alex. Rabbits, bats, and young animals keep theirs, because their models are different now. | The textures drawn anew for 1.14 and later. |
| Item Pickup | Display | An item you pick up flies to 1.12 blocks above your feet, but one that others pick up to half a block below their feet. | An item that is picked up flies to half a block above the feet. | It flies to the middle of the body, 0.81 blocks above your feet. |
| Thrown Items | Display | As 26.4.1. | Snowballs, ender pearls, potions, and other thrown items are 1/8 of a block lower and mirrored. | They look as in your inventory. |
| Fireballs | Display | As 1.8.9. | The fireballs of ghasts are 2 blocks wide and those of blazes half a block, and they look equally bright from every side. | They are a quarter smaller, and darker from some sides. |
| Dropped Items | Display | Dropped flat items and blocks both touch the ground, and stacks show other numbers of copies. | Dropped flat items touch the ground, blocks stay 1/8 of a block above it, and flat copies in a stack are lined up. | All stay 1/16 above the ground, and copies in a stack are shifted at random. |
| Flat Dropped Items | Display | With fast graphics, dropped flat items are sprites that always face you. Fast graphics were an option, so presets leave this alone. | As 26.4.1. | Dropped flat items spin and have depth. |
| Bits of Broken Blocks | Display | As 1.8.9. | 64 bits from the whole cube, even for a torch or a slab. | From the shape of the block, so a slab has half as many, and a torch bursts where it was. |
| Damage Hearts | Display | As 1.8.9. | None. | A hit that costs more than one heart lets as many dark hearts jump out of the target. |
| Body Turning | Display | As 1.8.9. | Up to 75 degrees; from 50 on, the body slowly comes along. Who walks backwards shows their side. | 50 degrees, and 15 while blocking. The body then follows at once, and faces ahead when walking backwards. |
| Capes | Display | As 1.8.9. | They swing without limits, cut into chestplates, and hang away from the back of who sneaks. | They rise at most until they are nearly level and swing by at most 10 degrees, lie over chestplates, and follow the back when it bends or turns. |
| Name Tags | Display | As 1.8.9. | A little larger. Through blocks they are hardly seen. Those of sneaking players hang a quarter of a block lower, without a score, and those of baby animals are lower, too. | A sixteenth smaller, and never quite dark. Through blocks they are half as strong as in the open, and so are those of sneaking players, which stay at the same height and keep their score. |
| Swing While Using Items | Display | The first-person swing turns the item in its blocking, eating, or bow pose. | As 26.4.1. | The pose for blocking, eating, or drawing a bow stays still. |

### HUD and Screens

Details: [docs/behavior.md](docs/behavior.md#hud-and-screens)

| Feature | Kind | 1.7.10 | 1.8.9 | 26.4.1 |
| --- | --- | --- | --- | --- |
| Effect Icons on the HUD | Display | As 1.8.9. | The HUD shows no effect icons; effects are only listed in the inventory. | Icons in the top right corner. |
| Effect List in the Inventory | Display | As 1.8.9. | The inventory moves right and lists your effects on its left. | The list is on the right, shortened when narrow. |
| Recipe Book | Display | As 1.8.9. | The inventory, crafting table, and furnaces have no recipe book or its button. | A button opens the recipe book. |
| Offhand Slot | Display | As 1.8.9. | The hotbar shows no offhand slot; the offhand still works. | It is shown while you hold something in it. |
| Heart Flash | Display | Your hearts flash twice within half a second of damage, without the hearts you lost, and not when you heal. | As 26.4.1. | Your hearts flash for a second after damage, and half a second if you heal in that time, with the lost hearts shown. |
| Hunger Bar in Vehicles | Display | As 1.8.9. | The hunger bar is hidden in every vehicle, also in boats and minecarts. | Only the health of a mount takes its place. |
| Air Bubbles | Display | As 1.8.9. | Air bubbles show only underwater, without empty bubbles or a popping sound. | They also show while your air refills, with empty bubbles and a sound. |
| Crosshair in Third Person | Display | As 1.8.9. | The crosshair is drawn in third person too. | Only in first person. |
| Chat Position | Display | As 1.8.9. | The chat ends 28 pixels above the bottom of the screen, next to the hearts. | 40 pixels, above the hearts and the armor. |
| Player List | Display | The list you see while you hold its key (Tab) is a grid with a slot for every player the server has room for, without heads, a header, or a footer. | As 26.4.1. | The list you see while you hold its key (Tab) shows only the players who are there, with their heads, and the server's header and footer. |
| Durability Bar | Display | As 1.8.9. | A damaged item's bar goes from red to green through olive, over a dark track. | It goes from red to green through yellow. |
| Tooltip Attributes | Display | As 1.8.9. | Tooltips list attributes as blue "+N" lines, the item's own amounts with Sharpness counted, and leave out attributes 1.8.9 did not have, such as the attack speed. | Green lines under a heading for the slot, with the base values added. |
| Held Item Name | Display | As 1.8.9. | The name that shows above the hotbar when you switch items is white. | It has the color of the item's rarity, as in the tooltip: enchanted items are light blue, for example. |
| Action Bar Shadow | Display | As 1.8.9. | Messages above the hotbar, such as what a jukebox plays, have no shadow. | They have one, so you can read them in front of something bright. |
| Boss Bars | Display | As 1.8.9. | One bar for all bosses, the health of the one drawn last. | One bar for each boss nearby, one below the other, purple for withers. |
| Screen Textures | Display | As 1.8.9. | Its title with the landscape behind it, dirt behind menus, and its buttons and icons. | The newer title, a blurred view behind menus, and a white frame around the button you point at. |
| Pick Block From Inventory | Client feel | As 1.8.9. | It only selects a block that is in your hotbar. | If the block is in the rest of your inventory, it swaps it into your hand. |
| Armor Swapping | Client feel | As 1.8.9. | Nothing. You have to take off the other piece first. | It swaps the two. |

### Block-Hitting

To block-hit as in 1.7.10, choose the All 1.7.10 preset, or set Mining While Using Items, Swing While Using Items, and Held Items in First Person to 1.7.10, and Sword Blocking, Hand Dip, and Hand Dip on Use to 1.8.9. As in 1.7.10, your arm swings at blocks while you block; clicks at players or in the air do nothing until you stop blocking.

If you want to see a swing for those clicks too, check **Swing on Clicks** next to Swing While Using Items. No Minecraft version did this: the swing is only drawn on your screen, hits nothing, and is not sent to the server, so other players do not see it.

## Installation

1. Install [Fabric Loader](https://fabricmc.net/use/) and [Fabric API](https://modrinth.com/mod/fabric-api).
2. Download the jar from this repository's [Releases](https://github.com/urntt/version/releases) page. Each release supports a single Minecraft version, shown after the `+` in its version number. For example, `1.0.0+26.4.1` is for Minecraft 26.4.1.
3. Put the jar into your `.minecraft/mods` folder. To let a server apply and suggest versions, also put it, with Fabric API, into the server's `mods` folder.

These mods are optional:

- [Mod Menu](https://modrinth.com/mod/modmenu) opens the mod's configuration screen from its mod list.
- [OneConfig](https://modrinth.com/mod/oneconfig) can manage the mod's settings; see the OneConfig mode under [Usage](#usage).
- [ViaFabricPlus](https://modrinth.com/mod/viafabricplus) connects you to servers of older versions; see [Old servers with ViaFabricPlus](#old-servers-with-viafabricplus).

## Usage

The mod adds two key bindings in **Options → Controls → Key Binds**, both unbound by default:

- **Toggle version** turns the mod on or off and shows the new state on the action bar. While it is off, everything behaves like the current release. On a server without the mod that the multiplayer mode rules out, it says that only the display features change there.
- **Open version Settings** opens the configuration screen. With Mod Menu installed, you can also open it from the mod list, and with OneConfig installed, from the **Original menu** link on the mod's OneConfig page.

The configuration screen, from top to bottom:

- **Mode.** **Disabled**: every feature behaves like the current release, and the toggle key changes nothing. **Custom**: the settings on the screen apply. **OneConfig**, only offered when OneConfig is installed: the settings on the mod's OneConfig page apply. Until you choose a mode, OneConfig mode applies when OneConfig is installed and custom mode otherwise.
- **[Presets](#presets).** **All 26.4.1**, **All 1.8.9**, and **All 1.7.10** set every feature at once. You can still change each one afterwards.
- **version.** The main toggle, the same one the toggle key switches.
- **One section per category**, with a button per feature that chooses its version. Its tooltip explains the feature, how the chosen version behaves, and its [kind](#kinds). Next to client feel and server rule features, the **Follow Server** checkbox decides whether a server with the mod chooses the version for you (checked by default). Clear it to keep your own choice, even though your game and the server then disagree. Next to Swing While Using Items, the **[Swing on Clicks](#block-hitting)** checkbox adds a swing no Minecraft version had; it can only be changed while that feature is on 1.7.10.
- **Textures of 1.8.9** shows how many of [the files](#textures-of-189) the mod has found, and opens the screen to download the rest.
- **Defaults**, **Reset to Default**, and **Multiplayer**, as in the author's other mods: the state of the main toggle a reset restores in singleplayer and on servers, whether every world or the first world after restarting the game starts from it, and the **Multiplayer Mode** (**Disabled** by default, **Whitelist**, or **Blacklist**) with its **Server List**, which decides on which servers without the mod the client feel and server rule features may work.

In OneConfig mode, the mod's own screen shows OneConfig's values greyed out, with a button that opens the mod's OneConfig page. That page has the main toggle, the presets, a button for the [textures of 1.8.9](#textures-of-189), the version and **Follow Server** settings of every feature, and **Swing on Clicks**. The main toggle is off at first, and the toggle key switches it. There are no defaults, reset rules, or multiplayer settings: once you turn the main toggle on, the features apply in singleplayer and on every server. Use OneConfig's profiles to vary them by server. If you remove OneConfig, the custom settings apply until you install it again or choose another mode.

The mod's own settings are saved to `config/version.json` as soon as you change them, and OneConfig's to its own `version-oneconfig.json`. In singleplayer, and in worlds you open to LAN, the world follows your own choices; players who join your LAN world receive them as suggestions.

## Textures of 1.8.9

[Block and Item Textures](docs/behavior.md#textures-of-189), [Mob Textures](docs/behavior.md#textures-of-189), and [Screen Textures](docs/behavior.md#textures-of-189) bring back how 1.8.9 looked. Minecraft still has most of these textures built in, as the resource pack Programmer Art. 71 are missing there, such as wool, doors, water, and the title. They belong to Mojang, so the mod does not contain them:

1. If a launcher has installed Minecraft 1.8.9 on your computer, the mod copies them from there when the game starts. This works with the official launcher, Prism Launcher, and MultiMC.
2. Otherwise, the mod asks whether it may download them from Mojang's server, as soon as you use one of these features. That is less than 400 kilobytes; the whole game is not downloaded. You are asked once, and you can open the same screen from the settings at any time.
3. Without them, those few look as they do in the current release.

Your own resource packs go over these textures. The files are kept in `legacy-textures` in the game's folder. Delete that folder to remove them and to be asked again. Servers do not need any of this.

## Servers

A dedicated server with the mod applies the server rule features to everyone, and sends its versions of the client feel and server rule features to players who have the mod. Its settings are in `config/version-server.json`, which lists every feature; every feature starts on the current release.

The mod adds subcommands to vanilla's `/version`, which keeps its own output when run without arguments. On a dedicated server vanilla requires gamemaster permission (level 2) for `/version`, and so do the subcommands:

| Command | Effect |
| --- | --- |
| `/version rules` | Lists the server's version of each feature it suggests. |
| `/version set <feature> <version>` | Sets one feature, for example `/version set velocity_cutoff 1.8.9`. |
| `/version preset <version>` | Sets every feature to how `1.7.10` or `1.8.9` behaved, or to `current`. |
| `/version reload` | Reads `config/version-server.json` again. |

In singleplayer and LAN worlds, the world follows the host's settings screen instead, and the commands that change settings say so.

### Players of 1.8.9

1.8.9 clients can join if the server has [ViaFabric](https://modrinth.com/mod/viafabric), [ViaVersion](https://github.com/ViaVersion/ViaVersion), [ViaBackwards](https://github.com/ViaVersion/ViaBackwards), and [ViaRewind](https://github.com/ViaVersion/ViaRewind). They can also join through [ViaProxy](https://github.com/ViaVersion/ViaProxy) in front of the server, or with [ViaForge](https://github.com/urntt/ViaForge) 4.5.0 or newer in their own game. The original [ViaForge](https://github.com/urntt/ViaForge) is no longer updated, and servers of 26.3 and later sometimes disconnect its players. All of these translate whatever 1.8.9 lacks into something similar. If the server has this mod, it tells players who have the mods for 1.8.9 what the translation loses:

- With [version for 1.8.9](https://github.com/urntt/version-forge): what other players hold in the offhand, how they use it, who is left-handed, and lingering clouds.
- With [version-extra](https://github.com/urntt/version-extra): the entities, blocks, sounds, songs, and effects that this mod adds to 1.8.9, such as thrown tridents, barrels, and concrete, are shown as what they are.

This needs no settings, changes nothing about how the game works, and other players are not affected.

Without this mod, a server with [ViaFabric](https://modrinth.com/mod/viafabric) currently lets players of 1.16.5 and older time out 30 seconds after they join, because ViaBackwards answers a question of Fabric API before Fabric API listens for the answer. The mod notices when that happens, and passes the answer on in time. Players whose answer comes as usual are not affected.

### Old servers with ViaFabricPlus

While ViaFabricPlus connects you to a server of 1.8.x or older, the mod treats that server as one that suggests how 1.8.9 behaved, or 1.7.10 if the server is older than 1.8, for every client feel and server rule feature, so the [multiplayer mode](#usage) does not apply there. You can still decline each suggestion with **Follow Server**.

ViaFabricPlus already reproduces many of these behaviors itself, such as the velocity cutoff, sneaking, water movement, sword blocking, and most block shapes. The mod leaves those to it on the servers ViaFabricPlus applies them to, so nothing is applied twice, and your own choice for them has no effect there. [docs/behavior.md](docs/behavior.md#viafabricplus) lists them. Everything else, such as the camera, the animations, and the HUD, keeps following the mod.

## Development

Building requires the JDK version set by `java_version` in `gradle.properties`.

```bash
./gradlew build
```

The jar is written to `build/libs/`.

Run the client game tests, which start Minecraft and measure every feature in each of its versions in singleplayer and on a local dedicated server, and check the configuration, the settings screen and its tooltips, the key bindings, the server's suggestions, the command, and the multiplayer modes:

```bash
./gradlew runClientGameTest
```

The game tests need a display. On a headless Linux machine, run them under Xvfb. Xvfb offers no sRGB-capable OpenGL visuals, so install Mesa's Vulkan driver (`mesa-vulkan-drivers` on Ubuntu), which renders on the CPU. The test run lets the game's Vulkan backend use such a CPU device, which it skips otherwise:

```bash
xvfb-run -a -s "-screen 0 1920x1080x24" ./gradlew runClientGameTest
```

Screenshots taken by the tests are saved to `build/run/clientGameTest/screenshots/`.

The build also downloads the client of 1.8.9 from Mojang and checks its SHA-1, because the tests compare the [textures](#textures-of-189) with it. They never start it, and it is not part of the mod.

The multiplayer tests start a local dedicated server, so the test setup in `build.gradle` accepts the [Minecraft EULA](https://aka.ms/MinecraftEULA) for that test server.

To run them with OneConfig installed, which also checks OneConfig mode, add `-PoneConfigRuntime=true`:

```bash
./gradlew runClientGameTest -PoneConfigRuntime=true
```

To run them with ViaFabricPlus installed, add `-PviaFabricPlusRuntime=true`. The build then also downloads Mojang's 1.8.9 server, checks its SHA-1, and the tests start it on your computer, accept the Minecraft EULA for it, and connect to it through ViaFabricPlus:

```bash
./gradlew runClientGameTest -PviaFabricPlusRuntime=true
```

## License

[MIT](LICENSE)

## 中文

[English](#english) | 中文

一个 Minecraft: Java Edition 的 Fabric 模组。游戏手感的每一部分都可以单独选择按哪个 Minecraft 版本的样子运行，并且可以自由组合。第一个目标是在最新版里还原 Minecraft 1.8.9 的手感，包括移动与姿态、视角与鼠标、攻击、放置和挖掘方块、第一人称动画、HUD、服务器的战斗与生存规则、方块碰撞箱和音效。

- 每项[功能](#功能)都可以单独设为 1.8.9 或当前版本的行为，有些还可以设为 1.7.10 的，[预设](#预设)可以一次设置全部功能。[docs/behavior.md](docs/behavior.md)（英文）列出了在各版本的代码里核实过的每一处差异。
- 所有功能默认都是当前版本的行为，装上模组后，在你选择之前什么都不会改变。
- 模组在单人游戏和服务器上都能单独使用。[服务器](#服务器)也可以安装它：服务器会对所有玩家应用服务端规则，并把自己的设置作为建议发给装了模组的玩家，玩家可以逐项选择接受或不接受。
- Minecraft 1.8.9 另有两个 Forge 模组：[1.8.9 版 version](https://github.com/urntt/version-forge) 把新版本的行为带到 1.8.9，[version-extra](https://github.com/urntt/version-extra) 加入新版本的方块和物品。

**目录：** [风险](#风险) · [功能](#功能) · [安装](#安装) · [使用](#使用) · [1.8.9 的材质](#189-的材质) · [服务器](#服务器) · [开发](#开发) · [许可证](#许可证)

## 风险

**在多人游戏中使用前请先阅读。**

- **反作弊。** 许多功能会改变你的移动方式、攻击时机、攻击能打到哪些实体，以及你和方块的碰撞。运行反作弊系统的服务器可能会检测到这些改动，导致你的移动被拉回、被踢出或被封禁，使用这些功能也可能违反服务器规则。该模组不会尝试隐藏自己或绕过任何反作弊系统。请先查看各服务器的规则，并自行承担在多人游戏中使用的风险。
- **在服务器上默认禁用。** 在没装该模组的服务器上，所有会改变移动、时机、命中判定或服务端规则的功能都保持关闭，直到你在[多人游戏设置](#使用)中允许该服务器。只改变画面或声音的功能不受限制。有两种例外：在 [OneConfig 模式](#使用)下，模组默认关闭，你在 OneConfig 里打开后会在所有服务器上生效；用 [ViaFabricPlus](https://modrinth.com/mod/viafabricplus) 连接 1.8.x 或更早版本的服务器时，各项功能会按[该服务器所期望](#用-viafabricplus-连接旧版服务器)的 1.8.9 生效，如果想保留自己的选择，请关闭对应功能的**跟随服务器**。
- **与服务器不一致。** 如果你选择了和服务器不同的版本，或者不接受服务器的建议，你的游戏和服务器会按不同的规则运行，可能出现被拉回、方块重新出现、攻击不生效或被卡住等问题。
- **服务端规则影响所有人。** 在开启了服务端功能的服务器或世界里，规则会对所有玩家和生物生效，例如战斗平衡、护甲、生命恢复和金苹果。
- **不是旧版游戏本身。** 旧版行为是在当前版本的游戏里复刻的，并不是运行旧代码，所以有些细节无法完全相同。[docs/behavior.md](docs/behavior.md) 逐项说明了这些细节。
- **其他模组。** 修改同样内容的模组（例如战斗、动画或协议类模组）可能与该模组冲突。

## 功能

每个部分一张表：[移动](#移动)、[视角与鼠标](#视角与鼠标)、[攻击手感](#攻击手感)、[服务端战斗与生存](#服务端战斗与生存)、[方块和音效](#方块和音效)、[动画](#动画)、[HUD 与界面](#hud-与界面)，和设置界面的分节一样。各列按版本从旧到新排列；26.4.1 就是不装模组时的样子。[docs/behavior.md](docs/behavior.md)（英文）详细说明了每一项。

### 类别

每项功能都有一个类别，决定它在哪里生效：

- **显示**类功能只改变你看到、听到的内容或鼠标手感，在哪里都生效。
- **客户端手感**类功能改变你的移动、时机或命中。在没装模组的服务器上受[多人游戏模式](#使用)限制；[装了模组的服务器](#服务器)会给出建议的版本。
- **服务端规则**类功能由服务器计算。在装了模组的服务器上，服务器的设置对所有人生效。

### 预设

预设把每项功能都设成某个版本的样子：**全部 1.7.10**、**全部 1.8.9** 或**全部 26.4.1**。之后仍可以逐项修改。两个版本一样时，功能只提供其中较新的那个，旧版本那一列会写明；旧版本的预设这时会用较新的那个，例如“全部 1.8.9”会让“受伤变红”保持 26.4.1。

### 移动

详细说明（英文）：[docs/behavior.md](docs/behavior.md#movement)

| 功能 | 类别 | 1.7.10 | 1.8.9 | 26.4.1 |
| --- | --- | --- | --- | --- |
| 小速度归零 | 客户端手感 | 和 1.8.9 一样。 | 速度的每个方向分别在低于每刻 0.005 格时归零，所以最高跳 1.24919 格。 | 水平速度低于 0.003 时归零，竖直速度低于 0.003 时归零，所以最高跳 1.25220 格。 |
| 碰撞顺序 | 客户端手感 | 和 1.8.9 一样。 | 方块先挡住上下方向的移动，再挡东西方向，再挡南北方向。 | 先上下，再先处理移动得更多的那个方向。斜着走进墙角时，停下的位置不同。 |
| 上台阶 | 客户端手感 | 和 1.8.9 一样，但只能走上不高于 0.5 格的方块。 | 从移动前的位置把你抬高 0.6 格，所以紧贴着一整格方块落地时会走上去。 | 从落地后的位置依次尝试附近方块的顶面，所以会停在整格方块前面。 |
| 潜行边缘 | 客户端手感 | 和 1.8.9 一样。 | 潜行只在站在地面上时防止掉落，并且可以走下到下方一格以内的任何东西上。 | 潜行时只能往下走 0.6 格，刚离开地面时也生效。 |
| 脚下方块 | 客户端手感 | 和 1.8.9 一样。 | 地面有多滑，由身体中心正下方的方块决定，即使你其实站在别的方块上。中心悬空站在冰的边上时，滑得和在普通方块上一样远。 | 由实际托住你的方块决定。 |
| 跳跃爬梯子 | 客户端手感 | 和 1.8.9 一样。 | 只有贴着梯子往前走才会往上爬。 | 按住跳跃也会往上爬。 |
| 位置更新 | 客户端手感 | 和 1.8.9 一样。 | 你移动 0.03 格后，或者每秒一次，游戏才把你的位置告诉服务器。 | 移动 0.0002 格后，或者每秒一次。 |
| 疾跑：撞墙 | 客户端手感 | 和 1.8.9 一样。 | 碰到任何墙都会停止疾跑。 | 只有迎面撞墙才会停止；以很小的角度贴着墙擦过不会。 |
| 疾跑：减速输入 | 客户端手感 | 和 1.8.9 一样。 | 潜行或使用物品（比如拉弓）会停止疾跑。 | 它们只是让你不能开始疾跑。 |
| 疾跑：失明和浅水 | 客户端手感 | 和 1.8.9 一样。 | 失明和浅水都不会停止疾跑，在浅水里也能开始疾跑。失明只是让你不能开始疾跑。 | 两者都会停止疾跑，也让你不能开始疾跑。 |
| 疾跑：双击前进 | 客户端手感 | 和 1.8.9 一样，而且前进时连续松开两次潜行键也可以。 | 双击前进只在地面上才会开始疾跑，只有使用物品会让第一下作废。 | 空中也可以，往后走或潜行也会让第一下作废。 |
| 疾跑：限时 | 客户端手感 | 和 1.8.9 一样。 | 疾跑 30 秒后会自己停下，没按住疾跑键的话就变回走路。 | 可以一直疾跑。 |
| 潜行减速 | 客户端手感 | 和 1.8.9 一样。 | 按住潜行键时变慢，一松开就恢复，飞行时也一样。 | 按下后晚一刻才变慢，松开后晚一刻才恢复；飞行时潜行不会让你变慢。 |
| 潜行视线高度 | 服务端规则 | 你自己是 1.54 格，服务器上仍是 1.62 格，所以射出的箭比瞄准的位置稍高。 | 潜行时眼睛高 1.54 格，只比站立时低 0.08 格。 | 1.27 格。 |
| 潜行碰撞箱 | 服务端规则 | 和 1.8.9 一样。 | 潜行时仍然高 1.8 格，所以钻不进 1.5 格高的空隙。 | 潜行时高 1.5 格。 |
| 游泳和爬行 | 服务端规则 | 和 1.8.9 一样。 | 不会游泳也不会爬行：在水下疾跑，或者被卡在一格高的空隙里时，你仍然站着。 | 在水下疾跑会游泳，站着和潜行都容不下时会爬行。 |
| 水中下沉 | 客户端手感 | 和 1.8.9 一样。 | 下沉快 4 倍，最快每刻 0.1 格。 | 最快每刻下沉 0.025 格，疾跑时不下沉。 |
| 水中下潜 | 客户端手感 | 和 1.8.9 一样。 | 在水里按潜行键没有作用，只能自己慢慢下沉。 | 会往下潜，力度和按跳跃键上浮一样。 |
| 水中疾跑 | 客户端手感 | 和 1.8.9 一样。 | 水的阻力和走路时一样，所以在水里疾跑不会更快。 | 疾跑时水的阻力更小，在水里的速度几乎翻倍。 |
| 水流推力 | 客户端手感 | 和 1.8.9 一样。 | 流动的水总是沿水流方向用全力推你。 | 水浅于 0.4 格，或者碰到的几股水流方向不一致（比如在水流边缘）时，推得更弱。 |
| 水中爬梯子 | 客户端手感 | 和 1.8.9 一样。 | 在水里走向梯子不会往上爬。 | 和在陆地上一样能爬。 |
| 梯子上的活板门 | 客户端手感 | 和 1.8.9 一样。 | 爬到活板门下面就停住。 | 和下面的梯子在同一侧的打开的活板门，可以像梯子一样爬。 |
| 液体判定范围 | 客户端手感 | 和 1.8.9 一样。 | 水所在的方块要伸进你身体中间、离脚底和头顶都超过 0.4 格的部分才算，不管多深，比脚底低也算；岩浆还要离身体两侧超过 0.1 格。 | 高过你脚底的水和岩浆都算碰到你。 |
| 液体中跳跃 | 客户端手感 | 和 1.8.9 一样。 | 在水或岩浆里按住跳跃总是往上游，浅的地方也一样。 | 水或岩浆高出脚底不超过 0.4 格时，会从地上正常起跳。 |
| 液体中上岸 | 客户端手感 | 和 1.8.9 一样。 | 贴着上方有空间的墙时，不按跳跃也会被抬出水或岩浆。 | 只在按住跳跃或游泳时。 |
| 浅岩浆中的移动 | 客户端手感 | 和 1.8.9 一样。 | 浅岩浆让你下落和上升慢得和深岩浆一样。 | 深度不超过 0.4 格的岩浆慢得少一些，下沉也稍快。 |
| 岩浆流推力 | 客户端手感 | 和 1.8.9 一样。 | 流动的岩浆不会推你。 | 会沿着流向慢慢推你。 |
| 灵魂沙 | 客户端手感 | 和 1.8.9 一样。 | 碰到的每一块灵魂沙都让你减速，所以走在两块的接缝上减速两次。 | 只有脚下那一块让你减速一次。 |
| 移动途中的方块 | 客户端手感 | 和 1.8.9 一样。 | 只有移动结束时身处的方块才对你起作用，所以高速穿过蜘蛛网、梯子或藤蔓时不受影响。 | 移动路径上的每一个方块都起作用：穿过的蜘蛛网会让你停下，它和可攀爬的方块会抵消摔落。 |
| 实体推挤 | 服务端规则 | 和 1.8.9 一样。 | 生物相距 0.2 格就会互相推开，在梯子上也一样。没有东西会推动你。 | 生物碰到时才互相推开，在梯子上不会。生物和其他玩家也会推动你。 |
| 疾跑飞行 | 客户端手感 | 飞行时疾跑不会更快。 | 和 26.4.1 一样。 | 飞行时疾跑快一倍。 |

同时装了 urntt 的 [sprint](https://github.com/urntt/sprint) 模组时，两个模组改同一条规则的地方以 sprint 的设置为准：打开它的“潜行时可疾跑”后，潜行不会停止疾跑；打开“撞墙不停止疾跑”后，撞墙也不会。

### 视角与鼠标

详细说明（英文）：[docs/behavior.md](docs/behavior.md#camera-and-mouse)

| 功能 | 类别 | 1.7.10 | 1.8.9 | 26.4.1 |
| --- | --- | --- | --- | --- |
| 潜行镜头 | 显示 | 潜行时镜头一刻内降下去，再用几刻的时间升回来。 | 镜头立刻移动到视线高度，比如刚开始潜行时。 | 用几刻的时间平滑移动过去。 |
| 视角摇晃俯仰 | 显示 | 和 1.8.9 一样。 | 在空中时，视角摇晃还会让镜头上下倾斜，上升或下落越快倾斜越多。 | 不会。 |
| 受伤倾斜 | 显示 | 和 1.8.9 一样。 | 受伤时镜头总是往同一个方向倾斜。 | 倾斜方向取决于攻击来自哪边。 |
| 选目标延迟 | 客户端手感 | 和 26.4.1 一样。 | 点击瞄准的是你上一刻看着的方向，所以快速转身后还能打到刚转开的东西。 | 点击瞄准的是镜头看着的方向。 |
| 鼠标输入方式 | 显示 | 和 1.8.9 一样。 | 鼠标被锁定时，游戏读取光标位置，并在每帧把光标放回窗口中央，和 LWJGL 2 在 Windows 上一样，所以会套用 Windows 的指针速度和“提高指针精确度”。 | 游戏直接读取鼠标本身的移动（SDL3 相对模式）。 |
| 原始输入 | 显示 | 和 1.8.9 一样。 | 使用现在的输入方式时，也会套用系统的指针速度和加速（Windows 和 macOS）。 | 原始输入，不套用。 |
| 电影视角的时机 | 显示 | 和 1.8.9 一样。 | 电影视角每刻跟随一次鼠标，所以移动鼠标后最多晚一刻视角才开始转。 | 每帧都跟随，移动鼠标的那一帧就开始转。 |
| 视角摇晃的时机 | 显示 | 和 1.8.9 一样。 | 视角摇晃在你移动之后马上跟上速度。 | 晚一刻才跟上。 |
| 镜头前的水 | 显示 | 和 1.8.9 一样。 | 在水下时，一层水的材质盖住画面，不透明度是 50%。 | 不透明度是 10%。 |
| 水下的雾 | 显示 | 和 1.8.9 一样，但水下呼吸药水的帮助小一些。 | 在水下大约能看到 20 格远，有水下呼吸附魔或药水时更远。 | 一开始能看到 24 格，30 秒内逐渐到 96 格，和装备无关；在沼泽里稍近一些。 |
| 远处的雾 | 显示 | 和 1.8.9 一样。 | 遮住视距的最后四分之一。 | 只遮住最后十分之一；在那之前，每远一格雾就浓一点，视距 16 区块时最多到四分之一。 |
| 雨中的雾 | 显示 | 和 1.8.9 一样。 | 没有。 | 周围都有，越远越浓，64 格外大约盖住四分之一。几秒内出现和消失，只在照得到天光的地方有，从不下雨的地方只有一半。 |
| 下界和末地的雾 | 显示 | 和 1.8.9 一样。 | 两处都有，从几格外开始，到视距的一半为止，最远 96 格。 | 下界里总是从 10 格到 96 格，和视距无关。末地和主世界一样清楚，末影龙还在时才有雾。 |
| 岩浆里的雾 | 显示 | 和 1.8.9 一样。 | 大约一格，靠近世界底部时更暗。 | 一格，有抗火效果时五格，旁观者能看到视距的一半。颜色总是一样。 |
| 暗处的雾 | 显示 | 和 1.8.9 一样，但没那么暗，视距 16 区块时完全不变暗。 | 在洞穴里，雾会变暗：视距 8 区块时最多暗四分之三，16 区块时最多一半。 | 雾总是天空的颜色。 |
| 虚空雾 | 显示 | 在世界底部附近没有天光的地方，黑色的雾会围过来：大约从底部以上 25 格开始，到最底下只能看到 5 格。创造模式、超平坦世界、下界和末地除外。 | 没有。 | 没有。 |
| 虚空粒子 | 显示 | 主世界最底下 7 层的空气里飘着灰色的小点，超平坦世界除外。 | 没有。 | 没有。 |
| 光的颜色 | 显示 | 和 1.8.9 一样。 | 方块的光弱的地方偏黄，完全没有光的地方是深灰色。 | 方块的光在中间亮度时偏暖，最亮和最暗处偏白。夜晚更暗、更蓝。完全没有光的地方，主世界接近黑色，下界偏棕，末地偏绿。 |
| 云的高度 | 显示 | 和 1.8.9 一样。 | 在 128 格高，高山和高塔会伸进云里。 | 在 192 格高。 |
| 地平线以下的天空 | 显示 | 和 1.8.9 一样。 | 一片深蓝色的平面，人在海平面以下时是黑色。太阳、月亮和星星要到它后面才看不见。 | 雾的颜色，从地平线下 1 度开始出现，到 8 度时完全盖住。 |

### 攻击手感

详细说明（英文）：[docs/behavior.md](docs/behavior.md#combat-feel)

| 功能 | 类别 | 1.7.10 | 1.8.9 | 26.4.1 |
| --- | --- | --- | --- | --- |
| 判定框外扩 | 客户端手感 | 和 1.8.9 一样。 | 瞄准时，每个实体各方向都算大 0.1 格。 | 只算实体本身的碰撞箱。 |
| 创造模式攻击距离 | 客户端手感 | 和 1.8.9 一样。 | 创造模式下，能打到视线进入 5 格内最后一格空气的地方为止的实体，也就是 4 到 5 格。 | 总是 5 格。 |
| 挥手后手臂下沉 | 显示 | 和 1.8.9 一样。 | 第一人称下挥手后手一直举着。 | 随攻击冷却下沉再抬起。 |
| 打空后的延迟 | 客户端手感 | 打空没有任何影响。 | 和 26.4.1 一样。 | 什么都没打中之后，按住攻击键 10 刻内没有反应，同一刻里的第二次点击也会作废。 |
| 实体身后的方块 | 客户端手感 | 够不着的实体后面有个够得着的方块时，会瞄中方块。 | 和 26.4.1 一样。 | 够得着的方块前面有个够不着的实体时，什么都瞄不中。 |
| 生物的移动 | 客户端手感 | 你的游戏自己按速度移动生物，所以生物被打中后马上飞出去，再由服务器纠正。 | 和 26.4.1 一样。 | 生物只跟随服务器。 |
| 其他人的移动 | 客户端手感 | 和 1.8.9 一样。 | 玩家和生物直线走向服务器发来的最新位置，3 刻走完，所以急停、变向和跳跃看起来不同。 | 沿着他们走过的每一步，一步步跟上。 |

### 服务端战斗与生存

详细说明（英文）：[docs/behavior.md](docs/behavior.md#server-combat-and-survival-rules)

| 功能 | 类别 | 1.7.10 | 1.8.9 | 26.4.1 |
| --- | --- | --- | --- | --- |
| 攻击冷却 | 服务端规则 | 和 1.8.9 一样。 | 没有冷却，也没有蓄力条：不管点得多快，每一下都是满伤害。 | 连续快打时伤害更低。 |
| 横扫 | 服务端规则 | 和 1.8.9 一样。 | 剑只伤到目标。 | 在地面上满蓄力时，剑也会伤到目标旁边的生物。 |
| 暴击 | 服务端规则 | 和 1.8.9 一样。 | 疾跑时下落攻击也能暴击。 | 疾跑时不能暴击，而且要满蓄力。 |
| 击退 | 服务端规则 | 和 1.8.9 一样，但被击中的玩家在服务器上会保留速度，所以连击的几下会叠加，推得更远。 | 在空中被打也会往上飞；击退抗性是完全不被击退的概率；疾跑和击退附魔的额外击退直接叠加，还会往上推一点，而且不要求满蓄力。 | 只有在地面上才会往上推；击退抗性按比例减弱每次击退；疾跑的额外击退要满蓄力。 |
| 攻击饥饿消耗 | 服务端规则 | 和 1.8.9 一样。 | 每次命中消耗 0.3 点饥饿值。 | 0.1 点。 |
| 饥饿消耗 | 服务端规则 | 和 1.8.9 一样。 | 跳一次消耗 0.2，疾跑时跳 0.8，挖一个方块 0.025，受一次伤 0.3，游一格 0.015，走一格 0.01。 | 0.05、0.2、0.005、0.1、0.01，走路不消耗。饥饿效果的消耗也只有五分之一。 |
| 武器伤害 | 服务端规则 | 和 1.8.9 一样。 | 剑加 4、斧加 3、镐加 2、锹加 1，木和金再加 0，石加 1，铁加 2，钻石加 3。 | 现在的数值，斧的伤害最高。 |
| 锋利 | 服务端规则 | 和 1.8.9 一样。 | 锋利每级加 1.25 伤害。 | 1 级加 1，之后每级再加 0.5。 |
| 力量和虚弱 | 服务端规则 | 和 1.8.9 一样。 | 力量每级让攻击伤害乘以 1 + 1.3；虚弱减 0.5。 | 力量每级加 3；虚弱减 4。 |
| 护甲 | 服务端规则 | 和 1.8.9 一样。 | 每点护甲固定减少 4% 的伤害，没有韧性。 | 伤害越大，护甲减得越少；韧性有帮助。 |
| 保护附魔 | 服务端规则 | 和 1.8.9 一样。 | 护甲上的保护类附魔叠加时带随机成分，最多减伤 80%。 | 每级固定，最多减伤 80%。 |
| 自然回血 | 服务端规则 | 和 1.8.9 一样。 | 饱食度 18 以上时每 4 秒回 1 点血，消耗 3 点饥饿值；饱食度满时不会回得更快。 | 饱食度满时用饱和度快速回血；慢速回血消耗 6 点。 |
| 附魔金苹果 | 服务端规则 | 和 1.8.9 一样。 | 再生 V 30 秒、伤害吸收 I，另有抗性提升和抗火。能用八个金块和一个苹果合成。 | 再生 II 20 秒、伤害吸收 IV，另有同样的抗性提升和抗火。只能找到。 |
| 喷溅药水 | 服务端规则 | 和 1.8.9 一样。 | 时间只有喝下时的四分之三。被瓶子砸中的人得到全部效果，其他人的脚离得越远，得到的越少。 | 时间和喝下时一样长。能得到多少，看你的身体离瓶子破碎的位置多近。 |
| 药水时长 | 服务端规则 | 和 1.8.9 一样。 | 剧毒 II 持续 22.5 秒，延长版的剧毒和生命恢复持续 2 分钟。 | 21.6 秒和 1.5 分钟。其他药水两版一样长。 |
| 剑格挡 | 服务端规则 | 和 1.8.9 一样。 | 使用剑会格挡：受到的伤害在算护甲前约减半。 | 剑不能格挡。 |
| 钓竿击中 | 服务端规则 | 和 1.8.9 一样。 | 浮漂打中生物时造成 0 伤害，会把它击退，然后钩住。玩家会忽略 0 伤害，所以不会被击退也不会被钩住，和原版 1.8.9 一样。 | 浮漂只钩住打中的东西。 |
| 钓起掉落物 | 服务端规则 | 和 1.8.9 一样。 | 浮漂会直接穿过掉落物。 | 会钩住，收竿时把它拉向你。 |
| 开阔水域的宝藏 | 服务端规则 | 和 1.8.9 一样。 | 任何水里都能钓到宝藏，只有一格水也行。 | 浮标周围两格和下面一格都要是水，上面只能有空气和睡莲。 |
| 冲击与击退抗性 | 服务端规则 | 和 1.8.9 一样。 | 冲击附魔的箭把谁都推得一样远。 | 目标的击退抗性越高推得越近，铁傀儡完全推不动。 |
| 移动中投掷 | 服务端规则 | 和 1.8.9 一样。 | 箭和投掷物飞得和你站着不动时一样。 | 它们还带上你自己的速度：向前跑着射得更远，横着走会往旁边偏。 |
| 投射物散布 | 服务端规则 | 和 1.8.9 一样。 | 箭和投掷物通常偏得很少，偶尔会偏很多。 | 偏差不会超过固定的范围，大约是通常偏差的两倍。 |
| 末影珍珠冷却 | 服务端规则 | 和 1.8.9 一样。 | 扔出一颗后马上可以扔下一颗。创造模式扔不出去。 | 一秒后才能扔下一颗，物品上有遮罩显示还剩多久。创造模式也能扔。 |
| 黏液块的弹跳 | 服务端规则 | 和 1.8.9 一样；没有黏液块。 | 按落下的速度弹起，掉落物不会弹。 | 按这一刻里落地的时机计算，弹得稍高一点。掉落物也会弹。 |
| 床的弹跳 | 服务端规则 | 和 1.8.9 一样。 | 落在床上和落在别的方块上一样。 | 床会把你弹起来，比黏液块弹得低。潜行时不会弹。 |
| 穿过水的摔落 | 服务端规则 | 和 1.8.9 一样。 | 一刻开始或结束时在水里才会抵消摔落，所以快速穿过一层薄水后落地仍可能受伤。 | 一刻之内穿过的水也会抵消。 |
| 摔落伤害 | 服务端规则 | 和 1.8.9 一样。 | 落地那一刻下落的距离不算，伤害向上取整。 | 全部距离都算，伤害向下取整。 |
| 缓冲落地 | 服务端规则 | 和 1.8.9 一样。 | 落在干草块或床上，和落在别的方块上一样疼。 | 干草块减少 80% 的伤害，床让摔落高度减半。 |
| 重生保护 | 服务端规则 | 和 1.8.9 一样。 | 进入世界或重生后 3 秒内不会受伤。 | 只到你的游戏加载完世界为止。 |
| 床的重生点 | 服务端规则 | 和 1.8.9 一样。 | 在床上睡过之后。 | 右键点一下床就会设好，白天也可以。 |
| 踩坏耕地 | 服务端规则 | 和 1.8.9 一样。 | 任何生物和玩家落在耕地上都可能把它踩成泥土。 | 鸡、兔子、蝙蝠这样的小生物不会。 |
| 氧气恢复 | 服务端规则 | 和 1.8.9 一样。 | 离开水后，氧气立刻全部恢复。 | 氧气逐渐恢复，全部恢复最多需要 3.75 秒；有水下呼吸效果时，在水里也会恢复。 |
| 怪物生成亮度 | 服务端规则 | 和 1.8.9 一样。 | 亮度不超过 7，所以一根火把只能保护一小片。 | 完全没有方块的光(下界除外)，火把照到的地方都不会生成。 |
| 骷髅的射箭方式 | 服务端规则 | 和 1.8.9 一样。 | 站着不动。你离得越近，它射得越快，力道越弱。 | 绕着你走，你靠近时后退，每一箭都是满力，大约每三秒一箭，困难难度下每两秒一箭。 |
| 阳光下的小僵尸 | 服务端规则 | 和 1.8.9 一样。 | 小僵尸白天不会着火。 | 会着火，和大僵尸一样。 |
| 经验球合并 | 服务端规则 | 和 1.8.9 一样。 | 每个球都是单独的实体。 | 数值相同的球会合并，捡的时候仍然一个一个地算。 |
| 编辑告示牌 | 服务端规则 | 和 1.8.9 一样。 | 告示牌写好后不能再改。 | 右键点击就可以改。会执行命令的告示牌不受影响。 |
| 聊天长度 | 服务端规则 | 和 1.8.9 一样。 | 100 个字。服务器会拦下更长的消息。 | 256 个字。 |
| 船 | 服务端规则 | 和 1.8.9 一样。 | 只能坐一个。船朝玩家看的方向走，快速撞上东西会碎。 | 能坐两个，由前面的人划。左右键各划一支桨，船更快，撞了也不会碎。 |
| 位置的精度 | 服务端规则 | 和 1.8.9 一样。 | 服务器告诉你的位置精确到 1/32 格，某个方向移动满 1/8 格或每 3 秒才发送一次，所以你看到的人最多和真实位置差 1/8 格。 | 精确到 1/4096 格，几乎一动就发送。 |
| 水中的箭 | 服务端规则 | 箭在水里每刻保留 80% 的速度，所以能射远一倍。 | 和 26.4.1 一样。 | 箭在水里每刻保留 60% 的速度。 |
| 和平难度的饥饿值 | 服务端规则 | 和平难度只恢复生命值。 | 和 26.4.1 一样。 | 和平难度会恢复生命值和饥饿值。 |

武器伤害从你或生物下一次把武器拿到手上时生效，力量和虚弱从下一次获得效果时生效；物品提示会马上显示所选的武器伤害。

### 方块和音效

详细说明（英文）：[docs/behavior.md](docs/behavior.md#blocks-and-sounds)

| 功能 | 类别 | 1.7.10 | 1.8.9 | 26.4.1 |
| --- | --- | --- | --- | --- |
| 梯子的形状 | 服务端规则 | 和 1.8.9 一样。 | 梯子厚 2/16 格。 | 厚 3/16 格。 |
| 睡莲的形状 | 服务端规则 | 和 1.8.9 一样。 | 睡莲占满整格宽，高 0.25/16，船可以穿过。 | 宽 14/16，高 1.5/16。 |
| 耕地的形状 | 服务端规则 | 和 1.8.9 一样。 | 耕地的碰撞箱是一整格，所以你站得比它高 1/16。 | 站在它 15/16 高的表面上。 |
| 玻璃板和铁栏杆的形状 | 服务端规则 | 和 1.8.9 一样。 | 不连接任何方块的玻璃板或铁栏杆是满格宽的十字。 | 是一根细柱。 |
| 末地传送门框架的形状 | 服务端规则 | 和 1.8.9 一样。 | 末地传送门框架上的眼睛宽 6/16，选中框不包括它。 | 宽 8/16。 |
| 酿造台的形状 | 服务端规则 | 和 1.8.9 一样。 | 酿造台的底座占满整格宽，选中框只有底座。 | 底座宽 14/16。 |
| 炼药锅的形状 | 服务端规则 | 和 1.8.9 一样。 | 炼药锅锅底高 5/16，下面没有空隙。 | 锅底高 4/16，下面是支脚。 |
| 漏斗的形状 | 服务端规则 | 和 1.8.9 一样。 | 漏斗下半是 10/16 高的整块，碗底就在它上面。 | 下面是窄漏斗口，碗底在 11/16。 |
| 铁砧的形状 | 服务端规则 | 和 1.8.9 一样。 | 铁砧是一个宽 12/16 的长方体。 | 分成底座、腰和宽 10/16 的顶面。 |
| 作物的选取范围 | 客户端手感 | 和 1.8.9 一样。 | 准星只能点到作物最下面 4/16 格，不管长到多大。 | 和看起来一样高。 |
| 栅栏和墙的选取范围 | 客户端手感 | 和 1.8.9 一样。 | 一个长方体罩住所有连接，拐角处的空当也会被点到。 | 只有柱子和连出去的部分。 |
| 红石线的选取范围 | 客户端手感 | 和 1.8.9 一样。 | 整格地面都能点到红石线。 | 只有中间和连出去的方向。 |
| 小方块的选取范围 | 客户端手感 | 和 1.8.9 一样。 | 花的范围固定在格子中间，和画出来的位置对不上；火把、树苗、拉杆、绊线钩、连着几面的藤蔓和上坡铁轨大一圈。 | 更贴近看起来的样子。 |
| 楼梯的选中框 | 显示 | 和 1.8.9 一样。 | 线框画成一整格，但能点到的范围仍是台阶的形状。 | 沿着台阶的形状画。 |
| 活板门的放置 | 服务端规则 | 和 1.8.9 一样。 | 只能贴着方块的侧面，那个方块没了就会掉。 | 哪里都可以，也能放在地面上和天花板下，不需要支撑。 |
| 更多方块可以悬空放 | 服务端规则 | 和 1.8.9 一样。 | 下面必须有实心方块才能放，下面没了花盆就会掉。 | 哪里都可以放，也能悬空贴着别的方块放。 |
| 贴在玻璃等方块上 | 服务端规则 | 和 1.8.9 一样。 | 基本只有不透明的方块。玻璃、冰、海晶灯这类透光的方块不行。 | 只要那一面是完整的就行，例如玻璃。树叶除外。 |
| 箱子可以并排放 | 服务端规则 | 和 1.8.9 一样。 | 挨着的箱子都会合并，所以大箱子旁边不能再放。 | 不潜行时并排放下的才会合并。潜行放下的不合并，大箱子旁边也能继续放。潜行点击一个箱子的侧面，会和它合并。 |
| 装满的桶的瞄准 | 服务端规则 | 和 1.8.9 一样。 | 装满的桶不理会能穿过去的方块，所以会倒在草和花的后面。 | 准星指着什么就是什么，所以会倒在草和花的旁边或上面。 |
| 方块含水 | 服务端规则 | 和 1.8.9 一样。 | 放下的方块会占掉水的位置，铁轨会被水冲走。 | 放进水源里的方块会保留水，水也会从里面流出来。用桶可以给方块灌水和取水，潜行时除外。敲掉方块后水还在。 |
| 水中的光照 | 服务端规则 | 和 1.8.9 一样。 | 每一格水或冰让光减弱 3 级，所以水面以下五格就全黑了。 | 只减弱 1 级，所以光能照到水下 15 格。改变设置后，周围的光照会在几秒内跟着变。 |
| 气泡柱 | 服务端规则 | 和 1.8.9 一样。 | 灵魂沙和岩浆块上方的水和其他的水一样：不会推动任何东西，没有气泡，在里面会溺水。 | 气泡在灵魂沙上方把玩家、生物、物品和船往上托，在岩浆块上方往下拉。在气泡里谁都可以呼吸。 |
| 挖掘疲劳 | 服务端规则 | 每一级让挖掘速度减少 20%，V 级起完全挖不动。 | 挖掘疲劳 III 级和 IV 级让挖掘比现在慢 10 倍。 | 每一级让挖掘速度乘 0.3。 |
| 点击位置的精度 | 客户端手感 | 和 1.8.9 一样。 | 服务器收到的方块点击位置按 1/16 格向下取整，所以点在侧面中间稍上的位置放半砖，可能放到下半。 | 服务器收到精确的位置。 |
| 攻击音效 | 显示 | 和 1.8.9 一样。 | 攻击本身没有音效。 | 重击、轻击、横扫、暴击和击退各有音效。 |
| 盔甲穿戴音效 | 显示 | 和 1.8.9 一样。 | 穿上盔甲没有声音。 | 每种盔甲材料各有音效。 |
| 使用物品时挖掘 | 客户端手感 | 格挡、吃喝或拉弓时按住攻击键会继续挖掘，同时挥手；挖掘时也能开始使用物品。 | 和 26.4.1 一样。 | 使用物品时挖掘会停下，挖掘时也不能使用物品。 |
| 刷怪笼里的生物 | 显示 | 和 1.8.9 一样。 | 刷怪笼里所有生物一样大，位置更低。 | 大生物会缩小到放得下。 |
| 信标光柱 | 显示 | 和 1.8.9 一样。 | 信标的外层光晕更宽，光柱转得稍慢，远看不变宽，到世界顶部为止。 | 远处会变宽，一直延伸到很高的天上。 |
| 末地传送门表面 | 显示 | 和 1.8.9 一样。 | 只在顶面画 16 层，图案随视角移动，像在很深的下面。 | 图案固定在屏幕上，顶面和底面都画。 |
| 地毯和蛋糕 | 服务端规则 | 地毯没有高度，蛋糕高 7/16 格。 | 和 26.4.1 一样。 | 地毯高 1/16 格，蛋糕高 8/16 格。 |

### 动画

详细说明（英文）：[docs/behavior.md](docs/behavior.md#animations)

| 功能 | 类别 | 1.7.10 | 1.8.9 | 26.4.1 |
| --- | --- | --- | --- | --- |
| 第一人称手持物品 | 显示 | 物品更靠左，钓竿和格挡挥击时的剑最明显；方块转了 90 度，所以熔炉、南瓜和箱子露出的是背面。 | 钓竿和其他物品拿法一样，稍高一些；活板门和阳光探测器稍低，压力板在方块空间的正中。熔炉、南瓜和箱子露出侧面，栅栏门转了 90 度。 | 钓竿拿得更低、更靠里，有正面的方块正面朝向你。 |
| 第三人称手持物品 | 显示 | 所有物品的拿法都不同，抛出的钓竿画成木棍，用剑格挡的手臂不跟着头转。 | 别的玩家和生物手里的平面物品朝向相反，弓更大，钓竿、栅栏、栅栏门、按钮、铁砧、地毯、压力板和箱子的拿法不同。用剑格挡的手臂不跟着头转。 | 1.9 以来的拿法。 |
| 潜行时的手持物品 | 显示 | 和 26.4.1 一样。 | 潜行玩家手里的物品沿手臂滑开，偏离手约半个像素。 | 物品留在手里。 |
| 潜行时的身体 | 显示 | 和 1.8.9 一样，但所有人都高 3/16 格，所以别的玩家正好站在地上。 | 第三人称和物品栏里，自己潜行时的身体不会画得更低，只有别的玩家会。 | 你自己也往下画 2/16 格。 |
| 使用物品时手下沉 | 显示 | 和 1.8.9 一样。 | 只有物品用掉或变了，手才会往下沉一下；格挡、吃喝、拉弓和甩钓竿时不会。 | 每次使用都会。 |
| 点右键时挥手 | 显示 | 和 1.8.9 一样。 | 只有点击方块、使用钓竿和点燃苦力怕时才会挥手，所以扔东西、用桶装水或喂动物时不会。其他玩家仍会看到你挥手。 | 大多数使用都会挥手。 |
| 丢物品时挥手 | 显示 | 和 1.8.9 一样。 | 丢出物品时不挥手。其他玩家仍会看到你挥手。 | 会挥手。 |
| 物品变化时的手 | 显示 | 手里物品的数量、名字或附魔变了时，手不会放下，例如又捡到同种方块时。 | 和 26.4.1 一样。 | 手里的物品一变，手就放下再举起，例如又捡到同种方块时。 |
| 鱼线 | 显示 | 第一人称时，鱼线的起点比 1.8.9 更靠前；第三人称时离身体稍远一点。 | 第一人称时，鱼线从眼睛附近的固定位置开始，不管视野多大。 | 从屏幕上钓竿的尖端开始。 |
| 受伤变红 | 显示 | 受伤和死亡的生物和玩家变得 40% 红。 | 和 26.4.1 一样。 | 受伤和死亡的生物和玩家变得 30% 红。 |
| 附魔光效 | 显示 | 条纹在手里又宽又暗，在界面里很亮。 | 附魔物品和盔甲上有两层竖条纹，朝不同方向快速移动。 | 一层缓慢移动的交叉条纹。 |
| 药水光效 | 显示 | 和 1.8.9 一样。 | 有效果的药水都会。 | 只有附魔的药水才会。 |
| 药水颜色 | 显示 | 和 1.8.9 一样。 | 旧的颜色，有些不容易分清。 | 更鲜艳，彼此更容易分清。 |
| 多种效果的粒子 | 显示 | 和 1.8.9 一样。 | 粒子都是一种颜色，由各效果的颜色混合而成。 | 每个粒子取其中一种效果的颜色，数量减半。别人有哪些效果，只有单人游戏和装了本模组的服务器上才能准确知道。 |
| 方块和物品材质 | 显示 | 和 1.8.9 一样。 | 当时的样子，箱子、告示牌、床和盔甲也是。1.8.9 没有的东西，只要 Minecraft 自带同样风格的材质，也会换上。 | 1.14 起重新绘制的材质。 |
| 生物材质 | 显示 | 和 1.8.9 一样。 | 当时的样子。没有自己皮肤的玩家是 Steve 或 Alex。兔子、蝙蝠和幼年动物不变，因为它们的模型现在不一样了。 | 1.14 起重新绘制的材质。 |
| 捡起物品 | 显示 | 自己捡起的物品飞向脚上方 1.12 格处，别人捡起的飞向对方脚下 0.5 格处。 | 捡起的物品飞向脚上方 0.5 格处。 | 飞向身体中间，你自己是脚上方 0.81 格。 |
| 扔出的物品 | 显示 | 和 26.4.1 一样。 | 雪球、末影珍珠、药水等扔出的物品低 1/8 格，并且左右相反。 | 和物品栏里的样子一样。 |
| 火球 | 显示 | 和 1.8.9 一样。 | 恶魂的火球宽 2 格，烈焰人的宽半格，从哪个方向看都一样亮。 | 小四分之一，从有些方向看会偏暗。 |
| 掉落物 | 显示 | 平面的掉落物和方块都贴着地面，一叠显示的个数也不同。 | 平面的掉落物贴着地面，方块离地 1/8 格，一叠平面物品前后对齐。 | 都离地 1/16 格，一叠物品随机错开。 |
| 平面掉落物 | 显示 | 用“快速”画质时，平面的掉落物是始终朝向你的平面图。这在当时是一个选项，所以预设不会改这一项。 | 和 26.4.1 一样。 | 平面的掉落物有厚度，会旋转。 |
| 方块碎屑 | 显示 | 和 1.8.9 一样。 | 总是从整个立方体里飞出 64 片，火把和半砖也一样。 | 从方块自己的形状里飞出：半砖只有一半，火把就在原处散开。 |
| 伤害碎心 | 显示 | 和 1.8.9 一样。 | 没有。 | 一次攻击造成超过一颗心的伤害时，目标身上会跳出同样数量的深色的心。 |
| 身体转动 | 显示 | 和 1.8.9 一样。 | 最多 75 度，超过 50 度后身体慢慢跟上。倒着走时身体侧过来。 | 50 度，格挡时 15 度，之后身体立刻跟着转。倒着走时身体朝前。 |
| 披风 | 显示 | 和 1.8.9 一样。 | 摆动不受限制，会穿进胸甲，潜行时离开背部。 | 最高抬到快要水平，左右最多摆 10 度，盖在胸甲外面，背弯下或转动时跟着动。 |
| 名字标签 | 显示 | 和 1.8.9 一样。 | 大一些。隔着方块时几乎看不见。潜行玩家的名字低四分之一格，也不带分数；幼年动物的名字也低一些。 | 小十六分之一，在暗处也不会全黑。隔着方块时有一半的浓度，潜行玩家的名字也是，但高度不变，分数也还在。 |
| 使用物品时挥手 | 显示 | 第一人称的挥手会让物品在格挡、吃喝或拉弓的姿势里转动。 | 和 26.4.1 一样。 | 格挡、吃喝或拉弓时，姿势保持不动。 |

### HUD 与界面

详细说明（英文）：[docs/behavior.md](docs/behavior.md#hud-and-screens)

| 功能 | 类别 | 1.7.10 | 1.8.9 | 26.4.1 |
| --- | --- | --- | --- | --- |
| HUD 上的效果图标 | 显示 | 和 1.8.9 一样。 | HUD 不显示效果图标，效果只在物品栏里列出。 | 在右上角显示图标。 |
| 物品栏里的效果列表 | 显示 | 和 1.8.9 一样。 | 物品栏右移，效果列在它的左边。 | 效果列在右边，空间不够时缩短。 |
| 配方书 | 显示 | 和 1.8.9 一样。 | 物品栏、工作台和熔炉里没有配方书和它的按钮。 | 有打开配方书的按钮。 |
| 副手栏 | 显示 | 和 1.8.9 一样。 | 快捷栏旁不显示副手栏，副手照常可用。 | 副手有物品时显示。 |
| 血条闪烁 | 显示 | 受伤后半秒内血条闪两下，不显示刚失去的心，回血时不闪。 | 和 26.4.1 一样。 | 受伤后闪一秒，这期间回血则再闪半秒，并显示刚失去的心。 |
| 乘坐时的饱食度 | 显示 | 和 1.8.9 一样。 | 坐在任何东西上都不显示饱食度，船和矿车也一样。 | 只有坐骑的血量会取代它。 |
| 氧气泡 | 显示 | 和 1.8.9 一样。 | 氧气泡只在水下显示，没有空泡，也没有破裂音效。 | 氧气恢复时也显示，有空泡和音效。 |
| 第三人称的准星 | 显示 | 和 1.8.9 一样。 | 第三人称下也显示准星。 | 只在第一人称显示。 |
| 聊天栏位置 | 显示 | 和 1.8.9 一样。 | 聊天栏在屏幕底部往上 28 像素处，和血条一样高。 | 40 像素处，在血条和护甲上方。 |
| 玩家列表 | 显示 | 按住 Tab 时，列表按服务器的最大人数画满格子，没有头像、页眉和页脚。 | 和 26.4.1 一样。 | 按住 Tab 时，只列出在线的玩家，带头像，以及服务器的页眉和页脚。 |
| 耐久条 | 显示 | 和 1.8.9 一样。 | 受损物品的耐久条从红到绿，中间是橄榄色，下面有暗色底条。 | 从红到绿，中间是黄色。 |
| 物品提示的属性 | 显示 | 和 1.8.9 一样。 | 物品提示用蓝色的“+N”行列出属性，是物品本身的数值并算上锋利，不列 1.8.9 没有的属性，比如攻击速度。 | 绿色的行放在部位标题下，加上了基础值。 |
| 手持物品的名字 | 显示 | 和 1.8.9 一样。 | 切换物品时，快捷栏上方显示的名字是白色的。 | 名字按稀有度上色，和物品提示里一样，例如附魔的物品是淡蓝色。 |
| 快捷栏上方消息的阴影 | 显示 | 和 1.8.9 一样。 | 快捷栏上方的消息没有阴影，例如唱片机正在播放什么。 | 有阴影，亮的背景上也看得清。 |
| Boss 血条 | 显示 | 和 1.8.9 一样。 | 所有 Boss 共用一条，显示最后画出的那个的生命。 | 附近每个 Boss 各一条，从上往下排，凋灵的是紫色。 |
| 界面材质 | 显示 | 和 1.8.9 一样。 | 当时的标题和它背后的风景、泥土背景的菜单，以及当时的按钮和图标。 | 新的标题，菜单背后是模糊的画面，鼠标指着的按钮有白色边框。 |
| 从背包选取方块 | 客户端手感 | 和 1.8.9 一样。 | 只能选中快捷栏里已有的方块。 | 方块在背包里时，会把它换到手上。 |
| 盔甲交换 | 客户端手感 | 和 1.8.9 一样。 | 没有反应，要先脱下身上那件。 | 直接和身上那件交换。 |

### 格挡挥击

想要 1.7.10 的格挡挥击（block-hitting），选“全部 1.7.10”预设，或者把“使用物品时挖掘”“使用物品时挥手”“第一人称手持物品”设为 1.7.10，再把“剑格挡”“挥手后手臂下沉”“使用物品时手下沉”设为 1.8.9。和 1.7.10 一样，格挡时对着方块才会挥手；对着玩家或空气点击，松开格挡之前没有反应。

如果想让这些点击也显示挥手，请勾选“使用物品时挥手”旁边的**点击时也挥手**。没有哪个 Minecraft 版本是这样：它只显示在你自己的画面上，打不到任何东西，也不会告诉服务器，所以其他玩家看不到。

## 安装

1. 安装 [Fabric Loader](https://fabricmc.net/use/) 和 [Fabric API](https://modrinth.com/mod/fabric-api)。
2. 从仓库的[发布页](https://github.com/urntt/version/releases)下载模组。每个模组版本都支持一个特定的 Minecraft 版本（模组版本号中加号后面那部分就对应这个版本的模组支持的 Minecraft 版本，比如模组版本 `1.0.0+26.4.1` 对应 Minecraft 26.4.1）。
3. 将下载的模组 jar 放进 `.minecraft/mods` 文件夹。如果想让服务器应用并建议版本，也把它和 Fabric API 一起放进服务器的 `mods` 文件夹。

以下模组可选安装：

- [Mod Menu](https://modrinth.com/mod/modmenu)：可以从它的模组列表中打开该模组的配置界面。
- [OneConfig](https://modrinth.com/mod/oneconfig)：可以用它管理该模组的设置，见[使用](#使用)中的 OneConfig 模式。
- [ViaFabricPlus](https://modrinth.com/mod/viafabricplus)：可以用它连接旧版本的服务器，见[用 ViaFabricPlus 连接旧版服务器](#用-viafabricplus-连接旧版服务器)。

## 使用

该模组在**选项 → 按键控制 → 按键绑定**中添加了两个可绑定项，默认均未绑定：

- **切换 version** 会开启或关闭模组并在动作栏中提示。关闭时，一切都和当前版本一样。在多人游戏模式排除的、没装模组的服务器上，会提示那里只有显示类功能会变化。
- **打开 version 设置**会打开配置界面。若安装了 Mod Menu，也可以从模组列表打开；若安装了 OneConfig，也可以从该模组的 OneConfig 页面上的 **Original menu** 链接打开。

配置界面从上到下依次是：

- **模式。** **禁用**：所有功能都和当前版本一样，切换键也不会改变任何设置。**自定义**：使用界面上的设置。**OneConfig**（安装了 OneConfig 才能选择）：使用该模组的 OneConfig 页面上的设置。在你选择模式之前，装了 OneConfig 就使用 OneConfig 模式，否则使用自定义模式。
- **[预设](#预设)。** **全部 26.4.1**、**全部 1.8.9** 和**全部 1.7.10** 会一次设置所有功能，之后仍可以逐项修改。
- **version。** 总开关，就是切换键切换的那个设置。
- **每个类别一节**，每项功能一个按钮，用来选择它的版本。按钮的提示会说明这项功能、所选版本的行为以及它的[类别](#类别)。客户端手感和服务端规则类功能旁边还有**跟随服务器**复选框，决定是否由装了模组的服务器替你选择版本（默认勾选）。取消勾选后会使用你自己的选择，即使你的游戏会和服务器不一致。“使用物品时挥手”旁边的**[点击时也挥手](#格挡挥击)**复选框会加上一种任何 Minecraft 版本都没有的挥手，只有这项功能设为 1.7.10 时才能修改。
- **1.8.9 的材质**显示模组已经找到多少个[文件](#189-的材质)，并可以打开下载其余文件的界面。
- **默认值**、**重置为默认**和**多人游戏**，和作者其他模组一样：重置时在单人游戏和服务器上恢复的总开关状态；是否每个世界都从默认状态开始，或者重新启动游戏后的第一个世界从默认状态开始；以及**多人游戏模式**（默认**禁用**，可选**白名单**或**黑名单**）和**服务器列表**，决定在哪些没装模组的服务器上，客户端手感和服务端规则类功能可以生效。

在 OneConfig 模式下，该模组自己的界面会变灰，显示 OneConfig 中的值，并提供一个按钮打开该模组的 OneConfig 页面。那个页面上有总开关、预设、[1.8.9 的材质](#189-的材质)的按钮、每项功能的版本和**跟随服务器**设置，以及**点击时也挥手**。总开关默认关闭，切换键切换的就是它。那里没有默认值、重置规则和多人游戏设置：打开总开关后，各项功能在单人游戏和所有服务器上都生效，可以用 OneConfig 的配置档按服务器区分。如果卸载了 OneConfig，会使用自定义设置，直到你重新安装它或选择其他模式。

该模组自己的设置一改就会保存到 `config/version.json`，OneConfig 的设置保存在它自己的 `version-oneconfig.json`。在单人游戏和你开放到局域网的世界里，世界使用你自己的选择；加入你局域网世界的玩家会把它们当作建议收到。

## 1.8.9 的材质

[方块和物品材质](docs/behavior.md#textures-of-189)、[生物材质](docs/behavior.md#textures-of-189)和[界面材质](docs/behavior.md#textures-of-189)让游戏看起来和 1.8.9 一样。这些材质大部分 Minecraft 至今自带，就是资源包“Programmer Art”。其中缺 71 个，例如羊毛、门、水和标题。它们属于 Mojang，所以模组里不包含它们：

1. 如果启动器已经在你的电脑上安装了 Minecraft 1.8.9，模组会在游戏启动时从那里复制它们。支持官方启动器、Prism Launcher 和 MultiMC。
2. 否则，在你使用其中某项功能时，模组会询问能不能从 Mojang 的服务器下载它们。一共不到 400 KB，不会下载整个游戏。只会问一次，之后随时可以从设置里打开同一个界面。
3. 没有它们时，这几个材质保持当前版本的样子。

你自己的资源包会盖在这些材质上面。这些文件保存在游戏文件夹的 `legacy-textures` 里。删除这个文件夹就会移除它们，并且会重新询问。服务器不需要这些文件。

## 服务器

装了该模组的专用服务器会对所有人应用服务端规则类功能，并把自己的客户端手感和服务端规则类功能的版本发给装了模组的玩家。服务器的设置保存在 `config/version-server.json`，里面列出了每项功能，所有功能默认都是当前版本。

该模组为原版的 `/version` 添加了子命令，不带参数运行 `/version` 时仍是原版的输出。在专用服务器上，原版要求游戏管理员权限（2 级）才能使用 `/version`，子命令也一样：

| 命令 | 作用 |
| --- | --- |
| `/version rules` | 列出服务器为每项建议的功能使用的版本。 |
| `/version set <功能> <版本>` | 设置一项功能，例如 `/version set velocity_cutoff 1.8.9`。 |
| `/version preset <版本>` | 让所有功能都和 `1.7.10` 或 `1.8.9` 一样，或者设为 `current`。 |
| `/version reload` | 重新读取 `config/version-server.json`。 |

在单人游戏和局域网世界里，世界跟随房主的设置界面，修改设置的命令会提示这一点。

### 1.8.9 的玩家

服务器装了 [ViaFabric](https://modrinth.com/mod/viafabric)、[ViaVersion](https://github.com/ViaVersion/ViaVersion)、[ViaBackwards](https://github.com/ViaVersion/ViaBackwards) 和 [ViaRewind](https://github.com/ViaVersion/ViaRewind) 时，1.8.9 客户端可以直接加入。他们也可以通过架在服务器前面的 [ViaProxy](https://github.com/ViaVersion/ViaProxy) 加入，或者自己装 [ViaForge](https://github.com/urntt/ViaForge) 4.5.0 或更新版本加入。原版 [ViaForge](https://github.com/urntt/ViaForge) 已经不再更新，26.3 及以上的服务器有时会断开用它加入的玩家。这些工具会把 1.8.9 没有的东西换成相近的东西。如果服务器装了该模组，它会把转换中丢失的内容告诉装了对应 1.8.9 模组的玩家：

- 装了 [1.8.9 版 version](https://github.com/urntt/version-forge)：能看到其他玩家副手里的物品、他们怎样使用副手、谁是左撇子，以及滞留药水的云。
- 装了 [version-extra](https://github.com/urntt/version-extra)：那个模组给 1.8.9 添加的实体、方块、音效、歌曲和状态效果，例如投出的三叉戟、木桶和混凝土，会显示成它们本来的样子。

这不需要任何设置，不改变游戏的机制，也不影响其他玩家。

没装该模组时，装了 [ViaFabric](https://modrinth.com/mod/viafabric) 的服务器目前会让 1.16.5 及更早版本的玩家在加入 30 秒后超时：Fabric API 会问一个问题，而 ViaBackwards 在它开始等回复之前就回复了。该模组发现这种情况时，会及时把回复转交过去。回复正常到达的玩家不受影响。

### 用 ViaFabricPlus 连接旧版服务器

用 ViaFabricPlus 连接 1.8.x 或更早版本的服务器时，该模组会把它当作一个建议所有客户端手感和服务端规则类功能都和 1.8.9 一样的服务器；比 1.8 更早的服务器则建议和 1.7.10 一样，所以[多人游戏模式](#使用)在那里不起作用。你仍然可以用**跟随服务器**逐项拒绝建议。

ViaFabricPlus 自己已经复刻了其中许多行为，例如小速度归零、潜行、水中的移动、剑格挡和大部分方块的碰撞箱。在 ViaFabricPlus 会应用这些行为的服务器上，该模组会把它们交给 ViaFabricPlus，避免重复生效，你对这些功能的选择在那里也不起作用。[docs/behavior.md](docs/behavior.md#viafabricplus) 列出了这些功能。其余功能（例如视角、动画和 HUD）仍然由该模组控制。

## 开发

构建需要 `gradle.properties` 中 `java_version` 指定的 JDK 版本。

```bash
./gradlew build
```

构建出的 jar 位于 `build/libs/`。

运行客户端游戏测试。测试会启动 Minecraft，在单人游戏和本地专用服务器上测量每项功能在两个版本下的表现，并检查配置、设置界面和提示框、按键、服务器的建议、命令以及多人游戏模式：

```bash
./gradlew runClientGameTest
```

游戏测试需要显示器。在无界面的 Linux 机器上，请在 Xvfb 下运行。Xvfb 不提供支持 sRGB 的 OpenGL 视觉，所以需要安装 Mesa 的 Vulkan 驱动（Ubuntu 上是 `mesa-vulkan-drivers`），它在 CPU 上渲染。测试运行会允许游戏的 Vulkan 后端使用这种 CPU 设备，否则游戏会跳过它：

```bash
xvfb-run -a -s "-screen 0 1920x1080x24" ./gradlew runClientGameTest
```

测试截图保存在 `build/run/clientGameTest/screenshots/`。

构建时还会从 Mojang 下载 1.8.9 的客户端并校验 SHA-1，因为测试会拿它来比对[材质](#189-的材质)。测试不会启动它，它也不是模组的一部分。

多人游戏测试会启动一个本地专用服务器，所以 `build.gradle` 中的测试设置会为这个测试服务器接受 [Minecraft EULA](https://aka.ms/MinecraftEULA)。

要在安装了 OneConfig 的情况下运行测试，以同时检查 OneConfig 模式，请添加 `-PoneConfigRuntime=true`：

```bash
./gradlew runClientGameTest -PoneConfigRuntime=true
```

要在安装了 ViaFabricPlus 的情况下运行测试，请添加 `-PviaFabricPlusRuntime=true`。构建会另外下载 Mojang 的 1.8.9 服务端并校验它的 SHA-1，测试会在你的电脑上启动它、为它接受 Minecraft EULA，再通过 ViaFabricPlus 连接上去：

```bash
./gradlew runClientGameTest -PviaFabricPlusRuntime=true
```

## 许可证

[MIT](LICENSE)
