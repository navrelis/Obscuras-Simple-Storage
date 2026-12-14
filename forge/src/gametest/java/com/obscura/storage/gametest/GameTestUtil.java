package com.obscura.storage.gametest;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.network.Connection;
import io.netty.channel.ChannelFutureListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import java.util.function.Predicate;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import com.obscura.storage.block.entity.InventoryConnectorBlockEntity;
import net.minecraft.world.item.Item;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.entity.BlockEntity;

import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.templates.FluidTank;

import com.mojang.authlib.GameProfile;


import com.obscura.storage.fluid.FluidNetwork;
import com.obscura.storage.inventory.BlockFilter;
import com.obscura.storage.inventory.MultiInventoryAccess;
import com.obscura.storage.forge.inventory.ForgeMultiInventoryAccess;
import com.obscura.storage.forge.ForgeBlockFilters;

/** The shared {@link GameTestHelpers} and what the tests need from the loader. */
public final class GameTestUtil extends GameTestHelpers {
	private GameTestUtil() {}

	/** The key under which a saved block entity carries its block filter. */
	public static final String FILTER_TAG = "ForgeCaps";

	/** The empty 8x8x8 template (all air), src/gametest/resources/data/simple_storage_remastered/structure/empty.nbt. */
	public static final String EMPTY_STRUCTURE = "simple_storage_remastered:empty";

	private static final Map<String, ServerPlayer> PLAYERS = new HashMap<>();

	/** A survival server player whose network handler drops packets, one per level and profile. */
	public static ServerPlayer fakePlayer(ServerLevel level, GameProfile profile) {
		return PLAYERS.computeIfAbsent(level.dimension().identifier() + " " + profile.id() + " " + profile.name(), k -> new TestServerPlayer(level, profile));
	}

	/**
	 * A fake player (Forge 1.21.4 has none; does what NeoForge's does) as a base class for test players with their own
	 * behaviour.
	 */
	public static class TestServerPlayer extends ServerPlayer {
		protected TestServerPlayer(ServerLevel level, GameProfile profile) {
			super(level.getServer(), level, profile, ClientInformation.createDefault());
			connection = new ServerGamePacketListenerImpl(level.getServer(), 
					new net.minecraft.network.Connection(PacketFlow.SERVERBOUND),
					this, CommonListenerCookie.createInitial(profile, false)) {
				@Override
				public void send(Packet<?> packet) {}

				@Override
				public void send(Packet<?> packet, ChannelFutureListener listener) {}
			};
			// The game test server runs in creative mode: a test player is in survival, like on a dedicated server
			gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
		}

		@Override
		public void tick() {}

		@Override
		public void die(DamageSource source) {}

		@Override
		public boolean isInvulnerableTo(ServerLevel level, DamageSource source) {
			return true;
		}
	}

	/** A right click as the server handles the packet: interactOn fires the EntityInteract event, then interacts. */
	public static void useEntity(ServerPlayer p, ItemFrame f) {
		p.interactOn(f, InteractionHand.MAIN_HAND);
	}

	/** A left click as the server handles the packet: attack fires the AttackEntityEvent, then hits the frame. */
	public static void attackEntity(ServerPlayer p, ItemFrame f) {
		p.attack(f);
	}

	private static Consumer<Entity> spawnHook;

	static {
		EntityJoinLevelEvent.BUS.addListener((EntityJoinLevelEvent e) -> {
			if (spawnHook != null && !e.getLevel().isClientSide())spawnHook.accept(e.getEntity());
		});
	}

	/** Runs before an entity is added to a world. Null does nothing. */
	public static void onSpawn(Consumer<Entity> hook) {
		spawnHook = hook;
	}

	/** The slots a network's item handler offers to other mods. */
	public static int slotCount(MultiInventoryAccess net) {
		return ((ForgeMultiInventoryAccess) net).getSlots();
	}

	/** An in-memory tank of {@code capacity} mB as the only tank of a network; returns a reader of its amount in mB. */
	public static Supplier<Long> testTank(FluidNetwork net, long capacity) {
		FluidTank tank = new FluidTank((int) (capacity * FluidNetwork.MB));
		net.setTanks(List.<Supplier<IFluidHandler>>of(() -> tank));
		return () -> tank.getFluidAmount() / FluidNetwork.MB;
	}

	/** The filter stored on a block entity, or null when it has none. */
	public static BlockFilter storedFilter(BlockEntity be) {
		return ForgeBlockFilters.get(be, false);
	}

	public static IItemHandler crate(GameTestHelper h, BlockPos pos) {
		return h.getLevel().getBlockEntity(h.absolutePos(pos)).getCapability(ForgeCapabilities.ITEM_HANDLER, null).orElse(null);
	}

	public static IItemHandler networkHandler(InventoryConnectorBlockEntity connector) {
		return (IItemHandler) connector.getMergedHandler().getPlatformHandler();
	}

	/** Takes up to {@code max} items; returns how many. */
	public static long take(IItemHandler from, Item item, long max) {
		long n = 0;
		for (int i = 0; i < from.getSlots() && n < max; i++) {
			if (from.getStackInSlot(i).is(item))n += from.extractItem(i, (int) (max - n), false).getCount();
		}
		return n;
	}

	/** Takes from two handlers, one after the other. */
	public static long[] takeBoth(IItemHandler a, IItemHandler b, Item item, long maxA, long maxB) {
		return new long[] {take(a, item, maxA), take(b, item, maxB)};
	}
	private static Predicate<Entity> onUnload;

	static {
		EntityLeaveLevelEvent.BUS.addListener((EntityLeaveLevelEvent e) -> {
			if (onUnload != null && !e.getLevel().isClientSide() && onUnload.test(e.getEntity()))throw new IllegalStateException("test: a listener fails while the entity is removed");
		});
	}

	/** While set, another mod's listener fails while a matching entity is removed from a world. */
	public static void onEntityUnload(Predicate<Entity> when) {
		onUnload = when;
	}
}
