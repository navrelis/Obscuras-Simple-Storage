package com.obscura.storage.forge.service;

import java.util.EnumSet;
import java.util.function.Function;
import java.util.function.Predicate;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraftforge.common.ForgeHooks;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.ToolActions;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.ModList;

import io.netty.buffer.ByteBuf;

import com.obscura.storage.forge.FabricDataCompat;
import com.obscura.storage.platform.services.IPlatformHelper;

public class ForgePlatformHelper implements IPlatformHelper {

	@Override
	public boolean hasAccessoryScreen() {
		return false;
	}

	@Override
	public void openAccessories(Player player) {}

	@Override
	public boolean isModLoaded(String modId) {
		return ModList.get().isLoaded(modId);
	}

	@Override
	public InteractionResult checkUse(Level worldIn, BlockHitResult lookingAt, Player playerIn, InteractionHand handIn) {
		PlayerInteractEvent.RightClickBlock event = new PlayerInteractEvent.RightClickBlock(playerIn, handIn, lookingAt.getBlockPos(), lookingAt);
		MinecraftForge.EVENT_BUS.post(event);
		if (event.isCanceled()) {
			return event.getCancellationResult();
		}
		return null;
	}

	@Override
	public <T> T checkExtraSlots(Player player, Predicate<ItemStack> is, T def, Function<ItemStack, T> map) {
		// No Curios build for Forge 1.21.1
		return def;
	}

	@Override
	public boolean notifyBlocks(Level level, BlockPos worldPosition, Direction direction) {
		return !ForgeEventFactory.onNeighborNotify(level, worldPosition, level.getBlockState(worldPosition), EnumSet.of(direction), false).isCanceled();
	}

	@Override
	public RegistryFriendlyByteBuf makeRegByteBuf(ByteBuf buffer, RegistryAccess reg) {
		return new RegistryFriendlyByteBuf(buffer, reg);
	}

	@Override
	public ItemStack getCloneItemStack(Level level, HitResult hitResult, BlockPos pos, Player player) {
		return level.getBlockState(pos).getCloneItemStack(hitResult, level, pos, player);
	}

	@Override
	public boolean isFuel(ItemStack stack) {
		return ForgeHooks.getBurnTime(stack, RecipeType.SMELTING) > 0;
	}

	@Override
	public Object fuelSource() {
		// vanilla's fuel map, built anew after a reload
		return AbstractFurnaceBlockEntity.getFuel();
	}

	@Override
	public boolean canScrapeWithItem(ItemStack item, Player player, InteractionHand hand) {
		return item.canPerformAction(ToolActions.AXE_SCRAPE);
	}

	@Override
	public String inventoryApi() {
		return "Forge item handler capability (ForgeCapabilities.ITEM_HANDLER)";
	}

	/** Reads a block filter saved by the Fabric build, see {@code FabricDataCompat}. */
	@Override
	public void readCrossLoaderData(BlockEntity be, CompoundTag tag, HolderLookup.Provider provider) {
		FabricDataCompat.readFabricBlockFilter(be, tag, provider);
	}

	@Override
	public void writeCrossLoaderData(BlockEntity be, CompoundTag tag, HolderLookup.Provider provider) {
		FabricDataCompat.writeFabricBlockFilter(be, tag, provider);
	}

	@Override
	public void invalidateCapabilities(BlockEntity be) {
		be.invalidateCaps();
		be.reviveCaps();
	}

	@Override
	public void onBlockEntityLoad(BlockEntity be) {
		be.requestModelDataUpdate();
	}
}
