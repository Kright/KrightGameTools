package me.kright.gametools.pga2d.geom

import me.kright.gametools.pga2d.{Pga2dGenerators, Pga2dMotor, Pga2dPoint, Pga2dRotor, Pga2dVector}
import org.scalacheck.Gen
import org.scalatest.funsuite.AnyFunSuiteLike
import org.scalatestplus.scalacheck.ScalaCheckPropertyChecks

import scala.collection.immutable.ArraySeq

class Pga2dOBBTest extends AnyFunSuiteLike with ScalaCheckPropertyChecks:
  private val eps = 1e-9
  private val bounds = Pga2dAABB(Pga2dPoint(-5.0, -5.0), Pga2dPoint(5.0, 5.0))
  private val boxes = Pga2dPhysicsGenerators.obbWithCenterIn(bounds)
  private val aabbs = Pga2dPhysicsGenerators.aabbIn(bounds)
  private val points = Pga2dPhysicsGenerators.pointIn(bounds)
  private val edges = Pga2dPhysicsGenerators.edgeIn(bounds)
  private val triangles = Pga2dPhysicsGenerators.triangleIn(bounds)
  private val motors = Pga2dGenerators.normalizedMotors

  /** rounding moves a crossing far along an edge that is nearly parallel to a face */
  private val crossingEps = 1e-4

  private def answerAwayFromBoundary(box: Pga2dOBB, query: Pga2dOBB => Boolean): Option[Boolean] =
    val h = box.halfSize
    val isFlat = Math.min(h.x, h.y) <= eps
    Option(query(box.expand(eps))).filter(_ == (!isFlat && query(box.expand(-eps))))

  private def overlapByEdges(a: Pga2dOBB, b: Pga2dOBB): Boolean =
    a.edges.exists(b.intersects(_)) || b.edges.exists(a.intersects(_))

  test("a box of an aabb has the same measures, vertices and edges") {
    forAll(aabbs, MinSuccessful(1000)) { aabb =>
      val box = Pga2dOBB(aabb)
      assert(box.center.equalsWithEps(aabb.center, eps))
      assert(box.size.equalsWithEps(aabb.size, eps))
      assert(Math.abs(box.area - aabb.area) < eps)
      assert(Math.abs(box.perimeter - aabb.perimeter) < eps)
      assert(box.toAABB.equalsWithEps(aabb, eps))
      assert(box.vertices.zip(aabb.vertices).forall((v, expected) => v.equalsWithEps(expected, eps)))
      assert(box.edges.zip(aabb.edges).forall((e, expected) => e.equalsWithEps(expected, eps)))
    }
  }

  test("toAABB is the aabb of the vertices") {
    forAll(boxes, MinSuccessful(1000)) { box =>
      assert(box.toAABB.equalsWithEps(Pga2dAABB(ArraySeq.unsafeWrapArray(box.vertices)), eps))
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
    val box = Pga2dOBB(Pga2dRotor.rotation(Pga2dVector.x, Pga2dVector.y).toMotor, Pga2dVector(1, 2))
    assert(box.expand(Pga2dVector(0.5, 0)).toAABB.equalsWithEps(Pga2dAABB(Pga2dPoint(-2, -1.5), Pga2dPoint(2, 1.5)), eps))
    assert(box.expand(0.5).toAABB.equalsWithEps(Pga2dAABB(Pga2dPoint(-2.5, -1.5), Pga2dPoint(2.5, 1.5)), eps))
  }

  test("point queries match the aabb") {
    forAll(aabbs, motors, points, MinSuccessful(1000)) { (aabb, motor, p) =>
      val box = motor.sandwich(Pga2dOBB(aabb))
      val moved = motor.sandwich(p).toPointUnsafe
      assert(box.clamp(moved).equalsWithEps(motor.sandwich(aabb.clamp(p)).toPointUnsafe, eps))
      assert(Math.abs(box.distanceTo(moved) - aabb.distanceTo(p)) < eps)
      for (answer <- answerAwayFromBoundary(box, _.contains(moved))) assert(answer == aabb.contains(p))
      for (answer <- answerAwayFromBoundary(box, _.contains(moved, expand = 1.0))) assert(answer == aabb.contains(p, expand = 1.0))
    }
  }

  test("edge queries match the aabb") {
    forAll(aabbs, motors, edges, MinSuccessful(1000)) { (aabb, motor, edge) =>
      val box = motor.sandwich(Pga2dOBB(aabb))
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

  test("triangle, line and ray queries match the aabb") {
    forAll(aabbs, motors, triangles, MinSuccessful(1000)) { (aabb, motor, triangle) =>
      val box = motor.sandwich(Pga2dOBB(aabb))
      val moved = triangle.map(motor.sandwich(_).toPointUnsafe)
      for (answer <- answerAwayFromBoundary(box, _.contains(moved))) assert(answer == aabb.contains(triangle))
      for (answer <- answerAwayFromBoundary(box, _.contains(moved, expand = 1.0))) assert(answer == aabb.contains(triangle, expand = 1.0))
      for (answer <- answerAwayFromBoundary(box, _.intersects(moved))) assert(answer == aabb.intersects(triangle))

      whenever(triangle.ab.norm > 1e-3) {
        for (answer <- answerAwayFromBoundary(box, _.intersects((moved.a v moved.b).normalizedByBulk))) assert(answer == aabb.intersects((triangle.a v triangle.b).normalizedByBulk))

        val ray = Pga2dRay(triangle.a, triangle.ab)
        val movedRay = Pga2dRay(moved.a, moved.ab)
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

  test("boxes with a common point intersect, flat ones too") {
    val turns = Gen.oneOf(Pga2dGenerators.normalizedRotors, Gen.oneOf(0.0, 1e-16, 1e-12, 1e-7).map(Pga2dRotor(1.0, _).normalizedByNorm))
    val places = Pga2dPhysicsGenerators.vectorIn(Pga2dAABB(Pga2dPoint(-0.99, -0.99), Pga2dPoint(0.99, 0.99)))

    forAll(boxes, boxes, turns, places, places, MinSuccessful(2000)) { (a, shape, turn, inA, inB) =>
      val fromCommonPoint = Pga2dMotor.addVector(inB.scale(shape.halfSize) * -1.0)
      val b = Pga2dOBB(a.motor.geometric(Pga2dMotor.addVector(inA.scale(a.halfSize))).geometric(turn).geometric(fromCommonPoint), shape.halfSize)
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
      val other = Pga2dOBB(aabb)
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
    val flat = Pga2dOBB(Pga2dMotor.id, Pga2dVector(1, 0))
    val inside = Gen.choose(-0.99, 0.99)
    val height = Gen.choose(0.01, 5.0)
    forAll(motors, inside, inside, height, height, MinSuccessful(1000)) { (motor, ax, bx, above, below) =>
      val edge = Pga2dEdge(Pga2dPoint(ax, above), Pga2dPoint(bx, -below))
      assert(motor.sandwich(flat).intersects(motor.sandwich(edge)))
    }
  }

  test("a box expanded inside out has an inside out aabb") {
    val turned = Pga2dRotor.rotation(Pga2dVector.x, Pga2dVector.y).toMotor
    val aabb = Pga2dOBB(turned, Pga2dVector(1, 1)).expand(-2.0).toAABB
    assert(aabb.size.equalsWithEps(Pga2dVector(-2, -2), eps))
  }
