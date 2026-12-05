package com.obscura.storage.menu.workshop;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.IntSupplier;

import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.IdMap;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;

import com.obscura.storage.Content;
import com.obscura.storage.util.DataSlots;

/**
 * Enchanting mode: vanilla's {@link EnchantmentMenu}, but the bookshelves are those in the terminal's bookshelf slot
 * (each counts 1, at most 15), not the blocks around it. The shelves stay in the terminal.
 */
public class EnchantingArea extends WorkArea {
	public static final int MAX_SHELVES = 15;
	private final Table menu;
	private final Slot shelves;

	public EnchantingArea(Inventory pinv, ContainerLevelAccess access, Container shelfInv) {
		super(WorkshopMode.ENCHANTING, new Table(pinv, access, shelfInv), -1, 15, 143, 35, 143);
		menu = (Table) vanilla;
		shelves = new Slot(shelfInv, 0, 15, 113) {
			@Override
			public boolean mayPlace(ItemStack stack) {
				return isShelf(stack);
			}

			@Override
			public int getMaxStackSize() {
				return MAX_SHELVES;
			}

			@Override
			public void setChanged() {
				super.setChanged();
				menu.slotsChanged(menu.getSlot(0).container);
			}
		};
		slots.add(shelves);
	}

	public static boolean isShelf(ItemStack stack) {
		return stack.is(Items.BOOKSHELF) || stack.is(Content.compressedBookshelf.get().asItem());
	}

	public EnchantmentMenu getMenu() {
		return menu;
	}

	public Slot getShelfSlot() {
		return shelves;
	}

	/** The counted bookshelves: one per item in the slot, at most 15. */
	public static int shelfCount(Container shelfInv) {
		ItemStack st = shelfInv.getItem(0);
		return isShelf(st) ? Math.min(MAX_SHELVES, st.getCount()) : 0;
	}

	@Override
	public boolean returnsItems(Slot s) {
		return s != shelves && super.returnsItems(s);
	}

	@Override
	public void addDataSlots(Consumer<DataSlot> add) {
		for (int i = 0; i < 3; i++) {
			int j = i;
			add.accept(DataSlots.create(v -> menu.costs[j] = v, () -> menu.costs[j]));
			add.accept(DataSlots.create(v -> menu.enchantClue[j] = v, () -> menu.enchantClue[j]));
			add.accept(DataSlots.create(v -> menu.levelClue[j] = v, () -> menu.levelClue[j]));
		}
		add.accept(DataSlots.create(v -> menu.setData(3, v), menu::getEnchantmentSeed));
	}

	/** Like vanilla's shift-click: shelves to the shelf slot, lapis to the lapis slot, anything else to the item slot. */
	@Override
	public void fill(ItemStack stack) {
		Slot s = isShelf(stack) ? shelves : stack.is(Items.LAPIS_LAZULI) ? slots.get(1) : slots.get(0);
		ItemStack in = s.getItem();
		int max = s.getMaxStackSize(stack);
		if (in.isEmpty()) {
			s.setByPlayer(stack.split(Math.min(stack.getCount(), max)));
		} else if (ItemStack.isSameItemSameComponents(in, stack)) {
			int n = Math.min(stack.getCount(), max - in.getCount());
			if (n > 0) {
				in.grow(n);
				stack.shrink(n);
				s.setChanged();
			}
		}
	}

	/** Vanilla's menu with the offers computed from the shelf slot. Same algorithm and random as vanilla. */
	private static class Table extends EnchantmentMenu {
		private final ContainerLevelAccess access;
		private final Container shelfInv;
		private final RandomSource random = RandomSource.create();

		Table(Inventory pinv, ContainerLevelAccess access, Container shelfInv) {
			super(0, pinv, access);
			this.access = access;
			this.shelfInv = shelfInv;
		}

		@Override
		public void slotsChanged(Container c) {
			if (shelfInv == null || c != getSlot(0).container)return;// called by the super constructor before the fields are set
			ItemStack st = c.getItem(0);
			if (st.isEmpty() || !st.isEnchantable()) {
				for (int i = 0; i < 3; i++) {
					costs[i] = 0;
					enchantClue[i] = -1;
					levelClue[i] = -1;
				}
				return;
			}
			access.execute((level, pos) -> {
				IdMap<Holder<Enchantment>> ids = level.registryAccess().registryOrThrow(Registries.ENCHANTMENT).asHolderIdMap();
				int shelves = shelfCount(shelfInv);
				random.setSeed(getEnchantmentSeed());
				for (int j = 0; j < 3; j++) {
					costs[j] = EnchantmentHelper.getEnchantmentCost(random, j, shelves, st);
					enchantClue[j] = -1;
					levelClue[j] = -1;
					if (costs[j] < j + 1)costs[j] = 0;
				}
				for (int j = 0; j < 3; j++) {
					if (costs[j] > 0) {
						List<EnchantmentInstance> list = enchantments(level.registryAccess(), st, j, costs[j]);
						if (!list.isEmpty()) {
							EnchantmentInstance e = list.get(random.nextInt(list.size()));
							enchantClue[j] = ids.getId(e.enchantment);
							levelClue[j] = e.level;
						}
					}
				}
			});
		}

		/** Vanilla's getEnchantmentList (private there), with this random. */
		private List<EnchantmentInstance> enchantments(RegistryAccess ra, ItemStack st, int i, int cost) {
			random.setSeed(getEnchantmentSeed() + i);
			Optional<HolderSet.Named<Enchantment>> tag = ra.registryOrThrow(Registries.ENCHANTMENT).getTag(EnchantmentTags.IN_ENCHANTING_TABLE);
			if (tag.isEmpty())return List.of();
			List<EnchantmentInstance> list = EnchantmentHelper.selectEnchantment(random, st, cost, tag.get().stream());
			if (st.is(Items.BOOK) && list.size() > 1)list.remove(random.nextInt(list.size()));
			return list;
		}
	}
}
