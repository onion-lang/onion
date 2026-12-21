/* ************************************************************** *
 *                                                                *
 * Copyright (c) 2016-, Kota Mizushima, All rights reserved.  *
 *                                                                *
 *                                                                *
 * This software is distributed under the modified BSD License.   *
 * ************************************************************** */
package onion.compiler

import onion.compiler.diagnostics.Diagnostic

/**
 * A compiler warning with location and message.
 */
case class CompileWarning(
  sourceFile: String,
  location: Location,
  category: WarningCategory,
  message: String
) extends Diagnostic:
  override def code: Option[String] = Some(category.code)

  def formatted: String =
    val loc = if location != null then s"${location.line}:${location.column}" else "?"
    s"[${category.code}] $sourceFile:$loc: warning: $message"
