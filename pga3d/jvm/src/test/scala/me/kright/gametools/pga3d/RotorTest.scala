package me.kright.gametools.pga3d

import me.kright.arrayview.{ArrayView1d, ArrayView2dFlat}
import me.kright.gametools.matrix.{*, given}
import org.scalatest.funsuite.AnyFunSuiteLike
import org.scalatestplus.scalacheck.ScalaCheckPropertyChecks
import org.scalacheck.Gen
import scala.collection.immutable.ArraySeq

class RotorTest extends AnyFunSuiteLike with ScalaCheckPropertyChecks:
  test("rotation is same vectors") {
    val from = Pga3dVector(1, 2, 3).normalizedByNorm
    val to = Pga3dVector(3, 4, 5).normalizedByNorm
    val q = Pga3dRotor.rotation(from, to)
    assert((q.sandwich(from) - to).norm < 1e-15)
  }

  test("check for angles near zero") {
    val angles = ArraySeq(0.0, 1e-20, 1e-12, 1e-8, 1e-7, 1e-6, 1e-5, 1e-4, 1e-3, 0.01, 0.1, 1.0)

    val scales: Gen[Double] = Gen.chooseNum(0.001, 2.001)
    val samples: Gen[(Pga3dRotor, Double, Double)] =
      for (
        q <- Pga3dGenerators.normalizedRotors;
        m1 <- scales;
        m2 <- scales
      ) yield (q, m1, m2)

    for (isNormalizedInput <- ArraySeq(false, true);
         isNearPi <- ArraySeq(false, true);
         angle <- angles) {
      val from = Pga3dPlaneCentral(1.0, 0.0, 0.0)

      val to =
        if (isNearPi) Pga3dPlaneCentral(-Math.cos(angle), Math.sin(angle), 0.0)
        else Pga3dPlaneCentral(Math.cos(angle), Math.sin(angle), 0.0)

      forAll(samples, MinSuccessful(1000)) { case (q, rawM1, rawM2) =>
        val qFrom = q.sandwich(from)
        val qTo = q.sandwich(to)

        val m1 = if (isNormalizedInput) 1.0 else rawM1
        val m2 = if (isNormalizedInput) 1.0 else rawM2

        val real = Pga3dRotor.rotation(qFrom * m1, qTo * m2).sandwich(qFrom)
        val err = (real - qTo).norm
        assert(err < 2e-8)
      }
    }
  }

  test("axisX is equal to sandwich(axisX)") {
    val eps = 1e-15
    forAll(Pga3dGenerators.rotors, MinSuccessful(100)) { q =>
      assert((q.axisX - q.sandwich(Pga3dVector(1, 0, 0))).norm < eps)
      assert((q.axisY - q.sandwich(Pga3dVector(0, 1, 0))).norm < eps)
      assert((q.axisZ - q.sandwich(Pga3dVector(0, 0, 1))).norm < eps)
    }

    forAll(Pga3dGenerators.anyMotors, MinSuccessful(100)) { m =>
      assert((m.axisX - m.sandwich(Pga3dVector(1, 0, 0))).norm < eps)
      assert((m.axisY - m.sandwich(Pga3dVector(0, 1, 0))).norm < eps)
      assert((m.axisZ - m.sandwich(Pga3dVector(0, 0, 1))).norm < eps)
    }
  }

  test("rotation along axis for zero rotation is zero") {
    assert(Pga3dRotor.id.restoreRotationInPlane(Pga3dPlaneCentral(1, 1, 1)) == 0.0)
    assert(Pga3dRotor.id.restoreRotationInPlaneX == 0.0)
    assert(Pga3dRotor.id.restoreRotationInPlaneY == 0.0)
    assert(Pga3dRotor.id.restoreRotationInPlaneZ == 0.0)
  }

  test("rotation in X") {
    val q = Pga3dRotor.rotation(Pga3dVector(0, 0, 1), Pga3dVector(0, 1, 0))
    assert(q.restoreRotationInPlane(Pga3dPlaneCentral(1, 0, 0)) == 1.5707963267948963)
    assert(q.restoreRotationInPlane(Pga3dPlaneCentral(-1, 0, 0)) == -1.5707963267948963)
    assert(q.restoreRotationInPlaneX == 1.5707963267948963)
  }

  test("restore rotation with orthogonal err") {
    val err = Pga3dRotor.rotation(Pga3dVector(1, 0, 0), Pga3dVector(0, 1, 0)).log.exp(0.1)
    val q = Pga3dRotor.rotation(Pga3dVector(0, 0, 1), Pga3dVector(0, 1, 0))

    val expected = 1.5707963267948963
    assert(q.restoreRotationInPlaneX == expected)
    assert((err geometric q).restoreRotationInPlaneX == expected)
    assert((q geometric err).restoreRotationInPlaneX == expected)
  }

  test("restore rotor from axes") {
    val eps = 1e-12
    forAll(Pga3dGenerators.normalizedRotors, MinSuccessful(1000)) { q =>
      val restored = Pga3dRotor.fromAxes(q.axisX, q.axisY, q.axisZ)

      val diff1 = (restored - q).normSquare
      val diff2 = (restored + q).normSquare
      assert(Math.min(diff1, diff2) < eps)
    }
  }

  test("restore small rotation around X") {
    val q = Pga3dRotor(Math.cos(0.05), 0, 0, Math.sin(0.05)) // yz component is rotation around X
    val restored = Pga3dRotor.fromAxes(q.axisX, q.axisY, q.axisZ)
    assert((restored - q).norm < 1e-12 || (restored + q).norm < 1e-12)
  }

  test("restore small rotation around Y") {
    val q = Pga3dRotor(Math.cos(0.05), 0, -Math.sin(0.05), 0) // xz component
    val restored = Pga3dRotor.fromAxes(q.axisX, q.axisY, q.axisZ)
    assert((restored - q).norm < 1e-12 || (restored + q).norm < 1e-12)
  }

  test("restore small rotation around Z") {
    val q = Pga3dRotor(Math.cos(0.05), Math.sin(0.05), 0, 0) // xy component
    val restored = Pga3dRotor.fromAxes(q.axisX, q.axisY, q.axisZ)
    assert((restored - q).norm < 1e-12 || (restored + q).norm < 1e-12)
  }

  test("restore 180 degree rotation around X") {
    val q = Pga3dRotor(0, 0, 0, 1) // yz = 1
    val restored = Pga3dRotor.fromAxes(q.axisX, q.axisY, q.axisZ)
    assert((restored - q).norm < 1e-12 || (restored + q).norm < 1e-12)
  }

  test("restore 180 degree rotation around Y") {
    val q = Pga3dRotor(0, 0, 1, 0) // xz = 1
    val restored = Pga3dRotor.fromAxes(q.axisX, q.axisY, q.axisZ)
    assert((restored - q).norm < 1e-12 || (restored + q).norm < 1e-12)
  }

  test("restore 180 degree rotation around Z") {
    val q = Pga3dRotor(0, 1, 0, 0) // xy = 1
    val restored = Pga3dRotor.fromAxes(q.axisX, q.axisY, q.axisZ)
    assert((restored - q).norm < 1e-12 || (restored + q).norm < 1e-12)
  }

  test("fromAxes of imprecise axes is normalized") {
    val errors = Gen.zip(Pga3dGenerators.vectors, Pga3dGenerators.vectors, Pga3dGenerators.vectors)
    forAll(Pga3dGenerators.normalizedRotors, errors, MinSuccessful(1000)) { case (q, (errorX, errorY, errorZ)) =>
      val restored = Pga3dRotor.fromAxes(q.axisX + errorX * 1e-6, q.axisY + errorY * 1e-6, q.axisZ + errorZ * 1e-6)
      assert(Math.abs(restored.norm - 1.0) < 1e-15)
    }
  }

  test("toMatrix3d and toMatrix4d are the matrices of the sandwich") {
    forAll(Pga3dGenerators.rotors, Pga3dGenerators.vectors, Pga3dGenerators.projectivePoints, MinSuccessful(1000)) { (q, v, p) =>
      val moved = q.sandwich(v)
      assert((q.toMatrix3d * matrixFromValues(3, 1)(v.x, v.y, v.z)).equalsWithEps(matrixFromValues(3, 1)(moved.x, moved.y, moved.z), 1e-12))
      val movedPoint = q.sandwich(p)
      val column = q.toMatrix4d * matrixFromValues(4, 1)(p.x, p.y, p.z, p.w)
      assert(column.equalsWithEps(matrixFromValues(4, 1)(movedPoint.x, movedPoint.y, movedPoint.z, movedPoint.w), 1e-12), column.show)
    }
  }

  test("fromMatrix restores the rotation of a rotor and of a motor") {
    forAll(Pga3dGenerators.normalizedMotors, MinSuccessful(1000)) { motor =>
      val q = motor.toRotorUnsafe
      for (m <- ArraySeq(q.toMatrix3d, q.toMatrix4d, motor.toMatrix4d)) {
        val restored = Pga3dRotor.fromMatrix(m)
        assert(Math.min((restored - q).norm, (restored + q).norm) < 1e-14)
      }
    }
  }

  test("fromMatrix of an imprecise matrix is normalized and as precise as the matrix") {
    val errors = Gen.containerOfN[ArraySeq, Double](9, Gen.choose(-1e-6, 1e-6))
    forAll(Pga3dGenerators.normalizedRotors, errors, MinSuccessful(1000)) { (q, error) =>
      val m = q.toMatrix3d
      m.mapWithIndexInplace((value, y, x) => value + error(y * 3 + x))
      val restored = Pga3dRotor.fromMatrix(m)
      assert(Math.abs(restored.norm - 1.0) < 1e-15)
      assert(Math.min((restored - q).norm, (restored + q).norm) < 5e-6)
    }
  }

  private def stretched(q: Pga3dRotor, stretchAxes: Pga3dRotor, stretch: Double*): ArrayView2dFlat[Double] =
    val axes = stretchAxes.toMatrix3d
    q.toMatrix3d * axes * diagonalMatrix(ArrayView1d(stretch.toArray)) * axes.transposed

  test("nearestTo restores the rotation of a scaled and stretched matrix") {
    val scales = Gen.oneOf(1e-3, 0.5, 1.0, 2.0, 1e3)
    val stretch = Gen.choose(0.1, 10.0)
    val stretches = Gen.zip(stretch, stretch, stretch)
    forAll(Pga3dGenerators.normalizedRotors, Pga3dGenerators.normalizedRotors, scales, stretches, MinSuccessful(1000)) { case (q, stretchAxes, scale, (stretchX, stretchY, stretchZ)) =>
      val m = stretched(q, stretchAxes, scale * stretchX, scale * stretchY, scale * stretchZ)
      val homogeneous = identityMatrix(4)
      for (y <- 0 until 3; x <- 0 until 3) homogeneous(y, x) = m(y, x)
      for (restored <- ArraySeq(Pga3dRotor.nearestTo(m), Pga3dRotor.nearestTo(homogeneous), Pga3dRotor.nearestTo(m.transposed).reverse)) {
        assert(Math.min((restored - q).norm, (restored + q).norm) < 1e-13)
      }
    }
  }

  test("nearestTo rejects mirroring, flattened and not finite matrices") {
    forAll(Pga3dGenerators.normalizedRotors, Pga3dGenerators.normalizedRotors, Gen.oneOf(0.0, -1e-3, -1.0), MinSuccessful(1000)) { (q, stretchAxes, last) =>
      assertThrows[IllegalArgumentException](Pga3dRotor.nearestTo(stretched(q, stretchAxes, 2.0, 0.5, last)))
    }
    assertThrows[IllegalArgumentException](Pga3dRotor.nearestTo(Matrix3d(new Array[Double](9))))
    assertThrows[IllegalArgumentException](Pga3dRotor.nearestTo(Matrix3d(Array.fill(9)(Double.NaN))))
  }

  test("nearestTo tells a thin matrix from a flattened or mirroring one at any scale") {
    forAll(Pga3dGenerators.normalizedRotors, Pga3dGenerators.normalizedRotors, Gen.oneOf(1e-100, 1.0, 1e100), MinSuccessful(1000)) { (q, stretchAxes, scale) =>
      for (thin <- ArraySeq(stretched(q, stretchAxes, scale * 1.0, scale * 1.0, scale * 1e-8), stretched(q, stretchAxes, scale * 1.0, scale * 1e-6, scale * 1e-6))) {
        val restored = Pga3dRotor.nearestTo(thin)
        assert(Math.min((restored - q).norm, (restored + q).norm) < 1e-8)
      }
      assertThrows[IllegalArgumentException](Pga3dRotor.nearestTo(stretched(q, stretchAxes, scale * 2.0, scale * 0.5, scale * 1e-10)))
      assertThrows[IllegalArgumentException](Pga3dRotor.nearestTo(stretched(q, stretchAxes, scale * 2.0, scale * 0.5, scale * (-1e-3))))
    }
  }
