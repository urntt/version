# version

## English

English | [中文](#中文)

A Fabric mod for Minecraft: Java Edition that lets you choose, for each part of how the game feels, which Minecraft version it behaves like, and combine the choices freely. The first goal is the feel of Minecraft 1.8.9 on the latest release: movement and poses, the camera and the mouse, attacking, placing and breaking blocks, first-person animations, the HUD, the server's combat and survival rules, block collision shapes, and sounds.

**The mod is under development and has no release yet.** This page describes what it is being built to do.

- Every feature can be set on its own to the behavior of 1.8.9 or of the current release, and presets set all of them at once.
- Everything starts on the current release's behavior, so installing the mod changes nothing until you choose.
- The mod works on its own in singleplayer and on servers. Servers can install it too: they then apply the server-side rules to every player and suggest their settings to players who have the mod, who can follow or decline each suggestion.

## Risks

**Read this before using the mod in multiplayer.**

- **Anti-cheat.** Many features change how your player moves, when your attacks happen, which entities your hits reach, or how you collide with blocks. Servers that run anti-cheat systems may detect this and set your movement back, kick you, or ban you, and using these features may break a server's rules. The mod does not try to hide itself from or bypass any anti-cheat. Check each server's rules first, and use it in multiplayer at your own risk.
- **Disabled on servers by default.** On servers without the mod, every feature that changes movement, timing, hit detection, or server-side rules stays off until you allow the server in the multiplayer settings. Features that only change what you see or hear are not limited. In OneConfig mode there is no multiplayer limit: once you turn the mod on there, your choices apply on every server.
- **Disagreeing with the server.** If you choose a different version than the server uses, or decline a server's suggestion, your game and the server work by different rules. Expect rubber-banding, blocks that reappear, hits that do not count, or getting stuck.
- **Server-side rules affect everyone.** On a server or in a world where the server-side features are on, they change the rules for every player and every mob, for example combat balance, armor, regeneration, and golden apples.
- **Not the old game.** The old behavior is reproduced inside the current game, not by running old code, so some details cannot be identical. The documentation will list them.
- **Other mods.** Mods that change the same things, such as combat, animation, or protocol mods, may conflict with this one.

## Development

Building requires the JDK version set by `java_version` in `gradle.properties`.

```bash
./gradlew build
```

The jar is written to `build/libs/`.

## License

[MIT](LICENSE)

## 中文

[English](#english) | 中文

一个 Minecraft: Java Edition 的 Fabric 模组。游戏手感的每一部分都可以单独选择按哪个 Minecraft 版本的样子运行，并且可以自由组合。第一个目标是在最新版里还原 Minecraft 1.8.9 的手感，包括移动与姿态、视角与鼠标、攻击、放置和挖掘方块、第一人称动画、HUD、服务器的战斗与生存规则、方块碰撞箱和音效。

**该模组仍在开发中，尚未发布。** 本页介绍的是它要实现的功能。

- 每项功能都可以单独设为 1.8.9 或当前版本的行为，预设可以一次设置全部功能。
- 所有功能默认都是当前版本的行为，装上模组后，在你选择之前什么都不会改变。
- 模组在单人游戏和服务器上都能单独使用。服务器也可以安装它：服务器会对所有玩家应用服务端规则，并把自己的设置作为建议发给装了模组的玩家，玩家可以逐项选择接受或不接受。

## 风险

**在多人游戏中使用前请先阅读。**

- **反作弊。** 许多功能会改变你的移动方式、攻击时机、攻击能打到哪些实体，以及你和方块的碰撞。运行反作弊系统的服务器可能会检测到这些改动，导致你的移动被拉回、被踢出或被封禁，使用这些功能也可能违反服务器规则。该模组不会尝试隐藏自己或绕过任何反作弊系统。请先查看各服务器的规则，并自行承担在多人游戏中使用的风险。
- **在服务器上默认禁用。** 在没装该模组的服务器上，所有会改变移动、时机、命中判定或服务端规则的功能都保持关闭，直到你在多人游戏设置中允许该服务器。只改变画面或声音的功能不受限制。OneConfig 模式没有多人游戏限制：在那里开启模组后，你的选择会在每个服务器上生效。
- **与服务器不一致。** 如果你选择了和服务器不同的版本，或者不接受服务器的建议，你的游戏和服务器会按不同的规则运行，可能出现被拉回、方块重新出现、攻击不生效或被卡住等问题。
- **服务端规则影响所有人。** 在开启了服务端功能的服务器或世界里，规则会对所有玩家和生物生效，例如战斗平衡、护甲、生命恢复和金苹果。
- **不是旧版游戏本身。** 旧版行为是在当前版本的游戏里复刻的，并不是运行旧代码，所以有些细节无法完全相同。文档会列出这些差异。
- **其他模组。** 修改同样内容的模组（例如战斗、动画或协议类模组）可能与该模组冲突。

## 开发

构建需要 `gradle.properties` 中 `java_version` 指定的 JDK 版本。

```bash
./gradlew build
```

构建出的 jar 位于 `build/libs/`。

## 许可证

[MIT](LICENSE)
