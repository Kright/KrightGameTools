package me.kright.gametools.pga3d.geom

import me.kright.gametools.pga3d.{Pga3dGenerators, Pga3dMotor, Pga3dPoint, Pga3dRotor, Pga3dVector}
import org.scalacheck.Gen
import org.scalatest.funsuite.AnyFunSuiteLike
import org.scalatestplus.scalacheck.ScalaCheckPropertyChecks

import scala.collection.immutable.ArraySeq

class Pga3dOBBTest extends AnyFunSuiteLike with ScalaCheckPropertyChecks:
  private val eps = 1e-9
  private val bounds = Pga3dAABB(Pga3dPoint(-5.0, -5.0, -5.0), Pga3dPoint(5.0, 5.0, 5.0))
  private val boxes = Pga3dPhysicsGenerators.obbWithCenterIn(bounds)
  private val aabbs = Pga3dPhysicsGenerators.aabbIn(bounds)
  private val points = Pga3dPhysicsGenerators.pointIn(bounds)
  private val edges = Pga3dPhysicsGenerators.edgeIn(bounds)
  private val triangles = Pga3dPhysicsGenerators.triangleIn(bounds)
  private val motors = Pga3dGenerators.normalizedMotors

  /** rounding moves a crossing far along an edge that is nearly parallel to a face */
  private val crossingEps = 1e-4

  private def answerAwayFromBoundary(box: Pga3dOBB, query: Pga3dOBB => Boolean): Option[Boolean] =
    val h = box.halfSize
    val isFlat = Math.min(h.x, Math.min(h.y, h.z)) <= eps
    Option(query(box.expand(eps))).filter(_ == (!isFlat && query(box.expand(-eps))))

  private def overlapByEdges(a: Pga3dOBB, b: Pga3dOBB): Boolean =
    a.edges.exists(b.intersects(_)) || b.edges.exists(a.intersects(_))

  test("a box of an aabb has the same measures, vertices and edges") {
    forAll(aabbs, MinSuccessful(1000)) { aabb =>
      val box = Pga3dOBB(aabb)
      assert(box.center.equalsWithEps(aabb.center, eps))
      assert(box.size.equalsWithEps(aabb.size, eps))
      assert(Math.abs(box.volume - aabb.volume) < eps)
      assert(Math.abs(box.surfaceArea - aabb.surfaceArea) < eps)
      assert(box.toAABB.equalsWithEps(aabb, eps))
      assert(box.vertices.zip(aabb.vertices).forall((v, expected) => v.equalsWithEps(expected, eps)))
      assert(box.edges.zip(aabb.edges).forall((e, expected) => e.equalsWithEps(expected, eps)))
    }
  }

  test("toAABB is the aabb of the vertices") {
    forAll(boxes, MinSuccessful(1000)) { box =>
      assert(box.toAABB.equalsWithEps(Pga3dAABB(ArraySeq.unsafeWrapArray(box.vertices)), eps))
    }
  }

  test("sandwich moves the vertices; a rotor and a translator act as their motors") {
    forAll(boxes, motors, MinSuccessful(1000)) { (box, motor) =>
      val expected = box.vertices.map(motor.sandwich(_).toPointUnsafe)
      assert(motor.sandwich(box).vertices.zip(expected).forall((v, e) => v.equalsWithEps(e, eps)))

      val (rotor, translator) = motor.toRotorAndTranslator
      assert(rotor.sandwich(box).equalsWithEps(rotor.toMotor.sandwich(box), eps))
      assert(translator.sandwich(box).equalsWithEps(translator.toMotor.sandwich(box), eps))
    }
  }

  test("expand moves the faces outwards along the axes of the box") {
    val box = Pga3dOBB(Pga3dRotor.rotation(Pga3dVector.x, Pga3dVector.y).toMotor, Pga3dVector(1, 2, 3))
    assert(box.expand(Pga3dVector(0.5, 0, 0)).toAABB.equalsWithEps(Pga3dAABB(Pga3dPoint(-2, -1.5, -3), Pga3dPoint(2, 1.5, 3)), eps))
    assert(box.expand(0.5).toAABB.equalsWithEps(Pga3dAABB(Pga3dPoint(-2.5, -1.5, -3.5), Pga3dPoint(2.5, 1.5, 3.5)), eps))
  }

  test("point queries match the aabb") {
    forAll(aabbs, motors, points, MinSuccessful(1000)) { (aabb, motor, p) =>
      val box = motor.sandwich(Pga3dOBB(aabb))
      val moved = motor.sandwich(p).toPointUnsafe
      assert(box.clamp(moved).equalsWithEps(motor.sandwich(aabb.clamp(p)).toPointUnsafe, eps))
      assert(Math.abs(box.distanceTo(moved) - aabb.distanceTo(p)) < eps)
      for (answer <- answerAwayFromBoundary(box, _.contains(moved))) assert(answer == aabb.contains(p))
      for (answer <- answerAwayFromBoundary(box, _.contains(moved, expand = 1.0))) assert(answer == aabb.contains(p, expand = 1.0))
    }
  }

  test("edge queries match the aabb") {
    forAll(aabbs, motors, edges, MinSuccessful(1000)) { (aabb, motor, edge) =>
      val box = motor.sandwich(Pga3dOBB(aabb))
      val moved = motor.sandwich(edge)
      for (answer <- answerAwayFromBoundary(box, _.contains(moved))) assert(answer == aabb.contains(edge))
      for (answer <- answerAwayFromBoundary(box, _.contains(moved, expand = 1.0))) assert(answer == aabb.contains(edge, expand = 1.0))
      for (answer <- answerAwayFromBoundary(box, _.intersects(moved))) {
        assert(answer == aabb.intersects(edge))
        val inBox = box.intersection(moved)
        val inAABB = aabb.intersection(edge)
        assert((inBox ne null) == answer)
        if ((inBox ne null) && (inAABB ne null)) assert(inBox.equalsWithEps(motor.sandwich(inAABB), crossingEps))
      }
    }
  }

  test("triangle, plane and ray queries match the aabb") {
    forAll(aabbs, motors, triangles, MinSuccessful(1000)) { (aabb, motor, triangle) =>
      val box = motor.sandwich(Pga3dOBB(aabb))
      val moved = triangle.map(motor.sandwich(_).toPointUnsafe)
      for (answer <- answerAwayFromBoundary(box, _.contains(moved))) assert(answer == aabb.contains(triangle))
      for (answer <- answerAwayFromBoundary(box, _.contains(moved, expand = 1.0))) assert(answer == aabb.contains(triangle, expand = 1.0))
      for (answer <- answerAwayFromBoundary(box, _.intersects(moved))) assert(answer == aabb.intersects(triangle))

      whenever(triangle.area > 1e-3) {
        for (answer <- answerAwayFromBoundary(box, _.intersects(moved.normalizedPlane))) assert(answer == aabb.intersects(triangle.normalizedPlane))

        val ray = Pga3dRay(triangle.a, triangle.ab)
        val movedRay = Pga3dRay(moved.a, moved.ab)
        for (answer <- answerAwayFromBoundary(box, movedRay.intersects(_))) {
          assert(answer == ray.intersects(aabb))
          if (answer) assert(Math.abs(movedRay.intersectionT(box) - ray.intersectionT(aabb)) < crossingEps)
        }
      }
    }
  }

  test("two boxes intersect exactly when an edge of one of them intersects the other") {
    var hits = 0
    var misses = 0
    forAll(boxes, boxes, MinSuccessful(3000)) { (a, b) =>
      for (expected <- answerAwayFromBoundary(a, overlapByEdges(_, b))) {
        assert(a.intersects(b) == expected && b.intersects(a) == expected, s"$a, $b")
        if (expected) hits += 1 else misses += 1
      }
    }
    assert(hits > 100 && misses > 100)
  }

  test("boxes that only a cross product of their edges separates") {
    val diagonal = Pga3dVector(1, 1, 0).normalizedByNorm
    val rotor = Pga3dRotor.fromAxes(
      axisX = Pga3dVector(1, -1, 0).normalizedByNorm,
      axisY = (diagonal + Pga3dVector.z).normalizedByNorm,
      axisZ = (diagonal * -1.0 + Pga3dVector.z).normalizedByNorm,
    )
    val cube = Pga3dOBB(Pga3dMotor.id, Pga3dVector(1, 1, 1))
    val turned = rotor.sandwich(cube)
    val touching = 2.0 * Math.sqrt(2.0)
    assert(!cube.intersects(Pga3dMotor.addVector(diagonal * (touching + eps)).sandwich(turned)))
    assert(cube.intersects(Pga3dMotor.addVector(diagonal * (touching - eps)).sandwich(turned)))
  }

  test("boxes with nearly parallel edges and a common point intersect, flat ones too") {
    val turns = Gen.oneOf(
      Pga3dRotor.id,
      Pga3dRotor.rotation(Pga3dVector.x, Pga3dVector.y),
      Pga3dRotor.rotation(Pga3dVector.y, Pga3dVector.z),
      Pga3dRotor.rotation(Pga3dVector.z, Pga3dVector.x),
      Pga3dRotor(0.5, 0.5, 0.5, 0.5),
    )
    val tilts =
      for (axis <- points; angle <- Gen.oneOf(0.0, 1e-17, 1e-16, 1e-15, 1e-12, 1e-9, 1e-7))
        yield Pga3dRotor(1.0, xy = axis.x * angle, xz = axis.y * angle, yz = axis.z * angle).normalizedByNorm
    val places = Pga3dPhysicsGenerators.vectorIn(Pga3dAABB(Pga3dPoint(-0.99, -0.99, -0.99), Pga3dPoint(0.99, 0.99, 0.99)))

    forAll(boxes, boxes, turns, tilts, places, places, MinSuccessful(5000)) { (a, shape, turn, tilt, inA, inB) =>
      val fromCommonPoint = Pga3dMotor.addVector(inB.scale(shape.halfSize) * -1.0)
      val b = Pga3dOBB(a.motor.geometric(Pga3dMotor.addVector(inA.scale(a.halfSize))).geometric(turn.geometric(tilt)).geometric(fromCommonPoint), shape.halfSize)
      assert(a.expand(1e-12).intersects(b) && b.intersects(a, expand = 1e-12), s"$a, $b")
    }
  }

  test("contains a box exactly when it contains its vertices") {
    val innerBoxes = boxes.map(b => b.copy(halfSize = b.halfSize * 0.2))
    var hits = 0
    forAll(boxes.map(_.expand(1.0)), innerBoxes, MinSuccessful(1000)) { (outer, inner) =>
      for (answer <- answerAwayFromBoundary(outer, _.contains(inner))) {
        assert(answer == inner.vertices.forall(outer.contains(_)))
        if (answer) {
          hits += 1
          assert(outer.intersects(inner) && inner.intersects(outer))
        }
      }
      assert(outer.contains(outer, expand = eps))
    }
    assert(hits > 5)
  }

  test("queries of a box and an aabb match the vertices and the overlap of the edges") {
    forAll(boxes, aabbs, MinSuccessful(1000)) { (box, aabb) =>
      val other = Pga3dOBB(aabb)
      val bigBox = box.expand(3.0)
      for (answer <- answerAwayFromBoundary(bigBox, _.contains(aabb))) assert(answer == aabb.vertices.forall(bigBox.contains(_)))
      for (answer <- answerAwayFromBoundary(box, _.contains(aabb, expand = 3.0))) assert(answer == aabb.vertices.forall(box.contains(_, expand = 3.0)))
      for (answer <- answerAwayFromBoundary(other, _.toAABB.contains(box))) assert(answer == box.vertices.forall(aabb.contains(_)))
      for (answer <- answerAwayFromBoundary(other, _.toAABB.contains(box, expand = 3.0))) assert(answer == box.vertices.forall(aabb.contains(_, expand = 3.0)))
      for (answer <- answerAwayFromBoundary(box, overlapByEdges(_, other))) assert(box.intersects(aabb) == answer && aabb.intersects(box) == answer)
      for (answer <- answerAwayFromBoundary(box.expand(1.0), overlapByEdges(_, other))) assert(box.intersects(aabb, expand = 1.0) == answer)
      for (answer <- answerAwayFromBoundary(other.expand(1.0), overlapByEdges(_, box))) assert(aabb.intersects(box, expand = 1.0) == answer)
    }
  }

  test("an edge through a flat box intersects it") {
    val flat = Pga3dOBB(Pga3dMotor.id, Pga3dVector(1, 1, 0))
    val above = Pga3dPhysicsGenerators.pointIn(Pga3dAABB(Pga3dPoint(-0.99, -0.99, 0.01), Pga3dPoint(0.99, 0.99, 5.0)))
    val below = Pga3dPhysicsGenerators.pointIn(Pga3dAABB(Pga3dPoint(-0.99, -0.99, -5.0), Pga3dPoint(0.99, 0.99, -0.01)))
    forAll(motors, above, below, MinSuccessful(1000)) { (motor, a, b) =>
      assert(motor.sandwich(flat).intersects(motor.sandwich(Pga3dEdge(a, b))))
    }
  }

  test("a box expanded inside out has an inside out aabb") {
    val turned = Pga3dRotor.rotation(Pga3dVector.x, Pga3dVector.y).toMotor
    val aabb = Pga3dOBB(turned, Pga3dVector(1, 1, 1)).expand(-2.0).toAABB
    assert(aabb.size.equalsWithEps(Pga3dVector(-2, -2, -2), eps))
  }
