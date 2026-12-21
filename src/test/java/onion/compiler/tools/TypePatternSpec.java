package onion.compiler.tools;

import org.junit.Test;

public class TypePatternSpec extends ShellTest {
    // Type pattern matching

    // matches sealed interface subtypes with type patterns
    @Test public void test1MatchesSealedInterfaceSubtypesWithTypePatterns() {
        var result = run("""

            sealed interface Result {}
            record Success(value: String) conforms Result;
            record Error(message: String) conforms Result;
            class Test {
            public:
              static def main(args: String[]): String {
                val ok: Result = new Success("Hello");
                return select ok {
                  case s is Success: s.value()
                  case e is Error: e.message()
                  else: "unknown"
                };
              }
            }
            """, "None");
        assertSuccess("Hello", result);
    }

    // handles multiple type patterns
    @Test public void test2HandlesMultipleTypePatterns() {
        var result = run("""

            sealed interface Tree {}
            record Leaf(value: Int) conforms Tree;
            record Node(left: Tree, right: Tree) conforms Tree;
            class Test {
            public:
              static def sum(t: Tree): Int {
                return select t {
                  case leaf is Leaf: leaf.value()
                  case node is Node: sum(node.left()) + sum(node.right())
                  else: 0
                };
              }
              static def main(args: String[]): String {
                val tree = new Node(new Leaf(1), new Node(new Leaf(2), new Leaf(3)));
                return "" + sum(tree);
              }
            }
            """, "None");
        assertSuccess("6", result);
    }

    // falls through to else branch when no type matches
    @Test public void test3FallsThroughToElseBranchWhenNoTypeMatches() {
        var result = run("""

            sealed interface Shape {}
            record Circle(radius: Int) conforms Shape;
            record Square(side: Int) conforms Shape;
            record Triangle(base: Int, height: Int) conforms Shape;
            class Test {
            public:
              static def main(args: String[]): String {
                val s: Shape = new Triangle(3, 4);
                return select s {
                  case c is Circle: "circle"
                  case sq is Square: "square"
                  else: "other"
                };
              }
            }
            """, "None");
        assertSuccess("other", result);
    }

    // compiles exhaustive pattern match without else
    @Test public void test4CompilesExhaustivePatternMatchWithoutElse() {
        var result = run("""

            sealed interface Option {}
            record Some(value: String) conforms Option;
            record None() conforms Option;
            class Test {
            public:
              static def main(args: String[]): String {
                val opt: Option = new Some("Hello");
                return select opt {
                  case s is Some: s.value()
                  case n is None: "none"
                };
              }
            }
            """, "None");
        assertSuccess("Hello", result);
    }

    // reports error for non-exhaustive pattern match on sealed type
    @Test public void test5ReportsErrorForNonExhaustivePatternMatchOnSealedType() {
        var result = run("""

            sealed interface Status {}
            record Active() conforms Status;
            record Inactive() conforms Status;
            record Pending() conforms Status;
            class Test {
            public:
              static def main(args: String[]): String {
                val s: Status = new Active();
                return select s {
                  case a is Active: "active"
                  case i is Inactive: "inactive"
                };
              }
            }
            """, "None");
        org.junit.Assert.assertFalse(result.succeeded());
    }

    // reports error when all patterns have guards (not exhaustive)
    @Test public void test6ReportsErrorWhenAllPatternsHaveGuardsNotExhaustive() {
        var result = run("""

            sealed interface Status {}
            record Active() conforms Status;
            record Inactive() conforms Status;
            class Test {
            public:
              static def main(args: String[]): String {
                val s: Status = new Active();
                return select s {
                  case a is Active when true: "active"
                  case i is Inactive when true: "inactive"
                };
              }
            }
            """, "None");
        // Guarded patterns don't count toward exhaustiveness
        org.junit.Assert.assertFalse(result.succeeded());
    }

    // accepts exhaustive match with mixed guarded and unguarded patterns
    @Test public void test7AcceptsExhaustiveMatchWithMixedGuardedAndUnguardedPatterns() {
        var result = run("""

            sealed interface Option {}
            record Some(value: Int) conforms Option;
            record None() conforms Option;
            class Test {
            public:
              static def main(args: String[]): String {
                val o: Option = new Some(42);
                return select o {
                  case s is Some when s.value() > 0: "positive"
                  case s is Some: "non-positive"
                  case n is None: "none"
                };
              }
            }
            """, "None");
        assertSuccess("positive", result);
    }

    // excludes guarded destructuring patterns from exhaustiveness
    @Test public void test8ExcludesGuardedDestructuringPatternsFromExhaustiveness() {
        var result = run("""

            sealed interface Tree {}
            record Leaf(value: Int) conforms Tree;
            record Node(left: Tree, right: Tree) conforms Tree;
            class Test {
            public:
              static def main(args: String[]): String {
                val t: Tree = new Leaf(1);
                return select t {
                  case Leaf(v) when v > 0: "positive leaf"
                  case Node(_, _): "node"
                };
              }
            }
            """, "None");
        // Leaf without guard is missing, Node is covered
        org.junit.Assert.assertFalse(result.succeeded());
    }
}
