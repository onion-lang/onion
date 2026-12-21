package onion.compiler.tools;

import org.junit.Test;

/**
 * End-to-end regression coverage for sophisticated feature combinations that
 * isolated specs do not exercise together: recursive sealed records, type-class
 * dictionaries over collections, monadic do-notation, and enum state machines.
 */
public class IntegrationPatternsSpec extends ShellTest {

    // evaluates a recursive sealed-record expression tree
    @Test public void test1EvaluatesARecursiveSealedRecordExpressionTree() {
        var src = "sealed interface Expr\nrecord Num(v: Int) conforms Expr\nrecord Add(l: Expr, r: Expr) conforms Expr\nrecord Mul(l: Expr, r: Expr) conforms Expr\n" + "def eval(e: Expr): Int { return select e { case Num(v): v\n case Add(l, r): eval(l) + eval(r)\n case Mul(l, r): eval(l) * eval(r) } }\n" + "def main(args: String[]): Int { val e: Expr = new Add(new Num(3), new Mul(new Num(4), new Num(5)))\n return eval(e) }";
        assertSuccess(23, run(src, "None"));
    }

    // folds a collection through a type-class dictionary (Monoid)
    @Test public void test2FoldsACollectionThroughATypeClassDictionaryMonoid() {
        var src = "trait Monoid[T] { def empty(): T\n def combine(a: T, b: T): T }\n" + "instance Monoid[Integer] { def empty(): Integer = 0\n def combine(a: Integer, b: Integer): Integer = a + b }\n" + "def mconcat[T: Monoid](xs: List[T]): T { var acc: T = Monoid[T]::empty()\n foreach x: T in xs { acc = Monoid[T]::combine(acc, x) }\n return acc }\n" + "def main(args: String[]): Int { return mconcat([1, 2, 3, 4, 5]) }";
        assertSuccess(15, run(src, "None"));
    }

    // short-circuits a do[Option] chain
    @Test public void test3ShortCircuitsADoOptionChain() {
        var src = "def parse(s: String): Option[Integer] { try { return Option::some(Integer::parseInt(s)) } catch e: Exception { return Option::none() } }\n" + "def process(s: String): Option[Integer] { return do[Option] { n <- parse(s)\n yield n * 2 } }\n" + "def main(args: String[]): String { return process(\"21\").getOrElse(-1) + \",\" + process(\"xx\").getOrElse(-1) }";
        assertSuccess("42,-1", run(src, "None"));
    }

    // drives an enum state machine through select
    @Test public void test4DrivesAnEnumStateMachineThroughSelect() {
        var src = "enum State { IDLE, RUNNING, PAUSED, STOPPED }\n" + "def step(s: State, e: String): State { return select s { case State::IDLE: if e == \"start\" { State::RUNNING } else { s }\n case State::RUNNING: if e == \"stop\" { State::STOPPED } else { s }\n else: s } }\n" + "def main(args: String[]): String { var s = State::IDLE\n s = step(s, \"start\")\n s = step(s, \"stop\")\n return s.name() }";
        assertSuccess("STOPPED", run(src, "None"));
    }
}
