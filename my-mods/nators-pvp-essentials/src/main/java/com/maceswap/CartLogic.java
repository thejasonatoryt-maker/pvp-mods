package com.maceswap;

import java.util.ArrayDeque;
import java.util.Deque;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Auto Cart. Everything it does is a normal client action (select a slot, right-click a block,
 * use an item), one step every couple of ticks so the server keeps up.
 *
 * Bow:   when you release a drawn bow while aiming at the top of a block:
 *        place a rail on it, place a TNT minecart on the rail, go back to your bow.
 * Flint: when you use flint and steel: place a rail in front of the fire (in the direction you
 *        face), place a TNT minecart on it, then shoot a loaded crossbow, then go back.
 *
 * Needs the items in your HOTBAR: a rail, a TNT minecart (and a crossbow for flint).
 */
public final class CartLogic {
	private static final int STEP_TICKS = 2;

	private static final Deque<Runnable> queue = new ArrayDeque<>();
	private static int wait = 0;
	private static int originalSlot = -1;

	// bow release detection
	private static boolean bowWasDrawn = false;
	private static int bowTicks = 0;

	// flint and steel: set by the use-block hook, started a couple of ticks later
	private static BlockPos pendingRailPos = null;
	private static int pendingDelay = 0;

	private CartLogic() {
	}

	public static boolean busy() {
		return !queue.isEmpty();
	}

	/** Called by the use-block hook when flint and steel is used on a block. */
	public static void onFlintUsed(BlockHitResult hit, Direction facing) {
		if (busy()) {
			return;
		}
		BlockPos firePos = hit.getBlockPos().relative(hit.getDirection());
		pendingRailPos = firePos.relative(facing);
		pendingDelay = 2;
	}

	public static void tick(Minecraft mc) {
		LocalPlayer p = mc.player;
		if (p == null || mc.level == null || mc.gameMode == null || !p.isAlive() || p.isSpectator()) {
			queue.clear();
			pendingRailPos = null;
			bowWasDrawn = false;
			return;
		}

		// run the queued steps, one every STEP_TICKS
		if (!queue.isEmpty()) {
			if (wait > 0) {
				wait--;
			} else {
				queue.poll().run();
				wait = STEP_TICKS;
			}
			return;
		}

		// bow released?
		boolean drawing = p.isUsingItem() && p.getUseItem().is(Items.BOW);
		if (drawing) {
			bowTicks = p.getTicksUsingItem();
			bowWasDrawn = true;
		} else if (bowWasDrawn) {
			bowWasDrawn = false;
			if (SwapConfig.autoCartBow() && bowTicks >= 3 && mc.gui.screen() == null) {
				startBowSequence(mc, p);
			}
			bowTicks = 0;
		}

		// flint and steel waiting to start?
		if (pendingRailPos != null && --pendingDelay <= 0) {
			BlockPos railPos = pendingRailPos;
			pendingRailPos = null;
			if (SwapConfig.autoCartFlint() && mc.gui.screen() == null) {
				startFlintSequence(mc, p, railPos);
			}
		}
	}

	// ------------------------------------------------------------------ bow

	private static void startBowSequence(Minecraft mc, LocalPlayer p) {
		if (!(mc.hitResult instanceof BlockHitResult hit)
				|| hit.getType() != HitResult.Type.BLOCK
				|| hit.getDirection() != Direction.UP) {
			return;   // only when aiming at the top of a block
		}
		Inventory inv = p.getInventory();
		int rail = Hotbar.find(inv, s -> s.is(Items.RAIL) || s.is(Items.POWERED_RAIL));
		int cart = Hotbar.find(inv, s -> s.is(Items.TNT_MINECART));
		if (rail < 0 || cart < 0) {
			say(mc, "Auto Cart: put a rail and a TNT minecart in your hotbar.");
			return;
		}
		BlockPos railPos = hit.getBlockPos().above();
		if (!mc.level.getBlockState(railPos).isAir()) {
			return;
		}

		originalSlot = inv.getSelectedSlot();
		queue.add(() -> Hotbar.select(mc, rail));
		queue.add(() -> mc.gameMode.useItemOn(p, InteractionHand.MAIN_HAND, hit));
		queue.add(() -> Hotbar.select(mc, cart));
		queue.add(() -> mc.gameMode.useItemOn(p, InteractionHand.MAIN_HAND, onTop(railPos)));
		queue.add(() -> restore(mc));
		wait = 0;
	}

	// ---------------------------------------------------------------- flint

	private static void startFlintSequence(Minecraft mc, LocalPlayer p, BlockPos railPos) {
		BlockPos below = railPos.below();
		if (mc.level.getBlockState(below).isAir() || !mc.level.getBlockState(railPos).isAir()) {
			say(mc, "Auto Cart: no solid ground for a rail in front of the fire.");
			return;
		}
		Inventory inv = p.getInventory();
		int rail = Hotbar.find(inv, s -> s.is(Items.RAIL) || s.is(Items.POWERED_RAIL));
		int cart = Hotbar.find(inv, s -> s.is(Items.TNT_MINECART));
		int crossbow = Hotbar.find(inv, s -> s.is(Items.CROSSBOW));
		if (rail < 0 || cart < 0 || crossbow < 0) {
			say(mc, "Auto Cart: put a rail, a TNT minecart and a crossbow in your hotbar.");
			return;
		}

		BlockHitResult support = new BlockHitResult(
				Vec3.atCenterOf(below).add(0.0, 0.5, 0.0), Direction.UP, below, false);

		originalSlot = inv.getSelectedSlot();
		queue.add(() -> Hotbar.select(mc, rail));
		queue.add(() -> mc.gameMode.useItemOn(p, InteractionHand.MAIN_HAND, support));
		queue.add(() -> Hotbar.select(mc, cart));
		queue.add(() -> mc.gameMode.useItemOn(p, InteractionHand.MAIN_HAND, onTop(railPos)));
		queue.add(() -> Hotbar.select(mc, crossbow));
		queue.add(() -> mc.gameMode.useItem(p, InteractionHand.MAIN_HAND));
		queue.add(() -> restore(mc));
		wait = 0;
	}

	// -------------------------------------------------------------- helpers

	/** A right-click on the rail block itself, which is how a minecart gets placed on it. */
	private static BlockHitResult onTop(BlockPos railPos) {
		return new BlockHitResult(Vec3.atCenterOf(railPos), Direction.UP, railPos, false);
	}

	private static void restore(Minecraft mc) {
		if (originalSlot >= 0) {
			Hotbar.select(mc, originalSlot);
		}
		originalSlot = -1;
	}

	private static void say(Minecraft mc, String message) {
		if (mc.player != null) {
			mc.player.sendSystemMessage(Component.literal(message));
		}
	}
}
