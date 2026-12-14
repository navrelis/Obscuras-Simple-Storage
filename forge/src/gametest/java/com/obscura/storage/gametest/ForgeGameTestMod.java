package com.obscura.storage.gametest;

import net.minecraft.world.item.Items;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.furnace.FurnaceFuelBurnTimeEvent;
import net.minecraftforge.fml.common.Mod;

/** The GameTests are a mod of their own: every source set's folder is one in the Forge dev runtime. Never packaged. */
@Mod("simple_storage_remastered_gametest")
public class ForgeGameTestMod {
	public ForgeGameTestMod() {
		// NeoForge's test-only furnace_fuels data map: dirt is a fuel no hard-coded list knows
		MinecraftForge.EVENT_BUS.addListener((FurnaceFuelBurnTimeEvent e) -> {
			if (e.getItemStack().is(Items.DIRT))e.setBurnTime(100);
		});
	}
}
