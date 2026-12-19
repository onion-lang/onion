/* ************************************************************** *
 *                                                                *
 * Copyright (c) 2016-, Kota Mizushima, All rights reserved.  *
 *                                                                *
 *                                                                *
 * This software is distributed under the modified BSD License.   *
 * ************************************************************** */
package onion.compiler.toolbox

/**
 * Utility for suggesting similar names when an identifier is not found.
 * The search itself is written in Onion: `Similarity`.
 */
object Suggestions {
  import scala.jdk.CollectionConverters.*

  /**
   * Find the most similar name from a list of candidates.
   *
   * @param name The name that was not found
   * @param candidates Available names to compare against
   * @param maxDistance Maximum edit distance to consider (default: 3)
   * @return Some(similarName) if a close match is found, None otherwise
   */
  def findSimilar(name: String, candidates: Seq[String], maxDistance: Int = 3): Option[String] =
    Option(Similarity.nearest(name, candidates.asJava, maxDistance))

  /**
   * Find up to n similar names from a list of candidates.
   */
  def findSimilarMany(name: String, candidates: Seq[String], maxResults: Int = 3, maxDistance: Int = 3): Seq[String] =
    Similarity.nearestMany(name, candidates.asJava, maxResults, maxDistance).asScala.toList

  /**
   * Calculate the Levenshtein (edit) distance between two strings.
   */
  def levenshteinDistance(s1: String, s2: String): Int = Similarity.levenshteinDistance(s1, s2)

  /**
   * Format a suggestion message if a similar name is found.
   */
  def formatSuggestion(name: String, candidates: Seq[String]): Option[String] = {
    findSimilar(name, candidates).map { similar =>
      Message("suggestion.didYouMean", similar)
    }
  }
}
