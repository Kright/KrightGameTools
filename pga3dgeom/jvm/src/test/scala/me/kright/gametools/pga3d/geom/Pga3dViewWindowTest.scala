package me.kright.gametools.pga3d.geom

import me.kright.gametools.mathutil.MathUtil
import me.kright.gametools.pga3d.{Pga3dGenerators, Pga3dPoint}
import org.scalacheck.Gen
import org.scalatest.funsuite.AnyFunSuiteLike
import org.scalatestplus.scalacheck.ScalaCheckPropertyChecks

import scala.collection.immutable.ArraySeq

class Pga3dViewWindowTest extends AnyFunSuiteLike with ScalaCheckPropertyChecks:
  private val eps = 1e-9
  private val box = Pga3dAABB(Pga3dPoint(-10.0, -10.0, -10.0), Pga3dPoint(10.0, 10.0, 10.0))
  private val rectangles = Pga3dPhysicsGenerators.rectangleWithCenterIn(box)
  private val windows = Pga3dViewGenerators.windows
  private val placesOnRectangle = Gen.choose(-3.0, 3.0)
  private val distances = Gen.choose(0.2, 5.0)

  test("symmetric of a quarter turn and the aspect 2 is 1 up and down and 2 to the sides") {
    assert(Pga3dViewWindow.symmetric(fovY = Math.PI / 2, aspect = 2.0).equalsWithEps(Pga3dViewWindow(-2, 2, -1, 1), 1e-15))
  }

  test("symmetric is finite and open for angles from 1e-300 of a radian to just under a half turn") {
    for (fovY <- ArraySeq(1e-300, 1e-10, Math.toRadians(179.999999)); aspect <- ArraySeq(1e-3, 1.0, 1e3)) {
      val w = Pga3dViewWindow.symmetric(fovY, aspect)
      assert(w.left.isFinite && w.right.isFinite && w.bottom.isFinite && w.top.isFinite, s"$fovY radians, aspect $aspect: $w")
      assert(w.right > w.left && w.top > w.bottom, s"$fovY radians, aspect $aspect: $w")
    }
  }

  test("fromAngles takes the angle of each side to its tangent") {
    val window = Pga3dViewWindow.fromAngles(left = -Math.PI / 4, right = Math.atan(2.0), bottom = Math.atan(0.5), top = Math.atan(3.0))
    assert(window.equalsWithEps(Pga3dViewWindow(-1, 2, 0.5, 3), 1e-12))
  }

  test("the part from -1 to 1 both ways is the window itself, to the bit") {
    forAll(windows, MinSuccessful(1000)) { window =>
      assert(window.part(fromX = -1.0, toX = 1.0, fromY = -1.0, toY = 1.0) == window)
    }
  }

  test("part: the left and the right halves of a picture, and its lower and upper halves, meet in its middle and reach its sides") {
    forAll(windows, MinSuccessful(1000)) { window =>
      val leftHalf = window.part(fromX = -1.0, toX = 0.0, fromY = -1.0, toY = 1.0)
      val rightHalf = window.part(fromX = 0.0, toX = 1.0, fromY = -1.0, toY = 1.0)
      assert(leftHalf.left == window.left && leftHalf.right == rightHalf.left && rightHalf.right == window.right)
      assert(Math.abs(leftHalf.right - (window.left + window.right) / 2) < eps && leftHalf.bottom == window.bottom && leftHalf.top == window.top)
      val lowerHalf = window.part(fromX = -1.0, toX = 1.0, fromY = -1.0, toY = 0.0)
      val upperHalf = window.part(fromX = -1.0, toX = 1.0, fromY = 0.0, toY = 1.0)
      assert(lowerHalf.bottom == window.bottom && lowerHalf.top == upperHalf.bottom && upperHalf.top == window.top)
    }
  }

  test("a part of a part is one part of the window: the coordinates of the inner part taken inside the outer one") {
    val places = Gen.choose(-2.0, 2.0)
    forAll(windows, places, places, places, places, MinSuccessful(1000)) { (window, outerFrom, outerTo, innerFrom, innerTo) =>
      def inOuter(at: Double): Double = MathUtil.interpolate(outerFrom, outerTo, (at + 1.0) / 2)

      val partOfPart = window.part(outerFrom, outerTo, outerFrom, outerTo).part(innerFrom, innerTo, innerFrom, innerTo)
      val direct = window.part(inOuter(innerFrom), inOuter(innerTo), inOuter(innerFrom), inOuter(innerTo))
      assert(partOfPart.equalsWithEps(direct, eps), s"$partOfPart != $direct")
    }
  }

  test("through a rectangle from a point on its axis is the symmetric window of the rectangle's angle and aspect") {
    forAll(rectangles, distances, MinSuccessful(1000)) { (r, distance) =>
      val throughRectangle = Pga3dViewWindow.through(r, r.center + r.normalizedNormal * distance)
      val symmetric = Pga3dViewWindow.symmetric(fovY = 2 * Math.atan(r.halfUp.norm / distance), aspect = r.halfRight.norm / r.halfUp.norm)
      assert(throughRectangle.equalsWithEps(symmetric, eps), s"$throughRectangle != $symmetric")
    }
  }

  test("through: the corners of the rectangle are seen at the corners of the window, for an eye anywhere above the rectangle") {
    forAll(rectangles, placesOnRectangle, placesOnRectangle, distances, MinSuccessful(1000)) { (r, x, y, distance) =>
      val eye = r.pointAt(x, y) + r.normalizedNormal * distance
      val window = Pga3dViewWindow.through(r, eye)
      val right = r.halfRight.normalizedByNorm
      val up = r.halfUp.normalizedByNorm
      for ((cornerX, sideX) <- ArraySeq((-1.0, window.left), (1.0, window.right)); (cornerY, sideY) <- ArraySeq((-1.0, window.bottom), (1.0, window.top))) {
        val toCorner = r.pointAt(cornerX, cornerY) - eye
        assert(Math.abs(toCorner.antiDotI(right) / distance - sideX) < eps, s"the corner ($cornerX, $cornerY)")
        assert(Math.abs(toCorner.antiDotI(up) / distance - sideY) < eps, s"the corner ($cornerX, $cornerY)")
      }
    }
  }

  test("through is the same for a rectangle and an eye moved together by a motor") {
    forAll(rectangles, placesOnRectangle, placesOnRectangle, distances, Pga3dGenerators.normalizedMotors, MinSuccessful(1000)) { (r, x, y, distance, motor) =>
      val eye = r.pointAt(x, y) + r.normalizedNormal * distance
      val moved = Pga3dViewWindow.through(motor.sandwich(r), motor.sandwich(eye).toPointUnsafe)
      assert(moved.equalsWithEps(Pga3dViewWindow.through(r, eye), eps))
    }
  }
