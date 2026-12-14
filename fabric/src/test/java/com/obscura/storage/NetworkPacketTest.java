package com.obscura.storage;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import io.netty.buffer.ByteBufUtil;
import io.netty.buffer.Unpooled;

import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import com.obscura.storage.network.DataPacket;
import com.obscura.storage.network.HighlightNetworkPacket;
import com.obscura.storage.network.LocateResultPacket;
import com.obscura.storage.network.ModPacket;
import com.obscura.storage.network.OpenTerminalPacket;
import com.obscura.storage.network.PickFromStoragePacket;
import com.obscura.storage.network.ToggleRestockPacket;

/** Every packet writes the bytes 6.3.0 wrote, and reads them back. */
@DisplayName("Network packets")
public class NetworkPacketTest {
	private static final BlockPos POS = new BlockPos(1, -2, 300);

	@BeforeAll
	static void bootstrap() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	private static byte[] bytes(Consumer<FriendlyByteBuf> writer) {
		FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
		writer.accept(buf);
		return ByteBufUtil.getBytes(buf);
	}

	/** @return the packet read back from its own bytes, which must be the old ones */
	private static <T extends ModPacket> T check(T packet, Function<FriendlyByteBuf, T> reader, Consumer<FriendlyByteBuf> old) {
		byte[] written = bytes(packet::write);
		assertArrayEquals(bytes(old), written);
		FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.wrappedBuffer(written));
		T read = reader.apply(buf);
		assertEquals(0, buf.readableBytes());
		return read;
	}

	@Test
	void data() {
		CompoundTag tag = new CompoundTag();
		tag.putInt("a", 7);
		DataPacket p = new DataPacket(tag);
		assertEquals(p, check(p, DataPacket::new, b -> b.writeNbt(tag)));
	}

	@Test
	void openTerminal() {
		check(new OpenTerminalPacket(), OpenTerminalPacket::new, b -> {});
	}

	@Test
	void toggleRestock() {
		check(new ToggleRestockPacket(), ToggleRestockPacket::new, b -> {});
	}

	@Test
	void pickFromStorage() {
		PickFromStoragePacket p = new PickFromStoragePacket(POS, 4, 0.25f, 0.5f, 1f);
		assertEquals(p, check(p, PickFromStoragePacket::new, b -> {
			b.writeBlockPos(POS);
			b.writeByte(4);
			b.writeFloat(0.25f);
			b.writeFloat(0.5f);
			b.writeFloat(1f);
		}));
		FriendlyByteBuf blockOnly = new FriendlyByteBuf(Unpooled.buffer());
		blockOnly.writeBlockPos(POS);
		assertEquals(new PickFromStoragePacket(POS, -1, 0, 0, 0), new PickFromStoragePacket(blockOnly));
	}

	@Test
	void highlightNetwork() {
		HighlightNetworkPacket at = new HighlightNetworkPacket(POS);
		assertEquals(at, check(at, HighlightNetworkPacket::new, b -> {
			b.writeBoolean(true);
			b.writeBlockPos(POS);
		}));
		HighlightNetworkPacket none = new HighlightNetworkPacket((BlockPos) null);
		assertEquals(none, check(none, HighlightNetworkPacket::new, b -> b.writeBoolean(false)));
	}

	@Test
	void locateResult() {
		LocateResultPacket p = new LocateResultPacket(new ItemStack(Items.STONE), List.of(POS), 2, 3, 4);
		LocateResultPacket read = check(p, LocateResultPacket::new, b -> {
			b.writeId(BuiltInRegistries.ITEM, Items.STONE);
			b.writeNbt((CompoundTag) null);
			b.writeVarInt(1);
			b.writeBlockPos(POS);
			b.writeVarInt(2);
			b.writeVarInt(3);
			b.writeVarInt(4);
		});
		assertEquals(p.positions(), read.positions());
		assertEquals(Items.STONE, read.item().getItem());
		assertEquals(List.of(2, 3, 4), List.of(read.inDimension(), read.otherDimensions(), read.unknown()));
	}
}
