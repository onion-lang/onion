package onion.compiler.tools;

import org.junit.Test;

public class TypeAliasSpec extends ShellTest {
    // Type Aliases
    // simple type alias

    // works with String alias
    @Test public void test1WorksWithStringAlias() {
        var result = run("""

            type MyString = String;
            class Main {
            public:
              static def main(args: String[]): String {
                val s: MyString = "hello";
                return s.toUpperCase();
              }
            }
            """, "None");
        assertSuccess("HELLO", result);
    }

    // works with ArrayList alias
    @Test public void test2WorksWithArrayListAlias() {
        var result = run("""

            type StringList = ArrayList[String];
            class Main {
            public:
              static def main(args: String[]): String {
                val list: StringList = new ArrayList[String]();
                list.add("hello");
                return list.get(0);
              }
            }
            """, "None");
        assertSuccess("hello", result);
    }
    // generic type alias

    // works with generic alias with two type parameters
    @Test public void test3WorksWithGenericAliasWithTwoTypeParameters() {
        var result = run("""

            type Pair[A, B] = HashMap[A, B];
            class Main {
            public:
              static def main(args: String[]): String {
                val p: Pair[String, String] = new HashMap[String, String]();
                p.put("key", "value");
                return p.get("key");
              }
            }
            """, "None");
        assertSuccess("value", result);
    }

    // works with partially applied generic alias
    @Test public void test4WorksWithPartiallyAppliedGenericAlias() {
        var result = run("""

            type StringMap[V] = HashMap[String, V];
            class Main {
            public:
              static def main(args: String[]): String {
                val m: StringMap[JInteger] = new HashMap[String, JInteger]();
                m.put("one", 1);
                return m.get("one").toString();
              }
            }
            """, "None");
        assertSuccess("1", result);
    }
    // nullable type alias

    // works with nullable type alias
    @Test public void test5WorksWithNullableTypeAlias() {
        var result = run("""

            type MaybeString = String?;
            class Main {
            public:
              static def main(args: String[]): String {
                val s: MaybeString = null;
                if (s == null) {
                  return "true";
                }
                return "false";
              }
            }
            """, "None");
        assertSuccess("true", result);
    }
    // function type alias

    // works with function type alias
    @Test public void test6WorksWithFunctionTypeAlias() {
        var result = run("""

            type Predicate = String -> Boolean;
            class Main {
            public:
              static def main(args: String[]): String {
                val isEmpty: Predicate = (s: String) -> { s.length() == 0 };
                if (isEmpty("")) {
                  return "true";
                }
                return "false";
              }
            }
            """, "None");
        assertSuccess("true", result);
    }
    // type alias in method parameters and return types

    // works in method signature
    @Test public void test7WorksInMethodSignature() {
        var result = run("""

            type Handler = String -> String;
            class Main {
            public:
              static def apply(h: Handler, s: String): String {
                return h(s);
              }
              static def main(args: String[]): String {
                val upper: Handler = (s: String) -> { s.toUpperCase() };
                return Main::apply(upper, "hello");
              }
            }
            """, "None");
        assertSuccess("HELLO", result);
    }
}
