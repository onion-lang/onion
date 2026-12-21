package onion.compiler.tools;

import org.junit.Test;

public class SelectPatternSpec extends ShellTest {
    // Select expression with type pattern

    // matches type pattern in block context
    @Test public void test1MatchesTypePatternInBlockContext() {
        var result = run("""

            sealed interface Animal {}
            record Dog(name: String) conforms Animal
            record Cat(name: String) conforms Animal

            class Test {
            public:
              static def main(args: String[]): String {
                val animal: Animal = new Dog("Rex");
                var result: String = "";
                select animal {
                  case d is Dog: result = "dog: " + d.name();
                  case c is Cat: result = "cat: " + c.name();
                }
                return result;
              }
            }
            """, "None");
        assertSuccess("dog: Rex", result);
    }

    // handles multiple type patterns in block context
    @Test public void test2HandlesMultipleTypePatternsInBlockContext() {
        var result = run("""

            sealed interface Shape {}
            record Circle(radius: Int) conforms Shape
            record Square(side: Int) conforms Shape
            record Triangle(base: Int, height: Int) conforms Shape

            class Test {
            public:
              static def main(args: String[]): Int {
                val shape: Shape = new Triangle(10, 5);
                var area: Int = 0;
                select shape {
                  case c is Circle: area = c.radius() * c.radius();
                  case s is Square: area = s.side() * s.side();
                  case t is Triangle: area = t.base() * t.height() / 2;
                }
                return area;
              }
            }
            """, "None");
        assertSuccess(25, result);
    }
    // Select expression with destructuring pattern

    // destructures record in block context
    @Test public void test3DestructuresRecordInBlockContext() {
        var result = run("""

            record Point(x: Int, y: Int)

            class Test {
            public:
              static def main(args: String[]): Int {
                val p: Point = new Point(3, 4);
                var sum: Int = 0;
                select p {
                  case Point(x, y): sum = x + y;
                }
                return sum;
              }
            }
            """, "None");
        assertSuccess(7, result);
    }

    // destructures sealed interface subtypes in block context
    @Test public void test4DestructuresSealedInterfaceSubtypesInBlockContext() {
        var result = run("""

            sealed interface Result {}
            record Success(value: Int) conforms Result
            record Error(message: String) conforms Result

            class Test {
            public:
              static def main(args: String[]): Int {
                val r: Result = new Success(42);
                var output: Int = 0;
                select r {
                  case Success(v): output = v;
                  case Error(m): output = -1;
                }
                return output;
              }
            }
            """, "None");
        assertSuccess(42, result);
    }
    // Select expression with guarded pattern

    // applies guard condition in block context with binding pattern
    @Test public void test5AppliesGuardConditionInBlockContextWithBindingPattern() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val n: Int = 15;
                var category: String = "";
                select n {
                  case x when x < 0: category = "negative";
                  case x when x < 10: category = "small";
                  case x when x < 100: category = "medium";
                  else: category = "large";
                }
                return category;
              }
            }
            """, "None");
        assertSuccess("medium", result);
    }

    // combines type pattern with guard in block context
    @Test public void test6CombinesTypePatternWithGuardInBlockContext() {
        var result = run("""

            sealed interface Box {}
            record IntBox(value: Int) conforms Box
            record StringBox(value: String) conforms Box

            class Test {
            public:
              static def main(args: String[]): String {
                val box: Box = new IntBox(50);
                var result: String = "";
                select box {
                  case b is IntBox when b.value() > 100: result = "large int";
                  case b is IntBox when b.value() > 10: result = "medium int";
                  case b is IntBox: result = "small int";
                  case s is StringBox: result = "string";
                }
                return result;
              }
            }
            """, "None");
        assertSuccess("medium int", result);
    }
    // Select expression with wildcard pattern

    // matches wildcard in block context
    @Test public void test7MatchesWildcardInBlockContext() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val x: Int = 99;
                var result: String = "";
                select x {
                  case 1: result = "one";
                  case 2: result = "two";
                  case _: result = "other";
                }
                return result;
              }
            }
            """, "None");
        assertSuccess("other", result);
    }
    // Select expression with mixed patterns

    // combines expression, type, and wildcard patterns
    @Test public void test8CombinesExpressionTypeAndWildcardPatterns() {
        var result = run("""

            sealed interface Value {}
            record IntVal(n: Int) conforms Value
            record StrVal(s: String) conforms Value

            class Test {
            public:
              static def main(args: String[]): String {
                val v: Value = new StrVal("hello");
                var result: String = "";
                select v {
                  case i is IntVal: result = "int: " + i.n();
                  case s is StrVal: result = "str: " + s.s();
                }
                return result;
              }
            }
            """, "None");
        assertSuccess("str: hello", result);
    }
}
