package com.obscura.storage.forge;

import java.util.function.Function;
import java.util.function.Supplier;

import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.wrapper.InvWrapper;

import com.obscura.storage.Content;
import com.obscura.storage.StorageMod;
import com.obscura.storage.platform.GameObject.GameObjectBlockEntity;
import com.obscura.storage.forge.inventory.ForgeCrateContainer;
import com.obscura.storage.forge.inventory.ForgeNetworkHandler;

/** The item handler capabilities of the mod's block entities. */
public class ForgeItemStorages {
	private static final ResourceLocation ID = StorageMod.id("items");

	public static void register(IEventBus forge) {
		forge.addGenericListener(BlockEntity.class, ForgeItemStorages::attach);
	}

	private static void attach(AttachCapabilitiesEvent<BlockEntity> event) {
		BlockEntity be = event.getObject();
		add(event, be, Content.openCrateBE, b -> new InvWrapper((ForgeCrateContainer) b));
		add(event, be, Content.connectorBE, ForgeNetworkHandler::new);
		add(event, be, Content.invInterfaceBE, ForgeNetworkHandler::new);
		add(event, be, Content.filingCabinetBE, b -> new InvWrapper(b.getInv()));
		// Shulker Dock: 27 slots while a box is docked, 0 otherwise (InvWrapper reads the size live)
		add(event, be, Content.shulkerDockBE, b -> new InvWrapper(b.getInv()));
		add(event, be, Content.invProxyBE, ForgeNetworkHandler::new);
	}

	@SuppressWarnings("unchecked")
	private static <B extends BlockEntity> void add(AttachCapabilitiesEvent<BlockEntity> event, BlockEntity be,
			GameObjectBlockEntity<B> type, Function<B, IItemHandler> factory) {
		if (be.getType() != type.get())return;
		Provider<IItemHandler> provider = new Provider<>(ForgeCapabilities.ITEM_HANDLER, () -> factory.apply((B) be));
		event.addCapability(ID, provider);
		event.addListener(provider::invalidate);
	}

	/** Invalidated with the block entity's capabilities; a revived block entity hands out a new LazyOptional. */
	static class Provider<H> implements ICapabilityProvider {
		private final Capability<H> type;
		private final Supplier<H> factory;
		private LazyOptional<H> lazy;

		Provider(Capability<H> type, Supplier<H> factory) {
			this.type = type;
			this.factory = factory;
		}

		@Override
		public <T> LazyOptional<T> getCapability(Capability<T> capability, Direction side) {
			if (capability != type)return LazyOptional.empty();
			if (lazy == null)lazy = LazyOptional.of(factory::get);
			return lazy.cast();
		}

		void invalidate() {
			if (lazy != null)lazy.invalidate();
			lazy = null;
		}
	}
}
