package com.obscura.storage.screen;

/** The terminal grid as one list: item cells first, then fluid cells. Pure maths, shared by the menu and the screen. */
public final class TerminalGrid {
	private TerminalGrid() {}

	/** The first visible row for a scroll position in 0..1 over {@code cells} cells (9 per row) and {@code rows} visible rows. */
	public static int firstRow(int cells, int rows, float scroll) {
		int hidden = (cells + 9 - 1) / 9 - rows;
		return Math.max(0, (int) (scroll * hidden + 0.5D));
	}

	/** The fluid behind cell {@code cell} (counted over the whole list) or -1 when it is an item cell or empty. */
	public static int fluidIndex(int cell, int items, int fluids) {
		int i = cell - items;
		return i >= 0 && i < fluids ? i : -1;
	}
}
