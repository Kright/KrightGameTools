package me.kright.gametools.pga3d

import me.kright.gametools.matrix.{*, given}
import org.scalacheck.Gen
import org.scalatest.funsuite.AnyFunSuiteLike
import org.scalatestplus.scalacheck.ScalaCheckPropertyChecks

import scala.collection.immutable.ArraySeq

class Pga3dMotorTest extends AnyFunSuiteLike with ScalaCheckPropertyChecks:
  test("motor renormalization") {
    val one = Pga3dMotor(s = 1.0)

    forAll(Pga3dGenerators.anyMotors.filter(_.bulkNorm > 0.01).map(_.renormalized), MinSuccessful(1000)) { renormalized =>
      val mm = renormalized.geometric(renormalized.reverse)
      assert((mm - one).norm < 5e-15, s"mm = ${mm}")
    }
  }

  test("motor to rotor and translator") {
    forAll(Pga3dGenerators.normalizedMotors, MinSuccessful(1000)) { motor =>
      val (q, m) = motor.toRotorAndTranslator
      val restored = q.geometric(m)
      assert((restored - motor).norm < 1e-15)
    }
  }

  test("motor origin is the image of the center point, for any motor scale") {
    forAll(Pga3dGenerators.normalizedMotors, MinSuccessful(1000)) { motor =>
      val expected = motor.sandwich(Pga3dPoint(0.0, 0.0, 0.0)).toPoint
      assert((motor.origin - expected).norm < 1e-14)
      assert(((motor * 3.0).origin - expected).norm < 1e-14)
    }
  }

  test("motor to translator and rotor") {
    forAll(Pga3dGenerators.normalizedMotors, MinSuccessful(1000)) { motor =>
      val (t, q) = motor.toTranslatorAndRotor
      val restored = t.geometric(q)
      assert((restored - motor).norm < 1e-15)
    }
  }

  test("toMatrix4d is the matrix of the sandwich") {
    forAll(Pga3dGenerators.anyMotors, Pga3dGenerators.projectivePoints, MinSuccessful(1000)) { (motor, p) =>
      val moved = motor.sandwich(p)
      val column = motor.toMatrix4d * matrixFromValues(4, 1)(p.x, p.y, p.z, p.w)
      assert(column.equalsWithEps(matrixFromValues(4, 1)(moved.x, moved.y, moved.z, moved.w), 1e-12), column.show)
    }
  }

  test("fromMatrix restores a motor and a transform") {
    forAll(Pga3dGenerators.normalizedMotors, MinSuccessful(1000)) { motor =>
      for (matrix <- ArraySeq(motor.toMatrix4d, Pga3dTransform(motor).toMatrix4d)) {
        val restored = Pga3dMotor.fromMatrix(matrix)
        assert(Math.min((restored - motor).norm, (restored + motor).norm) < 1e-13)
      }
    }
  }

  test("fromMatrix of an imprecise matrix is normalized and keeps the origin") {
    val errors = Gen.containerOfN[ArraySeq, Double](16, Gen.choose(-1e-6, 1e-6))
    forAll(Pga3dGenerators.normalizedMotors, errors, MinSuccessful(1000)) { (motor, error) =>
      val m = motor.toMatrix4d
      m.mapWithIndexInplace((value, y, x) => value + error(y * 4 + x))
      val restored = Pga3dMotor.fromMatrix(m)
      assert(Math.abs(restored.bulkNorm - 1.0) < 1e-15)
      assert((restored.origin - Pga3dPoint(m(0, 3), m(1, 3), m(2, 3))).norm < 1e-13)
    }
  }
