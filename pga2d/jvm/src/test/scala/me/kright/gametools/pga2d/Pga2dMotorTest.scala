package me.kright.gametools.pga2d

import org.scalacheck.Gen
import org.scalatest.funsuite.AnyFunSuiteLike
import org.scalatestplus.scalacheck.ScalaCheckPropertyChecks

import scala.collection.immutable.ArraySeq

class Pga2dMotorTest extends AnyFunSuiteLike with ScalaCheckPropertyChecks:
  test("motor renormalization") {
    val one = Pga2dMotor(s = 1.0)

    forAll(Pga2dGenerators.anyMotors.filter(_.bulkNorm > 0.01).map(_.renormalized), MinSuccessful(1000)) { renormalized =>
      val mm = renormalized.geometric(renormalized.reverse)
      assert((mm - one).norm < 5e-15, s"mm = ${mm}")
    }
  }

  test("renormalization is a uniform scale") {
    // renormalized rescales so that motor.geometric(motor.reverse) == 1, i.e. divides by bulkNorm
    forAll(Pga2dGenerators.anyMotors.filter(_.bulkNorm > 0.01), MinSuccessful(1000)) { motor =>
      val expected = motor / motor.bulkNorm
      assert((motor.renormalized - expected).norm < 1e-13)
    }
  }

  test("motor to rotor and translator") {
    forAll(Pga2dGenerators.normalizedMotors, MinSuccessful(1000)) { motor =>
      val (r, t) = motor.toRotorAndTranslator
      val restored = r.geometric(t)
      assert((restored - motor).norm < 1e-15)
    }
  }

  test("motor origin is the image of the center point, for any motor scale") {
    forAll(Pga2dGenerators.normalizedMotors, MinSuccessful(1000)) { motor =>
      val expected = motor.sandwich(Pga2dPoint(0.0, 0.0)).toPoint
      assert((motor.origin - expected).norm < 1e-14)
      assert(((motor * 3.0).origin - expected).norm < 1e-14)
    }
  }

  test("motor to translator and rotor") {
    forAll(Pga2dGenerators.normalizedMotors, MinSuccessful(1000)) { motor =>
      val (t, r) = motor.toTranslatorAndRotor
      val restored = t.geometric(r)
      assert((restored - motor).norm < 1e-15)
    }
  }

  test("normalized motor preserves distance between points") {
    forAll(Pga2dGenerators.normalizedMotors, Pga2dGenerators.points, Pga2dGenerators.points, MinSuccessful(1000)) { (motor, p1, p2) =>
      val d1 = p1.distanceTo(p2)
      val d2 = motor.sandwich(p1).toPoint.distanceTo(motor.sandwich(p2).toPoint)
      assert(Math.abs(d1 - d2) < 1e-9)
    }
  }

  test("motor log exp round trip") {
    forAll(Pga2dGenerators.normalizedMotors, MinSuccessful(1000)) { motor =>
      val restored = motor.log.exp
      val diff1 = (restored - motor).norm
      val diff2 = (restored + motor).norm
      assert(Math.min(diff1, diff2) < 1e-14, s"motor = $motor, restored = $restored")
    }
  }

  test("motor id does nothing") {
    forAll(Pga2dGenerators.points) { p =>
      assert((Pga2dMotor.id.sandwich(p).toMultivector - p.toMultivector).norm < 1e-15)
    }
  }

  test("addVector on motor object") {
    forAll(Pga2dGenerators.vectors, Pga2dGenerators.points) { (v, p) =>
      val motor = Pga2dMotor.addVector(v)
      assert((motor.sandwich(p).toMultivector - (p + v).toMultivector).norm < 1e-14)
    }
  }

  test("toMatrix3d is the matrix of the sandwich") {
    forAll(Pga2dGenerators.anyMotors, Pga2dGenerators.projectivePoints, MinSuccessful(1000)) { (motor, p) =>
      assert((Pga2dMatrix.multiply(motor.toMatrix3d, p) - motor.sandwich(p)).norm < 1e-12)
    }
  }

  test("fromMatrix restores a motor and a transform") {
    forAll(Pga2dGenerators.normalizedMotors, MinSuccessful(1000)) { motor =>
      for (matrix <- ArraySeq(motor.toMatrix3d, Pga2dTransform(motor).toMatrix3d)) {
        val restored = Pga2dMotor.fromMatrix(matrix)
        assert(Math.min((restored - motor).norm, (restored + motor).norm) < 1e-13)
      }
    }
  }

  test("fromMatrix of an imprecise matrix is normalized and keeps the origin") {
    val errors = Gen.containerOfN[ArraySeq, Double](9, Gen.choose(-1e-6, 1e-6))
    forAll(Pga2dGenerators.normalizedMotors, errors, MinSuccessful(1000)) { (motor, error) =>
      val m = motor.toMatrix3d
      m.mapWithIndexInplace((value, y, x) => value + error(y * 3 + x))
      val restored = Pga2dMotor.fromMatrix(m)
      assert(Math.abs(restored.bulkNorm - 1.0) < 1e-15)
      assert((restored.origin - Pga2dPoint(m(0, 2), m(1, 2))).norm < 1e-13)
    }
  }
