package com.obscura.storage.menu.workshop;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * The work area of one mode. Its slots and rules are those of the vanilla menu it wraps (results, costs, XP); the
 * Workshop Terminal's menu only shows its slots and passes button clicks on.
 */
public class WorkArea {
	public final WorkshopMode mode;
	public final List<Slot> slots = new ArrayList<>();
	protected final AbstractContainerMenu vanilla;
	private final Slot result;

	/**
	 * Takes the vanilla menu's first slots (its work slots, before the player's), one per position pair, and places them.
	 * @param result index of the result slot among them, -1 for none
	 */
	public WorkArea(WorkshopMode mode, AbstractContainerMenu vanilla, int result, int... xy) {
		this.mode = mode;
		this.vanilla = vanilla;
		for (int i = 0; i < xy.length / 2; i++) {
			Slot s = vanilla.slots.get(i);
			s.x = xy[2 * i];
			s.y = xy[2 * i + 1];
			slots.add(s);
		}
		this.result = result >= 0 ? slots.get(result) : null;
	}

	/** An area of slots that keep their items (no vanilla menu). */
	public WorkArea(WorkshopMode mode, List<Slot> slots) {
		this.mode = mode;
		this.vanilla = null;
		this.result = null;
		this.slots.addAll(slots);
	}

	/** The wrapped vanilla menu, null for an area without one. */
	public AbstractContainerMenu vanilla() {
		return vanilla;
	}

	public boolean isResult(Slot s) {
		return s == result;
	}

	/** Whether the slot's item goes back to the player or the network when the area is closed. */
	public boolean returnsItems(Slot s) {
		return vanilla != null && s != result;
	}

	/** Adds the vanilla menu's data (costs, selection) to the terminal's menu, so it reaches the client. */
	public void addDataSlots(Consumer<DataSlot> add) {}

	/** A button of the area, with the vanilla menu's id. */
	public boolean clickButton(Player player, int id) {
		return vanilla != null && vanilla.clickMenuButton(player, id);
	}

	/** Whether a shift-click on the network list puts this item into the area. */
	public boolean canFill(ItemStack stack, Level level) {
		return true;
	}

	/** Moves as much of the stack as the area's input slots take into them: first onto the same items, then into empty slots. */
	public void fill(ItemStack stack) {
		for (int pass = 0; pass < 2; pass++) {
			for (Slot s : slots) {
				if (stack.isEmpty())return;
				if (isResult(s) || !s.mayPlace(stack))continue;
				ItemStack in = s.getItem();
				int max = s.getMaxStackSize(stack);
				if (pass == 0 && !in.isEmpty() && ItemStack.isSameItemSameComponents(in, stack)) {
					int n = Math.min(stack.getCount(), max - in.getCount());
					if (n > 0) {
						in.grow(n);
						stack.shrink(n);
						s.setChanged();
					}
				} else if (pass == 1 && in.isEmpty()) {
					s.setByPlayer(stack.split(Math.min(stack.getCount(), max)));
				}
			}
		}
	}
}
