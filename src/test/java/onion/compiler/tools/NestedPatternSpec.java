package onion.compiler.tools;

import org.junit.Test;

public class NestedPatternSpec extends ShellTest {
    // Nested pattern matching

    // matches nested destructuring pattern
    @Test public void test1MatchesNestedDestructuringPattern() {
        var result = run("""

            sealed interface Tree {}
            record Leaf(value: Int) conforms Tree;
            record Node(left: Tree, right: Tree) conforms Tree;
            class Test {
            public:
              static def main(args: String[]): String {
                val t: Tree = new Node(new Leaf(1), new Leaf(2));
                return select t {
                  case Node(Leaf(x), Leaf(y)): "" + x + "," + y
                  case _: "other"
                };
              }
            }
            """, "None");
        assertSuccess("1,2", result);
    }

    // matches nested pattern with wildcard
    @Test public void test2MatchesNestedPatternWithWildcard() {
        var result = run("""

            sealed interface Tree {}
            record Leaf(value: Int) conforms Tree;
            record Node(left: Tree, right: Tree) conforms Tree;
            class Test {
            public:
              static def main(args: String[]): String {
                val t: Tree = new Node(new Leaf(5), new Node(new Leaf(3), new Leaf(4)));
                return select t {
                  case Node(Leaf(x), _): "left leaf: " + x
                  case _: "other"
                };
              }
            }
            """, "None");
        assertSuccess("left leaf: 5", result);
    }

    // falls through when nested pattern does not match
    @Test public void test3FallsThroughWhenNestedPatternDoesNotMatch() {
        var result = run("""

            sealed interface Tree {}
            record Leaf(value: Int) conforms Tree;
            record Node(left: Tree, right: Tree) conforms Tree;
            class Test {
            public:
              static def main(args: String[]): String {
                val t: Tree = new Node(new Node(new Leaf(1), new Leaf(2)), new Leaf(3));
                return select t {
                  case Node(Leaf(x), _): "left is leaf: " + x
                  case Node(_, Leaf(y)): "right is leaf: " + y
                  case _: "other"
                };
              }
            }
            """, "None");
        assertSuccess("right is leaf: 3", result);
    }

    // works with simple binding alongside nested pattern
    @Test public void test4WorksWithSimpleBindingAlongsideNestedPattern() {
        var result = run("""

            record Pair(first: Int, second: Int);
            record Box(value: Pair);
            class Test {
            public:
              static def main(args: String[]): String {
                val b = new Box(new Pair(10, 20));
                return select b {
                  case Box(Pair(a, b)): "" + a + "+" + b
                  else: "none"
                };
              }
            }
            """, "None");
        assertSuccess("10+20", result);
    }

    // matches 3-level nested destructuring pattern
    @Test public void test5Matches3LevelNestedDestructuringPattern() {
        var result = run("""

            record Inner(value: Int);
            record Middle(inner: Inner);
            record Outer(middle: Middle);
            class Test {
            public:
              static def main(args: String[]): String {
                val o = new Outer(new Middle(new Inner(42)));
                return select o {
                  case Outer(Middle(Inner(v))): "value=" + v
                  else: "none"
                };
              }
            }
            """, "None");
        assertSuccess("value=42", result);
    }

    // matches 4-level nested destructuring pattern
    @Test public void test6Matches4LevelNestedDestructuringPattern() {
        var result = run("""

            record Level4(value: Int);
            record Level3(l4: Level4);
            record Level2(l3: Level3);
            record Level1(l2: Level2);
            class Test {
            public:
              static def main(args: String[]): String {
                val obj = new Level1(new Level2(new Level3(new Level4(99))));
                return select obj {
                  case Level1(Level2(Level3(Level4(v)))): "deep=" + v
                  else: "none"
                };
              }
            }
            """, "None");
        assertSuccess("deep=99", result);
    }

    // matches deep nested pattern with multiple bindings
    @Test public void test7MatchesDeepNestedPatternWithMultipleBindings() {
        var result = run("""

            record Point(x: Int, y: Int);
            record Segment(start: Point, end: Point);
            record Path(seg: Segment);
            class Test {
            public:
              static def main(args: String[]): String {
                val p = new Path(new Segment(new Point(1, 2), new Point(3, 4)));
                return select p {
                  case Path(Segment(Point(x1, y1), Point(x2, y2))):
                    "(" + x1 + "," + y1 + ")->(" + x2 + "," + y2 + ")"
                  else: "none"
                };
              }
            }
            """, "None");
        assertSuccess("(1,2)->(3,4)", result);
    }

    // matches deep nested pattern with wildcards at different levels
    @Test public void test8MatchesDeepNestedPatternWithWildcardsAtDifferentLevels() {
        var result = run("""

            record Inner(a: Int, b: Int);
            record Middle(inner: Inner);
            record Outer(middle: Middle);
            class Test {
            public:
              static def main(args: String[]): String {
                val o = new Outer(new Middle(new Inner(10, 20)));
                return select o {
                  case Outer(Middle(Inner(x, _))): "x=" + x
                  else: "none"
                };
              }
            }
            """, "None");
        assertSuccess("x=10", result);
    }

    // falls through when deep nested pattern does not match
    @Test public void test9FallsThroughWhenDeepNestedPatternDoesNotMatch() {
        var result = run("""

            sealed interface Data {}
            record Value(n: Int) conforms Data;
            record Pair(a: Data, b: Data) conforms Data;
            record Container(data: Data);
            class Test {
            public:
              static def main(args: String[]): String {
                val c = new Container(new Pair(new Value(1), new Pair(new Value(2), new Value(3))));
                return select c {
                  case Container(Pair(Value(x), Value(y))): "two values: " + x + "," + y
                  case Container(Pair(Value(x), _)): "left value: " + x
                  else: "complex"
                };
              }
            }
            """, "None");
        assertSuccess("left value: 1", result);
    }
}
