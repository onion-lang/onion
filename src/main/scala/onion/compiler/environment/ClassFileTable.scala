/* ************************************************************** *
 *                                                                *
 * Copyright (c) 2016-, Kota Mizushima, All rights reserved.  *
 *                                                                *
 *                                                                *
 * This software is distributed under the modified BSD License.   *
 * ************************************************************** */
package onion.compiler.environment

/**
 * The class files a compilation can reach, found by the code written in Onion
 * ([[ClassReading]]).
 *
 * @author Kota Mizushima
 */
class ClassFileTable(classPathString: String) {
  private val inOnion: ClassFiles = ClassReading.inOnion.classFiles(classPathString)

  /**
   * Whether `pkg` (`java.util`) holds at least one class somewhere a program can reach: the JDK,
   * the classpath (directories and jars, whether or not a jar records directory entries), or the
   * running compiler (`onion.*`). Used to warn on a wildcard import that names nothing (#2198).
   */
  def packageExists(pkg: String): Boolean = inOnion.packageExists(pkg)

  /**
   * Load class bytes for the given class name
   * @param className fully qualified class name
   * @return byte array of the class file, or null if not found
   */
  def loadBytes(className: String): Array[Byte] = inOnion.loadBytes(className)
}
