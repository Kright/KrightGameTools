package me.kright.gametools.mathutil

import org.scalacheck.Gen
import org.scalatest.funsuite.AnyFunSuite
import org.scalatestplus.scalacheck.ScalaCheckPropertyChecks

import scala.collection.immutable.ArraySeq

class BisectionTest extends AnyFunSuite with ScalaCheckPropertyChecks:
  private val coordinates = Gen.choose(-100.0, 100.0)
  private val ways =
    for (from <- coordinates; to <- coordinates; part <- Gen.choose(0.0, 0.999) if Math.abs(to - from) > 1e-3)
      yield (from, to, from + (to - from) * part)

  private def isNotBeyond(x: Double, border: Double, from: Double, to: Double): Boolean =
    if (from < to) x <= border else x >= border

  test("search gives exactly the last Double where the condition holds, in both directions") {
    forAll(ways, MinSuccessful(1000)) { case (from, to, border) =>
      assert(Bisection.search(from, to)(isNotBeyond(_, border, from, to)) == border)
    }
  }

  test("search with a tolerance stops before the border and no farther than the tolerance from it") {
    forAll(ways, Gen.choose(1e-6, 10.0), MinSuccessful(1000)) { case ((from, to, border), tolerance) =>
      val found = Bisection.search(from, to, tolerance)(isNotBeyond(_, border, from, to))
      assert(isNotBeyond(found, border, from, to) && Math.abs(found - border) <= tolerance)
    }
  }

  test("search asks no more than maxIterations times and halves the error every time") {
    forAll(ways, Gen.choose(0, 30), MinSuccessful(1000)) { case ((from, to, border), maxIterations) =>
      var asked = 0
      val found = Bisection.search(from, to, maxIterations = maxIterations) { x =>
        asked += 1
        isNotBeyond(x, border, from, to)
      }
      assert(asked <= maxIterations)
      assert(Math.abs(found - border) <= Math.abs(to - from) / (1L << maxIterations) + 1e-12)
    }
  }

  test("search from 0 to 1 to the neighbouring Double takes 56 steps to 0.1, 86 to 1e-10 and 1074 to 0") {
    for ((border, steps) <- ArraySeq((0.1, 56), (1e-10, 86), (0.0, 1074))) {
      var asked = 0
      Bisection.search(0.0, 1.0) { x =>
        asked += 1
        x <= border
      }
      assert(asked == steps, s"to $border")
    }
  }

  test("search does not ask at the ends") {
    for ((from, to) <- ArraySeq((1.0, 2.0), (2.0, 1.0))) {
      def notAtEnds(x: Double, answer: Boolean): Boolean =
        assert(x != from && x != to)
        answer

      assert(Bisection.search(from, to)(notAtEnds(_, false)) == from)
      assert(Bisection.search(from, to)(notAtEnds(_, true)) == Math.nextAfter(to, from))
    }
  }

  test("searchIndex in a sorted array, from either side") {
    forAll(Gen.listOf(Gen.choose(-10, 10)), Gen.choose(-12, 12), MinSuccessful(1000)) { (values, x) =>
      val sorted = values.sorted.toArray
      val expected = sorted.count(_ <= x) - 1
      assert(Bisection.searchIndex(from = -1, to = sorted.length)(sorted(_) <= x) == expected)
      assert(Bisection.searchIndex(from = sorted.length, to = -1)(sorted(_) > x) == expected + 1)
    }
  }

  test("searchIndex works on the whole range of Int") {
    forAll(minSuccessful(1000)) { (border: Int) =>
      if (border < Int.MaxValue) assert(Bisection.searchIndex(Int.MinValue, Int.MaxValue)(_ <= border) == border)
      if (border > Int.MinValue) assert(Bisection.searchIndex(Int.MaxValue, Int.MinValue)(_ >= border) == border)
    }
  }
