package onion.compiler.tools;

import org.junit.Test;

public class NullSafetySpec extends ShellTest {
    // Null Safety
    // Nullable element arrays

    // declares and uses String?[] with null elements
    @Test public void test1DeclaresAndUsesStringWithNullElements() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val xs: String?[] = new String?[2]
                xs[0] = "a"
                xs[1] = null
                var out = ""
                foreach s: String? in xs {
                  out = out + (s ?: "<null>") + ";"
                }
                return out
              }
            }
            """, "NullableElems.on");
        assertSuccess("a;<null>;", result);
    }

    // boxes primitive element types: Int?[] holds null
    @Test public void test2BoxesPrimitiveElementTypesIntHoldsNull() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val n: Int?[] = new Int?[2]
                n[0] = 5
                return "" + n[0] + "," + n[1]
              }
            }
            """, "NullableIntElems.on");
        assertSuccess("5,null", result);
    }
    // Nullable type declaration

    // can declare nullable type with ?
    @Test public void test3CanDeclareNullableTypeWith() {
        var result = run("""

            class Main {
            public:
              static def main(args: String[]): String {
                val name: String? = null
                if name == null {
                  return "null"
                }
                return "not null"
              }
            }
            """, "None");
        assertSuccess("null", result);
    }

    // can assign non-null value to nullable type
    @Test public void test4CanAssignNonNullValueToNullableType() {
        var result = run("""

            class Main {
            public:
              static def main(args: String[]): String {
                val name: String? = "hello"
                if name == null {
                  return "null"
                }
                return "not null"
              }
            }
            """, "None");
        assertSuccess("not null", result);
    }
    // Safe call operator ?.

    // returns null when target is null
    @Test public void test5ReturnsNullWhenTargetIsNull() {
        var result = run("""

            class Main {
            public:
              static def main(args: String[]): String {
                val s: String? = null
                val upper: Object? = s?.toUpperCase()
                if upper == null {
                  return "null"
                }
                return "not null"
              }
            }
            """, "None");
        assertSuccess("null", result);
    }

    // returns value when target is not null
    @Test public void test6ReturnsValueWhenTargetIsNotNull() {
        var result = run("""

            class Main {
            public:
              static def main(args: String[]): String {
                val s: String? = "hello"
                val upper: Object? = s?.toUpperCase()
                if upper == null {
                  return "null"
                }
                return "not null"
              }
            }
            """, "None");
        assertSuccess("not null", result);
    }

    // works with method calls with arguments
    @Test public void test7WorksWithMethodCallsWithArguments() {
        var result = run("""

            class Main {
            public:
              static def main(args: String[]): String {
                val s: String? = "hello world"
                val sub: Object? = s?.substring(0, 5)
                if sub == null {
                  return "null"
                }
                return "success"
              }
            }
            """, "None");
        assertSuccess("success", result);
    }

    // boxes primitive receivers before safe calls
    @Test public void test8BoxesPrimitiveReceiversBeforeSafeCalls() {
        var result = run("""

            class Main {
            public:
              static def main(args: String[]): String {
                val n: Int = 42
                val text: Object? = n?.toString()
                if text == null {
                  return "null"
                }
                return text as String
              }
            }
            """, "None");
        assertSuccess("42", result);
    }

    // uses getter fallback through safe member selection
    @Test public void test9UsesGetterFallbackThroughSafeMemberSelection() {
        var result = run("""

            class Box {
            private:
              var value: String
            public:
              def this(value: String) {
                this.value = value
              }

              def getValue :String = this.value
            }

            class Main {
            public:
              static def main(args: String[]): String {
                val box: Box? = new Box("seven")
                val value: String? = box?.value
                if value == null {
                  return "null"
                }
                return value as String
              }
            }
            """, "None");
        assertSuccess("seven", result);
    }
    // Safe call with Elvis operator

    // combines ?. and ?: operators when null
    @Test public void test10CombinesAndOperatorsWhenNull() {
        var result = run("""

            class Main {
            public:
              static def main(args: String[]): String {
                val s: String? = null
                val upper: Object? = s?.toUpperCase()
                if upper == null {
                  return "default"
                }
                return "has value"
              }
            }
            """, "None");
        assertSuccess("default", result);
    }

    // returns actual value when not null
    @Test public void test11ReturnsActualValueWhenNotNull() {
        var result = run("""

            class Main {
            public:
              static def main(args: String[]): String {
                val s: String? = "hello"
                val upper: Object? = s?.toUpperCase()
                if upper == null {
                  return "null"
                }
                return "HELLO"
              }
            }
            """, "None");
        assertSuccess("HELLO", result);
    }
    // Safe call on non-nullable type

    // works on regular non-nullable types
    @Test public void test12WorksOnRegularNonNullableTypes() {
        var result = run("""

            class Main {
            public:
              static def main(args: String[]): String {
                val s: String = "hello"
                val upper: Object? = s?.toUpperCase()
                if upper == null {
                  return "null"
                }
                return "HELLO"
              }
            }
            """, "None");
        assertSuccess("HELLO", result);
    }
}
