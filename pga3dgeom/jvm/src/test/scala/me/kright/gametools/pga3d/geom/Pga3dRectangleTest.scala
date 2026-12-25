package me.kright.gametools.pga3d.geom

import me.kright.gametools.pga3d.{Pga3dGenerators, Pga3dPlane, Pga3dPoint, Pga3dVector}
import org.scalacheck.Gen
import org.scalatest.funsuite.AnyFunSuiteLike
import org.scalatestplus.scalacheck.ScalaCheckPropertyChecks

import scala.collection.immutable.ArraySeq

class Pga3dRectangleTest extends AnyFunSuiteLike with ScalaCheckPropertyChecks:
  private val eps = 1e-12
  private val box = Pga3dAABB(Pga3dPoint(-10.0, -10.0, -10.0), Pga3dPoint(10.0, 10.0, 10.0))
  private val rectangles = Pga3dPhysicsGenerators.rectangleWithCenterIn(box)
  private val coordinates = Pga3dVectorMathGenerators.doubleInRange(-2.0, 2.0)

  test("halfRight along x and halfUp along y: the normal is along z, the vertices go from the lower left counterclockwise") {
    val r = Pga3dRectangle(Pga3dPoint(1, 2, 3), halfRight = Pga3dVector.x * 0.5, halfUp = Pga3dVector.y * 0.25)
    assert(r.normal == Pga3dVector.z * 0.125)
    assert(r.normalizedNormal == Pga3dVector.z)
    assert(r.plane == Pga3dPlane(0, 0, 0.125, -0.375))
    assert(r.pointAt(0, 0) == r.center)
    assert(r.pointAt(1, 0) == Pga3dPoint(1.5, 2, 3))
    assert(r.pointAt(0, 1) == Pga3dPoint(1, 2.25, 3))
    assert(r.vertices.sameElements(ArraySeq(Pga3dPoint(0.5, 1.75, 3), Pga3dPoint(1.5, 1.75, 3), Pga3dPoint(1.5, 2.25, 3), Pga3dPoint(0.5, 2.25, 3))))
  }

  test("the vertices go counterclockwise around the normal") {
    forAll(rectangles, MinSuccessful(1000)) { r =>
      val v = r.vertices
      for (i <- 0 until 4) {
        val turn = Pga3dVector.crossRightHanded(v((i + 1) % 4) - v(i), v((i + 2) % 4) - v((i + 1) % 4))
        assert((turn.normalizedByNorm - r.normalizedNormal).norm < 1e-9, s"the vertex ${i + 1} of $r")
      }
    }
  }

  test("a point at a height above the rectangle, along its normal, is at that height from normalizedPlane") {
    forAll(rectangles, coordinates, coordinates, Gen.choose(-5.0, 5.0), MinSuccessful(1000)) { (r, x, y, height) =>
      val p = r.pointAt(x, y) + r.normalizedNormal * height
      assert(Math.abs((p v r.normalizedPlane) - height) < 1e-9)
    }
  }

  test("toAABB is the box of the vertices") {
    forAll(rectangles, MinSuccessful(1000)) { r =>
      assert(r.toAABB.equalsWithEps(Pga3dAABB(ArraySeq.unsafeWrapArray(r.vertices)), eps), s"$r")
    }
  }

  test("sandwich moves every point of the rectangle as the motor does; a rotor and a translator act as their motors") {
    forAll(rectangles, Pga3dGenerators.normalizedMotors, coordinates, coordinates, MinSuccessful(1000)) { (r, motor, x, y) =>
      assert(motor.sandwich(r).pointAt(x, y).equalsWithEps(motor.sandwich(r.pointAt(x, y)).toPointUnsafe, 1e-9))

      val (rotor, translator) = motor.toRotorAndTranslator
      assert(rotor.sandwich(r).equalsWithEps(rotor.toMotor.sandwich(r), eps))
      assert(translator.sandwich(r).equalsWithEps(translator.toMotor.sandwich(r), eps))
    }
  }
