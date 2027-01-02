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
import java.nio.FloatBuffer;
import java.util.Locale;
import java.util.function.Function;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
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
import org.lwjgl.system.MemoryStack;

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
	 * How high the camera is above the player's feet at the end of the last tick before the player starts sneaking or stops,
	 * and at the end of each of the {@code ticks} after it, and the player's eye height at the end.
	 */
	static CameraPath sneakPath(final ClientGameTestContext context, final TestServerContext server, final BlockPos base,
			final boolean start, final int ticks) {
		teleport(context, server, Vec3.atBottomCenterOf(base), SOUTH);
		Pose before = start ? Pose.STANDING : Pose.CROUCHING;
		if (!start) {
			context.getInput().holdKey(options -> options.keyShift);
		}
		context.waitFor(client -> client.player.getPose() == before);
		context.waitTicks(15);
		if (start) {
			context.getInput().holdKey(options -> options.keyShift);
		} else {
			context.getInput().releaseKey(options -> options.keyShift);
		}
		double height = cameraHeight(context);
		while (context.computeOnClient(client -> client.player.getPose() == before)) {
			height = cameraHeight(context);
			context.waitTick();
		}
		List<Double> path = new ArrayList<>();
		path.add(height);
		for (int tick = 0; tick < ticks; tick++) {
			path.add(cameraHeight(context));
			context.waitTick();
		}
		double eyes = context.computeOnClient(client -> client.player.getEyeHeight());
		context.getInput().releaseKey(options -> options.keyShift);
		context.waitTicks(10);
		return new CameraPath(path, eyes);
	}

	private static double cameraHeight(final ClientGameTestContext context) {
		return context.computeOnClient(client -> {
			Camera camera = client.gameRenderer.mainCamera();
			((CameraInvoker) camera).versionTest$alignWithEntity(1.0F);
			return camera.position().y - client.player.getY();
		});
	}

	/** See {@link #sneakPath}. */
	record CameraPath(List<Double> heights, double eyes) {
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
		context.runOnClient(client -> client.player.animateHurt(0.0F));
		// An earlier fall could still hurt the player, and nothing else does for a moment after it.
		server.runOnServer(minecraft -> minecraft.getPlayerList().getPlayers().getFirst().resetFallDistance());
		while (server.computeOnServer(minecraft -> minecraft.getPlayerList().getPlayers().getFirst().getInvulnerableTime()) > 0) {
			context.waitTick();
		}
		server.runCommand(String.format(Locale.ROOT, "damage @p 1 minecraft:mob_attack at %d %d %d", base.getX() + 5, base.getY(),
				base.getZ() + 3));
		// The damage starts the hurt time; the direction comes in a packet of its own, maybe a frame later.
		context.waitFor(client -> client.player.getHurtDir() != 0.0F);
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
	 * grabbed, one move event: the cursor 10 pixels right of the window's center, with a relative movement of 3 pixels.
	 * Then the frame's turn runs, and the mouse is released again.
	 */
	static EventTurn turnByEvent(final ClientGameTestContext context) {
		return whileGrabbed(context, client -> {
			Window window = client.getWindow();
			MouseHandlerAccessor mouse = (MouseHandlerAccessor) client.mouseHandler;
			SdlGrab grab = SdlGrab.of(window);
			mouse.versionTest$setIgnoreFirstMove(false);
			client.mouseHandler.onMove(window.handle(), window.getScreenWidth() / 2.0 + MOVED_PIXELS,
					window.getScreenHeight() / 2.0, RELATIVE_PIXELS, 0.0);
			return new EventTurn(grab, frameTurn(client));
		});
	}

	/**
	 * Grabs the mouse with vanilla's grab and reads SDL's state, then runs frames in which only the real cursor moves, as
	 * a hand moves it, and the mouse handler gets no move event, as on Windows, where SDL drops most of them while the
	 * cursor keeps being moved back:
	 *
	 * <ol>
	 *   <li>The cursor moves 10 pixels to the right.</li>
	 *   <li>The cursor does not move, but the event of the movement before arrives late.</li>
	 *   <li>The window has lost the focus, and the cursor moves 10 pixels to the right.</li>
	 *   <li>The window has the focus again.</li>
	 *   <li>The cursor moves 10 pixels to the left.</li>
	 * </ol>
	 */
	static CursorTurn turnByCursor(final ClientGameTestContext context) {
		return whileGrabbed(context, client -> {
			Window window = client.getWindow();
			MouseHandlerAccessor mouse = (MouseHandlerAccessor) client.mouseHandler;
			WindowAccessor focus = (WindowAccessor) (Object) window;
			SdlGrab grab = SdlGrab.of(window);
			mouse.versionTest$setIgnoreFirstMove(false);
			float rest = cursorX();
			moveCursor(MOVED_PIXELS);
			double right = frameTurn(client);
			float after = cursorX();
			client.mouseHandler.onMove(window.handle(), window.getScreenWidth() / 2.0 + MOVED_PIXELS,
					window.getScreenHeight() / 2.0, MOVED_PIXELS, 0.0);
			double lateEvent = frameTurn(client);
			focus.versionTest$setFocused(false);
			moveCursor(MOVED_PIXELS);
			double unfocused = frameTurn(client);
			float left = cursorX();
			focus.versionTest$setFocused(true);
			double refocused = frameTurn(client);
			moveCursor(-MOVED_PIXELS);
			return new CursorTurn(grab, right, after - rest, lateEvent, unfocused, left - rest, refocused, frameTurn(client));
		});
	}

	/**
	 * Runs {@code action} on the client while the mouse is grabbed and the window counts as focused, as the mouse handler
	 * ignores movement otherwise, and releases the mouse again.
	 */
	private static <T> T whileGrabbed(final ClientGameTestContext context, final Function<Minecraft, T> action) {
		return context.computeOnClient(client -> {
			Window window = client.getWindow();
			double centerX = window.getScreenWidth() / 2.0;
			double centerY = window.getScreenHeight() / 2.0;
			WindowAccessor focus = (WindowAccessor) (Object) window;
			boolean wasFocused = focus.versionTest$isFocused();
			focus.versionTest$setFocused(true);
			MouseHandlerAccessor mouse = (MouseHandlerAccessor) client.mouseHandler;
			try {
				InputConstants.grabMouse(window, centerX, centerY);
				mouse.versionTest$setMouseGrabbed(true);
				return action.apply(client);
			} finally {
				mouse.versionTest$setMouseGrabbed(false);
				InputConstants.releaseMouse(window, centerX, centerY);
				focus.versionTest$setFocused(wasFocused);
			}
		});
	}

	/** Runs the mouse handler's part of a frame, puts the yaw back, and returns how far the frame turned it, in degrees. */
	private static double frameTurn(final Minecraft client) {
		LocalPlayer player = client.player;
		float yaw = player.getYRot();
		client.mouseHandler.handleAccumulatedMovement();
		double turned = player.getYRot() - yaw;
		player.setYRot(yaw);
		player.yRotO = yaw;
		return turned;
	}

	/** Moves the real cursor sideways by {@code pixels}, as a hand moves it. */
	private static void moveCursor(final double pixels) {
		try (MemoryStack stack = MemoryStack.stackPush()) {
			FloatBuffer x = stack.mallocFloat(1);
			FloatBuffer y = stack.mallocFloat(1);
			SDLMouse.SDL_GetGlobalMouseState(x, y);
			SDLMouse.SDL_WarpMouseGlobal(x.get(0) + (float) pixels, y.get(0));
		}
	}

	private static float cursorX() {
		try (MemoryStack stack = MemoryStack.stackPush()) {
			FloatBuffer x = stack.mallocFloat(1);
			SDLMouse.SDL_GetGlobalMouseState(x, null);
			return x.get(0);
		}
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
		try {
			mouse.versionTest$setMouseGrabbed(true);
			mouse.versionTest$setIgnoreFirstMove(false);
			if (pixels != 0.0) {
				client.mouseHandler.onMove(window.handle(), window.getScreenWidth() / 2.0 + pixels,
						window.getScreenHeight() / 2.0, pixels, 0.0);
			}
			return frameTurn(client);
		} finally {
			mouse.versionTest$setMouseGrabbed(false);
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

	/** A tank of water: the player stands in it with their eyes under water. Returns the color of the water in front of the camera. */
	static int waterOverlay(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		BlockPos spot = base.offset(-16, 0, 16);
		fill(server, spot.offset(-2, 0, -2), spot.offset(2, 4, 2), "minecraft:glass");
		fill(server, spot.offset(-1, 0, -1), spot.offset(1, 3, 1), "minecraft:water");
		teleport(context, server, Vec3.atBottomCenterOf(spot), EAST);
		context.waitFor(client -> client.player.isEyeInFluid(FluidTags.WATER));
		context.waitTicks(2);
		int color = context.computeOnClient(client -> client.gameRenderer.gameRenderState().levelRenderState.playerRenderState.waterOverlay.color());
		fill(server, spot.offset(-2, 0, -2), spot.offset(2, 4, 2), "minecraft:air");
		context.waitFor(client -> !client.player.isInWater());
		return color;
	}

	/** The yaw a frame's turn changed by right after a move, and in a frame halfway through the next tick. */
	record Cinematic(double atMove, double nextTick) {
	}

	/** The value of SDL's system scale hint, or {@code null} if it was never set. */
	static @Nullable String systemScaleHint(final ClientGameTestContext context) {
		return context.computeOnClient(client -> SDLHints.SDL_GetHint(SDLHints.SDL_HINT_MOUSE_RELATIVE_SYSTEM_SCALE));
	}

	/** SDL's state during a grab: relative mode, whether the window keeps the mouse, and whether the cursor is hidden. */
	record SdlGrab(boolean relative, boolean kept, boolean hidden) {
		static SdlGrab of(final Window window) {
			return new SdlGrab(SDLMouse.SDL_GetWindowRelativeMouseMode(window.handle()),
					SDLVideo.SDL_GetWindowMouseGrab(window.handle()), !SDLMouse.SDL_CursorVisible());
		}
	}

	/** SDL's state during the grab, and how far the move event turned the player, in degrees. */
	record EventTurn(SdlGrab grab, double turned) {
	}

	/**
	 * SDL's state during the grab; how far each frame of {@link #turnByCursor} turned the player, in degrees; and how far
	 * the cursor was from its place of rest after the first frame and after the one without the focus, in pixels.
	 */
	record CursorTurn(SdlGrab grab, double right, double offRestAfter, double lateEvent, double unfocused,
			double offRestUnfocused, double refocused, double left) {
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
