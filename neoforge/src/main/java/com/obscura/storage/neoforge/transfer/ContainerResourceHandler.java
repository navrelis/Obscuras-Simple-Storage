package com.obscura.storage.neoforge.transfer;

import net.minecraft.world.Container;
import net.neoforged.neoforge.transfer.DelegatingResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.VanillaContainerWrapper;

/** The item capability of a container of the mod, its size read live (the Shulker Dock's changes). */
public final class ContainerResourceHandler extends DelegatingResourceHandler<ItemResource> {
	private final Container container;

	public ContainerResourceHandler(Container container) {
		super(() -> VanillaContainerWrapper.of(container));
		this.container = container;
	}

	public Container container() {
		return container;
	}

	@Override
	public boolean equals(Object obj) {
		return obj instanceof ContainerResourceHandler o && o.container == container;
	}

	@Override
	public int hashCode() {
		return System.identityHashCode(container);
	}
}
