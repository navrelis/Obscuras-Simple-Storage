package com.obscura.storage.menu;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.player.Inventory;

import com.obscura.storage.Content;
import com.obscura.storage.block.entity.ExporterBlockEntity;
import com.obscura.storage.util.DataSlots;
import com.obscura.storage.util.FilterAmount;
import com.obscura.storage.util.FilterBlockLogic;

public class ExporterMenu extends AbstractFilterBlockMenu<ExporterBlockEntity> {
	/** Client message: the ordinal of the new amount. */
	public static final String MSG_AMOUNT = "amount";
	/** Client message: the new Keep N, clamped on the server. */
	public static final String MSG_KEEP = "keep";
	public FilterAmount amount = FilterAmount.STACK;
	public int keep = FilterBlockLogic.KEEP_DEFAULT;

	public ExporterMenu(int wid, Inventory pinv) {
		this(wid, pinv, null);
	}

	public ExporterMenu(int wid, Inventory pinv, ExporterBlockEntity te) {
		super(Content.exporterMenu.get(), wid, pinv, te, 62);
		addDataSlot(DataSlots.create(v -> amount = FilterAmount.byId(FilterAmount.EXPORTER, v, FilterAmount.STACK), () -> te != null ? te.getAmount().ordinal() : 0));
		// 1..9999 fits the 16 bits a data slot is sent with
		addDataSlot(DataSlots.create(v -> keep = v, () -> te != null ? te.getKeep() : FilterBlockLogic.KEEP_DEFAULT));
	}

	@Override
	protected void handle(CompoundTag tag) {
		int a = readOrdinal(tag, MSG_AMOUNT, FilterAmount.EXPORTER.length);
		if(a >= 0)te.setAmount(FilterAmount.EXPORTER[a]);
		if(tag.get(MSG_KEEP) instanceof NumericTag)te.setKeep(tag.getIntOr(MSG_KEEP, 0));
	}
}
