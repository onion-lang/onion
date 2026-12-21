package onion.compiler.tools;

import org.junit.Test;

/**
 * Labeled break/continue for nested loops, plus the for-loop continue
 * semantics (continue must run the update step, not skip it).
 */
public class LabeledLoopSpec extends ShellTest {
    // Labeled loops

    // break label exits the labeled outer loop
    @Test public void test1BreakLabelExitsTheLabeledOuterLoop() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                var found = ""
                outer: foreach i: Int in 0..3 {
                  foreach j: Int in 0..3 {
                    if i * j == 6 { found = "" + i + j; break outer }
                  }
                }
                return found
              }
            }
            """, "BreakLabel.on");
        assertSuccess("23", result);
    }

    // continue label resumes the labeled outer loop
    @Test public void test2ContinueLabelResumesTheLabeledOuterLoop() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                var log = ""
                o2: for var i = 0; i < 3; i += 1 {
                  foreach j: Int in 0..5 {
                    if j > i { continue o2 }
                    log = log + i + "" + j + ";"
                  }
                }
                return log
              }
            }
            """, "ContinueLabel.on");
        assertSuccess("00;10;11;20;21;22;", result);
    }

    // reports E0058 for an undefined label
    @Test public void test3ReportsE0058ForAnUndefinedLabel() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                foreach i: Int in 0..3 {
                  break nosuch
                }
                return "no"
              }
            }
            """, "BadLabel.on");
        assertFailure(-1, result);
    }
    // For-loop continue

    // runs the update step (does not skip the increment)
    @Test public void test4RunsTheUpdateStepDoesNotSkipTheIncrement() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                var log = ""
                for var i = 0; i < 3; i += 1 {
                  if i == 1 { continue }
                  log = log + i + ";"
                }
                return log
              }
            }
            """, "ForContinue.on");
        assertSuccess("0;2;", result);
    }
}
