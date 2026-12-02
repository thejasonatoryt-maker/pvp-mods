package com.blocktrackertable;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

/**
 * The on-screen counter: a rounded grey card showing the block, the total, each player's
 * name / percentage / share, and a thin bar showing the percentage split.
 */
public final class CounterHud {
	private static final int X = 10;
	private static final int Y = 10;
	private static final int H = 48;
	private static final int PAD = 8;
	private static final int EQ_W = 11;
	private static final int[] CORNER = { 3, 2, 1, 1 };   // how far each of the first rows is cut in

	private static final int BG = 0xA0202020;
	private static final int BORDER = 0x55C8C8C8;
	private static final int TITLE = 0xFFE6E6E6;
	private static final int TEXT = 0xFFAAAAAA;
	private static final int BAR_ON = 0xFFD0D0D0;
	private static final int BAR_OFF = 0xFF5A5A5A;
	private static final int EQ = 0xFFBDBDBD;

	private CounterHud() {
	}

	public static void register() {
		HudElementRegistry.attachElementBefore(
				VanillaHudElements.CHAT,
				Identifier.fromNamespaceAndPath("blocktrackertable", "counter"),
				CounterHud::render);
	}

	private static void render(GuiGraphicsExtractor g, DeltaTracker delta) {
		Minecraft mc = Minecraft.getInstance();
		if (!Tracker.isVisible() || mc.player == null) {
			return;
		}
		Font font = mc.font;
		boolean started = Tracker.isStarted();
		int total = started ? Tracker.displayTotal() : 0;
		int[] share = Tracker.split(total);

		String title = Tracker.blockTitle() + (started ? ": " + total : "");
		String tag = "";
		if (Tracker.isFrozen()) {
			tag = " [Frozen]";
		} else if (started && !Tracker.isRunning()) {
			tag = " [Stopped]";
		}
		String line1;
		String line2;
		if (started) {
			line1 = Tracker.nameOne() + " (" + Tracker.pctOne() + "%): " + share[0];
			line2 = Tracker.nameTwo() + " (" + Tracker.pctTwo() + "%): " + share[1];
		} else {
			line1 = "Not started";
			line2 = "Press your Start key";
		}

		int textWidth = Math.max(font.width(title + tag), Math.max(font.width(line1), font.width(line2)));
		int w = textWidth + PAD + 8 + EQ_W + PAD;
		int tx = X + PAD;

		card(g, X, Y, w);

		g.text(font, title, tx, Y + 6, TITLE, false);
		if (!tag.isEmpty()) {
			g.text(font, tag, tx + font.width(title), Y + 6, TEXT, false);
		}
		g.text(font, line1, tx, Y + 17, TEXT, false);
		g.text(font, line2, tx, Y + 28, TEXT, false);

		// little bars at the right: bounce while counting, flat otherwise
		boolean live = started && Tracker.isRunning() && !Tracker.isFrozen();
		long t = System.currentTimeMillis() / 130;
		int eqLeft = X + w - PAD - EQ_W;
		for (int i = 0; i < 4; i++) {
			int bar = live ? 2 + (int) ((t * (i + 3) + i * 5) % 7) : 2;
			g.fill(eqLeft + i * 3, Y + 24 - bar, eqLeft + i * 3 + 2, Y + 24, EQ);
		}

		// split bar: player one's share of the percentage, then player two's
		if (started) {
			int x0 = tx;
			int x1 = X + w - PAD;
			int on = (x1 - x0) * Tracker.pctOne() / 100;
			g.fill(x0, Y + 41, x0 + on, Y + 43, BAR_ON);
			g.fill(x0 + on, Y + 41, x1, Y + 43, BAR_OFF);
		}
	}

	/** Rounded rectangle built from non-overlapping strips so the see-through grey stays even. */
	private static void card(GuiGraphicsExtractor g, int x, int y, int w) {
		int r = CORNER.length;
		for (int i = 0; i < r; i++) {
			int in = CORNER[i];
			g.fill(x + in, y + i, x + w - in, y + i + 1, BG);
			g.fill(x + in, y + H - 1 - i, x + w - in, y + H - i, BG);
		}
		g.fill(x, y + r, x + w, y + H - r, BG);

		// thin light edge
		g.fill(x + CORNER[0], y, x + w - CORNER[0], y + 1, BORDER);
		g.fill(x + CORNER[0], y + H - 1, x + w - CORNER[0], y + H, BORDER);
		for (int i = 1; i < r; i++) {
			int in = CORNER[i];
			g.fill(x + in, y + i, x + in + 1, y + i + 1, BORDER);
			g.fill(x + w - in - 1, y + i, x + w - in, y + i + 1, BORDER);
			g.fill(x + in, y + H - 1 - i, x + in + 1, y + H - i, BORDER);
			g.fill(x + w - in - 1, y + H - 1 - i, x + w - in, y + H - i, BORDER);
		}
		g.fill(x, y + r, x + 1, y + H - r, BORDER);
		g.fill(x + w - 1, y + r, x + w, y + H - r, BORDER);
	}
}
