package com.obscura.storage.platform;

import java.util.Arrays;
import java.util.function.Supplier;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

import com.obscura.storage.StorageMod;
import com.obscura.storage.platform.services.IRegistryHelper;
import com.obscura.storage.platform.services.IRegistryHelper.BlockEntityFactory;

public class GameObject<T> {
	private final Identifier id;
	private final Supplier<T> value;

	protected GameObject(String name, Supplier<T> value) {
		this.id = StorageMod.id(name);
		this.value = value;
	}

	public T get() {
		return value.get();
	}

	public Identifier getId() {
		return id;
	}

	public static class GameRegistry<T> {
		private final ResourceKey<? extends Registry<T>> key;

		public GameRegistry(ResourceKey<? extends Registry<T>> key) {
			this.key = key;
		}

		public <I extends T> GameObject<I> register(final String name, final Supplier<? extends I> sup) {
			// The loader runs the factory when the entry is registered: its Properties take the id from RegistryIds
			return new GameObject<>(name, IRegistryHelper.INSTANCE.<T, I>register(key, name, () -> {
				RegistryIds.current = StorageMod.id(name);
				return sup.get();
			}));
		}
	}

	public static class GameRegistryBE extends GameRegistry<BlockEntityType<?>> {

		public GameRegistryBE() {
			super(Registries.BLOCK_ENTITY_TYPE);
		}

		@SuppressWarnings("unchecked")
		public <BE extends BlockEntity, I extends BlockEntityType<BE>> GameObjectBlockEntity<BE> registerBE(String name, BlockEntityFactory<BE> factory, GameObject<? extends Block>... blocks) {
			return new GameObjectBlockEntity<>(name, IRegistryHelper.INSTANCE.registerBlockEntity(name, factory,
					() -> Arrays.stream(blocks).map(GameObject::get).toArray(Block[]::new)));
		}
	}

	public static class GameObjectBlockEntity<T extends BlockEntity> extends GameObject<BlockEntityType<T>> {

		protected GameObjectBlockEntity(String name, Supplier<BlockEntityType<T>> value) {
			super(name, value);
		}
	}
}
