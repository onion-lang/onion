package onion.compiler.tools;

import org.junit.Test;

/**
 * Over an enum scrutinee, a bare `case CONST:` resolves to `EnumType::CONST`
 * (both for matching and exhaustiveness). A local variable of the same name
 * still takes precedence, so the change is additive.
 */
public class EnumSelectBareConstantSpec extends ShellTest {
    private static final String op = "enum Op { ADD, SUB }\n";
    // bare enum constants in select

    // matches bare constants as a value-producing expression
    @Test public void test1MatchesBareConstantsAsAValueProducingExpression() {
        assertSuccess(3, run(op + "def f(o: Op): Int { return select o { case ADD: 1\n case SUB: 2 } }\ndef main(args: String[]): Int { return f(Op::ADD) + f(Op::SUB) }", "None"));
    }

    // flags a non-exhaustive bare-constant match
    @Test public void test2FlagsANonExhaustiveBareConstantMatch() {
        assertFailure(-1, run(op + "def f(o: Op): Int { return select o { case ADD: 1 } }", "None"));
    }

    // still accepts the qualified form
    @Test public void test3StillAcceptsTheQualifiedForm() {
        assertSuccess(2, run(op + "def f(o: Op): Int { return select o { case Op::ADD: 1\n case Op::SUB: 2 } }\ndef main(args: String[]): Int { return f(Op::SUB) }", "None"));
    }

    // does not affect a plain value select
    @Test public void test4DoesNotAffectAPlainValueSelect() {
        assertSuccess(20, run("def g(n: Int): Int { return select n { case 1: 10\n case 2: 20\n else: 0 } }\ndef main(args: String[]): Int { return g(2) }", "None"));
    }
}
