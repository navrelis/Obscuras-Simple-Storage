package com.obscura.storage.inventory;

import java.util.Comparator;
import java.util.function.Function;

import net.minecraft.tags.ItemTags;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.TridentItem;

public class StoredItemStack {
	private ItemStack stack;
	private long count;
	private int hash;
	private boolean hashZero;
	private String displayName;
	// Sort/search keys, computed on first use. The comparators run O(n log n) times per sort and
	// used to rebuild these strings on every single comparison.
	private String displayNameLower, modName, registryName;

	public StoredItemStack(ItemStack stack, long count) {
		this.stack = stack;
		this.count = count;
	}

	public StoredItemStack(ItemStack stack) {
		this.stack = stack.copy();
		this.stack.setCount(1);
		this.count = stack.getCount();
	}

	public StoredItemStack(ItemStack stack, long count, int hash) {
		this.stack = stack;
		this.count = count;
		this.hash = hash;
		if (hash == 0)hashZero = true;
	}

	public StoredItemStack(StoredItemStack st) {
		this.stack = st.stack;
		this.count = st.count;
		this.hash = st.hash;
		this.hashZero = st.hashZero;
		copySortKeysFrom(st);
	}

	/**
	 * Takes over the cached sort/search keys of {@code other}, which must hold the same item with
	 * the same components (the keys only depend on those, never on the count).
	 */
	public void copySortKeysFrom(StoredItemStack other) {
		if (displayName == null)displayName = other.displayName;
		if (displayNameLower == null)displayNameLower = other.displayNameLower;
		if (modName == null)modName = other.modName;
		if (registryName == null)registryName = other.registryName;
	}

	public ItemStack getStack() {
		return stack;
	}

	public long getQuantity() {
		return count;
	}

	public ItemStack getActualStack() {
		ItemStack s = stack.copy();
		s.setCount((int) count);
		return s;
	}

	public static class ComparatorAmount implements IStoredItemStackComparator {
		public boolean reversed;

		public ComparatorAmount(boolean reversed) {
			this.reversed = reversed;
		}

		@Override
		public int compare(StoredItemStack in1, StoredItemStack in2) {
			int c = in2.getQuantity() > in1.getQuantity() ? 1 : (in1.getQuantity() == in2.getQuantity() ? in1.getDisplayName().compareTo(in2.getDisplayName()) : -1);
			return this.reversed ? -c : c;
		}

		@Override
		public boolean isReversed() {
			return reversed;
		}

		@Override
		public int type() {
			return 0;
		}

		@Override
		public void setReversed(boolean rev) {
			reversed  = rev;
		}
	}

	public static class ComparatorName implements IStoredItemStackComparator {
		public boolean reversed;

		public ComparatorName(boolean reversed) {
			this.reversed = reversed;
		}

		@Override
		public int compare(StoredItemStack in1, StoredItemStack in2) {
			int c = in1.getDisplayName().compareTo(in2.getDisplayName());
			return this.reversed ? -c : c;
		}

		@Override
		public boolean isReversed() {
			return reversed;
		}

		@Override
		public int type() {
			return 1;
		}

		@Override
		public void setReversed(boolean rev) {
			reversed = rev;
		}
	}

	public static class ComparatorModName implements IStoredItemStackComparator {
		public boolean reversed;

		public ComparatorModName(boolean reversed) {
			this.reversed = reversed;
		}

		@Override
		public int compare(StoredItemStack in1, StoredItemStack in2) {
			String m1 = in1.getModName();
			String m2 = in2.getModName();
			int c1 = m1.compareTo(m2);
			int c2 = in1.getDisplayName().compareTo(in2.getDisplayName());
			int c = c1 == 0 ? c2 : c1;
			return this.reversed ? -c : c;
		}

		@Override
		public boolean isReversed() {
			return reversed;
		}

		@Override
		public void setReversed(boolean rev) {
			reversed = rev;
		}

		@Override
		public int type() {
			return 2;
		}
	}

	public static class ComparatorRarity implements IStoredItemStackComparator {
		public boolean reversed;

		public ComparatorRarity(boolean reversed) {
			this.reversed = reversed;
		}

		@Override
		public int compare(StoredItemStack in1, StoredItemStack in2) {
			int c = Integer.compare(in2.getStack().getRarity().ordinal(), in1.getStack().getRarity().ordinal());
			if (c == 0)c = compareByName(in1, in2);
			return this.reversed ? -c : c;
		}

		@Override
		public boolean isReversed() {
			return reversed;
		}

		@Override
		public void setReversed(boolean rev) {
			reversed = rev;
		}

		@Override
		public int type() {
			return 3;
		}
	}

	public static class ComparatorRegistryId implements IStoredItemStackComparator {
		public boolean reversed;

		public ComparatorRegistryId(boolean reversed) {
			this.reversed = reversed;
		}

		@Override
		public int compare(StoredItemStack in1, StoredItemStack in2) {
			String id1 = in1.getRegistryName();
			String id2 = in2.getRegistryName();
			int c = id1.compareTo(id2);
			if (c == 0)c = compareByName(in1, in2);
			return this.reversed ? -c : c;
		}

		@Override
		public boolean isReversed() {
			return reversed;
		}

		@Override
		public void setReversed(boolean rev) {
			reversed = rev;
		}

		@Override
		public int type() {
			return 4;
		}
	}

	public static class ComparatorDurability implements IStoredItemStackComparator {
		public boolean reversed;

		public ComparatorDurability(boolean reversed) {
			this.reversed = reversed;
		}

		@Override
		public int compare(StoredItemStack in1, StoredItemStack in2) {
			boolean d1 = in1.getStack().isDamageableItem();
			boolean d2 = in2.getStack().isDamageableItem();
			int c;
			if (d1 != d2) {
				c = d1 ? -1 : 1;
			} else if (d1) {
				int max1 = in1.getStack().getMaxDamage();
				int max2 = in2.getStack().getMaxDamage();
				double left1 = max1 <= 0 ? 0.0D : (double) (max1 - in1.getStack().getDamageValue()) / (double) max1;
				double left2 = max2 <= 0 ? 0.0D : (double) (max2 - in2.getStack().getDamageValue()) / (double) max2;
				c = Double.compare(left2, left1);
				if (c == 0)c = Integer.compare(max2, max1);
			} else {
				c = 0;
			}
			if (c == 0)c = compareByName(in1, in2);
			return this.reversed ? -c : c;
		}

		@Override
		public boolean isReversed() {
			return reversed;
		}

		@Override
		public void setReversed(boolean rev) {
			reversed = rev;
		}

		@Override
		public int type() {
			return 5;
		}
	}

	public static class ComparatorItemGroup implements IStoredItemStackComparator {
		public boolean reversed;

		public ComparatorItemGroup(boolean reversed) {
			this.reversed = reversed;
		}

		@Override
		public int compare(StoredItemStack in1, StoredItemStack in2) {
			int c = Integer.compare(getItemGroup(in1), getItemGroup(in2));
			if (c == 0)c = compareByName(in1, in2);
			return this.reversed ? -c : c;
		}

		@Override
		public boolean isReversed() {
			return reversed;
		}

		@Override
		public void setReversed(boolean rev) {
			reversed = rev;
		}

		@Override
		public int type() {
			return 6;
		}
	}

	private static int compareByName(StoredItemStack in1, StoredItemStack in2) {
		return in1.getDisplayName().compareTo(in2.getDisplayName());
	}

	private static int getItemGroup(StoredItemStack in) {
		Item item = in.getStack().getItem();
		if (item instanceof BlockItem)return 0;
		if (isArmor(item))return 1;
		var stack = in.getStack();
		if (stack.is(ItemTags.SWORDS) || stack.is(ItemTags.AXES) || stack.is(ItemTags.PICKAXES) || stack.is(ItemTags.SHOVELS) || stack.is(ItemTags.HOES)
				|| item instanceof BowItem || item instanceof CrossbowItem || item instanceof ShieldItem || item instanceof TridentItem)return 2;
		if (in.getStack().has(DataComponents.FOOD))return 3;
		if (item instanceof BucketItem)return 4;
		if (item instanceof SpawnEggItem)return 5;
		return 6;
	}

	/** Armour of players and animals: worn and with attributes, unlike elytra and saddles. */
	private static boolean isArmor(Item item) {
		if (!item.components().has(DataComponents.EQUIPPABLE))return false;
		var modifiers = item.components().get(DataComponents.ATTRIBUTE_MODIFIERS);
		return modifiers != null && !modifiers.modifiers().isEmpty();
	}

	public static interface IStoredItemStackComparator extends Comparator<StoredItemStack> {
		boolean isReversed();
		void setReversed(boolean rev);
		int type();
	}

	public static enum SortingTypes {
		AMOUNT(ComparatorAmount::new),
		NAME(ComparatorName::new),
		BY_MOD(ComparatorModName::new),
		RARITY(ComparatorRarity::new),
		REGISTRY_ID(ComparatorRegistryId::new),
		DURABILITY(ComparatorDurability::new),
		ITEM_GROUP(ComparatorItemGroup::new),
		;
		public static final SortingTypes[] VALUES = values();
		private final Function<Boolean, IStoredItemStackComparator> factory;
		private SortingTypes(Function<Boolean, IStoredItemStackComparator> factory) {
			this.factory = factory;
		}

		public IStoredItemStackComparator create(boolean rev) {
			return factory.apply(rev);
		}
	}

	@Override
	public int hashCode() {
		if(hash == 0 && !hashZero) {
			final int prime = 31;
			int result = 1;
			result = prime * result + ((stack == null) ? 0 : stack.getItem().hashCode());
			result = prime * result + ((stack == null) ? 0 : stack.getComponentsPatch().hashCode());
			hash = result;
			if (hash == 0)hashZero = true;
			return result;
		}
		return hash;
	}

	public String getDisplayName() {
		if (displayName == null) {
			displayName = stack.getHoverName().getString();
		}
		return displayName;
	}

	/** {@link #getDisplayName()} lower-cased with the default locale, as the search always did. */
	public String getDisplayNameLower() {
		if (displayNameLower == null) {
			displayNameLower = getDisplayName().toLowerCase();
		}
		return displayNameLower;
	}

	/** Namespace of the item's registry id. */
	public String getModName() {
		if (modName == null) {
			modName = BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace();
		}
		return modName;
	}

	/** Full registry id of the item, as a string. */
	public String getRegistryName() {
		if (registryName == null) {
			registryName = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
		}
		return registryName;
	}

	@Override
	public boolean equals(Object obj) {
		if (this == obj) return true;
		if (obj == null) return false;
		if (getClass() != obj.getClass()) return false;
		StoredItemStack other = (StoredItemStack) obj;
		//if (count != other.count) return false;
		if (stack == null) {
			if (other.stack != null) return false;
		} else if (!ItemStack.isSameItemSameComponents(stack, other.stack)) return false;
		return true;
	}

	public boolean equals(StoredItemStack other) {
		if (this == other) return true;
		if (other == null) return false;
		if (count != other.count) return false;
		if (stack == null) {
			if (other.stack != null) return false;
		} else if (!ItemStack.isSameItemSameComponents(stack, other.stack)) return false;
		return true;
	}

	public boolean equalItem(StoredItemStack other) {
		if (this == other) return true;
		if (other == null) return false;
		if (stack == null) {
			if (other.stack != null) return false;
		} else if (!ItemStack.isSameItemSameComponents(stack, other.stack)) return false;
		return true;
	}

	public void grow(long c) {
		count += c;
	}

	public void setCount(long count) {
		this.count = count;
	}

	public int getMaxStackSize() {
		return stack.getMaxStackSize();
	}

	public static StoredItemStack merge(StoredItemStack a, StoredItemStack b) {
		if (a == null)return b;
		if (b == null)return a;
		return new StoredItemStack(a.stack, a.count + b.count, a.hashCode());
	}

	public boolean equalDetails(StoredItemStack pc) {
		return pc.count == count;
	}
}
