package me.kright.gametools.pga3d.geom

import me.kright.gametools.pga3d.*
import org.scalatest.funsuite.AnyFunSuiteLike
import org.scalatestplus.scalacheck.ScalaCheckPropertyChecks

class Pga3dSandwichOfShapesTest extends AnyFunSuiteLike with ScalaCheckPropertyChecks:
  private val eps = 1e-11

  test("a motor moves the points of a shape") {
    forAll(Pga3dGenerators.normalizedMotors, Pga3dGenerators.points, Pga3dGenerators.points, Pga3dGenerators.points, MinSuccessful(1000)) { (motor, a, b, c) =>
      def moved(p: Pga3dPoint): Pga3dPoint = motor.sandwich(p).toPointUnsafe
      assert(motor.sandwich(Pga3dTriangle(a, b, c)) == Pga3dTriangle(moved(a), moved(b), moved(c)))
      assert(motor.sandwich(Pga3dSphere(a, 0.7)) == Pga3dSphere(moved(a), 0.7))
      assert(motor.sandwich(Pga3dEdge(a, b)) == Pga3dEdge(moved(a), moved(b)))
      assert(motor.sandwich(Pga3dCapsule(a, b, 0.7)) == Pga3dCapsule(moved(a), moved(b), 0.7))
      assert(motor.sandwich(Pga3dCylinder(a, b, 0.7)) == Pga3dCylinder(moved(a), moved(b), 0.7))
    }
  }

  test("a transform, a translator and a rotor act on every shape as their motors") {
    forAll(Pga3dGenerators.normalizedMotors, Pga3dGenerators.points, Pga3dGenerators.points, Pga3dGenerators.points, Pga3dGenerators.normalizedMotors, MinSuccessful(1000)) { (motor, a, b, c, boxMotor) =>
      val transform = Pga3dTransform(motor)
      val translator = motor.toTranslatorAndRotor._1
      val rotor = motor.toRotorUnsafe
      val edge = Pga3dEdge(a, b)
      val triangle = Pga3dTriangle(a, b, c)
      val sphere = Pga3dSphere(a, 0.7)
      val capsule = Pga3dCapsule(a, b, 0.7)
      val box = Pga3dOBB(boxMotor, Pga3dVector(1.0, 2.0, 3.0))
      val cylinder = Pga3dCylinder(a, b, 0.7)
      val rectangle = Pga3dRectangle(center = a, halfRight = b - c, halfUp = c - a)

      assert(transform.sandwich(edge).equalsWithEps(motor.sandwich(edge), eps))
      assert(translator.sandwich(edge).equalsWithEps(translator.toMotor.sandwich(edge), eps))
      assert(rotor.sandwich(edge).equalsWithEps(rotor.toMotor.sandwich(edge), eps))

      assert(transform.sandwich(triangle).equalsWithEps(motor.sandwich(triangle), eps))
      assert(translator.sandwich(triangle).equalsWithEps(translator.toMotor.sandwich(triangle), eps))
      assert(rotor.sandwich(triangle).equalsWithEps(rotor.toMotor.sandwich(triangle), eps))

      assert(transform.sandwich(sphere).equalsWithEps(motor.sandwich(sphere), eps))
      assert(translator.sandwich(sphere).equalsWithEps(translator.toMotor.sandwich(sphere), eps))
      assert(rotor.sandwich(sphere).equalsWithEps(rotor.toMotor.sandwich(sphere), eps))

      assert(transform.sandwich(capsule).equalsWithEps(motor.sandwich(capsule), eps))
      assert(translator.sandwich(capsule).equalsWithEps(translator.toMotor.sandwich(capsule), eps))
      assert(rotor.sandwich(capsule).equalsWithEps(rotor.toMotor.sandwich(capsule), eps))

      assert(transform.sandwich(box).equalsWithEps(motor.sandwich(box), eps))
      assert(translator.sandwich(box).equalsWithEps(translator.toMotor.sandwich(box), eps))
      assert(rotor.sandwich(box).equalsWithEps(rotor.toMotor.sandwich(box), eps))

      assert(transform.sandwich(cylinder).equalsWithEps(motor.sandwich(cylinder), eps))
      assert(translator.sandwich(cylinder).equalsWithEps(translator.toMotor.sandwich(cylinder), eps))
      assert(rotor.sandwich(cylinder).equalsWithEps(rotor.toMotor.sandwich(cylinder), eps))

      assert(transform.sandwich(rectangle).equalsWithEps(motor.sandwich(rectangle), eps))
      assert(translator.sandwich(rectangle).equalsWithEps(translator.toMotor.sandwich(rectangle), eps))
      assert(rotor.sandwich(rectangle).equalsWithEps(rotor.toMotor.sandwich(rectangle), eps))
    }
  }
