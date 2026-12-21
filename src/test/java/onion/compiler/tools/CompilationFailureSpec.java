package onion.compiler.tools;

import org.junit.Test;

public class CompilationFailureSpec extends ShellTest {
    // Shell compilation failure handling

    // returns failure when the snippet has syntax errors
    @Test public void test1ReturnsFailureWhenTheSnippetHasSyntaxErrors() {
        var result = run("""

            class MissingBody {
            public:
              static def main(args: String[]): Int {
                return 0

            \s\s\s\s\s\s\s\s\
            """, "Broken.on");
        assertFailure(-1, result);
    }

    // returns failure when variable is not found
    @Test public void test2ReturnsFailureWhenVariableIsNotFound() {
        var result = run("""

            class Test1 {
            public:
              static def main(args: String[]): Int {
                return undefinedVar;
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "UndefinedVar.on");
        assertFailure(-1, result);
    }

    // returns failure when method is not found
    @Test public void test3ReturnsFailureWhenMethodIsNotFound() {
        var result = run("""

            class Test1 {
            public:
              def helper(): Int {
                return this.nonExistentMethod();
              }
              static def main(args: String[]): Int {
                return new Test1().helper();
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "NoMethod.on");
        assertFailure(-1, result);
    }

    // returns failure when types are incompatible
    @Test public void test4ReturnsFailureWhenTypesAreIncompatible() {
        var result = run("""

            class Test1 {
            public:
              static def main(args: String[]): Int {
                var x: Int = "string";
                return x;
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "TypeMismatch.on");
        assertFailure(-1, result);
    }

    // returns failure when trying to override final method
    @Test public void test5ReturnsFailureWhenTryingToOverrideFinalMethod() {
        var result = run("""

            class Base {
            public:
              final def calculate(): Int { return 42; }
            }
            class Derived extends Base {
            public:
              def calculate(): Int { return 100; }
            }
            class Test1 {
            public:
              static def main(args: String[]): Int { return 0; }
            }
            \s\s\s\s\s\s\s\s\
            """, "FinalOverride.on");
        assertFailure(-1, result);
    }

    // returns failure when trying to instantiate abstract class
    @Test public void test6ReturnsFailureWhenTryingToInstantiateAbstractClass() {
        var result = run("""

            abstract class Animal {
            public:
              abstract def speak(): String;
            }
            class Test1 {
            public:
              static def main(args: String[]): Int {
                val a: Animal = new Animal();
                return 0;
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "AbstractInstantiation.on");
        assertFailure(-1, result);
    }

    // returns failure when abstract method is not implemented
    @Test public void test7ReturnsFailureWhenAbstractMethodIsNotImplemented() {
        var result = run("""

            abstract class Animal {
            public:
              abstract def speak(): String;
            }
            class Dog extends Animal {
            public:
              // Missing speak() implementation
            }
            class Test1 {
            public:
              static def main(args: String[]): Int {
                return 0;
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "MissingAbstractImpl.on");
        assertFailure(-1, result);
    }

    // returns failure when assigning to val
    @Test public void test8ReturnsFailureWhenAssigningToVal() {
        var result = run("""

            class Test1 {
            public:
              static def main(args: String[]): Int {
                val x: Int = 10;
                x = 20;
                return x;
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "ValAssignment.on");
        assertFailure(-1, result);
    }

    // returns failure when break is used outside a loop
    @Test public void test9ReturnsFailureWhenBreakIsUsedOutsideALoop() {
        var result = run("""

            class BreakOutside {
            public:
              static def main(args: String[]): Int {
                break
                return 0
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "BreakOutside.on");
        assertFailure(-1, result);
    }

    // returns failure when continue is used outside a loop
    @Test public void test10ReturnsFailureWhenContinueIsUsedOutsideALoop() {
        var result = run("""

            class ContinueOutside {
            public:
              static def main(args: String[]): Int {
                continue
                return 0
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "ContinueOutside.on");
        assertFailure(-1, result);
    }

    // returns failure when this is used in a static context
    @Test public void test11ReturnsFailureWhenThisIsUsedInAStaticContext() {
        var result = run("""

            class StaticThis {
            public:
              static def main(args: String[]): Int {
                val x: Object = this
                return 0
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "StaticThis.on");
        assertFailure(-1, result);
    }

    // returns failure when method return type is omitted
    @Test public void test12ReturnsFailureWhenMethodReturnTypeIsOmitted() {
        var result = run("""

            class MissingReturnType {
            public:
              static def main(args: String[]) {
                return 0
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "MissingReturnType.on");
        assertFailure(-1, result);
    }

    // returns failure when lambda parameter type is omitted without expected type
    @Test public void test13ReturnsFailureWhenLambdaParameterTypeIsOmittedWithoutExpectedType() {
        var result = run("""

            class LambdaParamMissing {
            public:
              static def main(args: String[]): Int {
                val f = (x) -> { return x + 1; }
                return 0
              }
            }
            """, "LambdaParamMissing.on");
        assertFailure(-1, result);
    }

    // returns failure when self is used in a static context
    @Test public void test14ReturnsFailureWhenSelfIsUsedInAStaticContext() {
        var result = run("""

            class StaticSelf {
            public:
              static def main(args: String[]): Int {
                val x: Object = self
                return 0
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "StaticSelf.on");
        assertFailure(-1, result);
    }

    // returns failure when this is used in a static field initializer
    @Test public void test15ReturnsFailureWhenThisIsUsedInAStaticFieldInitializer() {
        var result = run("""

            class StaticFieldThis {
            public:
              static val value: Object = this
              static def main(args: String[]): Int {
                return 0
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "StaticFieldThis.on");
        assertFailure(-1, result);
    }

    // returns failure when self is used in a static field initializer
    @Test public void test16ReturnsFailureWhenSelfIsUsedInAStaticFieldInitializer() {
        var result = run("""

            class StaticFieldSelf {
            public:
              static val value: Object = self
              static def main(args: String[]): Int {
                return 0
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "StaticFieldSelf.on");
        assertFailure(-1, result);
    }

    // returns failure (E0010) when an enum body has a duplicate method
    @Test public void test17ReturnsFailureE0010WhenAnEnumBodyHasADuplicateMethod() {
        var result = run("""

            enum Color { RED, GREEN, BLUE
            public:
              def label(): String = "a"
              def label(): String = "b"
            }
            def main(): void { IO::println(Color::RED.label()) }
            \s\s\s\s\s\s\s\s\
            """, "DupEnumMethod.on");
        assertFailure(-1, result);
    }
}
