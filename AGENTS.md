# AGENTS.md

Instructions for AI coding agents working in this repository. `CLAUDE.md` imports this file, so keep all agent guidance here.

## Project

`version` is a [Fabric](https://fabricmc.net/) mod for Minecraft: Java Edition that lets the player choose, for each part of how the game feels and behaves, which Minecraft version it behaves like, and combine the choices freely. The first goal is to bring the behavior of Minecraft 1.8.9 to the latest release: movement and poses, the camera and the mouse, attacking, placing and breaking blocks, first-person animations, the HUD, the server's combat and survival rules, block collision shapes, and sounds. A later project may do the reverse and bring newer behavior to older releases, so names stay neutral about the direction.

The mod has a client part and a server part in one jar. Players can use it on its own in singleplayer and on any server; servers can install it too, to apply the server-side rules to everyone and suggest settings to players.

Related repositories, all by the same author:

- [urntt/nojumpdelay](https://github.com/urntt/nojumpdelay) is the model for the configuration screen and its style, as the user asked. It follows [urntt/noclip](https://github.com/urntt/noclip), the model for the configuration modes, the scene rules, and the optional OneConfig integration. [urntt/sprint](https://github.com/urntt/sprint) and [urntt/airplace](https://github.com/urntt/airplace) show the same design with several features and with numeric settings. Keep this mod consistent with them in style and behavior where they overlap, and consider changes to the shared design for the other mods too.
- [urntt/nomovementcheck](https://github.com/urntt/nomovementcheck) is the model for a mod with a server part and a client part: the source set layout, networking, a command that only changes settings through the configuration class, text that clients without the mod can read, and client game tests on a local dedicated server.
- [urntt/hiteffect](https://github.com/urntt/hiteffect), [urntt/sprint](https://github.com/urntt/sprint) and [urntt/nojumpdelay](https://github.com/urntt/nojumpdelay) own their features (see "Scope and behavior"). Do not reimplement them here.

## Project decisions

These decisions are settled. Do not deviate from them without the user's explicit approval.

### Minecraft and toolchain

- Development started on Minecraft 26.4.1 with Java 25. `gradle.properties` is the single source of truth for the mod, Minecraft, Fabric Loader, Loom, Fabric API, Mod Menu, OneConfig, ViaFabricPlus, and Java versions. `build.gradle`, `fabric.mod.json`, the mixin configs, and the CI workflows read them from there; do not restate them elsewhere.
- Follow the latest official Fabric template ([FabricMC/fabric-example-mod](https://github.com/FabricMC/fabric-example-mod), also available from the [template generator](https://fabricmc.net/develop/template/)): the `net.fabricmc.fabric-loom` Gradle plugin, Mojang's official names with no `mappings` dependency, and `implementation` (not `modImplementation`) for dependencies. Do not use Yarn for the mod itself.
- Pin `loom_version` to a release version instead of the template's `-SNAPSHOT`, so builds are reproducible.
- Target only the latest stable (release) Minecraft version. Updates, fixes, and new features are always developed against it. Snapshots, pre-releases, and release candidates are not supported targets.
- Do not maintain older Minecraft versions and do not set up multi-version builds (no per-version branches, no Stonecutter or other preprocessors). When a new stable version is released, port the mod to it and drop the previous one. The versions a feature can imitate are a separate matter: they are values in the feature registry, not build targets.

### Identity

| Item | Value |
| --- | --- |
| Mod ID | `version` |
| Display name | `version` |
| Maven group | `com.urntt` |
| Base package | `com.urntt.version` |
| Version format | `<SemVer>+<Minecraft version>`, for example `1.0.0+26.4.1` |
| License | MIT |

The mod version itself follows [Semantic Versioning](https://semver.org/); the `+<Minecraft version>` suffix is build metadata naming the Minecraft version the build targets. Version numbers start at `1.0.0`.

### Distribution

- Releases are published only as GitHub Releases. Do not publish to Modrinth, CurseForge, or any other mod platform, and do not add publishing tooling for them.
- `README.md` must clearly state the risks, in both languages:
  - Many features change player movement, attack timing, hit detection, or collisions. Servers with anti-cheat systems may detect them and set the player back, kick them, or ban them, and using them may break a server's rules. The mod does not try to hide itself from or bypass any anti-cheat.
  - On servers without the mod, those features are disabled until the player allows the server with the multiplayer mode; in OneConfig mode they apply on every server once turned on.
  - Choosing a different version than the server, or declining a server's suggestion, makes the client and the server disagree: rubber-banding, ghost blocks, hits that do not register, or getting stuck.
  - Server-side features change the rules for every player and mob in the world or on the server, for example combat balance, armor, regeneration, and golden apples.
  - The behavior is reproduced inside the current game, not by running old code, so some details cannot be identical; `docs/behavior.md` lists them.
  - Other mods that change the same behavior (combat, animation, or protocol mods) may conflict.
- The mod must never try to hide itself from or bypass server anti-cheat systems.

### Scope and behavior

- Client and server: `fabric.mod.json` declares `"environment": "*"`. The client part works on its own in singleplayer and on servers without the mod. The server part works on a dedicated server with unmodified clients, and in singleplayer and LAN worlds.
- **Reference behavior.** The 1.8.9 behavior of every feature is taken from the real 1.8.9 code, not from memory, wikis, or other mods. It is reimplemented in this mod's own code; decompiled Minecraft code is never copied or committed. `docs/behavior.md` records each feature's behavior in each version it offers and the methods it was verified in, for both 1.8.9 and the current release.
- **Low-level details first.** What the user means by the feel of a version is mostly a sum of small, low-level differences, each barely noticeable alone (for example the velocity cutoff of 0.005 that makes 1.8.9's highest jump 1.24919 blocks instead of 1.25220). Each such difference is its own feature, so players can combine them; do not merge them into broad features such as "1.8 movement". Presets make the long list easy to use.
- **Verification.** Every feature is verified in the decompiled code of both versions and recorded in `docs/behavior.md` before it is implemented, and proven in game by a measurement that differs between its variants. Wikis, videos, other mods, and AI answers are only hints of where to look; a difference that the code does not show is not a feature.
- **Features.** The feature registry in `src/main` (`com.urntt.version.feature`) is the single source of the features: their ids, category, kind, and variants. The configuration file, the settings screen, OneConfig, the network sync, the command, and the tests are all derived from it; do not list features anywhere else in code.
  - Categories: movement and poses, camera and mouse, combat feel, server combat and survival rules, blocks and sounds (placing and breaking blocks, collision shapes, and sounds), first-person animations, HUD and screens.
  - Kinds decide where a feature applies and who decides:
    - **Display**: only changes what the client draws or plays, or how the player's own mouse input is scaled. It always follows the player's own choice, everywhere.
    - **Client feel**: changes the local player's movement, input timing, or hit detection. On a server without the mod it is limited by the multiplayer mode; a server with the mod suggests a variant.
    - **Server rule**: computed by the server (damage, knockback, armor, regeneration, collision shapes, poses). The server applies its own setting; the client's prediction and display follow the server's suggestion unless the player declines it.
  - Each feature lists the versions whose behavior it can reproduce (`Feature.versions`), in release order, ending with the current release. `GameVersion.CURRENT` stands for the release the build runs on: its id is `current`, so saved settings, server suggestions, and commands keep their meaning when the mod moves to a new release, and it is labelled with the running game's version name (for example 26.4.1). The first releases offer 1.8.9 and the current release for every feature. Versions in between (for example 1.7.10, 1.9, or 1.14) can be added later as new `GameVersion` values and listed by the features they apply to, without changing the model.
  - `Choices` holds a version per feature; a feature without an entry follows the current release. Presets (`Choices.preset`) set every feature that supports a version to it ("All 26.4.1", "All 1.8.9"). They are actions, not a stored mode: afterwards each feature can be changed on its own.
- **Not in scope.**
  - Features of the author's other mods: equipment and item hurt flashes and hit particles (hiteffect), sprint customization (sprint), and the jump cooldown (nojumpdelay). The version differences in when sprinting starts and stops belong here, as the user decided; sprint keeps its own customizations (force sprint, omnidirectional sprint, custom speed and the rest). Where both mods change the same rule, the sprint mod's setting wins, as the user decided. The sprint rules' mixin (`LocalPlayerSprintMixin`) has priority 900, below the default, so the sprint mod's handlers on the same expressions wrap ours and have the last word. Where its handlers cannot reach one of our rules (1.8.9's sneaking stop against its "Sprint While Sneaking"), `compat.SprintCompat` reads its setting by reflection. Whenever these rules change, run the movement tests once with the sprint mod installed and its overlapping features on.
  - Versions other than 1.8.9 and the current release for now (the model allows them later), protocol translation (ViaFabricPlus does that), textures, models, world generation, blocks, items, and other content, and builds for older Minecraft releases.
- **Defaults.** Every feature defaults to the current release's variant, so installing the mod changes nothing until the player picks a preset or a feature. The main toggle is on by default, because with every feature on the current release it changes nothing either.
- **Server suggestions.** A server with the mod sends each client with the mod the variant it applies for every client-feel and server-rule feature (`SuggestionsPayload`), on join and whenever its settings change. For each such feature the client has a "follow server" setting, on by default: while it is on, the server's variant applies on the client; while it is off, the player's own variant applies even though it disagrees with the server. Display features have no suggestion. Only a server that sends the payload counts as a server with the mod.
- **Movement the server checks.** The server moves a player again to check each reported position (`MoverType.PLAYER`). Client feel features that change that move (collision order, step-up, sneaking edge) also apply on the server, to `ServerPlayer`, with the server's version, through `VersionRules.version(feature, entity)`. Vanilla's check ignores vertical differences and accepts 0.25 blocks horizontally per packet, which `docs/behavior.md` explains; tests measure these features in singleplayer, where the integrated server follows the host.
- **Singleplayer and LAN.** The integrated server applies the host's own effective variants. In a world the host opened to LAN, the other players receive the host's variants as the server's suggestions.
- **Servers without the mod.** The multiplayer mode is a hard limit for client-feel and server-rule features: on a server it rules out, they behave like the current release. Display features are not limited. On a server with the mod, the multiplayer mode does not apply, because the server's suggestions take its place.
- **ViaFabricPlus.** The mod works next to ViaFabricPlus on the client. While ViaFabricPlus connects to a server older than or equal to 1.8.x, its target version acts as the server's suggestion (the 1.8.9 variants). Behavior that ViaFabricPlus already emulates for its target version is left to it, so nothing is applied twice. Only the `com.urntt.version.client.compat.viafabricplus` package references ViaFabricPlus, through `compat.ViaFabricPlusBridge`.
- **Configuration modes**, shown as the first button of the configuration screen, as in nojumpdelay. Until the OneConfig integration exists (phase 6 of the plan), only Disabled and Custom are offered and an unchosen mode is Custom:
  - Disabled: every feature behaves like the current release, and the toggle key changes nothing and only reports that the mod is disabled in its settings.
  - Custom: the mod's own settings apply: the main toggle, the features with their "follow server" settings, and the scene rules (the main toggle's scene defaults, the reset rules, the multiplayer mode, and the server list).
  - OneConfig: the settings registered with OneConfig apply, with the custom defaults except that the main toggle is off. It has no scene rules: once the main toggle is on, the features apply in singleplayer and on every server. The mod's own screen shows the settings greyed out with the values OneConfig applies, without the defaults, reset, and multiplayer sections, next to an "Open in OneConfig" button, and the mode button's tooltip repeats the multiplayer warning. This mode is only offered when OneConfig is installed.
  - The mode is stored only once the player picks one with the mode button. Until then, OneConfig mode applies while OneConfig is installed and Custom mode otherwise. If the configuration file selects OneConfig mode but OneConfig is missing, the mod behaves as in Custom mode and keeps the saved mode until the player changes it.
- `VersionController` is the single owner of which version a feature follows on the client. It combines the configuration mode, the main toggle, the scene (singleplayer, a server with the mod, or a server without it, determined on join), the multiplayer mode, the server's suggestions, the player's "follow server" settings, and ViaFabricPlus's target version. It reads the settings of the configuration mode through suppliers, so the logic game test can give it any settings. Settings without scene rules (OneConfig's) allow every scene and reset nothing. Mixins only ask the controller (client) or `ServerRules` (server) through `VersionRules`.
- The scene rules in this and the next three points (`SceneRules`) exist only in custom mode. Defaults depend on the scene: a singleplayer default (worlds hosted by this client, including ones opened to LAN) and a server default (servers the multiplayer mode allows) for the main toggle. Both are on by default.
- Reset rules restore the scene's default of the main toggle when the player joins a world: "reset on world exit" for every world, and "reset on game exit" for the first world after the game starts. Unlike in the single-feature mods, the main toggle is never blocked on a server, because the display features apply everywhere. Both are off by default. Resets happen on join so that they use the next scene's default and still work after a crash. They never change the features.
- The multiplayer mode is a hard limit for servers without the mod: `DISABLED` (the default) rules out every such server, `WHITELIST` allows only servers in the server list, and `BLACKLIST` allows every server except those in it. Joining another player's LAN world or a Realm counts as multiplayer.
- Server list entries match the connected address by host (case-insensitive, after IDN conversion, and required to be a valid domain name or IP address) and by port only when the entry specifies one.
- **Key bindings**, both unbound by default, in the mod's own category:
  - "Toggle version" (`key.version.toggle`) flips the main toggle of the configuration mode, shows the new state on the action bar, and saves it. In disabled mode it changes nothing and says so; on a server the multiplayer mode rules out, it reports that client-feel and server-rule features are disabled there.
  - "Open version Settings" (`key.version.open_settings`) opens the configuration screen.
  - Keep the binding names stable, so players keep their bindings.
- **Configuration screen.** Built from vanilla widgets in the style of nojumpdelay's screen (`OptionsSubScreen`, section headers, two widgets per row where a section has more than one, tooltips from `.description` translation keys, greyed-out widgets outside custom mode). It opens through Mod Menu, the "open settings" key binding, and the "Original menu" link on OneConfig's page. From top to bottom: the mode button, the presets, the main toggle, one section per category with a cycle button per feature (and its "follow server" toggle where it has one), then the defaults, reset, and multiplayer sections. A feature's tooltip names its kind, and while the server suggests a variant, the suggested one.
- **Server settings.** A dedicated server stores its variants in `config/version-server.json`; every change is written immediately and the file is read when the server starts. `ServerRules` owns them. The integrated server reads an immutable snapshot of the host's effective variants instead.
- **Command.** The mod extends vanilla's `/version` command, which takes no arguments, with subcommands: `/version rules` shows the server's variants, `/version set <feature> <variant>`, `/version preset <version>`, and `/version reload`. `/version` without arguments keeps vanilla's output. Vanilla requires gamemaster permission for `/version` on dedicated servers and none in singleplayer and LAN worlds, and the subcommands inherit that; the subcommands that change settings also require gamemaster permission themselves. The command only changes settings through `ServerRules`.
- Text the server sends must be readable on clients without the mod: build it with `Component.translatableWithFallback`, taking the fallback from the bundled `en_us.json`, so the English text has a single source.

### Localization

- All user-facing text, including key binding names, the key binding category, action bar messages, command feedback, and the configuration screen, uses translation keys. `SettingKeys` holds the settings' keys as compile-time constants, so OneConfig's annotations can use them. Never hard-code display strings.
- Provide translations for `en_us` and `zh_cn`, and keep both complete whenever a translation key is added or changed. The language files live in `src/main`, because the server needs `en_us.json` for its fallback texts.

### Dependencies

- Required: Fabric Loader and Fabric API.
- Optional: Mod Menu, declared under `suggests` in `fabric.mod.json`. The mod must load and work normally without it, so Mod Menu classes may only be referenced from the Mod Menu entrypoint.
- Optional: [OneConfig](https://modrinth.com/mod/oneconfig), part of the author's shared configuration design and declared under `suggests`. The build only compiles against its API (`clientCompileOnly`); it is never bundled. OneConfig classes may only be referenced from the `com.urntt.version.client.compat.oneconfig` package, which OneConfig reaches through its `oneconfig:config` entrypoint, so the mod loads and works normally without it. The rest of the mod reaches it only through `compat.OneConfigBridge`. Its settings are written through their property in the config tree (`getTree().getProp(...).setAs(...)`) and followed by `save()`, never by assigning the field. Its file is `version-oneconfig.json`, distinct from the mod's own `version.json`.
- Optional: [ViaFabricPlus](https://modrinth.com/mod/viafabricplus), declared under `suggests`, compile-only, never bundled (see "Scope and behavior").
- Optional and not declared: [urntt/sprint](https://github.com/urntt/sprint), which has no API. Only `compat.SprintCompat` reads it, by reflection, and reads every setting as off when the mod is missing or its classes changed.
- Test-only: OneConfig and its dependencies, and ViaFabricPlus, from the Modrinth Maven repository at the Modrinth version ids in `gradle.properties`, are loaded into the development client only with `-PoneConfigRuntime=true` or `-PviaFabricPlusRuntime=true`.
- Configuration is hand-written without a config library: JSON files in the Fabric config directory, serialized with Gson (bundled with Minecraft). Any configuration screen uses vanilla widgets.
- Do not add other dependencies without the user's explicit approval.

### Implementation

- Language: Java only.
- Source sets: `src/main` holds everything the server needs and both sides share: the mod initializer, the feature registry, `ServerRules`, the command, the network payloads, the server mixins (`com.urntt.version.mixin`), the language files, and the icon. `src/client` holds the client initializer, the configuration, the controller, the screens, the key bindings, the client mixins (`com.urntt.version.client.mixin`), and the integrations. The client game tests live in `src/gametest`.
- Mixins are grouped by category in subpackages. Gate every change with `VersionRules`, and with `(Object) this instanceof LocalPlayer` where a client target is shared with other entities. Prefer the MixinExtras injectors bundled with Fabric Loader (for example `@ModifyExpressionValue` and `@WrapOperation`) over `@Redirect` and `@Overwrite`, to stay compatible with other mods and keep porting work small. Read the whole method before injecting into it, and pick the injection point that depends on the least of its structure.
- Research setup, kept outside the repository: the current release's sources come from `./gradlew genSources`. The 1.8.9 sources come from Mojang's 1.8.9 client jar, remapped from `official` to `named` with [tiny-remapper](https://github.com/FabricMC/tiny-remapper) and Legacy Fabric's Yarn v2 mappings (`net.legacyfabric.v2:yarn`, merged v2 jar), then decompiled with Vineflower. These sources are only read, never committed.
- The icon follows those of the author's other mods: the same hair clip, with a rewind clock in place of their pictogram (clock hands inside a counter-clockwise arrow) and no figure, as the user asked. Its source is `art/icon.svg`. `src/main/resources/assets/version/icon.png` is rendered from it at 512 x 512 pixels with a transparent background; render it again whenever the SVG changes.

### Testing

- The client game tests in `src/gametest` cover the address matching, choices and presets, the controller's rules for each kind of feature in each scene, and the configuration file (`VersionLogicGameTest`); the configuration modes, presets, and screens, including where every tooltip is drawn at several heights in the list (`VersionConfigScreenGameTest`, with the test-only `GuiGraphicsExtractorMixin`); the main toggle and its key, disabled mode, the integrated server following its host, and the merged command tree in singleplayer (`VersionClientGameTest`); the movement, sprint, pose, and fluid features on small courses in singleplayer, reading poses and boxes on both sides (`VersionMovementGameTest`, with `MovementScenarios`, `SprintScenarios`, `PoseScenarios`, and `FluidScenarios`, whose courses clear their water afterwards); the camera and mouse features, through what the game uses: the camera's position, the transformation view bobbing applies, the camera state handed to the renderer, the picked target, the mouse's grab, movement, and SDL hint, the cinematic camera's turn in a frame at a set point of the tick, and the bobbing amount (`VersionCameraGameTest`, with `CameraScenarios` and the test-only `CameraInvoker`, `DeltaTrackerTimerAccessor`, `GameRendererInvoker`, `MouseHandlerAccessor`, and `WindowAccessor`); the combat and survival rules, measured by hits that run on the integrated server's thread against husks without AI, and the combat feel, through the client's pick and its first-person hand (`VersionCombatGameTest`, with `CombatScenarios` and the test-only `FoodDataAccessor` and `FirstPersonHandsAndItemsAccessor`); the block and sound features, through the collision on both sides and the outline the client draws, read with the player as the collision context, how the player moves against the block, the breaking speed on both sides, the half a slab goes to when the client uses it on a block's side, and the sounds the client plays, recorded through the sound engine's listeners until a marker sound sent afterwards arrives (`VersionBlocksGameTest`, with `BlockScenarios`); the animation features, through the display transforms the game resolves for held items in both hands and both views, where mannequins' held items are drawn from relative to their hands, and the offset avatars are drawn at (`VersionAnimationGameTest`, with `AnimationScenarios` and the test-only `ItemInHandLayerRecorderMixin` and `HeldItemPoses`); and the server's suggestions, declining them (also for server rules: the sneaking box and a ladder's shape on both sides, and the damage of a quick hit, which only the server computes), the command, its permission, and the multiplayer modes on a server that sends no suggestions, on a local dedicated server (`VersionMultiplayerGameTest`, with the test-only `VersionNetworkingMixin` and `SilentServer`). Each feature is measured in both of its versions in a real world, for example the highest jump (velocity cutoff), eye height and hitbox height while sneaking, poses in water, damage, knockback and armor reduction on a dedicated server, regeneration intervals, potion and golden apple effects, collision shapes, the camera state during view bobbing, and screenshots for animations and the HUD. They also cover the configuration (defaults, modes, presets, upgrades), the controller's rules, the settings screen, the key bindings, the multiplayer modes, the server's suggestions and declining them on a local dedicated server, the command, and OneConfig and ViaFabricPlus where they are loaded. Keep them passing and extend them when behavior changes.
- Every test must be shown to be able to fail: remove the mixin or switch the feature back to the current release's variant, confirm the expected failure, and restore it.
- Tooltips must fit the 854 x 480 window the tests run in, wherever the list is scrolled. A widget in the middle of the list has room for about 9 lines either below or above, so keep every tooltip in the list at 8 lines or fewer (a server's suggestion adds one); the mode button is the top widget, so its tooltip may have up to 15. Budget them with the skill's `tooltip-lines.py --budget 8`; the screen test checks the real positions.
- Fabric's client game tests cancel vanilla's mouse grab (`InputConstants.grabMouse`), so that a run does not take the developer's mouse. The mouse tests therefore check SDL's state for 1.8.9's grab, which is the mod's own, and the movement the mouse handler adds up from a move handed to it. How the mouse actually feels can only be checked by hand, on Windows.
- In 26.4, a living entity's damage cooldown is `LivingEntity.damageCooldownTime`, not `Entity.invulnerableTime`; a hit during it only deals the difference to the last hit and has no knockback. The combat tests reset it before each hit. Mobs without AI do not fall, so the tests set the target on the ground where a rule depends on it.
- The run directory starts empty, so `VersionConfigScreenGameTest` runs before the tests that join a world, to see the configuration without a chosen mode.
- Since 26.4, `Commands` does not expose its dispatcher; the tests read it from Fabric's registration event (`CapturedCommands`), which fires after vanilla's commands are registered.
- The dedicated server needs `eula = true` in the `configureTests` block of `build.gradle`; it accepts the Minecraft EULA only for that local test server.
- Headless machines such as CI render with Mesa's lavapipe, a Vulkan driver that runs on the CPU, because Xvfb offers no sRGB-capable OpenGL visuals. Since 26.4, Minecraft's Vulkan backend skips CPU devices unless the system property `renderpearl.vulkan.allowcpudevice` is set, so `build.gradle` sets it for the `clientGameTest` run only. Without a backend the game shows a blocking error dialog, so a headless run then hangs instead of failing.
- Run the client game tests without extra mods, with `-PoneConfigRuntime=true`, and with `-PviaFabricPlusRuntime=true`; CI does all three while the optional mods have builds for the targeted Minecraft version. With OneConfig loaded, a failing test does not end the run, so run the tests under a timeout.
- After porting to a new Minecraft version, run the client game tests. A successful build does not prove that the mixins still have the intended effect.
- `README.md` describes how to run them, including on a headless machine.

### CI, releases, and changelog

- GitHub Actions (`.github/workflows/build.yml`) builds the project and runs the client game tests on every push and pull request.
- Both workflows cache Gradle's dependencies through `actions/setup-java` and share that cache, because Maven Central rate-limits GitHub's runners. The cache key covers the Gradle files and `gradle.properties` without `mod_version`, so a release build restores what the CI build of the same commit downloaded, and a release commit reuses the cache of the commit before it.
- Maintain `CHANGELOG.md` following [Keep a Changelog](https://keepachangelog.com/). Record every user-visible change under `Unreleased` in the same change that introduces it.
- `.github/workflows/release.yml` builds the mod and publishes a GitHub Release for the project version, with the jar attached and the matching `CHANGELOG.md` section as release notes. It runs when a tag `v<version>` (for example `v1.0.0+26.4.1`) is pushed, or when started manually on a branch, in which case it creates that tag on the branch's latest commit. It fails if a pushed tag does not match the project version, if the changelog has no section for the version, or if the release already exists.
- Release only when the user asks. To release, set `mod_version` in `gradle.properties`, rename `Unreleased` in `CHANGELOG.md` to `[<version>] - <YYYY-MM-DD>` above a new empty `Unreleased` section, commit, and push. Then start the release workflow on `main`. Claude Code cloud sessions cannot push tags, so start the workflow through the GitHub Actions API instead.

## Engineering principles

- Fix root causes, not symptoms. Diagnose the underlying cause before implementing a permanent fix. If an immediate mitigation is necessary, treat it as temporary and follow through with a root-cause fix.
- Prefer configuration-driven design for values that are expected to vary by environment, deployment, or product requirements. Avoid unexplained or duplicated magic values, but do not introduce configuration where a well-named constant is the clearer source of truth.
- Preserve a single source of truth and clear ownership for data, state, configuration, business logic, and authoritative documentation. Avoid duplicating canonical information across multiple locations.
- Do not maintain parallel legacy and replacement implementations without an explicit migration and removal plan.

## Documentation

- Keep documentation aligned with the code. When a code change affects documented behavior, APIs, architecture, configuration, workflows, or usage, update the relevant documentation in the same change.
- Keep each document's responsibility clear: `README.md` for the overview, risks, and usage, and `docs/behavior.md` for each feature's verified behavior in each version.
- Always specify a language identifier for fenced code blocks in Markdown.

## Language

- Communicate with the user in Chinese, including explanations, progress updates, and user-facing planning.
- Use English for development artifacts, including source code, comments, docstrings, documentation, READMEs, Git branch names, commit messages, and other deliverables intended to live in the repository.
- As an exception, `README.md` may include a Simplified Chinese translation alongside the English text.

## Git

- Do not change or override the Git author or committer identity. When an identity must be configured for commits created during the task, use:
  - Name: `urntt`
  - Email: `urntts@gmail.com`
- Do all actions on the user's behalf. Do not rewrite existing commit authorship unless explicitly requested. Do not add `Co-Authored-By` trailers or session links to commit messages or pull request descriptions.
- Develop on `main` and push directly to it. Branches and pull requests are not required.
- Because changes land on `main` without review, make sure `./gradlew build` and the client game tests pass locally before pushing.
- If a branch is used, give it a category-based prefix that reflects the purpose of the change, such as `feat/`, `fix/`, `refactor/`, `docs/`, `test/`, or `chore/`.
- Follow the [Conventional Commits](https://www.conventionalcommits.org/) specification for commit messages.
