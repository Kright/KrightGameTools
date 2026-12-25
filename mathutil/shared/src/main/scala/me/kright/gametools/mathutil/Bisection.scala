package me.kright.gametools.mathutil

/** Searches by halves for the place where a condition stops holding on the way from one point to another. */
object Bisection:
  /**
   * The last point on the way from `from` to `to` where the condition holds; `from` may be the greater one.
   * The condition is to hold at `from`, to fail at `to` and to change once between them. The ends and their sum are finite.
   * This is not checked: a condition that holds nowhere gives `from`, one that holds everywhere gives a point next to `to`.
   *
   * @param tolerance     the condition fails no farther than this from the result; at 0 the search goes on
   *                      to the neighbouring Double: from 0 to 1 it takes 56 steps to 0.1, 86 to 1e-10, 1074 to 0
   * @param maxIterations the condition is asked no more times than this; after n of them it fails
   *                      no farther than |to - from| / 2^n^ from the result
   */
  inline def search(from: Double, to: Double, tolerance: Double = 0.0, maxIterations: Int = Int.MaxValue)
                   (inline holds: Double => Boolean): Double =
    var last = from
    var beyond = to
    var middle = (last + beyond) * 0.5
    var iterations = 0
    while (iterations < maxIterations && middle != last && middle != beyond && Math.abs(beyond - last) > tolerance) {
      if (holds(middle)) last = middle else beyond = middle
      middle = (last + beyond) * 0.5
      iterations += 1
    }
    last

  /** The same among integers. The condition is not asked at the ends, so they may be one step outside an array. */
  inline def searchIndex(from: Int, to: Int)(inline holds: Int => Boolean): Int =
    var last = from
    var beyond = to
    while (Math.abs(beyond.toLong - last) > 1) {
      val middle = ((last.toLong + beyond) / 2).toInt
      if (holds(middle)) last = middle else beyond = middle
    }
    last
