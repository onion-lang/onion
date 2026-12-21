package onion.compiler.tools;

import org.junit.Test;

/**
 * `onion.Db`: SQL over JDBC.
 *
 * The driver is never bundled — it is whatever the project declares in `[dependencies]`.
 * These tests use H2, a pure-Java in-memory database pulled in at test scope only, so a
 * real JDBC driver is exercised without a server and without growing the shipped jar.
 *
 * Each case uses its own named in-memory database, so nothing leaks between them and the
 * suite does not depend on execution order.
 */
public class DbSpec extends ShellTest {
    // Db

    // creates, inserts and queries, returning rows as Maps in column order
    @Test public void test1CreatesInsertsAndQueriesReturningRowsAsMapsInColumnOrder() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val db = Db::connect("jdbc:h2:mem:basic;DB_CLOSE_DELAY=-1")
                db.update("CREATE TABLE users (id INT PRIMARY KEY, name VARCHAR(64), age INT)")
                db.update("INSERT INTO users VALUES (?, ?, ?)", 1, "ada", 36)
                db.update("INSERT INTO users VALUES (?, ?, ?)", 2, "grace", 45)

                val rows = db.query("SELECT name, age FROM users WHERE age > ? ORDER BY id", 30)
                val first = (rows[0] as java.util.Map)
                val second = (rows[1] as java.util.Map)
                val out = rows.size + ":" + first["NAME"] + "," + second["NAME"]
                db.close()
                return out
              }
            }
            """, "DbBasic.on");
        assertSuccess("2:ada,grace", result);
    }

    // refuses a List bound to one ? instead of silently matching nothing (#3565)
    @Test public void test2RefusesAListBoundToOneInsteadOfSilentlyMatchingNothing3565() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val db = Db::connect("jdbc:h2:mem:listparam;DB_CLOSE_DELAY=-1")
                db.update("CREATE TABLE a (id INT)")
                db.update("INSERT INTO a VALUES (?)", 1)
                var out = ""
                try {
                  db.query("SELECT * FROM a WHERE id IN (?)", [1, 2, 3])
                  out = "no error"
                } catch e: IllegalArgumentException {
                  out = if e.getMessage().contains("parameter 1") && e.getMessage().contains("List") { "refused" } else { e.getMessage() }
                }
                db.close()
                return out
              }
            }
            """, "DbListParam.on");
        assertSuccess("refused", result);
    }

    // lets a loop read a row by column label without annotating the row type (#3309)
    @Test public void test3LetsALoopReadARowByColumnLabelWithoutAnnotatingTheRowType3309() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val db = Db::connect("jdbc:h2:mem:typedrows;DB_CLOSE_DELAY=-1")
                db.update("CREATE TABLE t (id INT, name VARCHAR(20))")
                db.update("INSERT INTO t VALUES (1, 'a')")
                db.update("INSERT INTO t VALUES (2, 'b')")
                var out = ""
                foreach r in db.query("SELECT * FROM t ORDER BY id") { out = out + r["NAME"] }
                val one = db.queryOne("SELECT name FROM t WHERE id = ?", 2)
                out = out + ":" + one["NAME"]
                db.close()
                return out
              }
            }
            """, "DbTypedRows.on");
        assertSuccess("ab:b", result);
    }

    // binds parameters rather than pasting them, so a quote is just a character
    @Test public void test4BindsParametersRatherThanPastingThemSoAQuoteIsJustACharacter() {
        // The value below ends a string literal and starts a DROP if it is ever concatenated
        // into the SQL. Bound, it is only a name.
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val db = Db::connect("jdbc:h2:mem:binding;DB_CLOSE_DELAY=-1")
                db.update("CREATE TABLE t (name VARCHAR(128))")
                val nasty = "x'); DROP TABLE t; --"
                db.update("INSERT INTO t VALUES (?)", nasty)
                val back = db.queryValue("SELECT name FROM t")
                val still = db.queryValue("SELECT COUNT(*) FROM t")
                db.close()
                if back == nasty { return "bound:" + still }
                return "got " + back
              }
            }
            """, "DbBinding.on");
        assertSuccess("bound:1", result);
    }

    // commits a transaction that returns
    @Test public void test5CommitsATransactionThatReturns() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val db = Db::connect("jdbc:h2:mem:commit;DB_CLOSE_DELAY=-1")
                db.update("CREATE TABLE t (n INT)")
                db.transaction((conn) -> {
                  conn.update("INSERT INTO t VALUES (?)", 1)
                  conn.update("INSERT INTO t VALUES (?)", 2)
                })
                val count = db.queryValue("SELECT COUNT(*) FROM t")
                db.close()
                return "" + count
              }
            }
            """, "DbCommit.on");
        assertSuccess("2", result);
    }

    // rolls a transaction back when the body throws, and rethrows
    @Test public void test6RollsATransactionBackWhenTheBodyThrowsAndRethrows() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val db = Db::connect("jdbc:h2:mem:rollback;DB_CLOSE_DELAY=-1")
                db.update("CREATE TABLE t (n INT)")
                db.update("INSERT INTO t VALUES (?)", 100)
                var raised: String = "none"
                try {
                  db.transaction((conn) -> {
                    conn.update("INSERT INTO t VALUES (?)", 1)
                    throw new RuntimeException("half way")
                  })
                } catch e: Exception {
                  raised = e.getMessage()
                }
                val count = db.queryValue("SELECT COUNT(*) FROM t")
                db.close()
                // The pre-existing row survives; the one inserted inside the transaction does not.
                if ("" + count) == "1" && raised.contains("half way") { return "rolled back" }
                return count + "/" + raised
              }
            }
            """, "DbRollback.on");
        assertSuccess("rolled back", result);
    }

    // rolls back a nested transaction's own work when the outer body fails after it
    @Test public void test7RollsBackANestedTransactionSOwnWorkWhenTheOuterBodyFailsAfterIt() {
        // The inner transaction must not commit early: only the outermost call owns
        // commit/rollback, so an outer failure after an inner success still rolls everything back.
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val db = Db::connect("jdbc:h2:mem:nested;DB_CLOSE_DELAY=-1")
                db.update("CREATE TABLE t (n INT)")
                var raised: String = "none"
                try {
                  db.transaction((outer) -> {
                    outer.update("INSERT INTO t VALUES (?)", 1)
                    outer.transaction((inner) -> {
                      inner.update("INSERT INTO t VALUES (?)", 2)
                    })
                    throw new RuntimeException("outer fails after inner ok")
                  })
                } catch e: Exception {
                  raised = e.getMessage()
                }
                val count = db.queryValue("SELECT COUNT(*) FROM t")
                db.close()
                if ("" + count) == "0" && raised.contains("outer fails") { return "rolled back" }
                return count + "/" + raised
              }
            }
            """, "DbNestedTransaction.on");
        assertSuccess("rolled back", result);
    }

    // returns null from queryOne when nothing matches, rather than an empty row
    @Test public void test8ReturnsNullFromQueryOneWhenNothingMatchesRatherThanAnEmptyRow() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val db = Db::connect("jdbc:h2:mem:empty;DB_CLOSE_DELAY=-1")
                db.update("CREATE TABLE t (n INT)")
                val row = db.queryOne("SELECT n FROM t WHERE n = ?", 9)
                db.close()
                if row == null { return "null" }
                return "got a row"
              }
            }
            """, "DbQueryOneEmpty.on");
        assertSuccess("null", result);
    }

    // refuses a result whose columns share a label instead of losing one
    @Test public void test9RefusesAResultWhoseColumnsShareALabelInsteadOfLosingOne() {
        // Two columns with the same label cannot both survive in a Map. Keeping one silently
        // would drop a column the query asked for and never say so.
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val db = Db::connect("jdbc:h2:mem:dupes;DB_CLOSE_DELAY=-1")
                db.update("CREATE TABLE a (id INT)")
                db.update("CREATE TABLE b (id INT)")
                try {
                  db.query("SELECT a.id, b.id FROM a, b")
                  db.close()
                  return "silently lost a column"
                } catch e: Exception {
                  db.close()
                  if e.getMessage().contains("AS") { return "refused" }
                  return e.getMessage()
                }
              }
            }
            """, "DbDuplicateLabels.on");
        assertSuccess("refused", result);
    }

    // rejects a URL that is not a JDBC URL before trying to connect
    @Test public void test10RejectsAURLThatIsNotAJDBCURLBeforeTryingToConnect() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                try {
                  Db::connect("postgres://localhost/app")
                  return "accepted"
                } catch e: Exception {
                  if e.getMessage().contains("jdbc:") { return "rejected" }
                  return e.getMessage()
                }
              }
            }
            """, "DbBadUrl.on");
        assertSuccess("rejected", result);
    }
}
