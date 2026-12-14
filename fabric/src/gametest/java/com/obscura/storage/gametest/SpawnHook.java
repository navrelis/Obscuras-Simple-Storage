package com.obscura.storage.gametest;

import java.util.function.Predicate;

import net.minecraft.world.entity.Entity;

/** What the tests do with an entity before a world adds it, see ServerLevelMixin. */
public final class SpawnHook {
	private SpawnHook() {}

	/** True refuses the entity, an exception makes adding it fail. Null (the default) does nothing. */
	public static Predicate<Entity> beforeAdd;
}
