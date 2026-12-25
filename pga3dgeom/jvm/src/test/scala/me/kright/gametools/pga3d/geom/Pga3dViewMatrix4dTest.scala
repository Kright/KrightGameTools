package me.kright.gametools.pga3d.geom

import me.kright.arrayview.ArrayView2d
import me.kright.gametools.matrix.{*, given}
import me.kright.gametools.pga3d.geom.Pga3dMatrix4d.{multiply, multiplyAffine}
import me.kright.gametools.pga3d.{Pga3dGenerators, Pga3dMotor, Pga3dPlane, Pga3dPoint, Pga3dTranslator, Pga3dVector}
import org.scalacheck.Gen
import org.scalatest.funsuite.AnyFunSuiteLike
import org.scalatestplus.scalacheck.ScalaCheckPropertyChecks

import scala.collection.immutable.ArraySeq

class Pga3dViewMatrix4dTest extends AnyFunSuiteLike with ScalaCheckPropertyChecks:
  private val eps = 1e-9
  private val cameras = Pga3dGenerators.normalizedMotors
  private val windows = Pga3dViewGenerators.windows
  private val nears = Gen.choose(0.01, 1.0)
  private val rectangles = Pga3dPhysicsGenerators.rectangleWithCenterIn(Pga3dAABB(Pga3dPoint(-10.0, -10.0, -10.0), Pga3dPoint(10.0, 10.0, 10.0)))
  private val placesOnRectangle = Gen.choose(-3.0, 3.0)
  private val distances = Gen.choose(0.2, 5.0)
  private val rectanglesAndEyes =
    for (r <- rectangles; x <- placesOnRectangle; y <- placesOnRectangle; distance <- distances)
      yield (r, r.pointAt(x, y) + r.normalizedNormal * distance)

  private val boxesInView =
    val coordinates = Gen.choose(-50.0, 50.0)
    val sizes = Gen.choose(0.1, 500.0)
    for (x <- coordinates; y <- coordinates; z <- coordinates; sizeX <- sizes; sizeY <- sizes; sizeZ <- sizes)
      yield Pga3dAABB(Pga3dPoint(x, y, z), Pga3dPoint(x + sizeX, y + sizeY, z + sizeZ))

  private def viewOf(camera: Pga3dMotor): ArrayView2d[Double] =
    Pga3dViewMatrix4d.view(camera.origin, forward = -camera.axisZ, up = camera.axisY)

  private def pointSeenBy(camera: Pga3dMotor, x: Double, y: Double, distance: Double): Pga3dPoint =
    camera.sandwich(Pga3dPoint(x, y, -distance)).toPointUnsafe

  test("view: the eye goes to the origin, forward to -z, up to +y; looking along +x with z up, -y is to the right") {
    val eye = Pga3dPoint(1, 2, 3)
    val view = Pga3dViewMatrix4d.view(eye, forward = Pga3dVector.x, up = Pga3dVector.z)
    assert(multiplyAffine(view, eye).equalsWithEps(Pga3dPoint(0, 0, 0), eps))
    assert(multiplyAffine(view, Pga3dPoint(6, 2, 3)).equalsWithEps(Pga3dPoint(0, 0, -5), eps))
    assert(multiplyAffine(view, Pga3dPoint(1, 2, 8)).equalsWithEps(Pga3dPoint(0, 5, 0), eps))
    assert(multiplyAffine(view, Pga3dPoint(1, 0, 3)).equalsWithEps(Pga3dPoint(2, 0, 0), eps))
  }

  test("view from the origin of a motor along its -z with its y up is the inverse of the motor's matrix") {
    forAll(cameras, MinSuccessful(1000)) { camera =>
      val cameraInView = viewOf(camera) * camera.toMatrix4d
      assert(cameraInView.equalsWithEps(identityMatrix(4), eps), cameraInView.show)
    }
  }

  test("view does not depend on the lengths of forward and up, nor on up leaning along forward") {
    val lengths = Gen.choose(0.01, 100.0)
    forAll(cameras, lengths, lengths, Gen.choose(-2.0, 2.0), MinSuccessful(1000)) { (camera, forwardLength, upLength, lean) =>
      val forward = -camera.axisZ * forwardLength
      val view = Pga3dViewMatrix4d.view(camera.origin, forward = forward, up = camera.axisY * upLength + forward * lean)
      assert(view.equalsWithEps(viewOf(camera), eps), view.show)
    }
  }

  test("perspective: w is the distance along the view's axis and the depth is near / w") {
    forAll(windows, nears, Gen.choose(-2.0, 2.0), Gen.choose(-2.0, 2.0), Gen.choose(-1000.0, 100.0), MinSuccessful(1000)) { (window, near, x, y, z) =>
      val clip = multiply(Pga3dViewMatrix4d.perspective(window, near), Pga3dPoint(x, y, z))
      assert(clip.w == -z && clip.z == near)
    }
  }

  test("perspective: the sides of the window are at -1 and 1 of the picture at any distance") {
    forAll(windows, Gen.choose(0.1, 1000.0), MinSuccessful(1000)) { (window, distance) =>
      val projection = Pga3dViewMatrix4d.perspective(window, near = 0.1)
      val leftBottom = multiply(projection, Pga3dPoint(window.left * distance, window.bottom * distance, -distance)).toPoint
      val rightTop = multiply(projection, Pga3dPoint(window.right * distance, window.top * distance, -distance)).toPoint
      assert(Math.abs(leftBottom.x + 1) < eps && Math.abs(leftBottom.y + 1) < eps, s"$window at $distance: $leftBottom")
      assert(Math.abs(rightTop.x - 1) < eps && Math.abs(rightTop.y - 1) < eps, s"$window at $distance: $rightTop")
    }
  }

  test("perspective of a symmetric window is finite for angles from 1e-300 of a radian to just under a half turn") {
    for (fovY <- ArraySeq(1e-300, 1e-10, Math.toRadians(179.999999)); aspect <- ArraySeq(1e-3, 1.0, 1e3)) {
      val projection = Pga3dViewMatrix4d.perspective(Pga3dViewWindow.symmetric(fovY, aspect), near = 0.1)
      assert(projection.data.forall(_.isFinite), s"$fovY radians, aspect $aspect")
    }
  }

  test("orthographic: the min corner of the box goes to (-1, -1) with the depth 0, the max corner to (1, 1) with the depth 1, w is 1") {
    forAll(boxesInView, MinSuccessful(1000)) { box =>
      val projection = Pga3dViewMatrix4d.orthographic(box)
      val atMin = multiply(projection, box.min)
      val atMax = multiply(projection, box.max)
      assert(atMin.w == 1.0 && atMax.w == 1.0)
      assert(atMin.toPointUnsafe.equalsWithEps(Pga3dPoint(-1.0, -1.0, 0.0), eps), s"$atMin")
      assert(atMax.toPointUnsafe.equalsWithEps(Pga3dPoint(1.0, 1.0, 1.0), eps), s"$atMax")
    }
  }

  test("the projections do not mirror: their determinants are positive") {
    forAll(windows, nears, boxesInView, MinSuccessful(1000)) { (window, near, box) =>
      assert(Pga3dViewMatrix4d.perspective(window, near).determinant > 0.0)
      assert(Pga3dViewMatrix4d.orthographic(box).determinant > 0.0)
    }
  }

  test("the inverse of projection * view takes the place in the picture and the depth of a point back to the point, for an eye 1e5 from the origin") {
    val farCameras = Pga3dGenerators.normalizedRotors.map(rotor => Pga3dTranslator.addVector(Pga3dVector(1e5, 0, 0)).geometric(rotor))
    forAll(farCameras, windows, Gen.choose(0.05, 500.0), Gen.choose(-0.3, 0.3), Gen.choose(-0.3, 0.3), MinSuccessful(1000)) { (camera, window, distance, x, y) =>
      val viewProj = Pga3dViewMatrix4d.perspective(window, near = 0.05) * viewOf(camera)
      val p = pointSeenBy(camera, x * distance, y * distance, distance)
      val back = multiply(viewProj.inverted, multiply(viewProj, p).toPoint).toPoint
      assert((back - p).norm < 1e-6 * distance, s"$back for $p at $distance from the eye")
    }
  }

  test("viewVolume of perspective: the left, right, bottom and top sides and the near plane, with unit normals into the volume") {
    val projection = Pga3dViewMatrix4d.perspective(Pga3dViewWindow.symmetric(fovY = Math.PI / 2, aspect = 1.0), near = 0.1)
    val planes = Pga3dViewMatrix4d.viewVolume(projection).planes
    val h = Math.sqrt(0.5)
    val expected = ArraySeq(Pga3dPlane(h, 0, -h, 0), Pga3dPlane(-h, 0, -h, 0), Pga3dPlane(0, h, -h, 0), Pga3dPlane(0, -h, -h, 0), Pga3dPlane(0, 0, -1, -0.1))
    assert(planes.size == 5)
    for (i <- 0 until 5) {
      assert(planes(i).equalsWithEps(expected(i), 1e-12), s"the plane $i: ${planes(i)}")
    }
  }

  test("viewVolume of perspective * view: a point is in exactly when it is seen through the window beyond the near plane") {
    var inside = 0
    var outside = 0
    val tangents = Gen.choose(-3.0, 3.0)
    forAll(cameras, windows, nears, tangents, tangents, Gen.choose(-5.0, 50.0), MinSuccessful(1000)) { (camera, window, near, x, y, distance) =>
      val volume = Pga3dViewMatrix4d.viewVolume(Pga3dViewMatrix4d.perspective(window, near) * viewOf(camera))
      val margins = ArraySeq(x - window.left, window.right - x, y - window.bottom, window.top - y, distance - near)
      whenever(margins.forall(margin => Math.abs(margin) > 1e-6)) {
        val expected = margins.forall(_ > 0.0)
        assert(volume.planes.size == 5)
        assert(volume.contains(pointSeenBy(camera, x * distance, y * distance, distance)) == expected, s"margins $margins")
        if (expected) inside += 1 else outside += 1
      }
    }
    assert(inside > 30 && outside > 30, s"$inside points inside and $outside outside: both cases are met")
  }

  test("viewVolume of orthographic from above is the box that is seen; its far side is the sixth plane") {
    val volume = Pga3dViewMatrix4d.viewVolume(
      Pga3dViewMatrix4d.orthographic(Pga3dAABB(Pga3dPoint(-20, -10, -150), Pga3dPoint(20, 10, -5))) *
        Pga3dViewMatrix4d.view(Pga3dPoint(0, 100, 0), forward = -Pga3dVector.y, up = Pga3dVector.z)
    )
    assert(volume.contains(Pga3dPoint(0, 0, 0)) && volume.contains(Pga3dPoint(19, 94, 9)) && volume.contains(Pga3dPoint(-19, -49, -9)))
    assert(!volume.contains(Pga3dPoint(21, 0, 0)) && !volume.contains(Pga3dPoint(-21, 0, 0)))
    assert(!volume.contains(Pga3dPoint(0, 0, 11)) && !volume.contains(Pga3dPoint(0, 0, -11)))
    assert(!volume.contains(Pga3dPoint(0, 96, 0)) && !volume.contains(Pga3dPoint(0, -51, 0)))
    assert(volume.planes.size == 6 && volume.planes(5).equalsWithEps(Pga3dPlane(0, 1, 0, 50), 1e-12), s"${volume.planes(5)}")
  }

  test("viewVolume of a matrix of NaN, of infinities or of zeros has no planes") {
    for (value <- ArraySeq(Double.NaN, Double.PositiveInfinity, Double.NegativeInfinity, 0.0)) {
      assert(Pga3dViewMatrix4d.viewVolume(Matrix4d(Array.fill(16)(value))).planes.size == 0, s"a matrix of $value")
    }
  }

  test("viewThrough: the eye is the origin, the rectangle's right and up are along +x and +y, its plane is ahead at the eye's distance from it") {
    forAll(rectanglesAndEyes, MinSuccessful(1000)) { case (r, eye) =>
      val view = Pga3dViewMatrix4d.viewThrough(r, eye)
      assert(multiplyAffine(view, eye).equalsWithEps(Pga3dPoint(0, 0, 0), eps))
      assert(multiplyAffine(view, r.halfRight).equalsWithEps(Pga3dVector(r.halfRight.norm, 0, 0), eps))
      assert(multiplyAffine(view, r.halfUp).equalsWithEps(Pga3dVector(0, r.halfUp.norm, 0), eps))
      assert(Math.abs(multiplyAffine(view, r.center).z + (eye v r.normalizedPlane)) < eps)
    }
  }

  test("viewThrough with the window through the same rectangle and eye: a point is drawn where the line from the eye to it crosses the rectangle") {
    forAll(rectanglesAndEyes, placesOnRectangle, placesOnRectangle, Gen.choose(0.1, 30.0), MinSuccessful(1000)) { case ((r, eye), x, y, partOfWay) =>
      val viewProj = Pga3dViewMatrix4d.perspective(Pga3dViewWindow.through(r, eye), near = 0.05) * Pga3dViewMatrix4d.viewThrough(r, eye)
      val clip = multiply(viewProj, eye + (r.pointAt(x, y) - eye) * partOfWay)
      assert(Math.abs(clip.x / clip.w - x) < 1e-8 && Math.abs(clip.y / clip.w - y) < 1e-8, s"($x, $y) at $partOfWay of the way: $clip")
      assert(Math.abs(clip.w - (eye v r.normalizedPlane) * partOfWay) < 1e-8, s"$clip")
    }
  }

  test("a mirror: a thing is drawn where the eye sees its reflection on the glass, mirrored across, and the glass is the near plane") {
    forAll(rectangles, distances, distances, placesOnRectangle, placesOnRectangle, MinSuccessful(1000)) { (glass, eyeAboveGlass, thingAboveGlass, thingX, thingY) =>
      val eye = glass.pointAt(0.3, -0.7) + glass.normalizedNormal * eyeAboveGlass
      val imageOfEye = glass.plane.sandwich(eye).toPoint
      val fromBehind = glass.copy(halfRight = -glass.halfRight)
      val viewProj = Pga3dViewMatrix4d.perspective(Pga3dViewWindow.through(fromBehind, imageOfEye), near = eye v glass.normalizedPlane) *
        Pga3dViewMatrix4d.viewThrough(fromBehind, imageOfEye)

      val thing = glass.pointAt(thingX, thingY) + glass.normalizedNormal * thingAboveGlass
      val reflection = glass.plane.sandwich(thing).toPoint
      val onGlass = eye + (reflection - eye) * (eyeAboveGlass / (eyeAboveGlass + thingAboveGlass))
      val x = (onGlass - glass.center).antiDotI(glass.halfRight) / glass.halfRight.normSquare
      val y = (onGlass - glass.center).antiDotI(glass.halfUp) / glass.halfUp.normSquare
      val drawn = multiply(viewProj, thing).toPoint
      assert(Math.abs(drawn.x + x) < 1e-7 && Math.abs(drawn.y - y) < 1e-7, s"$drawn, on the glass at ($x, $y)")
      assert(Math.abs(multiply(viewProj, onGlass).toPoint.z - 1.0) < eps)
    }
  }
