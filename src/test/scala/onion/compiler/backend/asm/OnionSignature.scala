package onion.compiler.backend.asm

/**
 * The `OnionSignature` class-file attribute: a member's types as Onion sees them.
 *
 * A JVM descriptor erases generics, and the JVM `Signature` attribute restores type arguments
 * but cannot say `T?`. A class compiled once and read back from its class file therefore lost
 * every nullable return type, field type and type argument. This attribute, on a method, a
 * constructor or a field, records the full Onion type, so a later compilation checks it as
 * the first one did.
 *
 * The attribute's content is the signature text itself, in UTF-8, for the whole
 * `attribute_length`: no constant-pool index, so a tool that copies unknown attributes
 * byte for byte keeps it valid.
 *
 * {{{
 * OnionSignature ::= Version ':' ( MethodType | Type )     a method or constructor | a field
 * Version        ::= digit+                                "1" today
 * MethodType     ::= '(' Type* ')' Type                    parameters, then the return type
 * Type           ::= '?' NonNull | NonNull                 '?' = nullable (`T?`)
 * NonNull        ::= Primitive | 'V' | 'N' | ClassType | TypeVariable | ArrayType
 * Primitive      ::= 'Z' | 'B' | 'S' | 'C' | 'I' | 'J' | 'F' | 'D'
 *                    Boolean Byte Short Char Int Long Float Double; 'V' = void, 'N' = Nothing
 * ClassType      ::= 'L' BinaryName ( '<' TypeArgument+ '>' )? ';'
 * BinaryName     ::= the JVM internal name: '/' between packages, '$' before a nested class
 * TypeVariable   ::= '!'? 'T' Name ';'                     '!' = narrowed to non-null
 * ArrayType      ::= '[' Type                              one '[' per dimension
 * TypeArgument   ::= '*' | '+' Type | '-' Type | Type      ?, ? extends T, ? super T, T
 * }}}
 *
 * Apart from `?`, `!` and `N` this is the grammar of a JVM signature (JVMS 4.7.9.1), so
 * `def f(xs: List[String?], n: Int): Map[String, T?]?` is written
 * `1:(Ljava/util/List<?Ljava/lang/String;>;I)?Ljava/util/Map<Ljava/lang/String;?TT;>;`.
 * `?I` is `Int?`, which the descriptor shows as `java.lang.Integer`.
 *
 * It is written only for a member whose type mentions `?` (or a narrowed type variable):
 * for any other member the descriptor and `Signature` already say everything.
 *
 * A reader takes it as the member's types when it parses, its version is known, every class
 * and type variable in it resolves and it erases to the member's descriptor. Otherwise the
 * member is read from its descriptor and `Signature`, as a Java class is.
 */
object OnionSignature:
  val Name: String = "OnionSignature"
  val Version: Int = 1

  // Exercise the production attribute while keeping this grammar model independent of the reader.
  type Attr = OnionSignatureAttr
  def prototypes = MemberMetadata.prototypes()

  /** A parsed type, before its names are resolved against a class table. */
  enum Node:
    case Basic(descriptor: Char)
    case Nothing
    case Class(binaryName: String, arguments: List[Argument])
    case Variable(name: String, nonNull: Boolean)
    case Array(dimension: Int, component: Node)
    case Nullable(inner: Node)

  enum Argument:
    case Unbounded
    case Extends(bound: Node)
    case Super(bound: Node)
    case Exact(node: Node)

  /** `parameters` is None for a field. */
  final case class Parsed(version: Int, parameters: Option[List[Node]], result: Node)

  private final class Malformed extends RuntimeException(null, null, false, false)

  /** The parsed text; None when it is malformed or of a version this compiler does not know. */
  def parse(text: String): Option[Parsed] =
    if text == null then None
    else
      try
        val colon = text.indexOf(':')
        if colon <= 0 || colon > 9 || !text.substring(0, colon).forall(c => c >= '0' && c <= '9') then None
        else if text.substring(0, colon).toInt != Version then None
        else
          val p = new Parser(text, colon + 1)
          val parsed =
            if p.peek == '(' then
              p.next()
              val params = List.newBuilder[Node]
              while p.peek != ')' do params += p.tpe()
              p.next()
              Parsed(Version, Some(params.result()), p.tpe())
            else Parsed(Version, None, p.tpe())
          if p.atEnd then Some(parsed) else None
      catch case _: Malformed | _: StackOverflowError => None

  private final class Parser(text: String, private var at: Int):
    def atEnd: Boolean = at == text.length
    def peek: Char = if at < text.length then text.charAt(at) else throw new Malformed
    def next(): Char = { val c = peek; at += 1; c }

    def tpe(): Node =
      if peek == '?' then
        next()
        nonNull() match
          case Node.Basic('V') | Node.Nothing => throw new Malformed
          case inner                          => Node.Nullable(inner)
      else nonNull()

    private def until(stops: String): String =
      val start = at
      while stops.indexOf(peek) < 0 do at += 1
      if at == start then throw new Malformed
      text.substring(start, at)

    private def nonNull(): Node = next() match
      case c @ ('Z' | 'B' | 'S' | 'C' | 'I' | 'J' | 'F' | 'D' | 'V') => Node.Basic(c)
      case 'N' => Node.Nothing
      case '!' =>
        if next() != 'T' then throw new Malformed
        variable(nonNull = true)
      case 'T' => variable(nonNull = false)
      case '[' =>
        var dimension = 1
        while peek == '[' do { next(); dimension += 1 }
        Node.Array(dimension, tpe())
      case 'L' =>
        val name = until(";<")
        val arguments = List.newBuilder[Argument]
        if peek == '<' then
          next()
          while
            arguments += argument()
            peek != '>'
          do ()
          next()
        if next() != ';' then throw new Malformed
        Node.Class(name, arguments.result())
      case _ => throw new Malformed

    private def variable(nonNull: Boolean): Node =
      val name = until(";")
      next()
      Node.Variable(name, nonNull)

    private def argument(): Argument = peek match
      case '*' => next(); Argument.Unbounded
      case '+' => next(); Argument.Extends(tpe())
      case '-' => next(); Argument.Super(tpe())
      case _   => Argument.Exact(tpe())
