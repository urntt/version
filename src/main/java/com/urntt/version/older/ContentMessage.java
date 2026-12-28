package com.urntt.version.older;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;

/**
 * What the server tells a client of an older release about content that ViaVersion and its family have to turn into
 * something else. Blocks are named as commands do, for example {@code minecraft:barrel[facing=up,open=false]}.
 *
 * <p>The client reads the bytes with code of its own, so whoever changes them has to raise {@link #FORMAT} and change
 * both. The tests of both have them written out.
 */
public sealed interface ContentMessage {
	/** The client only answers a server whose format it knows. */
	int FORMAT = 1;
	/** How many blocks a section of a chunk has. */
	int SECTION_BLOCKS = 4096;

	/** Asks what the client has. */
	record Question(int format) implements ContentMessage {
	}

	/**
	 * An entity that the client has already been told of as another one, or not at all.
	 *
	 * @param owner   the number of whoever threw or shot it, or -1
	 * @param loyalty the level of a trident's Loyalty
	 * @param glints  whether a trident shimmers
	 * @param block   what a falling block is, or nothing
	 */
	record Seen(int id, String type, int owner, Vec3 position, float yaw, float pitch, Vec3 motion, byte loyalty, boolean glints, String block)
			implements ContentMessage {
	}

	/** A sound that is not sent in any other way then. */
	record Sound(String name, Vec3 position, float volume, float pitch) implements ContentMessage {
	}

	/**
	 * What the jukebox at a place plays.
	 *
	 * @param name the sound event of the song, or nothing when the jukebox stops
	 */
	record Music(int x, int y, int z, String name) implements ContentMessage {
	}

	/** Gusts of wind where a wind charge bursts. */
	record Gusts(Vec3 position, boolean areMany) implements ContentMessage {
	}

	/** An effect that an entity gets. */
	record Effect(int entityId, String name, int amplifier, int duration, boolean isAmbient, boolean isVisible) implements ContentMessage {
	}

	record EffectGone(int entityId, String name) implements ContentMessage {
	}

	/**
	 * All blocks of a section that the client has, after the chunk.
	 *
	 * @param runs pairs of a number and how many blocks in a row it is for, first along x, then z, then y: 0 for blocks
	 *             that stay as they are, otherwise the place in {@code palette}, counted from 1
	 */
	record Section(int x, int y, int z, List<String> palette, int[] runs) implements ContentMessage {
	}

	/** A block that has changed to one that the client has. */
	record Change(int x, int y, int z, String block) implements ContentMessage {
	}

	static void write(final FriendlyByteBuf buffer, final ContentMessage message) {
		switch (message) {
			case Question question -> {
				buffer.writeByte(0);
				buffer.writeVarInt(question.format);
			}
			case Seen seen -> {
				buffer.writeByte(1);
				buffer.writeVarInt(seen.id);
				buffer.writeUtf(seen.type);
				buffer.writeVarInt(seen.owner);
				write(buffer, seen.position);
				buffer.writeFloat(seen.yaw);
				buffer.writeFloat(seen.pitch);
				write(buffer, seen.motion);
				buffer.writeByte(seen.loyalty);
				buffer.writeBoolean(seen.glints);
				buffer.writeUtf(seen.block);
			}
			case Sound sound -> {
				buffer.writeByte(2);
				buffer.writeUtf(sound.name);
				write(buffer, sound.position);
				buffer.writeFloat(sound.volume);
				buffer.writeFloat(sound.pitch);
			}
			case Effect effect -> {
				buffer.writeByte(3);
				buffer.writeVarInt(effect.entityId);
				buffer.writeUtf(effect.name);
				buffer.writeVarInt(effect.amplifier);
				buffer.writeVarInt(effect.duration);
				buffer.writeBoolean(effect.isAmbient);
				buffer.writeBoolean(effect.isVisible);
			}
			case EffectGone gone -> {
				buffer.writeByte(4);
				buffer.writeVarInt(gone.entityId);
				buffer.writeUtf(gone.name);
			}
			case Section section -> {
				buffer.writeByte(5);
				buffer.writeInt(section.x);
				buffer.writeInt(section.y);
				buffer.writeInt(section.z);
				buffer.writeVarInt(section.palette.size());
				section.palette.forEach(buffer::writeUtf);
				buffer.writeVarInt(section.runs.length);
				for (int number : section.runs) {
					buffer.writeVarInt(number);
				}
			}
			case Change change -> {
				buffer.writeByte(6);
				buffer.writeInt(change.x);
				buffer.writeInt(change.y);
				buffer.writeInt(change.z);
				buffer.writeUtf(change.block);
			}
			case Music music -> {
				buffer.writeByte(7);
				buffer.writeInt(music.x);
				buffer.writeInt(music.y);
				buffer.writeInt(music.z);
				buffer.writeUtf(music.name);
			}
			case Gusts gusts -> {
				buffer.writeByte(8);
				write(buffer, gusts.position);
				buffer.writeBoolean(gusts.areMany);
			}
		}
	}

	private static void write(final FriendlyByteBuf buffer, final Vec3 vector) {
		buffer.writeDouble(vector.x);
		buffer.writeDouble(vector.y);
		buffer.writeDouble(vector.z);
	}

	static ContentMessage read(final FriendlyByteBuf buffer) {
		byte kind = buffer.readByte();
		return switch (kind) {
			case 0 -> new Question(buffer.readVarInt());
			case 1 -> new Seen(buffer.readVarInt(), buffer.readUtf(), buffer.readVarInt(), readVector(buffer), buffer.readFloat(), buffer.readFloat(),
					readVector(buffer), buffer.readByte(), buffer.readBoolean(), buffer.readUtf());
			case 2 -> new Sound(buffer.readUtf(), readVector(buffer), buffer.readFloat(), buffer.readFloat());
			case 3 -> new Effect(buffer.readVarInt(), buffer.readUtf(), buffer.readVarInt(), buffer.readVarInt(), buffer.readBoolean(), buffer.readBoolean());
			case 4 -> new EffectGone(buffer.readVarInt(), buffer.readUtf());
			case 5 -> new Section(buffer.readInt(), buffer.readInt(), buffer.readInt(), readNames(buffer), readRuns(buffer));
			case 6 -> new Change(buffer.readInt(), buffer.readInt(), buffer.readInt(), buffer.readUtf());
			case 7 -> new Music(buffer.readInt(), buffer.readInt(), buffer.readInt(), buffer.readUtf());
			case 8 -> new Gusts(readVector(buffer), buffer.readBoolean());
			default -> throw new IllegalArgumentException("There is no message of the kind " + kind);
		};
	}

	private static Vec3 readVector(final FriendlyByteBuf buffer) {
		return new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
	}

	private static List<String> readNames(final FriendlyByteBuf buffer) {
		int count = Math.min(buffer.readVarInt(), SECTION_BLOCKS);
		List<String> names = new ArrayList<>(count);
		for (int index = 0; index < count; index++) {
			names.add(buffer.readUtf());
		}
		return names;
	}

	private static int[] readRuns(final FriendlyByteBuf buffer) {
		int[] runs = new int[Math.min(buffer.readVarInt(), 2 * SECTION_BLOCKS)];
		for (int index = 0; index < runs.length; index++) {
			runs[index] = buffer.readVarInt();
		}
		return runs;
	}
}
