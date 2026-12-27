package com.obscura.storage.forge.service;

import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraft.core.component.DataComponents;
import java.util.EnumSet;
import java.util.function.Function;
import java.util.function.Predicate;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.tags.ItemTags;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.ModList;

import io.netty.buffer.ByteBuf;

import com.obscura.storage.forge.FabricDataCompat;
import com.obscura.storage.util.ValueTags;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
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
		return ModList.isLoaded(modId);
	}

	@Override
	public InteractionResult checkUse(Level worldIn, BlockHitResult lookingAt, Player playerIn, InteractionHand handIn) {
		PlayerInteractEvent.RightClickBlock event = new PlayerInteractEvent.RightClickBlock(playerIn, handIn, lookingAt.getBlockPos(), lookingAt);
		if (PlayerInteractEvent.RightClickBlock.BUS.post(event)) {
			return event.getCancellationResult();
		}
		return null;
	}

	@Override
	public <T> T checkExtraSlots(Player player, Predicate<ItemStack> is, T def, Function<ItemStack, T> map) {
		// No Curios build for Forge 1.21.4
		return def;
	}

	@Override
	public boolean notifyBlocks(Level level, BlockPos worldPosition, Direction direction) {
		return !ForgeEventFactory.onNeighborNotify(level, worldPosition, level.getBlockState(worldPosition), EnumSet.of(direction), false);
	}

	@Override
	public RegistryFriendlyByteBuf makeRegByteBuf(ByteBuf buffer, RegistryAccess reg) {
		return new RegistryFriendlyByteBuf(buffer, reg);
	}

	@Override
	public ItemStack getCloneItemStack(Level level, HitResult hitResult, BlockPos pos, Player player) {
		return level.getBlockState(pos).getCloneItemStack(level, pos, false);
	}

	@Override
	public boolean isFuel(ItemStack stack, Level level) {
		// As the furnace takes a fuel from automation: the component, or another mod's burn time event
		return stack.has(DataComponents.COOKING_FUEL) || ForgeEventFactory.getItemBurnTime(stack, 0, RecipeType.SMELTING) > 0;
	}

	@Override
	public Object fuelSource(Level level) {
		// The recipe manager is replaced on every reload, as the item components are bound again
		return level.recipeAccess();
	}

	@Override
	public boolean canScrapeWithItem(ItemStack item, Player player, InteractionHand hand) {
		return item.is(ItemTags.AXES);
	}

	@Override
	public String inventoryApi() {
		return "Forge item handler capability (ForgeCapabilities.ITEM_HANDLER)";
	}

	/** Reads a block filter saved by the Fabric build, see {@code FabricDataCompat}. */
	@Override
	public void readCrossLoaderData(BlockEntity be, ValueInput input) {
		FabricDataCompat.readFabricBlockFilter(be, ValueTags.read(input), input.lookup());
	}

	@Override
	public void writeCrossLoaderData(BlockEntity be, ValueOutput output) {
		FabricDataCompat.writeFabricBlockFilter(be, output);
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
