package com.obscura.storage.gametest;

import java.util.UUID;

import com.mojang.authlib.GameProfile;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import com.obscura.storage.Content;
import com.obscura.storage.StorageMod;
import com.obscura.storage.compat.opac.OpacCompat;
import com.obscura.storage.components.WorldPos;
import com.obscura.storage.item.BoundTerminal;

/**
 * Open Parties and Claims is optional: without it, binding a Wireless Terminal and remote use make no claim checks.
 * The denial inside a claim cannot be tested here: OPAC does not start on the GameTest server (it needs the server's
 * profile cache, which GameTestServer does not have); it is checked in game.
 */
@GameTestHolder(StorageMod.modid)
@PrefixGameTestTemplate(false)
public class OpacGameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY_STRUCTURE;
	private static final BlockPos TERMINAL = new BlockPos(2, 2, 2);

	private static ServerPlayer player(GameTestHelper h, UUID id, BlockPos near) {
		ServerPlayer p = FakePlayerFactory.get(h.getLevel(), new GameProfile(id, "opac-test"));
		p.moveTo(near.getX() + 0.5, near.getY(), near.getZ() - 1.5, 0, 0);
		p.setShiftKeyDown(true);
		p.getInventory().clearContent();
		return p;
	}

	/** Sneak right click with a fresh Wireless Terminal on the terminal block; the stack afterwards. */
	private static ItemStack bind(ServerPlayer p, BlockPos termAbs) {
		ItemStack stack = new ItemStack(Content.wirelessTerminal.get());
		p.setItemInHand(InteractionHand.MAIN_HAND, stack);
		InteractionResult r = stack.useOn(new UseOnContext(p, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(termAbs), Direction.UP, termAbs, false)));
		if (r == InteractionResult.PASS)throw new IllegalStateException("useOn passed: terminal block not hit");
		return p.getMainHandItem();
	}

	private static BoundTerminal.Status remoteUse(ServerPlayer p, ServerLevel level, BlockPos termAbs) {
		ItemStack stack = new ItemStack(Content.wirelessTerminal.get());
		stack.set(Content.boundPosComponent.get(), new WorldPos(level.dimension(), termAbs));
		p.setItemInHand(InteractionHand.MAIN_HAND, stack);
		return BoundTerminal.resolve(p, stack).status();
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void withoutOpacNoClaimChecks(GameTestHelper h) {
		GameTestUtil.terminalAbove(h, TERMINAL);
		ServerLevel level = h.getLevel();
		BlockPos termAbs = h.absolutePos(TERMINAL);
		h.assertFalse(OpacCompat.isLoaded(), "OPAC is not in the GameTest run");
		ServerPlayer stranger = player(h, UUID.randomUUID(), termAbs);
		h.assertTrue(BoundTerminal.isBoundTo(bind(stranger, termAbs), level, termAbs), "binding");
		h.assertValueEqual(remoteUse(stranger, level, termAbs), BoundTerminal.Status.OK, "remote use");
		h.assertTrue(OpacCompat.canInteract(stranger, level, termAbs, ItemStack.EMPTY), "canInteract");
		h.assertFalse(OpacCompat.sameParty(level.getServer(), stranger.getUUID(), UUID.randomUUID()), "sameParty");
		h.succeed();
	}
}
