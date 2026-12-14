package com.obscura.storage.block.entity;

import net.minecraft.world.entity.EntityTypes;
import com.obscura.storage.item.KnowsItemEntity;
import net.minecraft.util.Prediction;
import net.minecraft.world.ItemStackWithSlot;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.Containers;
import net.minecraft.server.level.ServerLevel;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import com.obscura.storage.Content;
import com.obscura.storage.StorageMod;
import com.obscura.storage.inventory.StoredItemStack;
import com.obscura.storage.menu.CraftingTerminalMenu;
import com.obscura.storage.migration.LegacyData;
import com.obscura.storage.platform.services.IRecipeChoiceIntegration;
import com.obscura.storage.util.ValueTags;
import com.obscura.storage.util.CraftingMatrix;

public class CraftingTerminalBlockEntity extends StorageTerminalBlockEntity {
	private Optional<RecipeHolder<CraftingRecipe>> currentRecipe = Optional.empty();
	private final CraftingContainer craftMatrix = new CraftingMatrix(3, 3, () -> {
		try {
			if (level != null && !level.isClientSide()) {
				onCraftingMatrixChanged();
			}
			if (!this.reading)setChanged();
		} catch (Throwable e) {
			// The grid has changed already: whoever moves the item must get to the end, or it gets lost or duplicated.
			// So nothing gets out, not even an Error (for example from a mod built for another version).
			StorageMod.LOGGER.error("Failed to update the Crafting Terminal at {}", worldPosition, e);
		}
	});
	private ResultContainer craftResult = new ResultContainer();
	private HashSet<CraftingTerminalMenu> craftingListeners = new HashSet<>();
	private boolean refillingGrid;
	/** The recipe's answer from {@link #prepareCraft} for the next craft, null when it wasn't asked. */
	private Prepared prepared;
	/** Items that could not be dropped. Nothing else has them, they drop later. */
	private final List<ItemStack> undropped = new ArrayList<>();
	private int craftingCooldown;
	private WeakReference<Player> polymorphPlayer;

	public CraftingTerminalBlockEntity(BlockPos pos, BlockState state) {
		super(Content.craftingTerminalBE.get(), pos, state);
	}

	protected CraftingTerminalBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public AbstractContainerMenu createMenu(int id, Inventory plInv, Player arg2) {
		return new CraftingTerminalMenu(id, plInv, this);
	}

	@Override
	public Component getDisplayName() {
		return Component.translatable("menu.simple_storage_remastered.crafting_terminal");
	}

	@Override
	public void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		ValueOutput.TypedOutputList<ItemStackWithSlot> grid = output.list("CraftingTable", ItemStackWithSlot.CODEC);

		for(int i = 0; i < craftMatrix.getContainerSize(); ++i) {
			ItemStack itemstack = craftMatrix.getItem(i);
			if (!itemstack.isEmpty()) {
				grid.add(new ItemStackWithSlot(i, itemstack));
			}
		}

		if (!undropped.isEmpty()) {
			ValueOutput.TypedOutputList<ItemStack> list = output.list("undropped", ItemStack.CODEC);
			undropped.forEach(list::add);
		}
	}
	private boolean reading;
	@Override
	public void loadAdditional(ValueInput input) {
		CompoundTag compound = ValueTags.read(input);
		HolderLookup.Provider provider = input.lookup();
		super.loadAdditional(input);
		reading = true;
		try {
			ListTag listnbt = compound.getListOrEmpty("CraftingTable");

			for(int i = 0; i < listnbt.size(); ++i) {
				CompoundTag tag = listnbt.getCompoundOrEmpty(i);
				int j = tag.getByteOr("Slot", (byte) 0) & 255;
				if (j >= 0 && j < craftMatrix.getContainerSize()) {
					// LegacyData: a grid saved by the 1.20.1 builds holds 1.20.1 item stacks
					craftMatrix.setItem(j, LegacyData.parseItemStack(provider, tag));
				}
			}
		} finally {
			reading = false;// Also when loading fails, or later changes would not mark the chunk
		}
		undropped.clear();
		for (Tag t : compound.getListOrEmpty("undropped"))
			ValueTags.parseStack(provider, t).ifPresent(undropped::add);
	}

	public CraftingContainer getCraftingInv() {
		return craftMatrix;
	}

	public ResultContainer getCraftResult() {
		return craftResult;
	}

	/**
	 * Steps of a craft whose items need all of them to run: one that fails must not stop the next ones. Every failure
	 * is logged, an Error is thrown again in {@link #end}, when every item has its place.
	 */
	public static class Steps {
		private final BlockPos pos;
		private Error error;

		public Steps(BlockPos pos) {
			this.pos = pos;
		}

		/** @return false when the step failed */
		public boolean run(Runnable step) {
			try {
				step.run();
				return true;
			} catch (Throwable e) {
				StorageMod.LOGGER.error("Part of a craft failed in the Crafting Terminal at {}", pos, e);
				if (error == null && e instanceof Error er)error = er;
				return false;
			}
		}

		public void end() {
			if (error != null)throw error;
		}
	}

	/** What a recipe leaves in this grid. */
	private record Prepared(RecipeHolder<CraftingRecipe> recipe, List<ItemStack> grid, NonNullList<ItemStack> remainder) {
		private boolean isFor(RecipeHolder<CraftingRecipe> recipe, CraftingContainer current) {
			if (this.recipe != recipe)return false;
			for (int i = 0; i < grid.size(); i++)
				if (!ItemStack.matches(grid.get(i), current.getItem(i)))return false;
			return true;
		}
	}

	/**
	 * Asks the recipe what stays in the grid. To be called right before the player gets the result: if the recipe
	 * fails here, nothing has happened yet.
	 */
	public void prepareCraft() {
		prepared = null;
		if (currentRecipe.isEmpty())return;
		NonNullList<ItemStack> remainder = currentRecipe.get().value().getRemainingItems(craftMatrix.asCraftInput());
		// Copied after that: a recipe that changes its ingredients itself is not asked twice
		prepared = new Prepared(currentRecipe.get(), craftMatrix.getItems().stream().map(ItemStack::copy).toList(), remainder);
	}

	/**
	 * Uses up the ingredients of a result the player already has. After that nothing may stop this: each step below
	 * runs on its own and gives its items one place before the next one starts.
	 */
	public void craft(Player thePlayer) {
		if(currentRecipe.isPresent()) {
			Steps steps = new Steps(worldPosition);
			Prepared before = prepared;
			if (before == null) {
				prepareCraft();// the result was not taken through its slot
			} else if (!before.isFor(currentRecipe.get(), craftMatrix) && !steps.run(this::prepareCraft)) {
				prepared = before;// a listener changed the grid or the recipe since and now that fails: the first answer counts
			}
			NonNullList<ItemStack> remainder = prepared.remainder();
			prepared = null;
			CraftingInput.Positioned craftinginput$positioned = this.craftMatrix.asPositionedCraftInput();
			CraftingInput craftinginput = craftinginput$positioned.input();
			int x = craftinginput$positioned.left();
			int y = craftinginput$positioned.top();
			ItemStack[] oldItems = new ItemStack[craftMatrix.getContainerSize()];
			for (int i = 0; i < oldItems.length; i++)oldItems[i] = craftMatrix.getItem(i).copy();
			// All ingredients at once and without a change notification, so this can't stop halfway
			for (int k = 0; k < craftinginput.height(); k++) {
				for (int l = 0; l < craftinginput.width(); l++) {
					ItemStack slot = craftMatrix.getItem(l + x + (k + y) * craftMatrix.getWidth());
					if (!slot.isEmpty())slot.shrink(1);
				}
			}
			boolean[] playerInvUpdate = {false};
			refillingGrid = true;
			for (int k = 0; k < craftinginput.height(); k++) {
				for (int l = 0; l < craftinginput.width(); l++) {
					int i = l + x + (k + y) * this.craftMatrix.getWidth();
					int r = l + k * craftinginput.width();
					if (craftMatrix.getItem(i).isEmpty() && !oldItems[i].isEmpty())
						steps.run(() -> playerInvUpdate[0] |= refill(thePlayer, i, oldItems[i]));
					steps.run(() -> placeRemainder(thePlayer, i, remainder.get(r)));
				}
			}
			refillingGrid = false;
			steps.run(this::onCraftingMatrixChanged);
			craftingCooldown += craftResult.getItem(0).getCount();
			if(playerInvUpdate[0])steps.run(() -> thePlayer.containerMenu.broadcastChanges());
			steps.end();
		}
	}

	/** @return true when the item came from the player's inventory */
	private boolean refill(Player thePlayer, int i, ItemStack oldItem) {
		StoredItemStack is = null;
		boolean fromPlayer = false;
		try {
			is = pullStack(new StoredItemStack(oldItem), 1);
		} catch (RuntimeException e) {
			// Counts as nothing taken. If the network took the item before it failed, that item is lost (known limit).
			StorageMod.LOGGER.error("Failed to refill the Crafting Terminal at {}", worldPosition, e);
		}
		if(is == null && (getModes() & 0x20) != 0) {
			for(int j = 0;j<thePlayer.getInventory().getContainerSize();j++) {
				ItemStack st = thePlayer.getInventory().getItem(j);
				if(ItemStack.isSameItemSameComponents(oldItem, st)) {
					st = thePlayer.getInventory().removeItem(j, 1);
					if(!st.isEmpty()) {
						is = new StoredItemStack(st, 1);
						fromPlayer = true;
						break;
					}
				}
			}
		}
		if(is != null)craftMatrix.setItem(i, is.getActualStack());
		return fromPlayer;
	}

	private void placeRemainder(Player thePlayer, int i, ItemStack rem) {
		if (rem.isEmpty())return;
		if (craftMatrix.getItem(i).isEmpty()) {
			craftMatrix.setItem(i, rem);
			return;
		}
		try {
			rem = pushStack(rem);
		} catch (RuntimeException e) {
			// Counts as not stored. If the network stored it before it failed, it is duplicated (known limit).
			StorageMod.LOGGER.error("Failed to store {} left from crafting at {}", rem, worldPosition, e);
		}
		if(rem.isEmpty())return;
		boolean added = false;
		try {
			added = thePlayer.getInventory().add(rem);
		} finally {
			// If that failed, the stack still holds what the inventory did not take
			if (!added && !rem.isEmpty())dropFromPlayer(thePlayer, rem);
		}
	}

	/** Like {@link Player#drop(ItemStack, boolean)}. If that fails, the items are in the world or wait here. */
	public void dropFromPlayer(Player player, ItemStack stack) {
		try {
			player.drop(stack, false, Prediction.SERVER_ONLY);
		} catch (Throwable e) {
			keepUndropped(stack);
			throw e;
		}
	}

	/**
	 * Gives the items of a failed drop one place. If the item entity with exactly this stack is in the world, or was
	 * used up there, they are no longer ours. Otherwise they wait here, and the old stack becomes empty, so whatever
	 * still has it can't bring them into the world a second time.
	 */
	public void keepUndropped(ItemStack stack) {
		if (stack.isEmpty())return;
		// The player can be in another dimension than the terminal
		if (((KnowsItemEntity) (Object) stack).storage$itemEntity() instanceof ItemEntity e && (e.isRemoved() || e.level().getEntity(e.getId()) == e))return;
		undropped.add(stack.copyAndClear());
		level.blockEntityChanged(worldPosition);
	}

	/** Drops the items that wait here. What fails again still waits. */
	public void dropWaitingItems() {
		List<ItemStack> waiting = List.copyOf(undropped);
		undropped.clear();
		waiting.forEach(this::dropItem);
		level.blockEntityChanged(worldPosition);
	}

	/**
	 * Drops the stack like Containers.dropItemStack, but a part that can't be dropped waits here. Throws nothing, not
	 * even an Error: the caller may still hold other items, and a failing retry must not stop the server's ticks.
	 */
	@Override
	public void dropItem(ItemStack stack) {
		double size = EntityTypes.ITEM.getWidth();
		double range = 1.0 - size;
		double x = worldPosition.getX() + level.getRandom().nextDouble() * range + size / 2.0;
		double y = worldPosition.getY() + level.getRandom().nextDouble() * range;
		double z = worldPosition.getZ() + level.getRandom().nextDouble() * range + size / 2.0;
		while (!stack.isEmpty()) {
			ItemStack part = stack.split(level.getRandom().nextInt(21) + 10);
			try {
				ItemEntity e = new ItemEntity(level, x, y, z, part);
				e.setDeltaMovement(level.getRandom().triangle(0.0, 0.11485000171139836),
						level.getRandom().triangle(0.2, 0.11485000171139836),
						level.getRandom().triangle(0.0, 0.11485000171139836));
				level.addFreshEntity(e);
			} catch (Throwable t) {
				StorageMod.LOGGER.error("Failed to drop {} at the Crafting Terminal at {}", part, worldPosition, t);
				keepUndropped(part);
			}
		}
	}

	public void unregisterCrafting(Player playerIn, CraftingTerminalMenu containerCraftingTerminal) {
		craftingListeners.remove(containerCraftingTerminal);
		if (polymorphPlayer != null && polymorphPlayer.get() == playerIn)
			polymorphPlayer = null;
	}

	public void registerCrafting(CraftingTerminalMenu containerCraftingTerminal) {
		craftingListeners.add(containerCraftingTerminal);
	}

	protected void onCraftingMatrixChanged() {
		// The grid has changed, so its chunk must be saved, also if anything below fails. This tells nobody, so nothing can stop it.
		if (level != null && !reading)level.blockEntityChanged(worldPosition);
		if(refillingGrid)return;
		// If anything below fails, there is no result: the old one belongs to the old grid
		craftResult.setItem(0, ItemStack.EMPTY);
		CraftingInput input = craftMatrix.asCraftInput();
		if (currentRecipe.isEmpty() || !currentRecipe.get().value().matches(input, level)) {
			currentRecipe = getRecipe(input);
		}

		if (currentRecipe.isEmpty()) {
			craftResult.setItem(0, ItemStack.EMPTY);
		} else {
			craftResult.setItem(0, currentRecipe.get().value().assemble(input));
		}

		craftingListeners.forEach(CraftingTerminalMenu::onCraftMatrixChanged);
		craftResult.setRecipeUsed(currentRecipe.orElse(null));

		if (!reading) {
			setChanged();
		}
	}

	private Optional<RecipeHolder<CraftingRecipe>> getRecipe(CraftingInput input) {
		if (StorageMod.polymorph && polymorphPlayer != null) {
			Player pl = polymorphPlayer.get();
			return IRecipeChoiceIntegration.INSTANCE.getRecipe(pl, RecipeType.CRAFTING, input, level);
		}
		return level instanceof ServerLevel sl ? sl.recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, level) : Optional.empty();
	}

	public void clear(Player player) {
		try {
			for (int i = 0; i < craftMatrix.getContainerSize(); i++) {
				ItemStack st = craftMatrix.removeItemNoUpdate(i);
				if(!st.isEmpty()) {
					StoredItemStack st0 = pushStack(new StoredItemStack(st));
					if (st0 != null) {
						var is = st0.getActualStack();
						try {
							player.getInventory().add(is);
						} finally {
							// If that failed, the stack still holds what the inventory did not take
							if (!is.isEmpty())
								dropItem(is);
						}
					}
				}
			}
		} finally {
			// Also when the network failed: the old result must not stay for an emptied grid
			onCraftingMatrixChanged();
		}
	}

	@Override
	public void updateServer() {
		super.updateServer();
		craftingCooldown = 0;
		if(!undropped.isEmpty() && level.getGameTime() % 100 == 0)dropWaitingItems();
	}

	public boolean canCraft() {
		return craftingCooldown + craftResult.getItem(0).getCount() <= craftResult.getItem(0).getMaxStackSize();
	}

	public void polymorphUpdate(Player playerIn) {
		polymorphPlayer = new WeakReference<>(playerIn);
		currentRecipe = Optional.empty();
		onCraftingMatrixChanged();
	}

	public void setCraftSlot(int x, int y, ItemStack actualStack) {
		craftMatrix.setItem(x + y * 3, actualStack);
	}

	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		dropWaitingItems();
		Containers.dropContents(level, pos, getCraftingInv());
		level.updateNeighbourForOutputSignal(pos, state.getBlock());
	}
}
