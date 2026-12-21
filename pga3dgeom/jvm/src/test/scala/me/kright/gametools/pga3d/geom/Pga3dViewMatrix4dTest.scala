package me.kright.gametools.pga3d.geom

import me.kright.arrayview.ArrayView2d
import me.kright.gametools.matrix.{*, given}
import me.kright.gametools.pga3d.geom.Pga3dMatrix4d.{multiply, multiplyAffine}
import me.kright.gametools.pga3d.{Pga3dGenerators, Pga3dMotor, Pga3dPoint, Pga3dTranslator, Pga3dVector}
import org.scalacheck.Gen
import org.scalatest.funsuite.AnyFunSuiteLike
import org.scalatestplus.scalacheck.ScalaCheckPropertyChecks

import scala.collection.immutable.ArraySeq

class Pga3dViewMatrix4dTest extends AnyFunSuiteLike with ScalaCheckPropertyChecks:
  private val eps = 1e-9
  private val cameras = Pga3dGenerators.normalizedMotors
  private val windows = Pga3dViewGenerators.windows
  private val nears = Gen.choose(0.01, 1.0)

  private def viewAlongZ(camera: Pga3dMotor): ArrayView2d[Double] =
    Pga3dViewMatrix4d.view(camera.origin, forward = camera.axisZ, up = camera.axisY)

  private def pointInViewAlongZ(camera: Pga3dMotor, x: Double, y: Double, z: Double): Pga3dPoint =
    camera.sandwich(Pga3dPoint(-x, y, z)).toPointUnsafe

  test("view: the eye goes to the origin, forward to +z, up to +y; looking along -z with y up, +x is to the right") {
    val eye = Pga3dPoint(1, 2, 3)
    val view = Pga3dViewMatrix4d.view(eye, forward = -Pga3dVector.z, up = Pga3dVector.y)
    assert(multiplyAffine(view, eye).equalsWithEps(Pga3dPoint(0, 0, 0), eps))
    assert(multiplyAffine(view, Pga3dPoint(1, 2, -2)).equalsWithEps(Pga3dPoint(0, 0, 5), eps))
    assert(multiplyAffine(view, Pga3dPoint(1, 7, 3)).equalsWithEps(Pga3dPoint(0, 5, 0), eps))
    assert(multiplyAffine(view, Pga3dPoint(3, 2, 3)).equalsWithEps(Pga3dPoint(2, 0, 0), eps))
  }

  test("view from the origin of a motor along its z with its y up is the inverse of the motor's matrix with x mirrored") {
    val mirrorOfX = Matrix4d(Array[Double](-1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1))
    forAll(cameras) { camera =>
      val cameraInView = viewAlongZ(camera) * camera.toMatrix4d
      assert(cameraInView.equalsWithEps(mirrorOfX, eps), cameraInView.show)
    }
  }

  test("view does not depend on the lengths of forward and up, nor on up leaning along forward") {
    val lengths = Gen.choose(0.01, 100.0)
    forAll(cameras, lengths, lengths, Gen.choose(-2.0, 2.0)) { (camera, forwardLength, upLength, lean) =>
      val forward = camera.axisZ * forwardLength
      val view = Pga3dViewMatrix4d.view(camera.origin, forward = forward, up = camera.axisY * upLength + forward * lean)
      assert(view.equalsWithEps(viewAlongZ(camera), eps), view.show)
    }
  }

  test("perspective: w is the distance along the view's axis and the depth is near / w") {
    forAll(windows, nears, Gen.choose(-2.0, 2.0), Gen.choose(-2.0, 2.0), Gen.choose(-100.0, 1000.0)) { (window, near, x, y, z) =>
      val clip = multiply(Pga3dViewMatrix4d.perspective(window, near), Pga3dPoint(x, y, z))
      assert(clip.w == z && clip.z == near)
    }
  }

  test("perspective: the sides of the window are at -1 and 1 of the picture at any distance") {
    forAll(windows, Gen.choose(0.1, 1000.0)) { (window, z) =>
      val projection = Pga3dViewMatrix4d.perspective(window, near = 0.1)
      val leftBottom = multiply(projection, Pga3dPoint(window.left * z, window.bottom * z, z)).toPoint
      val rightTop = multiply(projection, Pga3dPoint(window.right * z, window.top * z, z)).toPoint
      assert(Math.abs(leftBottom.x + 1) < eps && Math.abs(leftBottom.y + 1) < eps, s"$window at $z: $leftBottom")
      assert(Math.abs(rightTop.x - 1) < eps && Math.abs(rightTop.y - 1) < eps, s"$window at $z: $rightTop")
    }
  }

  test("perspective of a symmetric window is finite for angles from 1e-300 of a radian to just under a half turn") {
    for (fovY <- ArraySeq(1e-300, 1e-10, Math.toRadians(179.999999)); aspect <- ArraySeq(1e-3, 1.0, 1e3)) {
      val projection = Pga3dViewMatrix4d.perspective(Pga3dViewWindow.symmetric(fovY, aspect), near = 0.1)
      assert(projection.data.forall(_.isFinite), s"$fovY radians, aspect $aspect")
    }
  }

  test("orthographic: the min corner of the box goes to (-1, -1) with the depth 1, the max corner to (1, 1) with the depth 0, w is 1") {
    val coordinates = Gen.choose(-50.0, 50.0)
    val sizes = Gen.choose(0.1, 500.0)
    val boxes = for (x <- coordinates; y <- coordinates; z <- coordinates; sizeX <- sizes; sizeY <- sizes; sizeZ <- sizes)
      yield Pga3dAABB(Pga3dPoint(x, y, z), Pga3dPoint(x + sizeX, y + sizeY, z + sizeZ))
    forAll(boxes) { box =>
      val projection = Pga3dViewMatrix4d.orthographic(box)
      val atMin = multiply(projection, box.min)
      val atMax = multiply(projection, box.max)
      assert(atMin.w == 1.0 && atMax.w == 1.0)
      assert(atMin.toPointUnsafe.equalsWithEps(Pga3dPoint(-1.0, -1.0, 1.0), eps), s"$atMin")
      assert(atMax.toPointUnsafe.equalsWithEps(Pga3dPoint(1.0, 1.0, 0.0), eps), s"$atMax")
    }
  }

  test("the inverse of projection * view takes the place in the picture and the depth of a point back to the point, for an eye 1e5 from the origin") {
    val farCameras = Pga3dGenerators.normalizedRotors.map(rotor => Pga3dTranslator.addVector(Pga3dVector(1e5, 0, 0)).geometric(rotor))
    forAll(farCameras, windows, Gen.choose(0.05, 500.0), Gen.choose(-0.3, 0.3), Gen.choose(-0.3, 0.3)) { (camera, window, distance, x, y) =>
      val viewProj = Pga3dViewMatrix4d.perspective(window, near = 0.05) * viewAlongZ(camera)
      val p = pointInViewAlongZ(camera, x * distance, y * distance, distance)
      val back = multiply(viewProj.inverted, multiply(viewProj, p).toPoint).toPoint
      assert((back - p).norm < 1e-6 * distance, s"$back for $p at $distance from the eye")
    }
  }
