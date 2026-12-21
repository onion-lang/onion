package onion.compiler.typing.session

import onion.compiler.{ImportItem, Typing}

/** Imports belong to the declaration. Its unit and type parameters are read
 * from the active session when a name is resolved. */
final case class NameResolutionContext(typing: Typing, imports: Seq[ImportItem])

object NameResolutionContext:
  def fromTyping(typing: Typing, imports: Seq[ImportItem]): NameResolutionContext =
    NameResolutionContext(typing, imports)
