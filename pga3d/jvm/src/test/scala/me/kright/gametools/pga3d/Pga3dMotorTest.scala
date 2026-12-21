package me.kright.gametools.pga3d

import me.kright.gametools.matrix.{*, given}
import org.scalatest.funsuite.AnyFunSuiteLike
import org.scalatestplus.scalacheck.ScalaCheckPropertyChecks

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
    forAll(Pga3dGenerators.anyMotors, Pga3dGenerators.projectivePoints) { (motor, p) =>
      val moved = motor.sandwich(p)
      val column = motor.toMatrix4d * matrixFromValues(4, 1)(p.x, p.y, p.z, p.w)
      assert(column.equalsWithEps(matrixFromValues(4, 1)(moved.x, moved.y, moved.z, moved.w), 1e-12), column.show)
    }
  }
