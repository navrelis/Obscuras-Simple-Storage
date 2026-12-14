package com.obscura.storage.inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import java.util.function.BiPredicate;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import net.minecraft.SharedConstants;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.Bootstrap;

import com.obscura.storage.compat.opac.OpacCompat;
import com.obscura.storage.inventory.RemoteConnections.Channel;

/** Inventory Link channel visibility (private / party / public) and reading saves from before v7.0.0. */
@DisplayName("Inventory Link channel visibility")
public class ChannelVisibilityTest {
	private static final UUID OWNER = UUID.randomUUID(), MEMBER = UUID.randomUUID(), STRANGER = UUID.randomUUID();
	/** OWNER and MEMBER share an OPAC party. */
	private static final BiPredicate<UUID, UUID> PARTY = (a, b) -> (a.equals(OWNER) || a.equals(MEMBER)) && (b.equals(OWNER) || b.equals(MEMBER));
	/** Without OPAC nobody shares a party. */
	private static final BiPredicate<UUID, UUID> NO_OPAC = (a, b) -> false;

	@BeforeAll
	static void setup() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	@Test
	@DisplayName("Private: only the owner")
	void privateChannel() {
		assertTrue(ChannelVisibility.PRIVATE.allows(OWNER, OWNER, PARTY));
		assertFalse(ChannelVisibility.PRIVATE.allows(OWNER, MEMBER, PARTY), "party members do not see private channels");
		assertFalse(ChannelVisibility.PRIVATE.allows(OWNER, STRANGER, PARTY));
	}

	@Test
	@DisplayName("Party: the owner and the owner's party")
	void partyChannel() {
		assertTrue(ChannelVisibility.PARTY.allows(OWNER, OWNER, PARTY));
		assertTrue(ChannelVisibility.PARTY.allows(OWNER, MEMBER, PARTY));
		assertFalse(ChannelVisibility.PARTY.allows(OWNER, STRANGER, PARTY));
	}

	@Test
	@DisplayName("Public: everyone")
	void publicChannel() {
		for (UUID p : new UUID[] {OWNER, MEMBER, STRANGER})
			assertTrue(ChannelVisibility.PUBLIC.allows(OWNER, p, PARTY));
	}

	@Test
	@DisplayName("Without OPAC a party channel is private")
	void partyWithoutOpac() {
		assertTrue(ChannelVisibility.PARTY.allows(OWNER, OWNER, NO_OPAC));
		assertFalse(ChannelVisibility.PARTY.allows(OWNER, MEMBER, NO_OPAC));
		assertFalse(ChannelVisibility.PARTY.allows(OWNER, STRANGER, NO_OPAC));
		// The real check: OPAC is not loaded in the unit test run
		assertFalse(OpacCompat.isLoaded());
		Channel c = new Channel(OWNER, "Owner", ChannelVisibility.PARTY, "Base");
		assertTrue(c.canAccess(null, OWNER));
		assertFalse(c.canAccess(null, MEMBER));
	}

	@Test
	@DisplayName("The GUI button skips Party without OPAC, both directions")
	void cycle() {
		assertEquals(ChannelVisibility.PARTY, ChannelVisibility.PRIVATE.next(true, false));
		assertEquals(ChannelVisibility.PUBLIC, ChannelVisibility.PARTY.next(true, false));
		assertEquals(ChannelVisibility.PRIVATE, ChannelVisibility.PUBLIC.next(true, false));
		assertEquals(ChannelVisibility.PUBLIC, ChannelVisibility.PRIVATE.next(true, true));
		assertEquals(ChannelVisibility.PUBLIC, ChannelVisibility.PRIVATE.next(false, false));
		assertEquals(ChannelVisibility.PRIVATE, ChannelVisibility.PUBLIC.next(false, false));
		assertEquals(ChannelVisibility.PRIVATE, ChannelVisibility.PUBLIC.next(false, true));
		assertEquals(ChannelVisibility.PUBLIC, ChannelVisibility.PRIVATE.next(false, true));
	}

	@Test
	@DisplayName("Saves from before v7.0.0: the public flag becomes Public or Private")
	void oldSave() {
		CompoundTag pub = new CompoundTag();
		pub.putBoolean(RemoteConnections.PUBLIC_TAG, true);
		assertEquals(ChannelVisibility.PUBLIC, Channel.readVisibility(pub));
		CompoundTag priv = new CompoundTag();
		priv.putBoolean(RemoteConnections.PUBLIC_TAG, false);
		assertEquals(ChannelVisibility.PRIVATE, Channel.readVisibility(priv));
		assertEquals(ChannelVisibility.PRIVATE, Channel.readVisibility(new CompoundTag()), "no flag at all");
	}

	@Test
	@DisplayName("An unknown visibility reads as private, the saved visibility wins over the public flag")
	void unknownNeverOpens() {
		CompoundTag t = new CompoundTag();
		t.putBoolean(RemoteConnections.PUBLIC_TAG, true);
		t.putByte(RemoteConnections.VISIBILITY_TAG, (byte) 99);
		assertEquals(ChannelVisibility.PRIVATE, Channel.readVisibility(t));
		t.putByte(RemoteConnections.VISIBILITY_TAG, (byte) ChannelVisibility.PARTY.ordinal());
		assertEquals(ChannelVisibility.PARTY, Channel.readVisibility(t));
	}

	@Test
	@DisplayName("Saving keeps the visibility and writes the old public flag for older versions")
	void roundTrip() {
		for (ChannelVisibility v : ChannelVisibility.VALUES) {
			CompoundTag t = new CompoundTag();
			new Channel(OWNER, "Owner", v, "Base").save(t);
			assertEquals(v, Channel.readVisibility(t));
			assertEquals(v == ChannelVisibility.PUBLIC, t.getBoolean(RemoteConnections.PUBLIC_TAG), v + ": old flag");
		}
	}
}
