package com.obscura.storage.menu;

import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.StackedItemContents;
import net.minecraft.server.level.ServerLevel;
import java.util.List;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.ContainerListener;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;

import com.google.common.collect.Lists;

import com.obscura.storage.Content;
import com.obscura.storage.block.entity.CraftingTerminalBlockEntity;
import com.obscura.storage.block.entity.CraftingTerminalBlockEntity.Steps;
import com.obscura.storage.inventory.StoredItemStack;
import com.obscura.storage.util.IAutoFillTerminal;
import com.obscura.storage.util.IDataReceiver;

public class CraftingTerminalMenu extends StorageTerminalMenu implements IAutoFillTerminal, IDataReceiver {
	public static class SlotCrafting extends Slot {
		public SlotCrafting(Container inventoryIn, int index, int xPosition, int yPosition) {
			super(inventoryIn, index, xPosition, yPosition, Slot.Section.CONTAINER);
		}
	}

	private final CraftingContainer craftMatrix;
	private final ResultContainer craftResult;
	private Slot craftingResultSlot;
	/** The last result taken out of its slot. During Q nothing else has it until it is dropped. */
	private ItemStack takenResult = ItemStack.EMPTY;
	private final List<ContainerListener> listeners = Lists.newArrayList();

	@Override
	public void addSlotListener(ContainerListener listener) {
		super.addSlotListener(listener);
		listeners.add(listener);
	}

	@Override
	public void removeSlotListener(ContainerListener listener) {
		super.removeSlotListener(listener);
		listeners.remove(listener);
	}

	public CraftingTerminalMenu(int id, Inventory inv, CraftingTerminalBlockEntity te) {
		this(Content.craftingTerminalMenu.get(), id, inv, te);
	}

	public CraftingTerminalMenu(int id, Inventory inv) {
		this(Content.craftingTerminalMenu.get(), id, inv);
	}

	protected CraftingTerminalMenu(MenuType<?> type, int id, Inventory inv, CraftingTerminalBlockEntity te) {
		super(type, id, inv, te);
		craftMatrix = te.getCraftingInv();
		craftResult = te.getCraftResult();
		init();
		this.addPlayerSlots(inv, 8, 174);
		te.registerCrafting(this);
	}

	protected CraftingTerminalMenu(MenuType<?> type, int id, Inventory inv) {
		super(type, id, inv);
		craftMatrix = new TransientCraftingContainer(this, 3, 3);
		craftResult = new ResultContainer();
		init();
		this.addPlayerSlots(inv, 8, 174);
	}

	@Override
	public void removed(Player playerIn) {
		super.removed(playerIn);
		if(te != null)
			((CraftingTerminalBlockEntity) te).unregisterCrafting(playerIn, this);
	}

	private void init() {
		int x = -4;
		int y = 94;
		this.addSlot(craftingResultSlot = new Result(x + 124, y + 35));

		for(int i = 0; i < 3; ++i) {
			for(int j = 0; j < 3; ++j) {
				this.addSlot(new SlotCrafting(craftMatrix, j + i * 3, x + 30 + j * 18, y + 17 + i * 18));
			}
		}
	}

	private class Result extends ResultSlot {

		public Result(int x, int y) {
			super(pinv.player, craftMatrix, craftResult, 0, x, y);
		}

		/** Clicks and Q take the result with this. */
		@Override
		public ItemStack remove(int amount) {
			if (te != null && hasItem())((CraftingTerminalBlockEntity) te).prepareCraft();
			return takenResult = super.remove(amount);
		}

		@Override
		public void onTake(Player thePlayer, ItemStack stack) {
			if (pinv.player.level().isClientSide()) {
				this.checkTakeAchievements(stack);
				return;
			}
			CraftingTerminalBlockEntity ct = (CraftingTerminalBlockEntity) te;
			// The player has the result already, so the ingredients must be used up, also when a listener fails
			Steps steps = new Steps(ct.getBlockPos());
			steps.run(() -> this.checkTakeAchievements(stack));
			ct.craft(thePlayer);
			steps.end();
		}
	}

	@Override
	public void clicked(int slotId, int button, ContainerInput type, Player player) {
		if (te == null || slotId != craftingResultSlot.index) {
			super.clicked(slotId, button, type, player);
			return;
		}
		CraftingTerminalBlockEntity ct = (CraftingTerminalBlockEntity) te;
		// A number key (or 40, the offhand) gives the player the result before it uses the slot
		boolean swap = type == ContainerInput.SWAP && (button >= 0 && button < 9 || button == 40) && craftingResultSlot.hasItem()
				&& player.getInventory().getItem(button).isEmpty() && craftingResultSlot.mayPickup(player);
		if (swap)ct.prepareCraft();
		takenResult = ItemStack.EMPTY;
		try {
			// Ctrl+Q as button 0: since 1.21.2 vanilla repeats it while the result comes back, here it throws one result, like Q
			super.clicked(slotId, type == ContainerInput.THROW ? 0 : button, type, player);
		} catch (Throwable e) {
			if (type == ContainerInput.THROW)ct.keepUndropped(takenResult);
			// The inventory failed, but it has the stack that is still in the result slot: it stays only there
			if (swap && craftingResultSlot.hasItem() && player.getInventory().getItem(button) == craftingResultSlot.getItem())
				craftingResultSlot.set(craftingResultSlot.getItem().copyAndClear());
			throw e;
		} finally {
			takenResult = ItemStack.EMPTY;
		}
	}

	@Override
	protected void addStorageSlots() {
		addStorageSlots(5, 8, 18);
	}

	@Override
	public boolean canTakeItemForPickAll(ItemStack stack, Slot slotIn) {
		return slotIn.container != craftResult && super.canTakeItemForPickAll(stack, slotIn);
	}

	@Override
	public ItemStack shiftClickItems(Player playerIn, int index) {
		ItemStack itemstack = ItemStack.EMPTY;
		Slot slot = this.slots.get(index);
		if (slot != null && slot.hasItem()) {
			ItemStack itemstack1 = slot.getItem();
			itemstack = itemstack1.copy();
			if (index == 0) {
				if(te == null)return ItemStack.EMPTY;
				return shiftCraft(playerIn, (CraftingTerminalBlockEntity) te, slot, itemstack1, itemstack);
			} else if (index > 0 && index < 10) {
				if(te == null)return ItemStack.EMPTY;
				ItemStack stack = ((CraftingTerminalBlockEntity) te).pushStack(itemstack);
				slot.set(stack);
				if (!playerIn.level().isClientSide())
					broadcastChanges();
			}
			slot.onTake(playerIn, itemstack1);
		}
		return ItemStack.EMPTY;
	}

	/** Moves the result into the inventory as far as it fits, uses up the ingredients and drops the rest. */
	private ItemStack shiftCraft(Player playerIn, CraftingTerminalBlockEntity ct, Slot slot, ItemStack rest, ItemStack result) {
		if (!ct.canCraft() || !hasRoom(rest)) {
			return ItemStack.EMPTY;
		}
		ct.prepareCraft();

		Steps steps = new Steps(ct.getBlockPos());
		int before = countInInventory(result);
		if (!steps.run(() -> this.moveItemStackTo(rest, 10, 46, true))) {
			// It can fail with a part on its way to a slot: the inventory says what arrived, all else is still here
			rest.setCount(result.getCount() - (countInInventory(result) - before));
		}
		steps.run(() -> slot.onQuickCraft(rest, result));

		if (rest.getCount() == result.getCount()) {
			steps.end();
			return ItemStack.EMPTY;
		}

		slot.set(ItemStack.EMPTY);// from here on only this method has the rest
		steps.run(() -> slot.onTake(playerIn, rest));
		steps.run(() -> ct.dropFromPlayer(playerIn, rest));
		steps.end();
		return result;
	}

	/** Whether {@link #moveItemStackTo} can move any of this stack into the inventory. */
	private boolean hasRoom(ItemStack stack) {
		for (int i = 10; i < 46; i++) {
			Slot slot = slots.get(i);
			ItemStack st = slot.getItem();
			if (st.isEmpty() ? slot.mayPlace(stack) : stack.isStackable() && ItemStack.isSameItemSameComponents(stack, st)
					&& st.getCount() < slot.getMaxStackSize(st))return true;
		}
		return false;
	}

	private int countInInventory(ItemStack stack) {
		int n = 0;
		for (int i = 10; i < 46; i++) {
			ItemStack st = slots.get(i).getItem();
			if (ItemStack.isSameItemSameComponents(stack, st))n += st.getCount();
		}
		return n;
	}

	public void onCraftMatrixChanged() {
		for (int i = 0; i < slots.size(); ++i) {
			Slot slot = slots.get(i);

			if (slot instanceof SlotCrafting || slot == craftingResultSlot) {
				for (ContainerListener listener : listeners) {
					if (listener instanceof ServerPlayer) {
						((ServerPlayer) listener).connection.send(new ClientboundContainerSetSlotPacket(containerId, incrementStateId(), i, slot.getItem()));
					}
				}
			}
		}
	}

	@Override
	public boolean clickMenuButton(Player playerIn, int id) {
		if(te != null && id == 0)
			((CraftingTerminalBlockEntity) te).clear(playerIn);
		else if(te != null && id == 1)
			((CraftingTerminalBlockEntity) te).polymorphUpdate(playerIn);
		else super.clickMenuButton(playerIn, id);
		return false;
	}

	@Override
	public void fillCraftSlotsStackedContents(StackedItemContents itemHelperIn) {
		this.craftMatrix.fillStackedContents(itemHelperIn);
		if(te != null)sync.fillStackedContents(itemHelperIn);
		else itemList.forEach(e -> {
			itemHelperIn.accountSimpleStack(e.getActualStack());
		});
	}

	public void clearCraftingContent() {
		this.craftMatrix.clearContent();
		this.craftResult.clearContent();
	}

	public boolean recipeMatches(RecipeHolder<CraftingRecipe> recipeHolder) {
		return recipeHolder.value().matches(this.craftMatrix.asCraftInput(), this.pinv.player.level());
	}

	@SuppressWarnings("unchecked")
	@Override
	public PostPlaceAction handlePlacement(boolean useMaxItems, boolean creative, RecipeHolder<?> recipe, ServerLevel level, Inventory inventory) {
		syncItemsNow();// the placement counts what the network holds from this player's list
		return new TerminalRecipePlacer(this, (CraftingTerminalBlockEntity) te, inventory).place((RecipeHolder<CraftingRecipe>) recipe, useMaxItems, creative);
	}

	@Override
	public void receive(CompoundTag message) {
		super.receive(message);
		if(message.contains("fill") && te != null && !pinv.player.isSpectator() && stillValid(pinv.player)) {
			var id = Identifier.tryParse(message.getStringOr("fill", ""));
			if (id != null) {
				var recipe = ((ServerLevel) pinv.player.level()).recipeAccess().byKey(ResourceKey.create(Registries.RECIPE, id)).orElse(null);
				// The id comes from the client: only accept crafting recipes that fit the 3x3 grid.
				if (recipe != null && recipe.value() instanceof CraftingRecipe cr &&
						cr.getType() == RecipeType.CRAFTING && fitsGrid(cr)) {
					syncItemsNow();// the filler picks its candidates from this player's list
					new TerminalCraftingFiller((CraftingTerminalBlockEntity) te, pinv.player, sync).placeRecipe(cr);
				}
			}
		}
	}

	private static boolean fitsGrid(CraftingRecipe recipe) {
		if (recipe instanceof ShapedRecipe shaped)return shaped.getWidth() <= 3 && shaped.getHeight() <= 3;
		return recipe.placementInfo().ingredients().size() <= 9;
	}

	public List<Slot> getInputGridSlots() {
		return slots.stream().filter(s -> s instanceof SlotCrafting).toList();
	}

	@Override
	public List<StoredItemStack> getStoredItems() {
		return itemList;
	}

	public Slot getCraftingResultSlot() {
		return craftingResultSlot;
	}

	@Override
	public boolean isSmartSearch() {
		return (searchType & 8) == 0;
	}
}
