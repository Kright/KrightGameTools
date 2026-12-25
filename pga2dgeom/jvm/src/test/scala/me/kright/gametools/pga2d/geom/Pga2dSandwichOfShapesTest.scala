package me.kright.gametools.pga2d.geom

import me.kright.gametools.pga2d.*
import org.scalatest.funsuite.AnyFunSuiteLike
import org.scalatestplus.scalacheck.ScalaCheckPropertyChecks

class Pga2dSandwichOfShapesTest extends AnyFunSuiteLike with ScalaCheckPropertyChecks:
  private val eps = 1e-11

  test("a motor moves the points of a shape") {
    forAll(Pga2dGenerators.normalizedMotors, Pga2dGenerators.points, Pga2dGenerators.points, Pga2dGenerators.points, MinSuccessful(1000)) { (motor, a, b, c) =>
      def moved(p: Pga2dPoint): Pga2dPoint = motor.sandwich(p).toPointUnsafe
      assert(motor.sandwich(Pga2dTriangle(a, b, c)) == Pga2dTriangle(moved(a), moved(b), moved(c)))
      assert(motor.sandwich(Pga2dCircle(a, 0.7)) == Pga2dCircle(moved(a), 0.7))
      assert(motor.sandwich(Pga2dEdge(a, b)) == Pga2dEdge(moved(a), moved(b)))
      assert(motor.sandwich(Pga2dCapsule(a, b, 0.7)) == Pga2dCapsule(moved(a), moved(b), 0.7))
    }
  }

  test("a transform, a translator and a rotor act on every shape as their motors") {
    forAll(Pga2dGenerators.normalizedMotors, Pga2dGenerators.points, Pga2dGenerators.points, Pga2dGenerators.points, Pga2dGenerators.normalizedMotors, MinSuccessful(1000)) { (motor, a, b, c, boxMotor) =>
      val transform = Pga2dTransform(motor)
      val translator = motor.toTranslatorAndRotor._1
      val rotor = motor.toRotorUnsafe
      val edge = Pga2dEdge(a, b)
      val triangle = Pga2dTriangle(a, b, c)
      val circle = Pga2dCircle(a, 0.7)
      val capsule = Pga2dCapsule(a, b, 0.7)
      val box = Pga2dOBB(boxMotor, Pga2dVector(1.0, 2.0))

      assert(transform.sandwich(edge).equalsWithEps(motor.sandwich(edge), eps))
      assert(translator.sandwich(edge).equalsWithEps(translator.toMotor.sandwich(edge), eps))
      assert(rotor.sandwich(edge).equalsWithEps(rotor.toMotor.sandwich(edge), eps))

      assert(transform.sandwich(triangle).equalsWithEps(motor.sandwich(triangle), eps))
      assert(translator.sandwich(triangle).equalsWithEps(translator.toMotor.sandwich(triangle), eps))
      assert(rotor.sandwich(triangle).equalsWithEps(rotor.toMotor.sandwich(triangle), eps))

      assert(transform.sandwich(circle).equalsWithEps(motor.sandwich(circle), eps))
      assert(translator.sandwich(circle).equalsWithEps(translator.toMotor.sandwich(circle), eps))
      assert(rotor.sandwich(circle).equalsWithEps(rotor.toMotor.sandwich(circle), eps))

      assert(transform.sandwich(capsule).equalsWithEps(motor.sandwich(capsule), eps))
      assert(translator.sandwich(capsule).equalsWithEps(translator.toMotor.sandwich(capsule), eps))
      assert(rotor.sandwich(capsule).equalsWithEps(rotor.toMotor.sandwich(capsule), eps))

      assert(transform.sandwich(box).equalsWithEps(motor.sandwich(box), eps))
      assert(translator.sandwich(box).equalsWithEps(translator.toMotor.sandwich(box), eps))
      assert(rotor.sandwich(box).equalsWithEps(rotor.toMotor.sandwich(box), eps))
    }
  }
