package me.kright.gametools.mathutil

import org.scalatest.funsuite.AnyFunSuite

class SrgbTest extends AnyFunSuite {
  private val precomputed = new SrgbCurvePrecomputed

  test("the curve goes through 0, 1 and the known middle, and back") {
    assert(SrgbCurve.toLinear(0) == 0 && SrgbCurve.fromLinear(0) == 0)
    assert(math.abs(SrgbCurve.toLinear(1) - 1) < 1e-15 && math.abs(SrgbCurve.fromLinear(1) - 1) < 1e-15)
    assert(math.abs(SrgbCurve.toLinear(0.5) - 0.21404114) < 1e-8)
    for (i <- 0 to 1000) {
      val srgb = i / 1000.0
      assert(math.abs(SrgbCurve.fromLinear(SrgbCurve.toLinear(srgb)) - srgb) < 1e-6, srgb)
    }
  }

  test("every byte comes back from 3300 steps on") {
    for (steps <- Seq(3300, 5000, 16383, 65535)) {
      val curve = new SrgbCurvePrecomputed(steps)
      for (byte <- 0 to 255) assert(curve.fromLinear(curve.toLinear(byte)) == byte, steps)
    }
  }

  test("a byte of the table is within 0.5 + 1650 / steps of the curve") {
    for (steps <- Seq(1000, 3300, 16383, 65535)) {
      val curve = new SrgbCurvePrecomputed(steps)
      for (i <- 0 to 1000000) {
        val light = i / 1000000f
        assert(math.abs(curve.fromLinear(light) - SrgbCurve.fromLinear(light) * 255) < 0.5 + 1650.0 / steps, (steps, light))
      }
    }
  }

  test("light over 1 is the last byte") {
    assert(precomputed.fromLinear(1.5f) == 255)
    assert(precomputed.fromLinear(Float.PositiveInfinity) == 255)
  }

  test("light under 0 is the first byte") {
    assert(precomputed.fromLinear(-0.5f) == 0)
    assert(precomputed.fromLinear(Float.NegativeInfinity) == 0)
  }
}
