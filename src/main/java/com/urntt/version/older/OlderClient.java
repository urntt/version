package com.urntt.version.older;

import com.mojang.datafixers.util.Pair;
import com.urntt.version.mixin.older.ThrownTridentAccessor;
import com.urntt.version.network.ArmsPayload;
import com.urntt.version.network.CloudPayload;
import com.urntt.version.network.ContentPayload;
import com.urntt.version.network.KnownContentPayload;
import it.unimi.dsi.fastutil.ints.Int2IntMap;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import java.util.Collection;
import java.util.List;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.network.protocol.game.ClientboundLevelEventPacket;
import net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket;
import net.minecraft.network.protocol.game.ClientboundRemoveMobEffectPacket;
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundSetEquipmentPacket;
import net.minecraft.network.protocol.game.ClientboundSoundEntityPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.network.protocol.game.ClientboundSwingAnimationPacket;
import net.minecraft.network.protocol.game.ClientboundUpdateMobEffectPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.ARGB;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.TraceableEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A client of 1.8.9 that joins through ViaVersion and its family, and has the mod's edition for that release. They turn
 * whatever 1.8.9 lacks into something else, or leave it out. Where this client has the real thing, the server tells it
 * besides. Only what the player sees and hears depends on it.
 *
 * <p>Everything starts from the packets that the game sends to the player, so nothing has to be watched for others.
 */
public final class OlderClient {
	/** What the cloud of dragon's breath looks like: the middle of the colors that its particles have. */
	private static final int DRAGON_BREATH_COLOR = 0xCB00E6;
	private static final float LOWEST_PITCH = 0.9F;
	private static final float PITCHES = 0.1F;
	private static final float EXPLOSION_VOLUME = 4.0F;
	private static final float EXPLOSION_PITCH = 0.7F;
	private static final float EXPLOSION_PITCHES = 0.2F;

	private final ServerGamePacketListenerImpl connection;
	/** What the client has, once it has said so. */
	private @Nullable KnownContent content;
	/** The flags of {@link ArmsPayload} that the client knows of, by the player's number, except for those without any. */
	private final Int2IntMap toldArms = new Int2IntOpenHashMap();
	/** The clouds that the client draws. */
	private final IntSet toldClouds = new IntOpenHashSet();

	private OlderClient(final ServerGamePacketListenerImpl connection) {
		this.connection = connection;
	}

	/** The client of {@code player}, or {@code null} if it is one of this release, or does not have the mod. */
	private static @Nullable OlderClient of(final ServerPlayer player) {
		return ((OlderConnection) player.connection).version$olderClient();
	}

	/** Called when the client has said that it takes the payloads {@code channels}, perhaps not all at once. */
	public static void onChannels(final ServerPlayer player, final Collection<Identifier> channels) {
		boolean takesClouds = channels.contains(CloudPayload.TYPE.id());
		boolean takesArms = channels.contains(ArmsPayload.TYPE.id());
		boolean hasContent = channels.contains(ContentPayload.TYPE.id());
		if (!takesClouds && !takesArms && !hasContent) {
			return;
		}
		OlderClient client = of(player);
		if (client == null) {
			client = new OlderClient(player.connection);
			((OlderConnection) player.connection).version$setOlderClient(client);
		}
		if (takesClouds) {
			client.forEachSeen(client::tellCloud);
		}
		if (takesArms) {
			client.forEachSeen(client::tellPlayer);
		}
		if (hasContent) {
			client.tell(new ContentMessage.Question(ContentMessage.FORMAT));
		}
	}

	/** Called when the client has answered the question for its content. Only its first answer counts, since telling of all that it sees takes a while. */
	public static void onContent(final ServerPlayer player, final KnownContentPayload told) {
		OlderClient client = of(player);
		if (client != null && client.content == null) {
			client.content = KnownContent.of(told);
			client.catchUp();
		}
	}

	/** Tells of the content that the game had already sent. */
	private void catchUp() {
		ServerPlayer player = this.connection.player;
		player.getChunkTrackingView().forEach(pos -> {
			if (!this.connection.chunkSender.isPending(pos.pack())) {
				this.tellChunk(pos.x(), pos.z());
			}
		});
		this.forEachSeen(this::tellEntity);
	}

	private void forEachSeen(final Consumer<Entity> action) {
		ServerPlayer player = this.connection.player;
		for (Entity entity : player.level().getAllEntities()) {
			if (entity != player && PlayerLookup.tracking(entity).contains(player)) {
				action.accept(entity);
			}
		}
	}

	/** Whether this is the thread that the game runs on, which may read the world. Mods may send packets from others. */
	public boolean isInTurn() {
		return this.level().getServer().isSameThread();
	}

	/** Called before {@code packet} is sent. Returns what to send, or {@code null} if the client has been told in another way. */
	public @Nullable Packet<?> translate(final Packet<?> packet) {
		return switch (packet) {
			case ClientboundSoundPacket sound -> this.playSound(sound.getSound().value(), new Vec3(sound.getX(), sound.getY(), sound.getZ()),
					sound.getVolume(), sound.getPitch()) ? null : packet;
			case ClientboundSoundEntityPacket sound -> {
				Entity source = this.level().getEntity(sound.getId());
				yield source != null && this.playSound(sound.getSound().value(), source.position(), sound.getVolume(), sound.getPitch()) ? null : packet;
			}
			case ClientboundLevelEventPacket event -> this.playSound(event) ? null : packet;
			case ClientboundExplodePacket explosion -> this.showGusts(explosion) ? null : packet;
			case ClientboundUpdateMobEffectPacket told when this.has(told.getEffect()) -> {
				this.tell(new ContentMessage.Effect(told.getEntityId(), name(told.getEffect()), told.getEffectAmplifier(), told.getEffectDurationTicks(),
						told.isEffectAmbient(), told.isEffectVisible()));
				yield null;
			}
			case ClientboundRemoveMobEffectPacket told when this.has(told.effect()) -> {
				this.tell(new ContentMessage.EffectGone(told.entityId(), name(told.effect())));
				yield null;
			}
			case ClientboundSwingAnimationPacket swing when this.takesArms() && this.other(swing.entityId()) instanceof Player player -> {
				boolean isOffhand = swing.hand() == InteractionHand.OFF_HAND;
				this.tellArms(player, isOffhand ? ArmsPayload.SWINGS_OFFHAND : 0);
				// 1.8.9 only knows one swing, of the arm that it has been told of.
				yield isOffhand ? new ClientboundSwingAnimationPacket(swing.entityId(), InteractionHand.MAIN_HAND, swing.animation()) : packet;
			}
			case ClientboundSetEntityDataPacket data -> {
				// Before the client learns that a player uses an item, because it then asks at once with which hand.
				if (this.other(data.id()) instanceof Player player) {
					this.tellArms(player, this.toldArms.get(player.getId()) & ArmsPayload.SWINGS_OFFHAND);
				}
				yield packet;
			}
			default -> packet;
		};
	}

	/** Called after a packet has been sent. */
	public void onSent(final Packet<?> packet) {
		switch (packet) {
			case ClientboundBundlePacket bundle -> bundle.subPackets().forEach(this::onSent);
			case ClientboundAddEntityPacket added -> {
				Entity entity = this.level().getEntity(added.getId());
				if (entity != null) {
					this.onSeen(entity);
				}
			}
			case ClientboundRemoveEntitiesPacket removed -> removed.entityIds().forEach(id -> {
				this.toldArms.remove(id);
				if (this.toldClouds.remove(id)) {
					ServerPlayNetworking.send(this.connection.player, CloudPayload.gone(id));
				}
			});
			case ClientboundSetEntityDataPacket data -> this.tellCloud(this.level().getEntity(data.id()));
			case ClientboundSetEquipmentPacket equipment -> {
				for (Pair<EquipmentSlot, ItemStack> slot : equipment.getSlots()) {
					if (slot.getFirst() == EquipmentSlot.OFFHAND && this.other(equipment.getEntity()) instanceof Player player) {
						this.tellOffhand(player, slot.getSecond());
					}
				}
			}
			case ClientboundLevelChunkWithLightPacket sent -> this.tellChunk(sent.x(), sent.z());
			case ClientboundBlockUpdatePacket update -> this.tellChange(update.getPos(), update.getBlockState());
			case ClientboundSectionBlocksUpdatePacket updates -> updates.runUpdates(this::tellChange);
			default -> {
			}
		}
	}

	private ServerLevel level() {
		return this.connection.player.level();
	}

	/** The entity with the number {@code id}, unless that is the player whose client this is, or {@code null}. */
	private @Nullable Entity other(final int id) {
		Entity entity = this.level().getEntity(id);
		return entity == this.connection.player ? null : entity;
	}

	private void tell(final ContentMessage message) {
		ServerPlayNetworking.send(this.connection.player, new ContentPayload(message));
	}

	private boolean has(final Holder<MobEffect> effect) {
		return this.content != null && this.content.effects().contains(effect.value());
	}

	private boolean takesArms() {
		return ServerPlayNetworking.canSend(this.connection.player, ArmsPayload.TYPE);
	}

	private static String name(final Holder<MobEffect> effect) {
		return BuiltInRegistries.MOB_EFFECT.getKey(effect.value()).getPath();
	}

	private boolean playSound(final SoundEvent sound, final Vec3 position, final float volume, final float pitch) {
		if (this.content == null || !this.content.has(sound)) {
			return false;
		}
		this.tell(new ContentMessage.Sound(sound.location().getPath(), position, volume, pitch));
		return true;
	}

	/** The only explosions with a sound that 1.8.9 lacks are those of wind. ViaVersion makes ordinary ones of them. */
	private boolean showGusts(final ClientboundExplodePacket explosion) {
		RandomSource random = this.level().getRandom();
		float pitch = (1.0F + (random.nextFloat() - random.nextFloat()) * EXPLOSION_PITCHES) * EXPLOSION_PITCH;
		if (explosion.explosionSound().isEmpty()
				|| !this.playSound(explosion.explosionSound().get().value(), explosion.center(), EXPLOSION_VOLUME, pitch)) {
			return false;
		}
		ParticleType<?> particle = explosion.explosionParticle().map(ParticleOptions::getType).orElse(null);
		if (particle == ParticleTypes.GUST_EMITTER_SMALL || particle == ParticleTypes.GUST_EMITTER_LARGE) {
			this.tell(new ContentMessage.Gusts(explosion.center(), particle == ParticleTypes.GUST_EMITTER_LARGE));
		}
		return true;
	}

	/** Sounds that clients of this release play by themselves when a block is used ({@code LevelEventHandler}). */
	private boolean playSound(final ClientboundLevelEventPacket event) {
		return switch (event.getType()) {
			case LevelEvent.SOUND_GRINDSTONE_USED -> this.playSoundOfUse(SoundEvents.GRINDSTONE_USE, event.getPos());
			case LevelEvent.SOUND_SMITHING_TABLE_USED -> this.playSoundOfUse(SoundEvents.SMITHING_TABLE_USE, event.getPos());
			case LevelEvent.SOUND_PLAY_JUKEBOX_SONG -> this.playMusic(event.getPos(), event.getData());
			// ViaVersion makes the sound of a door of it, so the music would go on, whatever it is.
			case LevelEvent.SOUND_STOP_JUKEBOX_SONG -> this.content != null && this.tellMusic(event.getPos(), "");
			default -> false;
		};
	}

	private boolean playSoundOfUse(final SoundEvent sound, final BlockPos pos) {
		return this.playSound(sound, Vec3.atCenterOf(pos), 1.0F, this.level().getRandom().nextFloat() * PITCHES + LOWEST_PITCH);
	}

	private boolean playMusic(final BlockPos pos, final int song) {
		return this.level().registryAccess().lookupOrThrow(Registries.JUKEBOX_SONG).get(song)
				.map(known -> known.value().soundEvent().value())
				.filter(sound -> this.content != null && this.content.has(sound))
				.map(sound -> this.tellMusic(pos, sound.location().getPath()))
				.orElse(false);
	}

	private boolean tellMusic(final BlockPos pos, final String name) {
		this.tell(new ContentMessage.Music(pos.getX(), pos.getY(), pos.getZ(), name));
		return true;
	}

	/** Called once the client has been told of {@code entity} as far as ViaVersion can. */
	private void onSeen(final Entity entity) {
		this.tellPlayer(entity);
		this.tellCloud(entity);
		this.tellEntity(entity);
	}

	private void tellPlayer(final Entity entity) {
		if (entity instanceof Player player) {
			this.toldArms.remove(player.getId());
			this.tellArms(player, 0);
			if (!player.getOffhandItem().isEmpty()) {
				this.tellOffhand(player, player.getOffhandItem());
			}
		}
	}

	private void tellEntity(final Entity entity) {
		if (this.content != null && (this.content.entities().contains(entity.getType())
				|| entity instanceof FallingBlockEntity block && this.content.has(block.getBlockState()))) {
			this.tell(describe(entity));
		}
	}

	private void tellChunk(final int x, final int z) {
		LevelChunk chunk = this.content == null ? null : this.level().getChunkSource().getChunkNow(x, z);
		if (chunk != null) {
			this.content.describe(chunk).forEach(this::tell);
		}
	}

	private static ContentMessage describe(final Entity entity) {
		Entity owner = entity instanceof TraceableEntity traceable ? traceable.getOwner() : null;
		return new ContentMessage.Seen(entity.getId(), BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getPath(), owner == null ? -1 : owner.getId(),
				entity.position(), entity.getYRot(), entity.getXRot(), entity.getDeltaMovement(),
				entity instanceof ThrownTrident trident ? trident.getEntityData().get(ThrownTridentAccessor.version$loyalty()) : (byte) 0,
				entity instanceof ThrownTrident trident && trident.isFoil(),
				entity instanceof FallingBlockEntity block ? BlockStateParser.serialize(block.getBlockState()) : "");
	}

	private void tellCloud(final @Nullable Entity entity) {
		if (entity instanceof AreaEffectCloud cloud && ServerPlayNetworking.canSend(this.connection.player, CloudPayload.TYPE)) {
			this.toldClouds.add(cloud.getId());
			int color = cloud.getParticle() instanceof ColorParticleOption particle
					? ARGB.colorFromFloat(0.0F, particle.getRed(), particle.getGreen(), particle.getBlue()) : DRAGON_BREATH_COLOR;
			ServerPlayNetworking.send(this.connection.player,
					new CloudPayload(cloud.getId(), cloud.position(), cloud.getRadius(), cloud.getRadiusPerTick(), color, cloud.isWaiting()));
		}
	}

	private void tellArms(final Player player, final int swing) {
		int flags = swing | (player.getMainArm() == HumanoidArm.LEFT ? ArmsPayload.LEFT_HANDED : 0)
				| (player.isUsingItem() && player.getUsedItemHand() == InteractionHand.OFF_HAND ? ArmsPayload.USES_OFFHAND : 0);
		if (flags != this.toldArms.get(player.getId()) && this.takesArms()) {
			this.toldArms.put(player.getId(), flags);
			ServerPlayNetworking.send(this.connection.player, new ArmsPayload(player.getId(), (byte) flags));
		}
	}

	/** In a packet of the game, so that ViaVersion translates the item like all others. */
	private void tellOffhand(final Player player, final ItemStack stack) {
		if (this.takesArms()) {
			this.connection.send(new ClientboundSetEquipmentPacket(-1 - player.getId(), List.of(Pair.of(EquipmentSlot.MAINHAND, stack.copy()))));
		}
	}

	private void tellChange(final BlockPos pos, final BlockState state) {
		if (this.content != null && this.content.has(state)) {
			this.tell(new ContentMessage.Change(pos.getX(), pos.getY(), pos.getZ(), BlockStateParser.serialize(state)));
		}
	}
}
