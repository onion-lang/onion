package onion.compiler.tools

import onion.tools.Shell

class RaggedArraySpec extends AbstractShellSpec {
  describe("new T[n][] (trailing empty dimensions)") {
    it("allocates the outer array and leaves each row null") {
      val result = shell.run(
        """
          |class Test1 {
          |public:
          |  static def main(args: String[]): Int {
          |    val rows: Int[][] = new Int[3][]
          |    var nulls: Int = 0
          |    for var i: Int = 0; i < rows.length; i++ {
          |      if rows[i] == null { nulls += 1 }
          |    }
          |    return rows.length * 10 + nulls
          |  }
          |}
        """.stripMargin,
        "RaggedNull.on",
        Array()
      )
      assert(Shell.Success(33) == result)
    }

    it("takes rows of different lengths") {
      val result = shell.run(
        """
          |class Test1 {
          |public:
          |  static def main(args: String[]): Int {
          |    val rows: Int[][] = new Int[3][]
          |    for var i: Int = 0; i < 3; i++ {
          |      rows[i] = new Int[i + 1]
          |      rows[i][i] = i + 1
          |    }
          |    return rows[0].length + rows[1].length * 10 + rows[2].length * 100 + rows[2][2] * 1000
          |  }
          |}
        """.stripMargin,
        "RaggedRows.on",
        Array()
      )
      assert(Shell.Success(3321) == result)
    }

    it("infers the array type without an annotation") {
      val result = shell.run(
        """
          |class Test1 {
          |public:
          |  static def main(args: String[]): Int {
          |    val rows = new String[2][]
          |    rows[1] = new String[1]
          |    rows[1][0] = "ok"
          |    return rows[1][0].length() + rows.length * 10
          |  }
          |}
        """.stripMargin,
        "RaggedInfer.on",
        Array()
      )
      assert(Shell.Success(22) == result)
    }

    it("mixes sized and empty dimensions") {
      val result = shell.run(
        """
          |class Test1 {
          |public:
          |  static def main(args: String[]): Int {
          |    val cube: Int[][][] = new Int[2][3][]
          |    cube[1][2] = new Int[5]
          |    val deep: Long[][][] = new Long[4][][]
          |    deep[3] = new Long[2][]
          |    var n: Int = cube.length + cube[0].length * 10 + cube[1][2].length * 100
          |    if cube[0][0] == null { n += 1000 }
          |    return n + deep.length * 10000 + deep[3].length * 100000
          |  }
          |}
        """.stripMargin,
        "RaggedMixed.on",
        Array()
      )
      assert(Shell.Success(241532) == result)
    }

    it("works for a nullable element type") {
      val result = shell.run(
        """
          |class Test1 {
          |public:
          |  static def main(args: String[]): Int {
          |    val rows: String?[][] = new String?[2][]
          |    rows[0] = new String?[3]
          |    if rows[0][1] == null { return rows[0].length } else { return -1 }
          |  }
          |}
        """.stripMargin,
        "RaggedNullable.on",
        Array()
      )
      assert(Shell.Success(3) == result)
    }

    it("rejects a size after an empty dimension") {
      val result = shell.run(
        """
          |val rows = new Int[][3]
        """.stripMargin,
        "RaggedBad.on",
        Array()
      )
      assert(Shell.Failure(-1) == result)
    }
  }
}
