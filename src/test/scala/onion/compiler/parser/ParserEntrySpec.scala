package onion.compiler.parser

import org.scalatest.funsuite.AnyFunSuite

class ParserEntrySpec extends AnyFunSuite:
  test("invalid lexer states preserve the selected newline behavior"):
    val lexer = new OnionLexer("\nval")
    lexer.switchTo(TokenKinds.IN_STATEMENT)
    intercept[IllegalArgumentException](lexer.switchTo(2))
    intercept[IllegalArgumentException](lexer.switchTo(-1))
    assert(lexer.getNextToken().kind == TokenKinds.EOL)
    assert(lexer.getNextToken().image == "val")

  test("interpolation width accepts separators and ignores an overflowing width"):
    assert(Interpolation.interpolationWidth("1_200", false) == 1200)
    assert(Interpolation.interpolationWidth("1_200", true) == -1200)
    assert(Interpolation.interpolationWidth("2147483648", false) == 0)

  test("the fast parser uses a stackless failure for fallback"):
    val error = intercept[OnionParser.Fail](OnionParser.parse("val ="))
    assert(error.getStackTrace.isEmpty)
