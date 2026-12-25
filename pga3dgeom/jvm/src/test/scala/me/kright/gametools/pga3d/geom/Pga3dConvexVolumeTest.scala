package me.kright.gametools.pga3d.geom

import me.kright.gametools.pga3d.{Pga3dGenerators, Pga3dPlane, Pga3dPoint}
import org.scalacheck.Gen
import org.scalatest.funsuite.AnyFunSuiteLike
import org.scalatestplus.scalacheck.ScalaCheckPropertyChecks

import scala.collection.immutable.ArraySeq

class Pga3dConvexVolumeTest extends AnyFunSuiteLike with ScalaCheckPropertyChecks:
  private val box = Pga3dAABB(Pga3dPoint(-2.0, -2.0, -2.0), Pga3dPoint(2.0, 2.0, 2.0))
  private val unitVectors = Pga3dGenerators.vectors.filter(_.norm > 1e-3).map(_.normalizedByNorm)
  private val normalizedPlanes = Pga3dGenerators.planes.filter(_.bulkNorm > 1e-3).map(_.normalizedByBulk)
  private val insideCube = Pga3dPhysicsGenerators.pointIn(Pga3dAABB(Pga3dPoint(-1.0, -1.0, -1.0), Pga3dPoint(1.0, 1.0, 1.0)))

  private def planesUpTo(count: Int): Gen[ArraySeq[Pga3dPlane]] =
    Gen.choose(1, count).flatMap(n => Gen.containerOfN[ArraySeq, Pga3dPlane](n, normalizedPlanes))

  private val cubeOfHalfSize1 = Pga3dConvexVolume(ArraySeq(
    Pga3dPlane(1.0, 0.0, 0.0, 1.0),
    Pga3dPlane(-1.0, 0.0, 0.0, 1.0),
    Pga3dPlane(0.0, 1.0, 0.0, 1.0),
    Pga3dPlane(0.0, -1.0, 0.0, 1.0),
    Pga3dPlane(0.0, 0.0, 1.0, 1.0),
    Pga3dPlane(0.0, 0.0, -1.0, 1.0),
  ))

  test("contains: the plane (0, 0, 1, -2) keeps the half-space z >= 2") {
    val above = Pga3dConvexVolume(ArraySeq(Pga3dPlane(0.0, 0.0, 1.0, -2.0)))
    assert(above.contains(Pga3dPoint(5.0, -7.0, 3.0)))
    assert(above.contains(Pga3dPoint(5.0, -7.0, 2.0)))
    assert(!above.contains(Pga3dPoint(5.0, -7.0, 1.0)))
  }

  test("contains: a point with a NaN coordinate is out") {
    assert(!cubeOfHalfSize1.contains(Pga3dPoint(Double.NaN, 0.0, 0.0)))
  }

  test("contains: a point 0.1 outside a face of a cube is out and 0.1 inside is in, at every face") {
    for (axis <- 0 until 3; side <- ArraySeq(-1.0, 1.0)) {
      val c = Array(0.3, -0.2, 0.1)
      c(axis) = side * 1.1
      assert(!cubeOfHalfSize1.contains(Pga3dPoint(c(0), c(1), c(2))), s"axis $axis, side $side")
      c(axis) = side * 0.9
      assert(cubeOfHalfSize1.contains(Pga3dPoint(c(0), c(1), c(2))), s"axis $axis, side $side")
    }
  }

  test("mayIntersectSphere: a sphere 0.5 outside a face of a cube is out with the radius 0.4 and in with 0.6, at every face") {
    for (axis <- 0 until 3; side <- ArraySeq(-1.5, 1.5)) {
      val c = Array(0.3, -0.2, 0.1)
      c(axis) = side
      assert(!cubeOfHalfSize1.mayIntersectSphere(c(0), c(1), c(2), 0.4), s"axis $axis, side $side")
      assert(cubeOfHalfSize1.mayIntersectSphere(c(0), c(1), c(2), 0.6), s"axis $axis, side $side")
    }
  }

  test("mayIntersect is never false for a sphere that reaches a point of the volume") {
    var centersOutside = 0
    forAll(insideCube, unitVectors, Gen.choose(0.01, 5.0), Gen.choose(0.0, 0.999), MinSuccessful(1000)) { (reached, direction, r, part) =>
      val sphere = Pga3dSphere(reached + direction * (r * part), r)
      assert(cubeOfHalfSize1.mayIntersect(sphere), s"$sphere reaches $reached")
      if (!cubeOfHalfSize1.contains(sphere.center)) centersOutside += 1
    }
    assert(centersOutside > 100, s"$centersOutside centers are outside the cube: the case is met")
  }

  test("mayIntersectSphere is true for a sphere of the radius 0.6 that is 0.71 from an edge of a cube: it is 0.5 outside each of the two planes") {
    assert(cubeOfHalfSize1.mayIntersectSphere(1.5, 1.5, 0.0, 0.6))
    assert(!cubeOfHalfSize1.mayIntersectSphere(1.5, 1.5, 0.0, 0.4))
  }

  test("mayIntersect of a box is false exactly when all the vertices of the box are outside one of the planes") {
    var out = 0
    forAll(planesUpTo(3), Pga3dPhysicsGenerators.aabbIn(box), MinSuccessful(1000)) { (planes, aabb) =>
      val expected = planes.forall(plane => aabb.vertices.exists(vertex => (vertex v plane) >= 0.0))
      assert(Pga3dConvexVolume(planes).mayIntersect(aabb) == expected, s"$aabb against $planes")
      if (!expected) out += 1
    }
    assert(out > 100 && out < 900, s"$out of the boxes are out: both cases are met")
  }

  test("mayIntersect of an oriented box is false exactly when all its vertices are outside one of the planes") {
    val eps = 1e-9
    var out = 0
    forAll(planesUpTo(3), Pga3dPhysicsGenerators.obbWithCenterIn(box), MinSuccessful(1000)) { (planes, obb) =>
      val farthestInside = planes.map(plane => obb.vertices.map(_ v plane).max).min
      whenever(Math.abs(farthestInside) > eps) {
        assert(Pga3dConvexVolume(planes).mayIntersect(obb) == (farthestInside > 0.0), s"$obb against $planes")
        if (farthestInside < 0.0) out += 1
      }
    }
    assert(out > 50 && out < 950, s"$out of the boxes are out: both cases are met")
  }

  test("mayIntersect is never false for a box that has a point of the volume inside") {
    var allVerticesOutside = 0
    val extents = Pga3dPhysicsGenerators.vectorIn(Pga3dAABB(Pga3dPoint(0.0, 0.0, 0.0), Pga3dPoint(3.0, 3.0, 3.0)))
    forAll(insideCube, extents, extents, MinSuccessful(1000)) { (inside, below, above) =>
      val aabb = Pga3dAABB(inside - below, inside + above)
      assert(cubeOfHalfSize1.mayIntersect(aabb), s"$aabb has $inside inside")
      if (aabb.vertices.forall(vertex => !cubeOfHalfSize1.contains(vertex))) allVerticesOutside += 1
    }
    assert(allVerticesOutside > 100, s"$allVerticesOutside boxes have all the vertices outside the cube: the case is met")
  }

  test("mayIntersect is true for a wide box beside the edge of the wedge x >= |y| and false for a narrow one") {
    val h = Math.sqrt(0.5)
    val wedge = Pga3dConvexVolume(ArraySeq(Pga3dPlane(h, h, 0.0, 0.0), Pga3dPlane(h, -h, 0.0, 0.0)))
    assert(wedge.mayIntersect(Pga3dAABB(Pga3dPoint(-1.0, -1.0, -1.0), Pga3dPoint(-0.1, 1.0, 1.0))))
    assert(!wedge.mayIntersect(Pga3dAABB(Pga3dPoint(-1.0, -0.05, -1.0), Pga3dPoint(-0.1, 0.05, 1.0))))
  }

  test("a volume of no planes is the whole space") {
    val everything = Pga3dConvexVolume(ArraySeq.empty)
    val far = Pga3dPoint(1e6, -1e6, 1e6)
    assert(everything.contains(far))
    assert(everything.mayIntersect(Pga3dSphere(far, 1.0)))
    assert(everything.mayIntersect(Pga3dAABB(far, far)))
  }

  test("apply normalizes the planes: unit planes scaled by a positive factor are kept as the unit ones") {
    forAll(planesUpTo(4), Gen.choose(0.01, 100.0), MinSuccessful(1000)) { (planes, factor) =>
      val volume = Pga3dConvexVolume(planes.map(_ * factor))
      assert(volume.planes.size == planes.size)
      for (i <- planes.indices) {
        assert(volume.planes(i).equalsWithEps(planes(i), 1e-12), s"the plane $i")
      }
    }
  }
