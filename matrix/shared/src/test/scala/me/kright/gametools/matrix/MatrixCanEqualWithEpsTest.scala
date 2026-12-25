package me.kright.gametools.matrix

import me.kright.gametools.mathutil.CanEqualWithEps
import org.scalatest.funsuite.AnyFunSuiteLike

class MatrixCanEqualWithEpsTest extends AnyFunSuiteLike:

  private def genericEquals[T: CanEqualWithEps](a: T, b: T, eps: Double): Boolean =
    a.equalsWithEps(b, eps)

  test("Matrix instance compares elementwise and rejects size mismatch") {
    val m = matrixFromValues(2, 2)(1.0, 2.0, 3.0, 4.0)
    val closeEnough = matrixFromValues(2, 2)(1.05, 2.0, 3.0, 4.0)
    val tooFar = matrixFromValues(2, 2)(1.5, 2.0, 3.0, 4.0)
    val otherShape = matrixFromValues(1, 4)(1.0, 2.0, 3.0, 4.0)

    assert(m.equalsWithEps(closeEnough, eps = 0.1))
    assert(!m.equalsWithEps(tooFar, eps = 0.1))
    assert(!m.equalsWithEps(otherShape, eps = 0.1))
    assert(genericEquals(m, closeEnough, eps = 0.1))
  }

  test("a matrix with NaN is equal to nothing, itself included; equal infinities are equal") {
    val withNaN = matrixFromValues(2, 2)(1.0, 2.0, Double.NaN, 4.0)
    val finite = matrixFromValues(2, 2)(1.0, 2.0, 3.0, 4.0)
    val withInfinity = matrixFromValues(2, 2)(1.0, 2.0, Double.PositiveInfinity, 4.0)

    for (eps <- List(0.0, 1.0, Double.PositiveInfinity)) {
      assert(!withNaN.equalsWithEps(finite, eps))
      assert(!finite.equalsWithEps(withNaN, eps))
      assert(!withNaN.equalsWithEps(withNaN, eps))
      assert(withInfinity.equalsWithEps(withInfinity, eps))
    }
    assert(!withInfinity.equalsWithEps(finite, 1.0))
  }
