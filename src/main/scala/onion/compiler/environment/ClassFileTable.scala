/* ************************************************************** *
 *                                                                *
 * Copyright (c) 2016-, Kota Mizushima, All rights reserved.  *
 *                                                                *
 *                                                                *
 * This software is distributed under the modified BSD License.   *
 * ************************************************************** */
package onion.compiler.environment

import java.io.{File, IOException}
import java.util.concurrent.ConcurrentHashMap

import onion.compiler.ExplicitClasspathClassLoader

/**
 * @author Kota Mizushima
 *
 */
class ClassFileTable(classPathString: String) {
  // The class files are found by Onion code (ClassReading) unless this table is built for the
  // Scala stand-ins; the Scala body below is kept for that case.
  private val inOnion: ClassFiles = {
    val reading = ClassReading.inOnion
    if (reading == null) null else reading.classFiles(classPathString)
  }
  private val classLoader: ClassLoader = if (inOnion == null) createClassLoader(classPathString) else null
  private val bytesCache = new ConcurrentHashMap[String, Option[Array[Byte]]]()

  /**
   * Whether `pkg` (`java.util`) holds at least one class somewhere a program can reach: the JDK,
   * the classpath (directories and jars, whether or not a jar records directory entries), or the
   * running compiler (`onion.*`). Used to warn on a wildcard import that names nothing (#2198).
   */
  def packageExists(pkg: String): Boolean =
    if (inOnion != null) inOnion.packageExists(pkg) else standInPackageExists(pkg)

  private def standInPackageExists(pkg: String): Boolean = {
    val path = pkg.replace('.', '/')
    if (pkg == "onion" || pkg.startsWith("onion.")) return true
    if (ClassFileTable.jdkPackages.contains(pkg)) return true
    if (classLoader.getResource(path) != null) return true
    classPathString.split(File.pathSeparator, -1).iterator.filter(_.nonEmpty).exists { entry =>
      val file = new File(entry)
      if (file.isDirectory) new File(file, path).isDirectory
      else if (file.isFile) ClassFileTable.jarPackages(file).contains(pkg)
      else false
    }
  }

  private def createClassLoader(classPath: String): ClassLoader = {
    // `File.toURI` stats the path to decide on a trailing slash (directory vs jar), on
    // every entry of every compilation. The URL depends only on the path and that one
    // bit, so it is cached by both; the bit is still checked each time, so a directory
    // created after the first compilation is picked up.
    val urls =
      classPath.split(File.pathSeparator, -1).iterator
        .filter(_.nonEmpty)
        .map { path =>
          val file = new File(path)
          val key = if (file.isDirectory) path + File.separator else path
          ClassFileTable.urls.computeIfAbsent(key, _ => file.toURI.toURL)
        }
        .toArray
    ExplicitClasspathClassLoader(
      urls,
      Thread.currentThread().getContextClassLoader
    )
  }

  /**
   * Load class bytes for the given class name
   * @param className fully qualified class name
   * @return byte array of the class file, or null if not found
   */
  def loadBytes(className: String): Array[Byte] =
    if (inOnion != null) inOnion.loadBytes(className) else standInLoadBytes(className)

  private def standInLoadBytes(className: String): Array[Byte] = {
    val cached = bytesCache.get(className)
    if (cached != null) return cached.orNull

    val resourcePath = className.replace('.', '/') + ".class"
    val inputStream = classLoader.getResourceAsStream(resourcePath)
    val loaded =
      if (inputStream == null) None
      else
        try {
          Option(inputStream.readAllBytes())
        } catch {
          case _: IOException => None
        } finally {
          inputStream.close()
        }

    bytesCache.putIfAbsent(className, loaded)
    loaded.orNull
  }
}

object ClassFileTable {
  private val urls = new ConcurrentHashMap[String, java.net.URL]()

  /** Every package of the boot layer's modules (`java.base`'s `java.util`, ...). */
  private lazy val jdkPackages: Set[String] =
    scala.jdk.CollectionConverters.CollectionHasAsScala(ModuleLayer.boot().modules()).asScala
      .flatMap(m => scala.jdk.CollectionConverters.SetHasAsScala(m.getPackages).asScala).toSet

  private val jarPackageCache = new ConcurrentHashMap[String, Set[String]]()

  /** The packages that hold a `.class` entry in `jar`, found from the entry names. */
  private def jarPackages(jar: File): Set[String] =
    jarPackageCache.computeIfAbsent(jar.getPath + "@" + jar.lastModified, _ =>
      try {
        val zip = new java.util.zip.ZipFile(jar)
        try
          scala.jdk.CollectionConverters.EnumerationHasAsScala(zip.entries).asScala
            .map(_.getName).filter(_.endsWith(".class")).filter(_.contains("/"))
            .map(n => n.substring(0, n.lastIndexOf('/')).replace('/', '.')).toSet
        finally zip.close()
      } catch { case _: java.io.IOException => Set.empty[String] })
}
