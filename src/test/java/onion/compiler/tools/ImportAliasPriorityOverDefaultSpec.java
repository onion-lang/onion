package onion.compiler.tools;

import org.junit.Test;

/**
 * #2025: an explicit `import ... as <alias>` must shadow a same-named class
 * that one of Onion's own default on-demand imports (java.lang.*, java.util.*,
 * javax.swing.*, ...) would otherwise resolve the alias to. `JList` collides
 * with the real `javax.swing.JList`, which is why the reported repro used
 * that exact alias; the root cause is resolution order, not anything specific
 * to `java.util.List`.
 */
public class ImportAliasPriorityOverDefaultSpec extends ShellTest {
    // An explicit import alias colliding with a default on-demand import

    // still resolves to the aliased class, not the default-imported one
    @Test public void test1StillResolvesToTheAliasedClassNotTheDefaultImportedOne() {
        var result = run("""

             import {
               java.util.ArrayList
               java.util.List as JList;
             }
             class UseAliasedList {
             public:
               static def main(args: String[]): Int {
                 val l: ArrayList[String] = new ArrayList[String]()
                 l.add("x")
                 val l2: JList[String] = l
                 return l2.size()
               }
             }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(1, result);
    }

    // keeps working with no alias (control)
    @Test public void test2KeepsWorkingWithNoAliasControl() {
        var result = run("""

             import {
               java.util.ArrayList
               java.util.List;
             }
             class UseUnaliasedList {
             public:
               static def main(args: String[]): Int {
                 val l: ArrayList[String] = new ArrayList[String]()
                 l.add("x")
                 val l2: List[String] = l
                 return l2.size()
               }
             }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(1, result);
    }
}
