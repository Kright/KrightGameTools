package me.kright.gametools.pga3d.geom

import me.kright.arrayview.ArrayView2d
import me.kright.gametools.matrix.{*, given}
import me.kright.gametools.pga3d.{Pga3dGenerators, Pga3dPlane, Pga3dPoint, Pga3dProjectivePoint, Pga3dTransform, Pga3dVector}
import org.scalatest.funsuite.AnyFunSuiteLike
import org.scalatestplus.scalacheck.ScalaCheckPropertyChecks

import scala.collection.immutable.ArraySeq

class Pga3dMatrix4dTest extends AnyFunSuiteLike with ScalaCheckPropertyChecks:
  private val eps = 1e-12

  test("fromFrame takes the center to the origin of the frame and the unit vectors to its axes") {
    forAll(Pga3dGenerators.points, Pga3dGenerators.vectors, Pga3dGenerators.vectors, Pga3dGenerators.vectors, MinSuccessful(1000)) { (origin, ox, oy, oz) =>
      val frame = Pga3dMatrix4d.fromFrame(origin, ox, oy, oz)
      assert(Pga3dMatrix4d.multiplyAffine(frame, Pga3dPoint.center) == origin)
      assert(Pga3dMatrix4d.multiplyAffine(frame, Pga3dVector.x) == ox)
      assert(Pga3dMatrix4d.multiplyAffine(frame, Pga3dVector.y) == oy)
      assert(Pga3dMatrix4d.multiplyAffine(frame, Pga3dVector.z) == oz)
    }
  }

  test("multiplyAffine by the matrix of a transform is its sandwich of a point and of a vector") {
    forAll(Pga3dGenerators.normalizedMotors, Pga3dGenerators.points, Pga3dGenerators.vectors, MinSuccessful(1000)) { (motor, p, v) =>
      val transform = Pga3dTransform.fromNormalized(motor)
      val m = transform.toMatrix4d
      assert(Pga3dMatrix4d.multiplyAffine(m, p).equalsWithEps(transform.sandwich(p), eps))
      assert(Pga3dMatrix4d.multiplyAffine(m, v).equalsWithEps(transform.sandwich(v), eps))
    }
  }

  test("multiplyAffine of a vector is the difference of multiplyAffine of two points") {
    forAll(Pga3dGenerators.points, Pga3dGenerators.vectors, Pga3dGenerators.vectors, Pga3dGenerators.vectors, Pga3dGenerators.points, Pga3dGenerators.vectors, MinSuccessful(1000)) {
      (origin, ox, oy, oz, p, v) =>
        val m = Pga3dMatrix4d.fromFrame(origin, ox, oy, oz)
        val difference = Pga3dMatrix4d.multiplyAffine(m, p + v) - Pga3dMatrix4d.multiplyAffine(m, p)
        assert(Pga3dMatrix4d.multiplyAffine(m, v).equalsWithEps(difference, eps))
    }
  }

  test("multiply is the product of the matrix and the column (x, y, z, 1)") {
    forAll(Pga3dGenerators.matrices(4, 4), Pga3dGenerators.points, MinSuccessful(1000)) { (m, p) =>
      val column = m * matrixFromValues(4, 1)(p.x, p.y, p.z, 1.0)
      val expected = Pga3dProjectivePoint(
        x = column(0, 0),
        y = column(1, 0),
        z = column(2, 0),
        w = column(3, 0),
      )
      assert(Pga3dMatrix4d.multiply(m, p).equalsWithEps(expected, eps))
    }
  }

  test("p v preimage(m, plane) is multiply(m, p) v plane") {
    forAll(Pga3dGenerators.matrices(4, 4), Pga3dGenerators.planes, Pga3dGenerators.points, MinSuccessful(1000)) { (m, plane, p) =>
      val ofImage = Pga3dMatrix4d.multiply(m, p) v plane
      val ofPreimage = p v Pga3dMatrix4d.preimage(m, plane)
      assert(Math.abs(ofImage - ofPreimage) < eps, s"$ofImage != $ofPreimage")
    }
  }

  test("preimage under the matrix of a transform is the reverse sandwich of the plane") {
    forAll(Pga3dGenerators.normalizedMotors, Pga3dGenerators.planes, MinSuccessful(1000)) { (motor, plane) =>
      val transform = Pga3dTransform.fromNormalized(motor)
      assert(Pga3dMatrix4d.preimage(transform.toMatrix4d, plane).equalsWithEps(transform.reverseSandwich(plane), eps))
    }
  }

  test("a matrix that is not 4x4 is refused: 3x4 and 4x3") {
    for ((rows, columns) <- ArraySeq((3, 4), (4, 3))) {
      val m = ArrayView2d[Double](rows, columns)
      assertThrows[IllegalArgumentException](Pga3dMatrix4d.multiply(m, Pga3dPoint(1, 2, 3)))
      assertThrows[IllegalArgumentException](Pga3dMatrix4d.multiplyAffine(m, Pga3dPoint(1, 2, 3)))
      assertThrows[IllegalArgumentException](Pga3dMatrix4d.multiplyAffine(m, Pga3dVector(1, 2, 3)))
      assertThrows[IllegalArgumentException](Pga3dMatrix4d.preimage(m, Pga3dPlane(1, 2, 3, 4)))
    }
  }
