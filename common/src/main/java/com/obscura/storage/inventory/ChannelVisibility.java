package com.obscura.storage.inventory;

import java.util.UUID;
import java.util.function.BiPredicate;

/** Who may see and use an Inventory Link channel. */
public enum ChannelVisibility {
	/** Only the owner. */
	PRIVATE,
	/** The owner and the members of the owner's Open Parties and Claims party; like {@link #PRIVATE} without OPAC. */
	PARTY,
	/** Everyone. */
	PUBLIC,
	;
	public static final ChannelVisibility[] VALUES = values();

	/** The saved / synced id, unknown ids read as {@link #PRIVATE}. */
	public static ChannelVisibility byId(int id) {
		return id >= 0 && id < VALUES.length ? VALUES[id] : PRIVATE;
	}

	/**
	 * Whether {@code player} may see and use a channel of {@code owner}.
	 *
	 * @param sameParty whether two players are in one party (always false without OPAC)
	 */
	public boolean allows(UUID owner, UUID player, BiPredicate<UUID, UUID> sameParty) {
		return switch (this) {
		case PUBLIC -> true;
		case PARTY -> owner.equals(player) || sameParty.test(owner, player);
		case PRIVATE -> owner.equals(player);
		};
	}

	/** The state after this one in the link GUI's button, {@link #PARTY} skipped when no party mod is there. */
	public ChannelVisibility next(boolean partyAvailable, boolean back) {
		ChannelVisibility n = VALUES[(ordinal() + VALUES.length + (back ? -1 : 1)) % VALUES.length];
		return n == PARTY && !partyAvailable ? n.next(false, back) : n;
	}
}
