package com.obscura.storage.gametest;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import java.util.function.Predicate;
import com.obscura.storage.fabric.inventory.FabricOpenCrateBlockEntity;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import com.obscura.storage.block.entity.InventoryConnectorBlockEntity;
import net.minecraft.world.item.Item;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleVariantStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.level.block.entity.BlockEntity;

import com.mojang.authlib.GameProfile;


import com.obscura.storage.fluid.FluidNetwork;
import com.obscura.storage.inventory.BlockFilter;
import com.obscura.storage.inventory.MultiInventoryAccess;
import com.obscura.storage.fabric.BlockFilterComponent;
import com.obscura.storage.fabric.StorageModComponents;
import com.obscura.storage.fabric.inventory.FabricMultiInventoryAccess;

/** The shared {@link GameTestHelpers} and what the tests need from the loader. */
public final class GameTestUtil extends GameTestHelpers {
	private GameTestUtil() {}

	/** The key under which a saved block entity carries its block filter. */
	public static final String FILTER_TAG = "cardinal_components";

	/** The empty 8x8x8 template (all air). */
	public static final String EMPTY_STRUCTURE = FabricGameTest.EMPTY_STRUCTURE;

	/** A survival server player whose network handler drops packets. */
	public static ServerPlayer fakePlayer(ServerLevel level, GameProfile profile) {
		return FakePlayer.get(level, profile);
	}

	/** The loader's fake player as a base class for test players with their own behaviour. */
	public static class TestServerPlayer extends FakePlayer {
		protected TestServerPlayer(ServerLevel level, GameProfile profile) {
			super(level, profile);
		}
	}

	/** A right click as the server handles the packet: Fabric's UseEntityCallback, then the vanilla interaction. */
	public static void useEntity(ServerPlayer p, ItemFrame f) {
		if (UseEntityCallback.EVENT.invoker().interact(p, p.level(), InteractionHand.MAIN_HAND, f, null) == InteractionResult.PASS)p.interactOn(f, InteractionHand.MAIN_HAND);
	}

	/** A left click as the server handles the packet: Fabric's AttackEntityCallback, then the vanilla attack. */
	public static void attackEntity(ServerPlayer p, ItemFrame f) {
		if (AttackEntityCallback.EVENT.invoker().interact(p, p.level(), InteractionHand.MAIN_HAND, f, null) == InteractionResult.PASS)p.attack(f);
	}

	/** Runs before an entity is added to a world. Null does nothing. */
	public static void onSpawn(Consumer<Entity> hook) {
		SpawnHook.beforeAdd = hook == null ? null : e -> {
			hook.accept(e);
			return false;
		};
	}

	/** The slots a network's item handler offers to other mods. */
	public static int slotCount(MultiInventoryAccess net) {
		int n = 0;
		for (StorageView<ItemVariant> v : (FabricMultiInventoryAccess) net)n++;
		return n;
	}

	/** An in-memory tank of {@code capacity} mB as the only tank of a network; returns a reader of its amount in mB. */
	public static Supplier<Long> testTank(FluidNetwork net, long capacity) {
		SingleVariantStorage<FluidVariant> tank = new SingleVariantStorage<>() {
			@Override
			protected FluidVariant getBlankVariant() {
				return FluidVariant.blank();
			}

			@Override
			protected long getCapacity(FluidVariant variant) {
				return capacity * FluidNetwork.MB;
			}
		};
		net.setTanks(List.<Supplier<Storage<FluidVariant>>>of(() -> tank));
		return () -> tank.amount / FluidNetwork.MB;
	}

	/** The filter stored on a block entity, or null when it has none. */
	public static BlockFilter storedFilter(BlockEntity be) {
		BlockFilterComponent comp = StorageModComponents.BLOCK_FILTER.getNullable(be);
		return comp == null ? null : comp.getFilter(false);
	}

	public static Storage<ItemVariant> crate(GameTestHelper h, BlockPos pos) {
		FabricOpenCrateBlockEntity be = h.getBlockEntity(pos);
		return be.getItemStorage(null);
	}

	@SuppressWarnings("unchecked")
	public static Storage<ItemVariant> networkHandler(InventoryConnectorBlockEntity connector) {
		return (Storage<ItemVariant>) connector.getMergedHandler().getPlatformHandler();
	}

	/** Takes up to {@code max} items in one committed transaction; returns how many. */
	public static long take(Storage<ItemVariant> from, Item item, long max) {
		try (Transaction tx = Transaction.openOuter()) {
			long n = from.extract(ItemVariant.of(item), max, tx);
			tx.commit();
			return n;
		}
	}

	/** Takes from two handlers in one transaction. */
	public static long[] takeBoth(Storage<ItemVariant> a, Storage<ItemVariant> b, Item item, long maxA, long maxB) {
		try (Transaction tx = Transaction.openOuter()) {
			long[] n = {a.extract(ItemVariant.of(item), maxA, tx), b.extract(ItemVariant.of(item), maxB, tx)};
			tx.commit();
			return n;
		}
	}
	private static Predicate<Entity> onUnload;

	static {
		ServerEntityEvents.ENTITY_UNLOAD.register((entity, world) -> {
			if (onUnload != null && onUnload.test(entity))throw new IllegalStateException("test: a listener fails while the entity is removed");
		});
	}

	/** While set, another mod's listener fails while a matching entity is removed from a world. */
	public static void onEntityUnload(Predicate<Entity> when) {
		onUnload = when;
	}
}
