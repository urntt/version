package com.urntt.version.gametest;

import static com.urntt.version.gametest.TestSupport.LOGGER;
import static com.urntt.version.gametest.TestSupport.check;
import static com.urntt.version.gametest.TestSupport.fill;

import com.mojang.datafixers.util.Pair;
import com.urntt.version.network.ArmsPayload;
import com.urntt.version.network.CloudPayload;
import com.urntt.version.network.ContentPayload;
import com.urntt.version.network.KnownContentPayload;
import com.urntt.version.older.ContentMessage;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.network.protocol.game.ClientboundLevelEventPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoRemovePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundRemoveMobEffectPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundSetEquipmentPacket;
import net.minecraft.network.protocol.game.ClientboundSoundEntityPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.network.protocol.game.ClientboundSwingAnimationPacket;
import net.minecraft.network.protocol.game.ClientboundUpdateMobEffectPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.JukeboxSong;
import net.minecraft.world.item.JukeboxSongs;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.phys.Vec3;

/**
 * What a server tells clients of 1.8.9 with the mod's editions for that release, in addition to what ViaVersion
 * translates. The client of the test stands in for them: it says that it takes the same payloads, and records what it is
 * sent.
 */
@SuppressWarnings("UnstableApiUsage")
public final class VersionOlderClientGameTest implements FabricClientGameTest {
	private static final BlockPos BASE = new BlockPos(8, 100, 8);
	private static final int FLOOR = 6;
	/** Ticks until the client has received whatever the server sends. */
	private static final int TELL_TICKS = 5;
	private static final String FAR = "2000 100 2000";
	private static final int CLOUD_COLOR = 0x112233;
	/** What the client says it has. Names that this release lacks must not matter. */
	private static final KnownContentPayload CONTENT = new KnownContentPayload(
			List.of("trident", "wind_charge", "no_such_entity"),
			List.of("item.trident.throw", "item.trident.return", "entity.wind_charge.wind_burst", "block.grindstone.use", "music_disc.pigstep",
					"no.such.sound", "Not a name"),
			List.of("oozing", "no_such_effect"),
			List.of("barrel", "red_concrete", "no_such_block"));

	@Override
	public void runTest(final ClientGameTestContext context) {
		checkBytes();
		TestSupport.resetConfig(context);
		Properties properties = new Properties();
		properties.setProperty("gamemode", "creative");
		try (TestDedicatedServerContext server = context.worldBuilder().createServer(properties);
				TestDedicatedServerConnection connection = connectWithEarlyAnswers(server)) {
			connection.waitForChunksRender();
			server.runCommand("gamerule spawn_mobs false");
			teleport(context, server, BASE.getX() + " " + BASE.getY() + " " + BASE.getZ());
			fill(server, BASE.offset(-FLOOR, -1, -FLOOR), BASE.offset(FLOOR, -1, FLOOR), "stone");
			Scene scene = checkOrdinaryClient(context, server);
			try {
				checkActing(context, server, scene);
				checkQuestion(context, server, scene);
				checkEntities(context, server, scene);
				checkSounds(context, server, scene);
				checkMusic(context, server);
				checkEffects(context, server);
				checkWind(context, server);
				checkBlocks(context, server);
				checkArms(context, server, scene);
				checkOwnArms(context, server);
				checkClouds(context, server, scene);
			} finally {
				context.runOnClient(client -> List.of(CloudPayload.TYPE, ArmsPayload.TYPE, ContentPayload.TYPE)
						.forEach(type -> ClientPlayNetworking.unregisterGlobalReceiver(type.id())));
			}
		}
	}

	/** On a server with ViaFabric, clients of 1.16.5 and older have their pings answered before these are sent. They should get in as well. */
	private static TestDedicatedServerConnection connectWithEarlyAnswers(final TestDedicatedServerContext server) {
		EarlyAnswers.enable(true);
		try {
			TestDedicatedServerConnection connection = server.connect();
			check(EarlyAnswers.given() == 1, "one ping should have been answered early, not " + EarlyAnswers.given());
			LOGGER.info("A client whose first ping was answered before it was sent has joined");
			return connection;
		} finally {
			EarlyAnswers.enable(false);
		}
	}

	/** Things that are there before the client says what it has. */
	private record Scene(int trident, int cloud, int other) {
	}

	/** The bytes are read by the code of another mod, whose tests have the same ones ({@code VersionExtraServerContentGameTest}). */
	private static void checkBytes() {
		Vec3 position = new Vec3(1.5, 20.0, 0.25);
		String positionBytes = " 3ff8000000000000 4034000000000000 3fd0000000000000 ";
		checkBytes(new ContentMessage.Question(1), "00 01");
		checkBytes(new ContentMessage.Seen(300, "trident", -1, position, 90.0F, -45.0F, new Vec3(0.5, 0.0, -1.0), (byte) 3, true, ""),
				"01 ac02 'trident' ffffffff0f" + positionBytes + "42b40000 c2340000 3fe0000000000000 0000000000000000 bff0000000000000 03 01 ''");
		checkBytes(new ContentMessage.Sound("item.trident.throw", position, 0.5F, 2.0F), "02 'item.trident.throw'" + positionBytes + "3f000000 40000000");
		checkBytes(new ContentMessage.Effect(300, "oozing", 1, -1, true, false), "03 ac02 'oozing' 01 ffffffff0f 01 00");
		checkBytes(new ContentMessage.EffectGone(300, "oozing"), "04 ac02 'oozing'");
		checkBytes(new ContentMessage.Section(-1, 1, 2, List.of("minecraft:barrel[facing=up,open=false]", "minecraft:red_concrete"),
				new int[] {1, 1, 0, 598, 2, 1, 0, 3495, 2, 1}),
				"05 ffffffff 00000001 00000002 02 'minecraft:barrel[facing=up,open=false]' 'minecraft:red_concrete'"
						+ " 0a 01 01 00 d604 02 01 00 a71b 02 01");
		checkBytes(new ContentMessage.Change(-1, 20, 3, "minecraft:campfire[facing=east,lit=true]"),
				"06 ffffffff 00000014 00000003 'minecraft:campfire[facing=east,lit=true]'");
		checkBytes(new ContentMessage.Music(-1, 20, 3, "music_disc.pigstep"), "07 ffffffff 00000014 00000003 'music_disc.pigstep'");
		checkBytes(new ContentMessage.Gusts(position, true), "08" + positionBytes + "01");
		checkBytes(ArmsPayload.CODEC::encode, new ArmsPayload(300, (byte) (ArmsPayload.LEFT_HANDED + ArmsPayload.USES_OFFHAND)), "ac02 05");
		checkBytes((buffer, payload) -> CloudPayload.CODEC.encode(new FriendlyByteBuf(buffer), payload),
				new CloudPayload(5, position, 2.5F, -0.5F, 0x112233, true), "05" + positionBytes + "40200000 bf000000 00112233 01");
		checkBytes(KnownContentPayload.CODEC::encode, new KnownContentPayload(List.of("a", "bc"), List.of(), List.of("d"), List.of()),
				"02 'a' 'bc' 00 01 'd' 00");
		LOGGER.info("The bytes for clients of 1.8.9 are as written down");
	}

	private static void checkBytes(final ContentMessage message, final String expected) {
		checkBytes((buffer, payload) -> ContentPayload.CODEC.encode(new FriendlyByteBuf(buffer), payload), new ContentPayload(message), expected);
	}

	private interface Writer<T> {
		void write(ByteBuf buffer, T payload);
	}

	/** @param expected hexadecimal numbers, and names in quotation marks, which start with their length */
	private static <T> void checkBytes(final Writer<T> writer, final T payload, final String expected) {
		ByteBuf buffer = Unpooled.buffer();
		writer.write(buffer, payload);
		byte[] bytes = new byte[buffer.readableBytes()];
		buffer.readBytes(bytes);
		String written = HexFormat.of().formatHex(bytes);
		String bare = Pattern.compile("'([^']*)'").matcher(expected).replaceAll(name -> HexFormat.of().toHexDigits((byte) name.group(1).length())
				+ HexFormat.of().formatHex(name.group(1).getBytes(StandardCharsets.UTF_8)));
		check(written.equals(bare.replace(" ", "")), payload + " should be written as " + expected + ", but was " + written);
	}

	/** A client that takes none of the payloads gets what the game sends, and nothing else. */
	private static Scene checkOrdinaryClient(final ClientGameTestContext context, final TestDedicatedServerContext server) {
		Scene[] scene = new Scene[1];
		List<Packet<?>> sent = during(context, () -> {
			server.runCommand("setblock " + at(3, 0, 3) + " barrel[facing=up]");
			server.runCommand("setblock " + at(4, 0, 3) + " barrel[facing=north]");
			server.runCommand("setblock " + at(3, 1, 3) + " red_concrete");
			server.runCommand("playsound item.trident.throw master @a " + at(1, 0, 2));
			server.runCommand("effect give @a oozing 100 1");
			server.runCommand("effect clear @a oozing");
			server.runCommand("summon wind_charge " + at(-4, 2, -4) + " {Motion:[0d,-1d,0d]}");
			scene[0] = server.computeOnServer(VersionOlderClientGameTest::prepare);
		});
		check(payloads(sent, CustomPacketPayload.class).stream().noneMatch(payload -> List.of(CloudPayload.TYPE, ArmsPayload.TYPE, ContentPayload.TYPE)
				.contains(payload.type())), "an ordinary client should not be told anything more, but got " + sent);
		for (Class<?> ordinary : List.of(ClientboundSoundPacket.class, ClientboundUpdateMobEffectPacket.class, ClientboundRemoveMobEffectPacket.class,
				ClientboundExplodePacket.class)) {
			check(sent.stream().anyMatch(ordinary::isInstance), "an ordinary client should get a " + ordinary.getSimpleName());
		}
		LOGGER.info("An ordinary client only gets the {} packets of the game", sent.size());
		return scene[0];
	}

	private static Scene prepare(final MinecraftServer minecraft) {
		ServerPlayer player = CombatScenarios.player(minecraft);
		ServerLevel level = player.level();
		FakePlayer other = FakePlayer.get(level);
		other.snapTo(BASE.getX() - 2.5, BASE.getY(), BASE.getZ() + 3.5, 180.0F, 0.0F);
		other.setMainArm(HumanoidArm.LEFT);
		other.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SHIELD));
		player.connection.send(ClientboundPlayerInfoUpdatePacket.createPlayerInitializing(List.of(other)));
		level.addNewPlayer(other);
		minecraft.getCommands().performPrefixedCommand(minecraft.createCommandSourceStack(), "summon area_effect_cloud " + at(-4, 0, 4)
				+ " {Radius:2.5f,WaitTime:0,Duration:100000,potion_contents:{custom_color:" + CLOUD_COLOR + "},Tags:[\"cloud\"]}");
		Entity cloud = level.getEntities((Entity) null, other.getBoundingBox().inflate(FLOOR), entity -> entity.entityTags().contains("cloud")).getFirst();
		return new Scene(throwTrident(level, new ItemStack(Items.TRIDENT), other).getId(), cloud.getId(), other.getId());
	}

	/** A trident that hovers. */
	private static ThrownTrident throwTrident(final ServerLevel level, final ItemStack stack, final ServerPlayer owner) {
		ThrownTrident trident = new ThrownTrident(level, owner, stack);
		trident.setNoGravity(true);
		trident.snapTo(BASE.getX() + 2.5, BASE.getY() + 3.25, BASE.getZ() - 1.5, 30.0F, 10.0F);
		trident.setDeltaMovement(0.0, 0.03125, 0.0);
		level.addFreshEntity(trident);
		return trident;
	}

	/** The edition of the mod without content of its own takes the clouds and the arms. */
	private static void checkActing(final ClientGameTestContext context, final TestDedicatedServerContext server, final Scene scene) {
		List<Packet<?>> sent = during(context, () -> context.runOnClient(client -> {
			ClientPlayNetworking.registerGlobalReceiver(CloudPayload.TYPE, (payload, info) -> { });
			ClientPlayNetworking.registerGlobalReceiver(ArmsPayload.TYPE, (payload, info) -> { });
		}));
		Vec3 cloud = server.computeOnServer(minecraft -> level(minecraft).getEntity(scene.cloud).position());
		check(payloads(sent, CloudPayload.class).contains(new CloudPayload(scene.cloud, cloud, 2.5F, 0.0F, CLOUD_COLOR, false)),
				"the client should be told of the cloud that is already there, but got " + payloads(sent, CustomPacketPayload.class));
		check(payloads(sent, ArmsPayload.class).equals(List.of(new ArmsPayload(scene.other, (byte) ArmsPayload.LEFT_HANDED))),
				"the client should be told that the other player is left-handed, but got " + payloads(sent, ArmsPayload.class));
		checkOffhand(sent, scene, Items.SHIELD.getDefaultInstance());
		check(messages(sent).isEmpty(), "a client that takes no content should not be asked for it, but got " + messages(sent));
		LOGGER.info("A client that joins the scene late is told {}", payloads(sent, CustomPacketPayload.class));
	}

	/** An offhand comes as the main hand of an entity that does not exist, so that ViaVersion translates the item. */
	private static void checkOffhand(final List<Packet<?>> sent, final Scene scene, final ItemStack expected) {
		List<ClientboundSetEquipmentPacket> hands = packets(sent, ClientboundSetEquipmentPacket.class).stream()
				.filter(packet -> packet.getEntity() == -1 - scene.other).toList();
		check(hands.size() == 1 && hands.getFirst().getSlots().size() == 1 && hands.getFirst().getSlots().getFirst().getFirst() == EquipmentSlot.MAINHAND
				&& ItemStack.matches(hands.getFirst().getSlots().getFirst().getSecond(), expected),
				"the client should be told that the other player holds " + expected + " in the offhand, but got " + hands.size() + " packets");
	}

	private static void checkQuestion(final ClientGameTestContext context, final TestDedicatedServerContext server, final Scene scene) {
		List<Packet<?>> sent = during(context,
				() -> context.runOnClient(client -> ClientPlayNetworking.registerGlobalReceiver(ContentPayload.TYPE, (payload, info) -> { })));
		check(messages(sent).equals(List.of(new ContentMessage.Question(ContentMessage.FORMAT))),
				"the client should be asked for its content, and told nothing before it answers, but got " + messages(sent));

		sent = during(context, () -> context.runOnClient(client -> ClientPlayNetworking.send(CONTENT)));
		List<ContentMessage.Seen> seen = messages(sent, ContentMessage.Seen.class);
		check(seen.size() == 1 && seen.getFirst().id() == scene.trident && seen.getFirst().type().equals("trident"),
				"the client should be told of the trident that is already there, but got " + seen);
		checkSection(sent);
		LOGGER.info("A client that answers is told of {} entity and {}", seen.size(), blocks(messages(sent, ContentMessage.Section.class)));

		sent = during(context, () -> context.runOnClient(client -> ClientPlayNetworking.send(CONTENT)));
		check(messages(sent).isEmpty(), "a second answer should change nothing, but the client got " + messages(sent).size() + " messages");
	}

	private static void checkSection(final List<Packet<?>> sent) {
		Map<BlockPos, String> blocks = blocks(messages(sent, ContentMessage.Section.class));
		check(blocks.equals(Map.of(BASE.offset(3, 0, 3), "minecraft:barrel[facing=up,open=false]", BASE.offset(4, 0, 3), "minecraft:barrel[facing=north,open=false]",
				BASE.offset(3, 1, 3), "minecraft:red_concrete")), "the client should be told of the three blocks that it has, but got " + blocks);
	}

	/** Every block that the sections name. */
	private static Map<BlockPos, String> blocks(final List<ContentMessage.Section> sections) {
		Map<BlockPos, String> blocks = new HashMap<>();
		for (ContentMessage.Section section : sections) {
			int index = 0;
			for (int run = 0; run < section.runs().length; run += 2) {
				for (int end = index + section.runs()[run + 1]; index < end; index++) {
					if (section.runs()[run] > 0) {
						blocks.put(new BlockPos((section.x() << 4) + (index & 15), (section.y() << 4) + (index >> 8), (section.z() << 4) + (index >> 4 & 15)),
								section.palette().get(section.runs()[run] - 1));
					}
				}
			}
			check(index == ContentMessage.SECTION_BLOCKS, "a section should have 4096 blocks, but had " + index);
		}
		return blocks;
	}

	private static void checkEntities(final ClientGameTestContext context, final TestDedicatedServerContext server, final Scene scene) {
		int[] number = new int[1];
		List<Packet<?>> sent = during(context, () -> number[0] = server.computeOnServer(minecraft -> {
			ItemStack stack = new ItemStack(Items.TRIDENT);
			stack.enchant(minecraft.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.LOYALTY), 3);
			return throwTrident(level(minecraft), stack, (ServerPlayer) level(minecraft).getEntity(scene.other)).getId();
		}));
		ContentMessage.Seen expected = new ContentMessage.Seen(number[0], "trident", scene.other,
				new Vec3(BASE.getX() + 2.5, BASE.getY() + 3.25, BASE.getZ() - 1.5), 30.0F, 10.0F, new Vec3(0.0, 0.03125, 0.0), (byte) 3, true, "");
		check(messages(sent).equals(List.of(expected)), "the client should be told " + expected + ", but got " + messages(sent));
		check(indexOf(sent, packet -> packet instanceof ClientboundAddEntityPacket added && added.getId() == number[0])
				< indexOf(sent, packet -> payload(packet) instanceof ContentPayload), "the entity itself should come first");

		sent = during(context, () -> {
			server.runCommand("summon falling_block " + at(0, 5, 3) + " {BlockState:\"minecraft:red_concrete\",NoGravity:1b,Time:1}");
			server.runCommand("summon falling_block " + at(2, 5, 3) + " {BlockState:\"minecraft:sand\",NoGravity:1b,Time:1}");
			server.runCommand("summon arrow " + at(4, 5, 3) + " {NoGravity:1b}");
		});
		check(messages(sent, ContentMessage.Seen.class).stream().map(seen -> seen.type() + " " + seen.block() + " " + seen.owner()).toList()
				.equals(List.of("falling_block minecraft:red_concrete -1")), "the client should only be told of the red concrete, but got " + messages(sent));
		server.runCommand("kill @e[type=falling_block]");
		server.runCommand("kill @e[type=arrow]");
		LOGGER.info("The client is told {}", expected);
	}

	private static void checkSounds(final ClientGameTestContext context, final TestDedicatedServerContext server, final Scene scene) {
		List<Packet<?>> sent = during(context, () -> server.runCommand("playsound item.trident.throw master @a " + at(1, 0, 2) + " 0.5 1.5"));
		check(messages(sent).equals(List.of(new ContentMessage.Sound("item.trident.throw", Vec3.atBottomCenterOf(BASE.offset(1, 0, 2)), 0.5F, 1.5F))),
				"the client should be told of the sound, but got " + messages(sent));
		check(packets(sent, ClientboundSoundPacket.class).isEmpty(), "a sound that the client has should not come twice");

		sent = during(context, () -> server.runCommand("playsound block.anvil.land master @a " + at(1, 0, 2)));
		check(messages(sent).isEmpty() && packets(sent, ClientboundSoundPacket.class).size() == 1, "other sounds should come as always");

		sent = during(context, () -> server.runOnServer(minecraft -> {
			Entity trident = level(minecraft).getEntity(scene.trident);
			level(minecraft).playSound(null, trident, SoundEvents.TRIDENT_RETURN, SoundSource.NEUTRAL, 1.0F, 1.0F);
			level(minecraft).playSound(null, trident, SoundEvents.ANVIL_LAND, SoundSource.NEUTRAL, 1.0F, 1.0F);
		}));
		check(messages(sent, ContentMessage.Sound.class).stream().map(ContentMessage.Sound::name).toList().equals(List.of("item.trident.return"))
				&& packets(sent, ClientboundSoundEntityPacket.class).size() == 1, "of sounds of an entity, only the client's should be told, but got " + messages(sent));

		sent = during(context, () -> server.runOnServer(minecraft -> {
			level(minecraft).levelEvent(LevelEvent.SOUND_GRINDSTONE_USED, BASE, 0);
			level(minecraft).levelEvent(LevelEvent.SOUND_SMITHING_TABLE_USED, BASE, 0);
		}));
		check(messages(sent, ContentMessage.Sound.class).stream().map(sound -> sound.name() + " " + sound.position()).toList()
				.equals(List.of("block.grindstone.use " + Vec3.atCenterOf(BASE))), "the client should be told of the grindstone, but got " + messages(sent));
		check(events(sent).equals(List.of(LevelEvent.SOUND_SMITHING_TABLE_USED)), "only the smithing table should come as an event, but got " + events(sent));
		LOGGER.info("The client is told of the sounds that it has, and gets others as always");
	}

	private static void checkMusic(final ClientGameTestContext context, final TestDedicatedServerContext server) {
		List<Packet<?>> sent = during(context, () -> server.runOnServer(minecraft -> {
			playSong(minecraft, JukeboxSongs.PIGSTEP);
			playSong(minecraft, JukeboxSongs.CAT);
			level(minecraft).levelEvent(LevelEvent.SOUND_STOP_JUKEBOX_SONG, BASE, 0);
		}));
		check(messages(sent).equals(List.of(music("music_disc.pigstep"), music(""))),
				"the client should be told of the song that it has, and to stop the music, but got " + messages(sent));
		check(events(sent).equals(List.of(LevelEvent.SOUND_PLAY_JUKEBOX_SONG)), "a song of 1.8.9 should come as an event, but got " + events(sent));
		LOGGER.info("The client is told {}", messages(sent));
	}

	private static ContentMessage music(final String name) {
		return new ContentMessage.Music(BASE.getX(), BASE.getY(), BASE.getZ(), name);
	}

	private static void playSong(final MinecraftServer minecraft, final ResourceKey<JukeboxSong> song) {
		Registry<JukeboxSong> songs = minecraft.registryAccess().lookupOrThrow(Registries.JUKEBOX_SONG);
		int id = songs.getId(songs.getValueOrThrow(song));
		level(minecraft).levelEvent(LevelEvent.SOUND_PLAY_JUKEBOX_SONG, BASE, id);
	}

	private static void checkEffects(final ClientGameTestContext context, final TestDedicatedServerContext server) {
		int player = server.computeOnServer(minecraft -> CombatScenarios.player(minecraft).getId());
		List<Packet<?>> sent = during(context, () -> {
			server.runCommand("effect give @a oozing 100 1");
			server.runCommand("effect give @a speed 100 1 true");
		});
		check(messages(sent).size() == 1 && messages(sent).getFirst() instanceof ContentMessage.Effect effect && effect.duration() > 1900
				&& effect.equals(new ContentMessage.Effect(player, "oozing", 1, effect.duration(), false, true)),
				"the client should be told of Oozing II, but got " + messages(sent));
		check(packets(sent, ClientboundUpdateMobEffectPacket.class).size() == 1, "only Speed should come as always");
		sent = during(context, () -> server.runCommand("effect clear @a"));
		check(messages(sent).equals(List.of(new ContentMessage.EffectGone(player, "oozing"))) && packets(sent, ClientboundRemoveMobEffectPacket.class).size() == 1,
				"the client should be told that Oozing is over, but got " + messages(sent));
		LOGGER.info("The client is told of the effects that it has, and gets others as always");
	}

	/** The burst of a wind charge is an explosion, which older releases would draw and hear as one of TNT. */
	private static void checkWind(final ClientGameTestContext context, final TestDedicatedServerContext server) {
		List<Packet<?>> sent = during(context, () -> server.runCommand("summon wind_charge " + at(-4, 2, -4) + " {Motion:[0d,-1d,0d]}"));
		List<ContentMessage.Gusts> gusts = messages(sent, ContentMessage.Gusts.class);
		check(gusts.size() == 1 && !gusts.getFirst().areMany() && Math.abs(gusts.getFirst().position().x - BASE.getX() + 4.0) < 1.0,
				"the client should be told of the gusts, but got " + messages(sent));
		check(messages(sent, ContentMessage.Sound.class).stream().map(ContentMessage.Sound::name).toList().equals(List.of("entity.wind_charge.wind_burst")),
				"the client should be told of the burst's sound, but got " + messages(sent));
		check(packets(sent, ClientboundExplodePacket.class).isEmpty(), "a burst of wind should not come as an explosion");
		sent = during(context, () -> server.runCommand("summon tnt " + at(-4, 0, -4) + " {fuse:0,explosion_power:0f}"));
		check(packets(sent, ClientboundExplodePacket.class).size() == 1 && messages(sent).isEmpty(), "an explosion should come as always");
		LOGGER.info("The client is told {}", gusts);
	}

	private static void checkBlocks(final ClientGameTestContext context, final TestDedicatedServerContext server) {
		List<Packet<?>> sent = during(context, () -> server.runCommand("setblock " + at(0, 0, 4) + " barrel[facing=east,open=true]"));
		check(messages(sent).equals(List.of(change(0, "minecraft:barrel[facing=east,open=true]"))), "the client should be told of the barrel, but got " + messages(sent));
		check(indexOf(sent, packet -> packet instanceof ClientboundBlockUpdatePacket) < indexOf(sent, packet -> payload(packet) instanceof ContentPayload),
				"the block itself should come first");
		// Several changes in a section come in one packet.
		sent = during(context, () -> fill(server, BASE.offset(0, 0, 4), BASE.offset(2, 0, 4), "red_concrete"));
		check(messages(sent).size() == 3 && messages(sent).containsAll(List.of(change(0, "minecraft:red_concrete"), change(1, "minecraft:red_concrete"),
				change(2, "minecraft:red_concrete"))), "the client should be told of three blocks, but got " + messages(sent));
		sent = during(context, () -> fill(server, BASE.offset(0, 0, 4), BASE.offset(2, 0, 4), "air"));
		check(messages(sent).isEmpty(), "the client should not be told of blocks that ViaVersion knows, but got " + messages(sent));

		teleport(context, server, FAR);
		PacketRecorder.clear();
		teleport(context, server, BASE.getX() + " " + BASE.getY() + " " + BASE.getZ());
		context.waitFor(client -> !messages(PacketRecorder.received(), ContentMessage.Section.class).isEmpty());
		context.waitTicks(TELL_TICKS);
		sent = PacketRecorder.received();
		checkSection(sent);
		check(indexOf(sent, packet -> packet instanceof ClientboundLevelChunkWithLightPacket chunk && chunk.x() == BASE.getX() >> 4 && chunk.z() == BASE.getZ() >> 4)
				< indexOf(sent, packet -> payload(packet) instanceof ContentPayload payload && payload.message() instanceof ContentMessage.Section),
				"the chunk itself should come first");
		LOGGER.info("The client is told of changed blocks, and of those in chunks that load");
	}

	private static ContentMessage change(final int x, final String block) {
		return new ContentMessage.Change(BASE.getX() + x, BASE.getY(), BASE.getZ() + 4, block);
	}

	private static void checkArms(final ClientGameTestContext context, final TestDedicatedServerContext server, final Scene scene) {
		List<Packet<?>> sent = during(context, () -> act(server, scene, other -> holdInOffhand(other, new ItemStack(Items.APPLE, 2))));
		checkOffhand(sent, scene, new ItemStack(Items.APPLE, 2));
		sent = during(context, () -> act(server, scene, other -> other.swing(InteractionHand.OFF_HAND, SwingAnimation.DEFAULT, true)));
		check(arms(sent).equals(List.of(ArmsPayload.LEFT_HANDED + ArmsPayload.SWINGS_OFFHAND)), "the client should be told of the offhand's swing, but got " + arms(sent));
		check(packets(sent, ClientboundSwingAnimationPacket.class).stream().map(ClientboundSwingAnimationPacket::hand).toList().equals(List.of(InteractionHand.MAIN_HAND)),
				"the swing should come as the only one that 1.8.9 knows");
		check(indexOf(sent, packet -> payload(packet) instanceof ArmsPayload) < indexOf(sent, packet -> packet instanceof ClientboundSwingAnimationPacket),
				"the client should know the hand before the swing");
		sent = during(context, () -> act(server, scene, other -> other.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true)));
		check(arms(sent).equals(List.of(ArmsPayload.LEFT_HANDED)), "the client should be told of the main hand's swing, but got " + arms(sent));
		sent = during(context, () -> act(server, scene, other -> other.startUsingItem(InteractionHand.OFF_HAND)));
		check(arms(sent).equals(List.of(ArmsPayload.LEFT_HANDED + ArmsPayload.USES_OFFHAND)), "the client should be told that the offhand is used, but got " + arms(sent));
		check(indexOf(sent, packet -> payload(packet) instanceof ArmsPayload)
				< indexOf(sent, packet -> packet instanceof ClientboundSetEntityDataPacket data && data.id() == scene.other), "the client should know the hand before the use");
		sent = during(context, () -> act(server, scene, other -> {
			other.stopUsingItem();
			other.setMainArm(HumanoidArm.RIGHT);
		}));
		check(arms(sent).equals(List.of(0)), "the client should be told that nothing is unusual anymore, but got " + arms(sent));
		sent = during(context, () -> act(server, scene, other -> holdInOffhand(other, ItemStack.EMPTY)));
		checkOffhand(sent, scene, ItemStack.EMPTY);
		LOGGER.info("The client is told how another player uses the offhand");
	}

	private static void act(final TestDedicatedServerContext server, final Scene scene, final Consumer<ServerPlayer> action) {
		server.runOnServer(minecraft -> action.accept((ServerPlayer) level(minecraft).getEntity(scene.other)));
	}

	/** The other player has no ticks of their own, in which the game would tell of the item. */
	private static void holdInOffhand(final ServerPlayer other, final ItemStack stack) {
		other.setItemInHand(InteractionHand.OFF_HAND, stack);
		other.level().getChunkSource().sendToTrackingPlayers(other, new ClientboundSetEquipmentPacket(other.getId(), List.of(Pair.of(EquipmentSlot.OFFHAND, stack))));
	}

	private static List<Integer> arms(final List<Packet<?>> sent) {
		return payloads(sent, ArmsPayload.class).stream().map(payload -> (int) payload.flags()).toList();
	}

	private static void checkOwnArms(final ClientGameTestContext context, final TestDedicatedServerContext server) {
		List<Packet<?>> sent = during(context, () -> server.runOnServer(minecraft -> CombatScenarios.player(minecraft).swing(InteractionHand.OFF_HAND, SwingAnimation.DEFAULT, true)));
		check(arms(sent).isEmpty() && packets(sent, ClientboundSwingAnimationPacket.class).stream().allMatch(swing -> swing.hand() == InteractionHand.OFF_HAND)
				&& !packets(sent, ClientboundSwingAnimationPacket.class).isEmpty(), "the player's own arms are the client's, but got " + sent);
	}

	private static void checkClouds(final ClientGameTestContext context, final TestDedicatedServerContext server, final Scene scene) {
		List<Packet<?>> sent = during(context, () -> server.runCommand("data merge entity @e[tag=cloud,limit=1] {Radius:1.5f}"));
		check(payloads(sent, CloudPayload.class).stream().anyMatch(cloud -> cloud.id() == scene.cloud && cloud.radius() == 1.5F),
				"the client should be told that the cloud is smaller, but got " + payloads(sent, CloudPayload.class));
		sent = during(context, () -> server.runCommand("kill @e[tag=cloud]"));
		check(payloads(sent, CloudPayload.class).equals(List.of(CloudPayload.gone(scene.cloud))), "the client should be told that the cloud is gone, but got "
				+ payloads(sent, CloudPayload.class));
		server.runOnServer(minecraft -> {
			ServerPlayer other = (ServerPlayer) level(minecraft).getEntity(scene.other);
			CombatScenarios.player(minecraft).connection.send(new ClientboundPlayerInfoRemovePacket(List.of(other.getUUID())));
			level(minecraft).removePlayerImmediately(other, Entity.RemovalReason.DISCARDED);
		});
		LOGGER.info("The client is told of clouds until they are gone");
	}

	private static ServerLevel level(final MinecraftServer minecraft) {
		return CombatScenarios.player(minecraft).level();
	}

	private static String at(final int x, final int y, final int z) {
		return BASE.getX() + x + " " + (BASE.getY() + y) + " " + (BASE.getZ() + z);
	}

	private static void teleport(final ClientGameTestContext context, final TestDedicatedServerContext server, final String position) {
		server.runCommand("tp @a[gamemode=creative] " + position);
		server.runOnServer(minecraft -> {
			CombatScenarios.player(minecraft).getAbilities().flying = true;
			CombatScenarios.player(minecraft).onUpdateAbilities();
		});
		context.waitTicks(TELL_TICKS);
	}

	/** What the client receives because of {@code action}. */
	private static List<Packet<?>> during(final ClientGameTestContext context, final Runnable action) {
		PacketRecorder.clear();
		action.run();
		context.waitTicks(TELL_TICKS);
		return PacketRecorder.received();
	}

	private static <T> List<T> packets(final List<Packet<?>> sent, final Class<T> type) {
		return sent.stream().filter(type::isInstance).map(type::cast).toList();
	}

	private static CustomPacketPayload payload(final Packet<?> packet) {
		return packet instanceof ClientboundCustomPayloadPacket custom ? custom.payload() : null;
	}

	private static <T> List<T> payloads(final List<Packet<?>> sent, final Class<T> type) {
		return sent.stream().map(VersionOlderClientGameTest::payload).filter(type::isInstance).map(type::cast).toList();
	}

	private static List<ContentMessage> messages(final List<Packet<?>> sent) {
		return messages(sent, ContentMessage.class);
	}

	private static <T> List<T> messages(final List<Packet<?>> sent, final Class<T> type) {
		return payloads(sent, ContentPayload.class).stream().map(ContentPayload::message).filter(type::isInstance).map(type::cast).toList();
	}

	private static List<Integer> events(final List<Packet<?>> sent) {
		return packets(sent, ClientboundLevelEventPacket.class).stream().map(ClientboundLevelEventPacket::getType).toList();
	}

	/** The place of the first packet that is meant, or one after all of them. */
	private static int indexOf(final List<Packet<?>> sent, final Predicate<Packet<?>> meant) {
		for (int index = 0; index < sent.size(); index++) {
			if (meant.test(sent.get(index))) {
				return index;
			}
		}
		return Integer.MAX_VALUE;
	}
}
