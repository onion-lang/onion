package onion.internal;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a trailing parameter of a Java method as a type-class dictionary: the compiler
 * fills it, as it does for the hidden parameter of an Onion `[T: C]` method (RFC #2760).
 * CLASS retention, so the class-file reader sees it and a reflective caller does not.
 */
@Retention(RetentionPolicy.CLASS)
@Target(ElementType.PARAMETER)
public @interface Dictionary {
}
