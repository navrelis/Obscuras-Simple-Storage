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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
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
import com.obscura.storage.fluid.XpMath;
import com.obscura.storage.fluid.XpTransfer;
import com.obscura.storage.util.DataSlots;

/**
 * Enchanting mode: vanilla's {@link EnchantmentMenu}, but the bookshelves are those in the terminal's bookshelf slot
 * (each counts 1, at most 15), not the blocks around it. The shelves stay in the terminal.
 */
public class EnchantingArea extends WorkArea {
	/** The network's XP, in points: paid first when an offer is taken. */
	public interface XpSource {
		long points();

		/** Takes up to {@code points} points ({@code simulate}: only counts); returns the points taken. */
		long take(long points, boolean simulate);
	}

	public static final int MAX_SHELVES = 15;
	private final Table menu;
	private final Slot shelves;

	public EnchantingArea(Inventory pinv, ContainerLevelAccess access, Container shelfInv) {
		super(WorkshopMode.ENCHANTING, new Table(pinv, access, shelfInv), -1, 15, 143, 35, 143);
		menu = (Table) vanilla;
		shelves = new Slot(shelfInv, 0, 15, 113, Slot.Section.CONTAINER) {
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

	public void setXpSource(XpSource source) {
		menu.xp = source;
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

	/** Server: the shelves are shared, another player at this terminal may have changed them. */
	public void refreshShelves() {
		if (shelfCount(shelves.container) != menu.counted)menu.slotsChanged(menu.getSlot(0).container);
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
		XpSource xp;
		/** The shelf count the offers are from. */
		int counted;

		Table(Inventory pinv, ContainerLevelAccess access, Container shelfInv) {
			super(0, pinv, access);
			this.access = access;
			this.shelfInv = shelfInv;
		}

		/**
		 * Server: taking an offer pays with the network's XP first and the player's own for the rest, see
		 * {@link XpMath#enchantUsable}. Vanilla does the enchanting and the lapis; the player's XP is set to what it
		 * should be afterwards. Without network XP (or in creative) it is vanilla.
		 */
		@Override
		public boolean clickMenuButton(Player player, int id) {
			if (xp == null || id < 0 || id >= 3 || costs[id] <= 0 || player.getAbilities().instabuild || !(player instanceof ServerPlayer sp))return super.clickMenuButton(player, id);
			int cost = costs[id];
			long own = XpTransfer.playerPoints(sp);
			long net = xp.points();
			if (net <= 0)return super.clickMenuButton(player, id);
			if (!XpMath.enchantUsable(sp.experienceLevel, own, net, cost, id))return false;
			long pay = XpMath.enchantPoints(cost, id);
			long fromNet = xp.take(XpMath.networkShare(pay, net), true);
			long fromPlayer = pay - fromNet;
			if (fromPlayer > own)return false;
			// Vanilla needs the level; give it for the call and set the real result afterwards
			if (sp.experienceLevel < cost)XpTransfer.setPlayerPoints(sp, Math.max(own, XpMath.pointsForLevel(cost)));
			if (!super.clickMenuButton(player, id)) {
				XpTransfer.setPlayerPoints(sp, own);
				return false;
			}
			xp.take(fromNet, false);
			XpTransfer.setPlayerPoints(sp, own - fromPlayer);
			return true;
		}

		@Override
		public void slotsChanged(Container c) {
			if (shelfInv == null || c != getSlot(0).container)return;// called by the super constructor before the fields are set
			counted = shelfCount(shelfInv);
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
				IdMap<Holder<Enchantment>> ids = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).asHolderIdMap();
				random.setSeed(getEnchantmentSeed());
				for (int j = 0; j < 3; j++) {
					costs[j] = EnchantmentHelper.getEnchantmentCost(random, j, counted, st);
					enchantClue[j] = -1;
					levelClue[j] = -1;
					if (costs[j] < j + 1)costs[j] = 0;
				}
				for (int j = 0; j < 3; j++) {
					if (costs[j] > 0) {
						List<EnchantmentInstance> list = enchantments(level.registryAccess(), st, j, costs[j]);
						if (!list.isEmpty()) {
							EnchantmentInstance e = list.get(random.nextInt(list.size()));
							enchantClue[j] = ids.getId(e.enchantment());
							levelClue[j] = e.level();
						}
					}
				}
			});
		}

		/** Vanilla's getEnchantmentList (private there), with this random. */
		private List<EnchantmentInstance> enchantments(RegistryAccess ra, ItemStack st, int i, int cost) {
			random.setSeed(getEnchantmentSeed() + i);
			Optional<HolderSet.Named<Enchantment>> tag = ra.lookupOrThrow(Registries.ENCHANTMENT).get(EnchantmentTags.IN_ENCHANTING_TABLE);
			if (tag.isEmpty())return List.of();
			List<EnchantmentInstance> list = EnchantmentHelper.selectEnchantment(random, st, cost, tag.get().stream());
			if (st.is(Items.BOOK) && list.size() > 1)list.remove(random.nextInt(list.size()));
			return list;
		}
	}
}
