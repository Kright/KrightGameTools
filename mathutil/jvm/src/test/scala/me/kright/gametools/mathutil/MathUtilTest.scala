package me.kright.gametools.mathutil

import me.kright.gametools.mathutil.MathUtil
import me.kright.gametools.mathutil.MathUtil.*
import org.scalatest.funsuite.AnyFunSuite
import scala.collection.immutable.ArraySeq

class MathUtilTest extends AnyFunSuite:
  test("clamp") {
    val lower = -1.1
    val upper = 2.2

    assert(0.0.clamp(lower, upper) == 0.0)
    assert((-3.0).clamp(lower, upper) == lower)
    assert(3.0.clamp(lower, upper) == upper)
    assert(upper.clamp(lower, upper) == upper)
    assert(lower.clamp(lower, upper) == lower)
  }

  test("clamp for NaN") {
    assert(Double.NaN.clamp(-1.0, 1.0).isNaN)
  }

  test("clamp of Float") {
    assert(0.5f.clamp(-1f, 2f) == 0.5f)
    assert((-3f).clamp(-1f, 2f) == -1f)
    assert(3f.clamp(-1f, 2f) == 2f)
    assert(Float.NegativeInfinity.clamp(-1f, 2f) == -1f)
    assert(Float.PositiveInfinity.clamp(-1f, 2f) == 2f)
    assert(Float.NaN.clamp(-1f, 2f).isNaN)
  }

  test("square") {
    val ofDouble: Double = (-1.5).square
    val ofFloat: Float = (-1.5f).square
    assert(ofDouble == 2.25 && ofFloat == 2.25f)
  }

  test("clamp corner cases are inside clamp") {
    val low = -1.0
    val high = 1.0

    for (cornerValues <- ArraySeq(Double.PositiveInfinity, Double.NegativeInfinity, Double.MinValue, Double.MaxValue, Double.MinPositiveValue, 0.0, low, high)) {
      val clamped = cornerValues.clamp(low, high)

      assert(clamped >= low)
      assert(clamped <= high)
      assert(!clamped.isNaN)
    }
  }

  test("isEquals") {
    assert(MathUtil.isEquals(Array(1.0, 2.0), Array(1.0, 2.0), eps = 0.0))
    assert(MathUtil.isEquals(Array(1.0, 2.0), Array(1.0, 2.5), eps = 0.5))
    assert(!MathUtil.isEquals(Array(1.0, 2.0), Array(1.0, 2.6), eps = 0.5))
    assertThrows[IllegalArgumentException] {
      MathUtil.isEquals(Array(1.0, 2.0), Array(1.0, 2.0, 3.0), eps = 1.0)
    }
  }

  test("isEquals: NaN is equal to nothing, equal infinities are equal") {
    assert(!MathUtil.isEquals(Array(Double.NaN), Array(1.0), eps = 1.0))
    assert(!MathUtil.isEquals(Array(Double.NaN), Array(Double.NaN), eps = 1.0))
    assert(MathUtil.isEquals(Array(Double.NegativeInfinity), Array(Double.NegativeInfinity), eps = 0.0))
  }

  test("pow") {
    assert(MathUtil.pow(2, 10, _ * _) == 1024)
    assert(MathUtil.pow(1, 100, _ + _) == 100)
  }

  test("minNanSafe and maxNanSafe on regular values") {
    assert(minNanSafe(1.0, 2.0) == 1.0)
    assert(minNanSafe(2.0, 1.0) == 1.0)
    assert(maxNanSafe(1.0, 2.0) == 2.0)
    assert(maxNanSafe(2.0, 1.0) == 2.0)

    assert(minNanSafe(Double.NegativeInfinity, 1.0) == Double.NegativeInfinity)
    assert(maxNanSafe(Double.PositiveInfinity, 1.0) == Double.PositiveInfinity)
  }

  test("minNanSafe and maxNanSafe ignore NaN") {
    val nan = Double.NaN

    assert(minNanSafe(nan, 1.0) == 1.0)
    assert(minNanSafe(1.0, nan) == 1.0)
    assert(maxNanSafe(nan, 1.0) == 1.0)
    assert(maxNanSafe(1.0, nan) == 1.0)

    assert(minNanSafe(nan, Double.PositiveInfinity) == Double.PositiveInfinity)
    assert(maxNanSafe(nan, Double.NegativeInfinity) == Double.NegativeInfinity)

    assert(minNanSafe(nan, nan).isNaN)
    assert(maxNanSafe(nan, nan).isNaN)
  }

  test("minNanSafe and maxNanSafe with three arguments") {
    assert(minNanSafe(1.0, 2.0, 3.0) == 1.0)
    assert(minNanSafe(3.0, 2.0, 1.0) == 1.0)
    assert(minNanSafe(2.0, 1.0, 3.0) == 1.0)
    assert(maxNanSafe(1.0, 2.0, 3.0) == 3.0)
    assert(maxNanSafe(3.0, 2.0, 1.0) == 3.0)
    assert(maxNanSafe(2.0, 3.0, 1.0) == 3.0)

    val nan = Double.NaN

    assert(minNanSafe(nan, 2.0, 3.0) == 2.0)
    assert(minNanSafe(2.0, nan, 3.0) == 2.0)
    assert(minNanSafe(2.0, 3.0, nan) == 2.0)
    assert(maxNanSafe(nan, 2.0, 3.0) == 3.0)
    assert(maxNanSafe(2.0, nan, 3.0) == 3.0)
    assert(maxNanSafe(2.0, 3.0, nan) == 3.0)

    assert(minNanSafe(nan, nan, 1.0) == 1.0)
    assert(minNanSafe(nan, 1.0, nan) == 1.0)
    assert(minNanSafe(1.0, nan, nan) == 1.0)
    assert(maxNanSafe(nan, nan, 1.0) == 1.0)
    assert(maxNanSafe(nan, 1.0, nan) == 1.0)
    assert(maxNanSafe(1.0, nan, nan) == 1.0)

    assert(minNanSafe(nan, nan, nan).isNaN)
    assert(maxNanSafe(nan, nan, nan).isNaN)
  }

  test("smoothStep is level outside of its ends, goes up between them and falls when they are swapped") {
    assert(smoothStep(2, 4, 1) == 0 && smoothStep(2, 4, 2) == 0 && smoothStep(2, 4, 4) == 1 && smoothStep(2, 4, 5) == 1)
    assert(smoothStep(2, 4, 3) == 0.5 && smoothStep(2, 4, 2.5) == 0.15625)
    assert(smoothStep(4, 2, 2.5) == 1 - 0.15625)
    assert((0 to 100).map(i => smoothStep(i / 100.0)).sliding(2).forall(pair => pair(0) < pair(1)))
  }
