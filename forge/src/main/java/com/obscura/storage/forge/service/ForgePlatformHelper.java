package com.obscura.storage.forge.service;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;

import org.jetbrains.annotations.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.crafting.IShapedRecipe;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;

import com.obscura.storage.oldstorage.ItemHandlers;
import com.obscura.storage.platform.services.IPlatformHelper;
import com.obscura.storage.forge.CuriosCompat;

/** Forge side of {@code platform/Platform}. */
public class ForgePlatformHelper implements IPlatformHelper {
	private final boolean curios = ModList.get().isLoaded("curios");

	@Override
	public boolean hasAccessoryScreen() {
		return false;
	}

	@Override
	public void openAccessories(Player player) {}

	@Override
	public boolean isModLoaded(String modId) {
		return ModList.get() != null && ModList.get().isLoaded(modId);
	}

	@Override
	public CompoundTag getSyncTag(ItemStack stack) {
		Item item = stack.getItem();
		CompoundTag compoundtag = null;
		if (item.isDamageable(stack) || item.shouldOverrideMultiplayerNbt()) {
			compoundtag = stack.getShareTag();
		}
		return compoundtag;
	}

	@Override
	public boolean hasItemInventory(Level level, BlockPos pos, BlockState state, @Nullable Direction side) {
		BlockEntity be = level.getBlockEntity(pos);
		return be != null && ItemHandlers.ofBlockEntity(be, side) != null;
	}

	@Override
	public boolean hasItemInventoryAt(Level level, BlockPos pos, @Nullable Direction side) {
		return ItemHandlers.find(level, pos, side) != null;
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
		if(curios) {
			ItemStack s = CuriosCompat.findFirst(player, is);
			if(!s.isEmpty())return map.apply(s);
		}
		return def;
	}

	@Override
	public CompoundTag readNbtTag(FriendlyByteBuf buf) {
		return buf.readAnySizeNbt();
	}

	@Override
	public int getRecipeWidth(Recipe<?> recipe) {
		if (recipe instanceof IShapedRecipe<?> sr)
			return sr.getRecipeWidth();
		return -1;
	}

	@Override
	public Set<Item> getFuelItems() {
		Set<Item> set = new HashSet<>();
		for (Item item : ForgeRegistries.ITEMS) {
			try {
				if (ForgeHooks.getBurnTime(new ItemStack(item), RecipeType.SMELTING) > 0)set.add(item);
			} catch (RuntimeException e) {
				// A broken item must not keep the filter from working
			}
		}
		return set;
	}

	@Override
	public ItemStack getCloneItemStack(Level level, HitResult hitResult, BlockPos pos, Player player) {
		BlockState st = level.getBlockState(pos);
		HitResult hit = hitResult != null ? hitResult : new BlockHitResult(Vec3.atCenterOf(pos), net.minecraft.core.Direction.UP, pos, false);
		return st.getCloneItemStack(hit, level, pos, player);
	}

	@Override
	public String inventoryApi() {
		return "Forge item handler capability (ForgeCapabilities.ITEM_HANDLER)";
	}

	@Override
	public void onBlockEntityLoad(BlockEntity be) {
		be.requestModelDataUpdate();
	}
}
