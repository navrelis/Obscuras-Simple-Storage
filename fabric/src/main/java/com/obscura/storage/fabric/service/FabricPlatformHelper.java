package com.obscura.storage.fabric.service;

import net.minecraft.world.level.block.entity.BlockEntity;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;

import org.jetbrains.annotations.Nullable;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.loader.api.FabricLoader;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import dev.emi.trinkets.api.TrinketsApi;

import com.obscura.storage.client.AccessoryScreens;
import com.obscura.storage.platform.services.IPlatformHelper;

/** Fabric side of {@code platform/Platform}. */
public class FabricPlatformHelper implements IPlatformHelper {
	private final boolean trinkets = FabricLoader.getInstance().isModLoaded("trinkets");
	private final boolean accessories = FabricLoader.getInstance().isModLoaded("accessories");

	@Override
	public boolean hasAccessoryScreen() {
		return accessories || trinkets;
	}

	@Override
	public void openAccessories(Player player) {
		if (accessories)AccessoryScreens.openAccessories();
		else AccessoryScreens.openInventory(player);
	}

	@Override
	public boolean isModLoaded(String modId) {
		return FabricLoader.getInstance().isModLoaded(modId);
	}

	@Override
	public CompoundTag getSyncTag(ItemStack stack) {
		Item item = stack.getItem();
		CompoundTag compoundtag = null;
		if (item.canBeDepleted() || item.shouldOverrideMultiplayerNbt()) {
			compoundtag = stack.getTag();
		}
		return compoundtag;
	}

	@Override
	public boolean hasItemInventory(Level level, BlockPos pos, BlockState state, @Nullable Direction side) {
		return ItemStorage.SIDED.find(level, pos, state, level.getBlockEntity(pos), side) != null;
	}

	@Override
	public boolean hasItemInventoryAt(Level level, BlockPos pos, @Nullable Direction side) {
		return ItemStorage.SIDED.find(level, pos, side) != null || HopperBlockEntity.getContainerAt(level, pos) != null;
	}

	@Override
	public InteractionResult checkUse(Level worldIn, BlockHitResult lookingAt, Player playerIn, InteractionHand handIn) {
		InteractionResult r = UseBlockCallback.EVENT.invoker().interact(playerIn, worldIn, handIn, lookingAt);
		if(r == InteractionResult.PASS)return null;
		return r;
	}

	@Override
	public <T> T checkExtraSlots(Player player, Predicate<ItemStack> is, T def, Function<ItemStack, T> map) {
		if(trinkets) {
			var tc = TrinketsApi.getTrinketComponent(player).orElse(null);
			if(tc != null) {
				var s = tc.getEquipped(is);
				if(!s.isEmpty())return map.apply(s.get(0).getB());
			}
		}
		return def;
	}

	@Override
	public CompoundTag readNbtTag(FriendlyByteBuf buf) {
		return buf.readAnySizeNbt();
	}

	@Override
	public int getRecipeWidth(Recipe<?> recipe) {
		return -1;
	}

	@Override
	public Set<Item> getFuelItems() {
		Set<Item> set = new HashSet<>();
		AbstractFurnaceBlockEntity.getFuel().forEach((item, time) -> {
			if (item != null && time != null && time > 0)set.add(item);
		});
		return set;
	}

	@Override
	public ItemStack getCloneItemStack(Level level, HitResult hitResult, BlockPos pos, Player player) {
		var st = level.getBlockState(pos);
		return st.getBlock().getCloneItemStack(level, pos, st);
	}

	@Override
	public String inventoryApi() {
		return "Fabric Transfer API (ItemStorage.SIDED)";
	}

	@Override
	public void onBlockEntityLoad(BlockEntity be) {
	}
}
