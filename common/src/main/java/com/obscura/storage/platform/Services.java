package com.obscura.storage.platform;

import java.util.Optional;
import java.util.ServiceConfigurationError;
import java.util.ServiceLoader;
import java.util.function.Function;
import java.util.function.Supplier;

import com.obscura.storage.StorageMod;
import com.obscura.storage.platform.services.IPlatformHelper;

/** Finds the implementation the loader registered in {@code META-INF/services}. */
public class Services {

	public static <T> T load(Class<T> type) {
		return loadOptional(type).orElseThrow(() -> new IllegalStateException("No implementation of service " + type.getName()));
	}

	public static <T> Optional<T> loadOptional(Class<T> type) {
		return ServiceLoader.load(type, Services.class.getClassLoader()).findFirst();
	}

	/**
	 * The integration with the optional mod {@code modId}: {@code absent} without the mod, when its classes are not in
	 * this build, or when they don't fit the installed version. Never touches the integration's classes without the mod.
	 */
	public static <T> T loadIntegration(String modId, Class<T> type, T absent) {
		return loadIntegration(modId, type, absent, e -> {
			StorageMod.LOGGER.warn("Integration with {} failed to load", modId, e);
			return absent;
		});
	}

	/** As above, with {@code failed} for an installed mod whose integration cannot be loaded. */
	public static <T> T loadIntegration(String modId, Class<T> type, T absent, Function<Throwable, T> failed) {
		return pickIntegration(IPlatformHelper.INSTANCE.isModLoaded(modId), () -> loadOptional(type), absent, failed);
	}

	/** The choice behind {@link #loadIntegration}: {@code load} only runs with the mod installed. */
	public static <T> T pickIntegration(boolean installed, Supplier<Optional<T>> load, T absent, Function<Throwable, T> failed) {
		if (!installed)return absent;
		try {
			return load.get().orElse(absent);
		} catch (Exception | LinkageError | ServiceConfigurationError e) {
			return failed.apply(e);
		}
	}
}
