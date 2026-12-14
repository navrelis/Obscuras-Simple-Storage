package com.obscura.storage.gametest;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Stands in for the annotation vanilla dropped in 1.21.5, registered by {@link GameTestRegistration}. */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface GameTest {
	String template();

	int timeoutTicks() default 100;

	/** Tests of one batch run together, different batches never side by side. */
	String batch() default "";
}
