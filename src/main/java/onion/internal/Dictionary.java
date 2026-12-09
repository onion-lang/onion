package onion.internal;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a parameter as a type-class dictionary, so Onion treats the method as constrained.
 *
 * <p>Onion compiles {@code def total[T: Numeric](xs: List[T]): T} to a method with a trailing
 * {@code Numeric<T>} parameter carrying this mark. When Onion reads a class file, only this
 * mark makes a parameter a dictionary: the caller writes {@code total(xs)} and the compiler
 * fills the instance in. A parameter of the same shape without the mark stays an ordinary
 * argument the caller must pass.
 *
 * <p>A Java method opts in the same way:
 *
 * <pre>
 * public static &lt;T&gt; T total(List&lt;T&gt; xs, @Dictionary Numeric&lt;T&gt; num) { ... }
 * </pre>
 *
 * <p>The marked parameters must come last, one per constraint, each of type
 * {@code Trait<T>} for a type parameter {@code T} of the method. Class retention keeps the mark
 * in the class file without making it visible to reflection. An internal API, for the
 * standard library (RFC #2760).
 */
@Documented
@Retention(RetentionPolicy.CLASS)
@Target(ElementType.PARAMETER)
public @interface Dictionary {
}
