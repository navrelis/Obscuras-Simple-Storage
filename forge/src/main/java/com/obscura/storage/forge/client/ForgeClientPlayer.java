package com.obscura.storage.forge.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;

/** Its own class, so that a dedicated server never loads client code. */
public class ForgeClientPlayer {
	public static Player get() {
		return Minecraft.getInstance().player;
	}
}
