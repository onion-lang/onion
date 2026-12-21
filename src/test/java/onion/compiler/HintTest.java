package onion.compiler;

import java.util.Locale;
import java.util.ResourceBundle;

/** Pin the English base bundle even on machines with a Japanese default locale. */
public abstract class HintTest extends CompilerTest {
    private static final ResourceBundle.Control CONTROL =
        ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_PROPERTIES);
    protected static final ResourceBundle EN = ResourceBundle.getBundle("errorMessage", Locale.ROOT, CONTROL);
    protected static final ResourceBundle JA = ResourceBundle.getBundle("errorMessage", Locale.JAPANESE, CONTROL);
}
