package com.blocktrackertable;

import java.util.Optional;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Block;

/**
 * Settings screen styled like the table: two usernames in the header, percentage arrows
 * (the two sides always add up to 100), and the block to track.
 */
public class TrackerScreen extends Screen {
	private static final int W = 260;
	private static final int HEADER = 24;
	private static final int ROW = 24;
	private static final int ROWS = 4;

	private static final String UP = "\u25B2";
	private static final String DOWN = "\u25BC";

	private EditBox nameOneBox;
	private EditBox nameTwoBox;
	private EditBox blockBox;
	private int pctOne;
	private String error = "";

	public TrackerScreen() {
		super(Component.literal("Block Tracker Table"));
	}

	private int left() {
		return (this.width - W) / 2;
	}

	private int top() {
		return (this.height - (HEADER + ROWS * ROW)) / 2;
	}

	@Override
	protected void init() {
		pctOne = Tracker.pctOne();
		int x = left();
		int y = top();
		int half = W / 2;

		// header: usernames
		nameOneBox = new EditBox(this.font, x + 18, y + 2, half - 24, 20, Component.literal("Player one"));
		nameOneBox.setMaxLength(16);
		nameOneBox.setValue(Tracker.nameOne());
		this.addRenderableWidget(nameOneBox);

		nameTwoBox = new EditBox(this.font, x + half + 18, y + 2, half - 24, 20, Component.literal("Player two"));
		nameTwoBox.setMaxLength(16);
		nameTwoBox.setValue(Tracker.nameTwo());
		this.addRenderableWidget(nameTwoBox);

		// row 1: percentage arrows. Left side changes player one, right side player two.
		int ry = y + HEADER + 2;
		arrow(DOWN + DOWN, x + 2, ry, -10);
		arrow(DOWN, x + 24, ry, -1);
		arrow(UP, x + 86, ry, 1);
		arrow(UP + UP, x + 108, ry, 10);

		int rx = x + half;
		arrow(DOWN + DOWN, rx + 2, ry, 10);
		arrow(DOWN, rx + 24, ry, 1);
		arrow(UP, rx + 86, ry, -1);
		arrow(UP + UP, rx + 108, ry, -10);

		// row 2: block id
		blockBox = new EditBox(this.font, x + 50, y + HEADER + ROW + 2, W - 56, 20, Component.literal("Block"));
		blockBox.setMaxLength(64);
		blockBox.setValue(Tracker.blockId());
		this.addRenderableWidget(blockBox);

		// row 4: save / cancel
		int by = y + HEADER + 3 * ROW + 2;
		this.addRenderableWidget(Button.builder(Component.literal("Save"), b -> save())
				.bounds(x + 4, by, half - 8, 20).build());
		this.addRenderableWidget(Button.builder(Component.literal("Cancel"), b -> this.onClose())
				.bounds(x + half + 4, by, half - 8, 20).build());
	}

	/** delta is applied to player one's percentage; player two is always 100 minus that. */
	private void arrow(String label, int bx, int by, int delta) {
		this.addRenderableWidget(Button.builder(Component.literal(label), b -> {
			pctOne = Math.max(0, Math.min(100, pctOne + delta));
		}).bounds(bx, by, 20, 20).build());
	}

	private void save() {
		String err = Tracker.apply(nameOneBox.getValue(), nameTwoBox.getValue(), pctOne, blockBox.getValue());
		if (err != null) {
			error = err;
			return;
		}
		this.onClose();
	}

	@Override
	public void onClose() {
		this.minecraft.gui.setScreen(null);
	}

	private void drawArt(GuiGraphicsExtractor g) {
		TableArt.frame(g, left(), top(), W, HEADER, ROW, ROWS);
	}

	// Repaints the table in place of the normal dimmed background (if this method name matches the game's).
	public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		drawArt(g);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		drawArt(g);
		super.extractRenderState(g, mouseX, mouseY, delta);

		int x = left();
		int y = top();
		int half = W / 2;

		// header labels
		g.text(this.font, "X", x + 6, y + 8, 0xFFFFFFFF, true);
		g.text(this.font, "Y", x + half + 6, y + 8, 0xFFFFFFFF, true);

		// row 1: percentages
		int ry = y + HEADER + 7;
		TableArt.centered(g, this.font, pctOne + "%", x + 65, ry, 0xFF1A1A1A, false);
		TableArt.centered(g, this.font, (100 - pctOne) + "%", x + half + 65, ry, 0xFF1A1A1A, false);

		// row 2: block label
		g.text(this.font, "Block:", x + 6, y + HEADER + ROW + 7, 0xFF1A1A1A, false);

		// row 3: live check of the block id
		int sy = y + HEADER + 2 * ROW + 7;
		Optional<Block> b = Tracker.resolveBlock(blockBox.getValue());
		String line;
		int color;
		if (!error.isEmpty()) {
			line = error;
			color = 0xFFB3261E;
		} else if (b.isEmpty()) {
			line = "Unknown block id";
			color = 0xFFB3261E;
		} else if (b.get() != Tracker.currentBlock()) {
			line = "New block: saving resets the table";
			color = 0xFF9A5B00;
		} else {
			line = "Tracking " + Tracker.blockLabel();
			color = 0xFF1E7A34;
		}
		g.text(this.font, TableArt.fit(this.font, line, W - 12), x + 6, sy, color, false);
	}
}
