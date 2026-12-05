package com.obscura.storage.menu;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Inventory;

import com.obscura.storage.Content;
import com.obscura.storage.block.entity.ExtractorBlockEntity;
import com.obscura.storage.util.DataSlots;
import com.obscura.storage.util.FilterAmount;

public class ExtractorMenu extends AbstractFilterBlockMenu<ExtractorBlockEntity> {
	/** Client message: the ordinal of the new amount. */
	public static final String MSG_AMOUNT = "amount";
	public FilterAmount amount = FilterAmount.STACK;

	public ExtractorMenu(int wid, Inventory pinv) {
		this(wid, pinv, null);
	}

	public ExtractorMenu(int wid, Inventory pinv, ExtractorBlockEntity te) {
		super(Content.extractorMenu.get(), wid, pinv, te, 62);
		addDataSlot(DataSlots.create(v -> amount = FilterAmount.byId(v, FilterAmount.STACK), () -> te != null ? te.getAmount().ordinal() : 0));
	}

	@Override
	protected void handle(CompoundTag tag) {
		int a = readOrdinal(tag, MSG_AMOUNT, FilterAmount.VALUES.length);
		if(a >= 0)te.setAmount(FilterAmount.VALUES[a]);
	}
}
