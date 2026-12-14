package com.obscura.storage.gametest;

import net.minecraft.world.level.storage.loot.providers.number.floats.ContextFloatProviders;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;
import net.minecraft.world.item.component.CookingFuel;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.event.ModifyDefaultComponentsEvent;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

import org.objectweb.asm.Type;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Rotation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

import com.obscura.storage.StorageMod;

/** Registers every {@link GameTest} method of the mod as a test function and a test instance. */
@EventBusSubscriber(modid = StorageMod.modid)
public final class GameTestRegistration {
	private GameTestRegistration() {}

	/** A fuel another mod adds, for the hopper's fuel filter. */
	@SubscribeEvent
	public static void fuelDirt(ModifyDefaultComponentsEvent event) {
		event.modify(Items.DIRT, (components, context, item) -> components.set(DataComponents.COOKING_FUEL,
				new CookingFuel(ContextIntProviders.COOKING_TIME_COAL, ContextFloatProviders.COOKING_DEFAULT_SPEED_MULTIPLIER)));
	}

	@SubscribeEvent
	public static void registerFunctions(RegisterEvent event) {
		event.register(Registries.TEST_FUNCTION, registry -> {
			for (Method method : testMethods()) {
				registry.register(id(method), function(method));
			}
		});
	}

	@SubscribeEvent
	public static void registerTests(RegisterGameTestsEvent event) {
		Map<String, Holder<TestEnvironmentDefinition<?>>> environments = new HashMap<>();
		for (Method method : testMethods()) {
			GameTest test = method.getAnnotation(GameTest.class);
			Holder<TestEnvironmentDefinition<?>> environment = environments.computeIfAbsent(test.batch(),
					batch -> event.registerEnvironment(StorageMod.id(batch.isEmpty() ? "default" : batch)));
			event.registerTest(id(method), new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, id(method)),
					new TestData<>(environment, StorageMod.id(test.template()), test.timeoutTicks(), 0, true, Rotation.NONE)));
		}
	}

	private static List<Method> testMethods() {
		Type annotation = Type.getType(GameTest.class);
		List<Method> methods = new ArrayList<>();
		ModList.get().getModFileById(StorageMod.modid).getFile().getScanResult().getAnnotations().stream()
				.filter(data -> annotation.equals(data.annotationType()))
				.map(data -> data.clazz().getClassName())
				.distinct().sorted()
				.forEach(name -> {
					try {
						for (Method method : Class.forName(name).getDeclaredMethods()) {
							if (method.isAnnotationPresent(GameTest.class)) {
								methods.add(method);
							}
						}
					} catch (ClassNotFoundException e) {
						throw new IllegalStateException(e);
					}
				});
		return methods;
	}

	private static Identifier id(Method method) {
		return StorageMod.id((method.getDeclaringClass().getSimpleName() + "." + method.getName()).toLowerCase(Locale.ROOT));
	}

	private static Consumer<GameTestHelper> function(Method method) {
		return helper -> {
			try {
				Object instance = Modifier.isStatic(method.getModifiers()) ? null : method.getDeclaringClass().getConstructor().newInstance();
				method.invoke(instance, helper);
			} catch (InvocationTargetException e) {
				// the test framework tells an assertion from an error by the exception it catches
				if (e.getCause() instanceof RuntimeException cause) {
					throw cause;
				}
				if (e.getCause() instanceof Error cause) {
					throw cause;
				}
				throw new IllegalStateException(e.getCause());
			} catch (ReflectiveOperationException e) {
				throw new IllegalStateException(e);
			}
		};
	}
}
