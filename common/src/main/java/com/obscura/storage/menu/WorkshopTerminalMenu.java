package com.obscura.storage.menu;

import net.minecraft.world.inventory.MenuType;
import net.minecraft.util.Prediction;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiFunction;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.inventory.StonecutterMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;

import com.obscura.storage.Content;
import com.obscura.storage.block.entity.WorkshopTerminalBlockEntity;
import com.obscura.storage.inventory.StoredItemStack;
import com.obscura.storage.menu.workshop.AnvilArea;
import com.obscura.storage.fluid.FluidNetwork;
import com.obscura.storage.fluid.XpTransfer;
import com.obscura.storage.menu.workshop.EnchantingArea;
import com.obscura.storage.menu.workshop.GrindstoneArea;
import com.obscura.storage.menu.workshop.SmithingArea;
import com.obscura.storage.menu.workshop.StonecutterArea;
import com.obscura.storage.menu.workshop.UpgradeSlot;
import com.obscura.storage.menu.workshop.WorkArea;
import com.obscura.storage.util.TerminalSyncManager.SlotAction;
import com.obscura.storage.menu.workshop.WorkshopMode;
import com.obscura.storage.util.DataSlots;

/**
 * The Crafting Terminal's menu plus the upgrade column and one work area per mode. The slots of all modes are always
 * there (client and server must have the same list); those of the other modes are moved out of sight.
 */
public class WorkshopTerminalMenu extends CraftingTerminalMenu {
	/** Button ids: this plus the mode's ordinal switches to it. */
	public static final int MODE_BUTTON = 100;
	/** Where hidden slots go. */
	private static final int HIDDEN = -10000;
	/** The first slot after the Crafting Terminal's (result, grid, player inventory, offhand, armor). */
	public static final int UPGRADE_START = 51;

	/** Button ids: this plus the vanilla menu's id is a button of the open work area. */
	public static final int AREA_BUTTON = 1000;
	/** Menu message key: the anvil's new name. */
	public static final String ANVIL_NAME = "anvil_name";

	private final Container upgrades;
	/** The work area of each mode, null for crafting (the Crafting Terminal's grid). */
	private final WorkArea[] areas = new WorkArea[WorkshopMode.VALUES.length];
	private final Map<Slot, WorkArea> areaOfSlot = new IdentityHashMap<>();
	private final List<Slot> upgradeSlots = new ArrayList<>();
	private WorkshopMode mode = WorkshopMode.CRAFTING;
	private int offsetX, offsetY;
	/** Client: called when the server switched the mode. */
	public Runnable onModeChange;

	/**
	 * The menu type as the Crafting Terminal's screens take it: the Workshop Terminal's screen is one of them. It is
	 * here because screens are registered before the client config is loaded, and initialising a screen class reads it.
	 */
	@SuppressWarnings("unchecked")
	public static MenuType<CraftingTerminalMenu> screenType() {
		return (MenuType<CraftingTerminalMenu>) (MenuType<?>) Content.workshopTerminalMenu.get();
	}

	public WorkshopTerminalMenu(int id, Inventory inv, WorkshopTerminalBlockEntity te) {
		super(Content.workshopTerminalMenu.get(), id, inv, te);
		upgrades = te.getUpgrades();
		init();
	}

	public WorkshopTerminalMenu(int id, Inventory inv) {
		super(Content.workshopTerminalMenu.get(), id, inv);
		upgrades = new SimpleContainer(WorkshopMode.UPGRADES);
		init();
	}

	private void init() {
		for (int i = 0; i < WorkshopMode.UPGRADES; i++)
			upgradeSlots.add(addSlot(new UpgradeSlot(upgrades, WorkshopMode.ofUpgradeSlot(i), 173, 111 + 18 * i)));
		addDataSlot(DataSlots.create(v -> {
			if (v >= 0 && v < WorkshopMode.VALUES.length)mode = WorkshopMode.VALUES[v];
			layout();
			if (onModeChange != null)onModeChange.run();
		}, () -> mode.ordinal()));
		Player player = pinv.player;
		ContainerLevelAccess access = te != null ? ContainerLevelAccess.create(te.getLevel(), te.getBlockPos()) : ContainerLevelAccess.NULL;
		// The grindstone's XP orbs appear at the player, wherever the terminal is
		ContainerLevelAccess atPlayer = te == null ? ContainerLevelAccess.NULL : new ContainerLevelAccess() {
			@Override
			public <T> Optional<T> evaluate(BiFunction<Level, BlockPos, T> f) {
				return Optional.ofNullable(f.apply(player.level(), player.blockPosition()));
			}
		};
		addArea(new AnvilArea(te != null ? new AnvilMenu(0, pinv, access) : new AnvilMenu(0, pinv)));
		addArea(new SmithingArea(te != null ? new SmithingMenu(0, pinv, access) : new SmithingMenu(0, pinv)));
		addArea(new StonecutterArea(new StonecutterMenu(0, pinv, access)));
		addArea(new GrindstoneArea(new GrindstoneMenu(0, pinv, atPlayer)));
		EnchantingArea enchanting = new EnchantingArea(pinv, access, te != null ? workshop().getBookshelves() : new SimpleContainer(1));
		if (te != null)enchanting.setXpSource(new EnchantingArea.XpSource() {
			private FluidNetwork net() {
				return te.fluids.network(te.getLevel(), te.getBlockPos());
			}

			@Override
			public long points() {
				FluidNetwork n = net();
				return n == null ? 0 : XpTransfer.storedPoints(n);
			}

			@Override
			public long take(long points, boolean simulate) {
				FluidNetwork n = net();
				return n == null ? 0 : XpTransfer.takePoints(n, points, simulate);
			}
		});
		addArea(enchanting);
		// The player's own ender chest (on the client the local player's, filled by the slot sync)
		List<Slot> ender = new ArrayList<>();
		for (int r = 0; r < 3; r++)
			for (int c = 0; c < 9; c++)
				ender.add(new Slot(player.getEnderChestInventory(), c + r * 9, 8 + 18 * c, 112 + 18 * r, Slot.Section.CONTAINER));
		addArea(new WorkArea(WorkshopMode.ENDER_CHEST, ender));
		layout();
	}

	private void addArea(WorkArea a) {
		areas[a.mode.ordinal()] = a;
		for (Slot s : a.slots) {
			areaOfSlot.put(s, a);
			addSlot(s);
		}
		a.addDataSlots(this::addDataSlot);
	}

	public WorkArea getArea(WorkshopMode m) {
		return areas[m.ordinal()];
	}

	private WorkshopTerminalBlockEntity workshop() {
		return (WorkshopTerminalBlockEntity) te;
	}

	public WorkshopMode getMode() {
		return mode;
	}

	/** Whether the mode's block is in its upgrade slot. Also on the client, the slots are synced. */
	public boolean isInstalled(WorkshopMode mode) {
		return mode == WorkshopMode.CRAFTING || mode.isUpgrade(upgrades.getItem(mode.upgradeSlot()));
	}

	public List<WorkshopMode> getAvailableModes() {
		List<WorkshopMode> l = new ArrayList<>();
		for (WorkshopMode m : WorkshopMode.VALUES)
			if (isInstalled(m))l.add(m);
		return l;
	}

	public List<Slot> getUpgradeSlots() {
		return upgradeSlots;
	}

	/** Server: switches to the mode if its block is installed. */
	public void setMode(WorkshopMode m) {
		if (m == mode || !isInstalled(m))return;
		returnItems(areas[mode.ordinal()]);
		mode = m;
		layout();
	}

	@Override
	public boolean clickMenuButton(Player playerIn, int id) {
		if (id >= MODE_BUTTON && id < MODE_BUTTON + WorkshopMode.VALUES.length) {
			if (te != null)setMode(WorkshopMode.VALUES[id - MODE_BUTTON]);
			return true;
		}
		if (id >= AREA_BUTTON) {
			WorkArea a = areas[mode.ordinal()];
			return te != null && a != null && a.clickButton(playerIn, id - AREA_BUTTON);
		}
		return super.clickMenuButton(playerIn, id);
	}

	@Override
	public void broadcastChanges() {
		// The block of the open mode was taken out (also by another player): back to crafting
		if (te != null && !isInstalled(mode))setMode(WorkshopMode.CRAFTING);
		if (te != null)((EnchantingArea) areas[WorkshopMode.ENCHANTING.ordinal()]).refreshShelves();
		super.broadcastChanges();
	}

	/** Whether the slot belongs to the open mode, or to no mode. */
	protected boolean isShown(Slot slot) {
		if (slot.index < 10)return mode == WorkshopMode.CRAFTING;
		WorkArea a = areaOfSlot.get(slot);
		return a == null || a.mode == mode;
	}

	/** Server: the area's items go back into the network, what it does not take to the player. */
	private void returnItems(WorkArea a) {
		if (a == null || te == null)return;
		for (Slot s : a.slots) {
			if (!a.returnsItems(s) || !s.hasItem())continue;
			ItemStack st = s.getItem();
			s.set(ItemStack.EMPTY);
			pinv.player.getInventory().placeItemBackInInventory(te.pushStack(st), Prediction.SERVER_ONLY);
		}
	}

	@Override
	public void receive(CompoundTag message) {
		super.receive(message);
		if (message.contains(ANVIL_NAME) && te != null && !pinv.player.isSpectator() && stillValid(pinv.player) && mode == WorkshopMode.ANVIL)
			((AnvilArea) areas[WorkshopMode.ANVIL.ordinal()]).getMenu().setItemName(message.getStringOr(ANVIL_NAME, ""));
	}

	@Override
	public void removed(Player playerIn) {
		super.removed(playerIn);
		for (WorkArea a : areas)returnItems(a);
	}

	/** Slots of a mode that is not open can't be clicked: else a client could use a mode whose block is not installed. */
	@Override
	public void clicked(int slotId, int button, ContainerInput type, Player player) {
		if (slotId >= 0 && slotId < slots.size() && !isShown(slots.get(slotId)))return;
		// One result on Ctrl+Q, see CraftingTerminalMenu
		if (type == ContainerInput.THROW && slotId >= 0 && slotId < slots.size() && isResult(slots.get(slotId)))button = 0;
		super.clicked(slotId, button, type, player);
	}

	private boolean isResult(Slot slot) {
		WorkArea a = areaOfSlot.get(slot);
		return a != null && a.isResult(slot);
	}

	@Override
	public ItemStack quickMoveStack(Player playerIn, int index) {
		if (index >= 0 && index < slots.size() && isResult(slots.get(index)))return quickTakeResult(playerIn, slots.get(index));
		if (mode == WorkshopMode.ENDER_CHEST && index >= 0 && index < slots.size())return quickMoveEnder(playerIn, slots.get(index));
		return super.quickMoveStack(playerIn, index);
	}

	/**
	 * Ender chest mode: the player's inventory goes into the ender chest, the ender chest into the network.
	 * What does not fit goes the other way (network / player's inventory).
	 */
	private ItemStack quickMoveEnder(Player playerIn, Slot slot) {
		WorkArea a = areas[WorkshopMode.ENDER_CHEST.ordinal()];
		if (!slot.hasItem())return ItemStack.EMPTY;
		boolean inEnder = areaOfSlot.get(slot) == a;
		if (!inEnder && slot.index > playerSlotsStart && slot.index < pullEnd()) {
			ItemStack st = slot.getItem();
			moveItemStackTo(st, a.slots.get(0).index, a.slots.get(0).index + a.slots.size(), false);
			if (st.isEmpty())slot.set(ItemStack.EMPTY);
			else slot.setChanged();
		}
		super.quickMoveStack(playerIn, slot.index);
		if (inEnder && slot.hasItem()) {
			ItemStack st = slot.getItem();
			moveItemStackTo(st, playerSlotsStart + 1, pullEnd(), true);
			if (st.isEmpty())slot.set(ItemStack.EMPTY);
			else slot.setChanged();
		}
		return ItemStack.EMPTY;
	}

	/** Like vanilla: the whole result into the player's inventory, then the work area takes its cost. Nothing when it does not fit. */
	private ItemStack quickTakeResult(Player player, Slot slot) {
		ItemStack stack = slot.getItem();
		if (stack.isEmpty() || !fitsInInventory(stack))return ItemStack.EMPTY;
		ItemStack copy = stack.copy();
		moveItemStackTo(stack, 10, 46, true);
		slot.onQuickCraft(stack, copy);
		slot.setByPlayer(ItemStack.EMPTY);
		slot.onTake(player, copy);
		return copy;
	}

	private boolean fitsInInventory(ItemStack stack) {
		int room = 0;
		for (int i = 10; i < 46; i++) {
			ItemStack st = slots.get(i).getItem();
			if (st.isEmpty())room += stack.getMaxStackSize();
			else if (ItemStack.isSameItemSameComponents(st, stack))room += Math.max(0, st.getMaxStackSize() - st.getCount());
		}
		return room >= stack.getCount();
	}

	@Override
	public boolean canTakeItemForPickAll(ItemStack stack, Slot slotIn) {
		return !isResult(slotIn) && super.canTakeItemForPickAll(stack, slotIn);
	}

	/** A shift-click on the network list fills the open work area first. What it does not take goes back. */
	@Override
	public void onInteract(StoredItemStack clicked, SlotAction act, boolean mod) {
		WorkArea a = areas[mode.ordinal()];
		if (act != SlotAction.SHIFT_PULL || a == null || clicked == null || !a.canFill(clicked.getStack(), pinv.player.level())) {
			super.onInteract(clicked, act, mod);
			return;
		}
		StoredItemStack pulled = te.pullStack(clicked, clicked.getMaxStackSize());
		if (pulled == null)return;
		ItemStack st = pulled.getActualStack();
		int before = st.getCount();
		a.fill(st);
		if (st.getCount() == before)moveItemStackTo(st, playerSlotsStart + 1, pullEnd(), true);
		te.pushOrDrop(st);
		pinv.player.getInventory().setChanged();
	}

	@Override
	public void setOffset(int x, int y) {
		offsetX = x;
		offsetY = y;
		super.setOffset(x, y);
		layout();
	}

	/** Puts the slots of the open mode in place and the others out of sight. The player's slots stay as they are. */
	private void layout() {
		for (SlotData d : slotData) {
			Slot s = d.slot();
			if (s.index >= 10 && s.index < UPGRADE_START)continue;
			s.x = isShown(s) ? d.x() + offsetX : HIDDEN;
			s.y = d.y() + offsetY;
		}
	}
}
