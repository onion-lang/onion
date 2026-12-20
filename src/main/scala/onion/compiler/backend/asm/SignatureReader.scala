package onion.compiler.backend.asm

import onion.compiler.TypedAST
import onion.compiler.TypedAST.{ClassType, Type, TypeVariableType}

/** How a reader turns the names in an `OnionSignature` into the types of its own compilation. */
trait SignatureResolver {
  /** The class with this dotted binary name, or null. */
  def loadClass(name: String): ClassType
  /** The type variable in scope under this name, or null. */
  def typeVariable(name: String): TypeVariableType
  def array(component: Type, dimension: Int): Type
  def root: ClassType
}

/**
 * The reader of the `OnionSignature` attribute, as class reading asks the one written in
 * Onion for it (`src/main/onion-late/onion/compiler/backend/asm/OnionSignatureReader.on`,
 * a late source loaded by name). Each answer is null where the member is to be read from
 * its descriptor and `Signature` instead.
 */
trait SignatureReader {
  /** A method's parameter types followed by its return type. */
  def readMethod(text: String, descriptor: String, resolver: SignatureResolver): Array[Type]
  def readField(text: String, descriptor: String, resolver: SignatureResolver): Type
}

object SignatureReader {
  private val chosen: SignatureReader =
    if (System.getProperty("onion.signaturereader", "onion") == "scala") null
    else
      try Class.forName("onion.compiler.backend.asm.OnionSignatureReader").getConstructor().newInstance().asInstanceOf[SignatureReader]
      catch { case _: ClassNotFoundException => null }

  /**
   * The reader written in Onion; null in the build step that compiles it, with
   * `-Donion.signaturereader=scala` and inside `StandIns.run`.
   */
  def inOnion: SignatureReader = if (chosen == null || onion.compiler.StandIns.forced) null else chosen
}

/** The type constructions the Onion reader needs, which Onion cannot spell against Scala's `Option`. */
object SignatureGlue {
  def bottom: Type = TypedAST.BottomType.BOTTOM
  def nullable(tp: Type): Type = TypedAST.NullableType.of(tp)
  def nonNull(tv: TypeVariableType): Type = tv.nonNullView
  def extending(bound: Type): Type = new TypedAST.WildcardType(bound, None)
  def superOf(root: ClassType, bound: Type): Type = new TypedAST.WildcardType(root, Some(bound))
  def applied(raw: ClassType, arguments: java.util.List[Type]): Type = {
    val b = List.newBuilder[Type]
    val it = arguments.iterator
    while (it.hasNext) b += it.next()
    TypedAST.AppliedClassType(raw, b.result())
  }
  def erasure(tp: Type): String = AsmCodeGeneration.asmType(tp).getDescriptor
}
