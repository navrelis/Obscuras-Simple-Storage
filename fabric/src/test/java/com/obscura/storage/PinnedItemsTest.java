package com.obscura.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.obscura.storage.client.PinnedItems;

class PinnedItemsTest {
	@Test
	void pinnedGoFirstKeepingBothOrders() {
		List<String> list = new ArrayList<>(List.of("a", "b", "c", "d", "e"));
		Set<String> pins = Set.of("d", "b");
		PinnedItems.pinFirst(list, pins::contains);
		assertEquals(List.of("b", "d", "a", "c", "e"), list);
	}

	@Test
	void nothingPinnedChangesNothing() {
		List<String> list = new ArrayList<>(List.of("a", "b"));
		PinnedItems.pinFirst(list, s -> false);
		assertEquals(List.of("a", "b"), list);
	}
}
