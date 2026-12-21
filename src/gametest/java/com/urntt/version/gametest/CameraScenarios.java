package com.urntt.version.gametest;

import static com.urntt.version.gametest.TestSupport.fill;
import static com.urntt.version.gametest.TestSupport.teleport;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.vertex.PoseStack;
import com.urntt.version.client.camera.CameraPitchHolder;
import com.urntt.version.gametest.mixin.CameraInvoker;
import com.urntt.version.gametest.mixin.DeltaTrackerTimerAccessor;
import com.urntt.version.gametest.mixin.GameRendererInvoker;
import com.urntt.version.gametest.mixin.MouseHandlerAccessor;
import com.urntt.version.gametest.mixin.WindowAccessor;
import java.util.Locale;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;
import org.lwjgl.sdl.SDLHints;
import org.lwjgl.sdl.SDLMouse;
import org.lwjgl.sdl.SDLVideo;

/**
 * Situations for the camera features. They read what the camera and the renderer would use: the camera's position
 * for a partial tick, the transformation view bobbing applies to a given camera state, the camera state handed to the
 * renderer, and the target the client picks.
 */
@SuppressWarnings("UnstableApiUsage")
final class CameraScenarios {
	/** Ticks to watch a fall. */
	private static final int FALL_TICKS = 6;
	/** Mouse movement that turns the player by 90 degrees to the right ({@code Entity.turn} scales it by 0.15). */
	private static final double QUARTER_TURN = 600.0;
	private static final float EAST = -90.0F;
	private static final float SOUTH = 0.0F;
	/** How far the cursor moved in the mouse scenario, and the relative movement SDL reports with it, in pixels. */
	static final double MOVED_PIXELS = 10.0;
	static final double RELATIVE_PIXELS = 3.0;
	/** The part of the tick that has passed in the cinematic camera's measured frame. */
	static final float HALF_TICK = 0.5F;
	/** Ticks until view bobbing has died down after walking. */
	private static final int BOB_SETTLE_TICKS = 30;

	private CameraScenarios() {
	}

	/**
	 * The player starts sneaking on open ground.
	 *
	 * @return the camera's height above the feet and the player's eye height, in the tick the pose changes
	 */
	static Eyes startSneaking(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		teleport(context, server, Vec3.atBottomCenterOf(base), SOUTH);
		context.getInput().holdKey(options -> options.keyShift);
		context.waitFor(client -> client.player.getPose() == Pose.CROUCHING);
		Eyes eyes = context.computeOnClient(client -> {
			Camera camera = client.gameRenderer.mainCamera();
			((CameraInvoker) camera).versionTest$alignWithEntity(1.0F);
			return new Eyes(camera.position().y - client.player.getY(), client.player.getEyeHeight());
		});
		context.getInput().releaseKey(options -> options.keyShift);
		context.waitTicks(10);
		return eyes;
	}

	/**
	 * The player falls from 12 blocks up. Each tick, the camera pitch the mod keeps is compared with 1.8.9's formula
	 * from the previous value and the vertical speed; then view bobbing runs on a camera state without walking, where
	 * vanilla's bobbing is no transformation at all.
	 */
	static Bobbing fall(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		teleport(context, server, Vec3.atBottomCenterOf(base.above(12)), SOUTH);
		double worstError = 0.0;
		for (int tick = 0; tick < FALL_TICKS; tick++) {
			context.waitTick();
			double error = context.computeOnClient(client -> {
				LocalPlayer player = client.player;
				CameraPitchHolder holder = (CameraPitchHolder) player;
				float previous = holder.version$cameraPitch(0.0F);
				float target = player.onGround() ? 0.0F : (float) (Math.atan(-player.getDeltaMovement().y * 0.2F) * 15.0);
				return Math.abs(holder.version$cameraPitch(1.0F) - (previous + (target - previous) * 0.8F));
			});
			worstError = Math.max(worstError, error);
		}
		double formulaError = worstError;
		Bobbing bobbing = context.computeOnClient(client -> {
			CameraRenderState state = new CameraRenderState();
			state.entityRenderState.isPlayer = true;
			state.cameraEntityPartialTicks = 1.0F;
			PoseStack poseStack = new PoseStack();
			((GameRendererInvoker) client.gameRenderer).versionTest$bobView(state, poseStack);
			Matrix4f pose = poseStack.last().pose();
			double angle = Math.toDegrees(Math.atan2(pose.m12(), pose.m11()));
			return new Bobbing(formulaError, ((CameraPitchHolder) client.player).version$cameraPitch(1.0F), angle);
		});
		// Land on the ground, without falling the rest of the way.
		teleport(context, server, Vec3.atBottomCenterOf(base), SOUTH);
		return bobbing;
	}

	/**
	 * The player, facing south, is hurt by a source to the east and a little to the south.
	 *
	 * @return the hurt direction the player has and the one the camera hands to the renderer
	 */
	static Tilt hurtFromTheSide(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		teleport(context, server, Vec3.atBottomCenterOf(base), SOUTH);
		server.runCommand(String.format(Locale.ROOT, "damage @p 1 minecraft:mob_attack at %d %d %d", base.getX() + 5, base.getY(),
				base.getZ() + 3));
		// The hurt animation packet sets the direction and the hurt time together.
		context.waitFor(client -> client.player.hurtTime > 0);
		Tilt tilt = context.computeOnClient(client -> {
			CameraRenderState state = new CameraRenderState();
			client.gameRenderer.mainCamera().extractRenderState(state, client.getDeltaTracker());
			return new Tilt(client.player.getHurtDir(), state.entityRenderState.hurtDir);
		});
		// Let the hurt time and the invulnerability after the hit run out.
		context.waitTicks(30);
		return tilt;
	}

	/**
	 * A pillar east of the player, who faces it, turns 90 degrees to the south, and picks a target before the next tick
	 * and after it.
	 */
	static Aim turnAwayFromBlock(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		BlockPos spot = base.offset(-16, 0, 0);
		fill(server, spot.offset(-3, 0, -3), spot.offset(3, 3, 3), "minecraft:air");
		fill(server, spot.offset(2, 0, 0), spot.offset(2, 1, 0), "minecraft:stone");
		return turnAndPick(context, server, spot);
	}

	/** The same with an armor stand in place of the pillar, which the client picks as an entity. */
	static Aim turnAwayFromEntity(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		BlockPos spot = base.offset(-16, 0, 8);
		fill(server, spot.offset(-3, 0, -3), spot.offset(3, 3, 3), "minecraft:air");
		server.runCommand(String.format(Locale.ROOT, "summon minecraft:armor_stand %d %d %.1f {NoGravity:1b,Invulnerable:1b}",
				spot.getX() + 2, spot.getY(), spot.getZ() + 0.5));
		try {
			context.waitFor(client -> !client.level.getEntitiesOfClass(ArmorStand.class, new AABB(spot).inflate(4.0)).isEmpty());
			return turnAndPick(context, server, spot);
		} finally {
			server.runCommand("kill @e[type=minecraft:armor_stand]");
		}
	}

	/** The player faces east from {@code spot}, turns 90 degrees to the south, and picks before the next tick and after it. */
	private static Aim turnAndPick(final ClientGameTestContext context, final TestServerContext server, final BlockPos spot) {
		teleport(context, server, Vec3.atBottomCenterOf(spot), EAST);
		HitResult.Type rightAfter = context.computeOnClient(client -> {
			client.player.turn(QUARTER_TURN, 0.0);
			return client.player.raycastHitResult(1.0F, client.player).getType();
		});
		context.waitTick();
		HitResult.Type nextTick = context.computeOnClient(client -> client.player.raycastHitResult(1.0F, client.player).getType());
		context.runOnClient(client -> client.player.turn(-QUARTER_TURN, 0.0));
		return new Aim(rightAfter, nextTick);
	}

	/**
	 * Grabs the mouse with vanilla's grab and reads SDL's state, then hands the mouse handler, as if the mouse were
	 * grabbed, one move: the cursor 10 pixels right of the window's center, with a relative movement of 3 pixels. Then
	 * the frame's turn runs, and the mouse is released again. The window counts as focused meanwhile, as the handler
	 * ignores movement otherwise.
	 */
	static Grab grabAndMove(final ClientGameTestContext context) {
		return context.computeOnClient(client -> {
			Window window = client.getWindow();
			long handle = window.handle();
			double centerX = window.getScreenWidth() / 2.0;
			double centerY = window.getScreenHeight() / 2.0;
			WindowAccessor focus = (WindowAccessor) (Object) window;
			boolean wasFocused = focus.versionTest$isFocused();
			focus.versionTest$setFocused(true);
			MouseHandlerAccessor mouse = (MouseHandlerAccessor) client.mouseHandler;
			LocalPlayer player = client.player;
			float yaw = player.getYRot();
			try {
				InputConstants.grabMouse(window, centerX, centerY);
				boolean relative = SDLMouse.SDL_GetWindowRelativeMouseMode(handle);
				boolean kept = SDLVideo.SDL_GetWindowMouseGrab(handle);
				boolean hidden = !SDLMouse.SDL_CursorVisible();
				mouse.versionTest$setMouseGrabbed(true);
				mouse.versionTest$setIgnoreFirstMove(false);
				mouse.versionTest$setXpos(centerX);
				mouse.versionTest$setYpos(centerY);
				client.mouseHandler.onMove(handle, centerX + MOVED_PIXELS, centerY, RELATIVE_PIXELS, 0.0);
				double added = mouse.versionTest$getAccumulatedDX();
				client.mouseHandler.handleAccumulatedMovement();
				return new Grab(relative, kept, hidden, added, mouse.versionTest$getXpos() - centerX, player.getYRot() - yaw);
			} finally {
				mouse.versionTest$setMouseGrabbed(false);
				InputConstants.releaseMouse(window, centerX, centerY);
				player.setYRot(yaw);
				player.yRotO = yaw;
				focus.versionTest$setFocused(wasFocused);
			}
		});
	}

	/**
	 * With the cinematic camera on, hands the mouse handler one move of {@value #RELATIVE_PIXELS} pixels and runs the
	 * frame's turn; then, after the next tick, runs another frame's turn without a move, halfway through the tick.
	 */
	static Cinematic cinematicTurn(final ClientGameTestContext context) {
		context.runOnClient(client -> client.options.smoothCamera = true);
		// The cinematic camera starts from rest: nothing was turned since the last tick.
		context.waitTick();
		double atMove = context.computeOnClient(client -> turnFrame(client, RELATIVE_PIXELS));
		context.waitTick();
		double nextTick = context.computeOnClient(client -> {
			((DeltaTrackerTimerAccessor) client.getDeltaTracker()).versionTest$setDeltaTickResidual(HALF_TICK);
			return turnFrame(client, 0.0);
		});
		context.runOnClient(client -> client.options.smoothCamera = false);
		context.waitTick();
		return new Cinematic(atMove, nextTick);
	}

	/**
	 * Runs one frame's turn while the mouse counts as grabbed, after a relative move of {@code pixels}, and puts the yaw
	 * back.
	 *
	 * @return how far the frame turned the yaw
	 */
	private static double turnFrame(final Minecraft client, final double pixels) {
		Window window = client.getWindow();
		WindowAccessor focus = (WindowAccessor) (Object) window;
		boolean wasFocused = focus.versionTest$isFocused();
		focus.versionTest$setFocused(true);
		MouseHandlerAccessor mouse = (MouseHandlerAccessor) client.mouseHandler;
		LocalPlayer player = client.player;
		float yaw = player.getYRot();
		try {
			mouse.versionTest$setMouseGrabbed(true);
			mouse.versionTest$setIgnoreFirstMove(false);
			if (pixels != 0.0) {
				double centerX = window.getScreenWidth() / 2.0;
				double centerY = window.getScreenHeight() / 2.0;
				mouse.versionTest$setXpos(centerX);
				mouse.versionTest$setYpos(centerY);
				client.mouseHandler.onMove(window.handle(), centerX + pixels, centerY, pixels, 0.0);
			}
			client.mouseHandler.handleAccumulatedMovement();
			return player.getYRot() - yaw;
		} finally {
			mouse.versionTest$setMouseGrabbed(false);
			player.setYRot(yaw);
			player.yRotO = yaw;
			focus.versionTest$setFocused(wasFocused);
		}
	}

	/**
	 * Open ground: the player stands still until view bobbing has died down, then walks east.
	 *
	 * @return the bobbing amount right after the first tick that moved the player
	 */
	static float bobAfterFirstStep(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		BlockPos spot = base.offset(-16, 0, 16);
		fill(server, spot.offset(-3, 0, -3), spot.offset(6, 3, 3), "minecraft:air");
		teleport(context, server, Vec3.atBottomCenterOf(spot), EAST);
		context.waitTicks(BOB_SETTLE_TICKS);
		double x = context.computeOnClient(client -> client.player.getX());
		context.getInput().holdKey(options -> options.keyUp);
		context.waitFor(client -> client.player.getX() != x);
		float bob = context.computeOnClient(client -> client.player.avatarState().getInterpolatedBob(1.0F));
		context.getInput().releaseKey(options -> options.keyUp);
		context.waitTicks(BOB_SETTLE_TICKS);
		return bob;
	}

	/** The yaw a frame's turn changed by right after a move, and in a frame halfway through the next tick. */
	record Cinematic(double atMove, double nextTick) {
	}

	/** The value of SDL's system scale hint, or {@code null} if it was never set. */
	static @Nullable String systemScaleHint(final ClientGameTestContext context) {
		return context.computeOnClient(client -> SDLHints.SDL_GetHint(SDLHints.SDL_HINT_MOUSE_RELATIVE_SYSTEM_SCALE));
	}

	/**
	 * SDL's state while grabbed (relative mode, whether the window keeps the mouse, whether the cursor is hidden), what
	 * the handler added up from the move, how far its cursor position is from the center after the frame, and how far
	 * the player turned, in degrees.
	 */
	record Grab(boolean relative, boolean kept, boolean hidden, double added, double offCenter, double turned) {
	}

	/** The camera's height above the player's feet, and the player's eye height. */
	record Eyes(double camera, double player) {
	}

	/**
	 * How far the kept camera pitch strayed from 1.8.9's formula during the fall, the pitch at the end, and the angle
	 * about the X axis that view bobbing turned the camera by.
	 */
	record Bobbing(double worstFormulaError, double pitch, double bobbingAngle) {
	}

	/** The hurt direction the player has, and the one the camera hands to the renderer. */
	record Tilt(float player, float camera) {
	}

	/** What the client picks right after the turn, and a tick later. */
	record Aim(HitResult.Type rightAfter, HitResult.Type nextTick) {
	}
}
