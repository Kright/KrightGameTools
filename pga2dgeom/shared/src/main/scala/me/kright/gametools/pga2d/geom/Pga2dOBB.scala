package me.kright.gametools.pga2d.geom

import me.kright.gametools.flatarray.FlatDoubleSerializer
import me.kright.gametools.mathutil.CanEqualWithEps
import me.kright.gametools.pga2d.{Pga2dLine, Pga2dMotor, Pga2dPoint, Pga2dRotor, Pga2dTransform, Pga2dTranslator, Pga2dVector}

/**
 * Oriented bounding box: [[localAABB]] moved by the motor, which is normalized (not checked).
 * Touching is decided by rounding: use `expand` for a tolerance
 */
case class Pga2dOBB(motor: Pga2dMotor,
                   halfSize: Pga2dVector) derives CanEqual, CanEqualWithEps, FlatDoubleSerializer:

  def localAABB: Pga2dAABB =
    Pga2dAABB(
      min = Pga2dPoint.center - halfSize,
      max = Pga2dPoint.center + halfSize,
    )

  /** from the world to the frame of the box */
  def toLocal(p: Pga2dPoint): Pga2dPoint =
    motor.reverseSandwich(p).toPointUnsafe

  def size: Pga2dVector =
    halfSize * 2.0

  def area: Double =
    localAABB.area

  def perimeter: Double =
    localAABB.perimeter

  def center: Pga2dPoint =
    motor.origin

  def vertices: Array[Pga2dPoint] =
    val transform = Pga2dTransform.fromNormalized(motor)
    localAABB.vertices.map(transform.sandwich)

  def edges: Array[Pga2dEdge] =
    val transform = Pga2dTransform.fromNormalized(motor)
    localAABB.edges.map(_.map(transform.sandwich))

  def toAABB: Pga2dAABB =
    Pga2dAABB(this)

  def clamp(p: Pga2dPoint): Pga2dPoint =
    motor.sandwich(localAABB.clamp(toLocal(p))).toPointUnsafe

  def distanceSquareTo(p: Pga2dPoint): Double =
    localAABB.distanceSquareTo(toLocal(p))

  def distanceTo(p: Pga2dPoint): Double =
    Math.sqrt(distanceSquareTo(p))

  def expand(amount: Double): Pga2dOBB =
    expand(Pga2dVector(amount, amount))

  /** @param v : in the frame of the box */
  def expand(v: Pga2dVector): Pga2dOBB =
    Pga2dOBB(motor, halfSize + v)

  def contains(p: Pga2dPoint): Boolean =
    localAABB.contains(toLocal(p))

  def contains(p: Pga2dPoint, expand: Double): Boolean =
    localAABB.contains(toLocal(p), expand)

  def contains(p: Pga2dEdge): Boolean =
    localAABB.contains(p.map(toLocal))

  def contains(p: Pga2dEdge, expand: Double): Boolean =
    localAABB.contains(p.map(toLocal), expand)

  def contains(p: Pga2dTriangle): Boolean =
    localAABB.contains(p.map(toLocal))

  def contains(p: Pga2dTriangle, expand: Double): Boolean =
    localAABB.contains(p.map(toLocal), expand)

  def contains(box: Pga2dOBB): Boolean =
    localAABB.contains(motor.reverse.sandwich(box).toAABB)

  def contains(box: Pga2dOBB, expand: Double): Boolean =
    localAABB.contains(motor.reverse.sandwich(box).toAABB, expand)

  def contains(a: Pga2dAABB): Boolean =
    contains(Pga2dOBB(a))

  def contains(a: Pga2dAABB, expand: Double): Boolean =
    contains(Pga2dOBB(a), expand)

  def intersects(box: Pga2dOBB): Boolean =
    Pga2dOBB.intersects(this, box)

  def intersects(box: Pga2dOBB, expand: Double): Boolean =
    this.expand(expand).intersects(box)

  def intersects(a: Pga2dAABB): Boolean =
    intersects(Pga2dOBB(a))

  def intersects(a: Pga2dAABB, expand: Double): Boolean =
    intersects(Pga2dOBB(a), expand)

  def intersects(edge: Pga2dEdge): Boolean =
    localAABB.intersects(edge.map(toLocal))

  def intersects(triangle: Pga2dTriangle): Boolean =
    localAABB.intersects(triangle.map(toLocal))

  def intersection(edge: Pga2dEdge): Pga2dEdge | Null =
    if (contains(edge)) return edge

    val local = localAABB.intersection(edge.map(toLocal))
    if (local ne null) motor.sandwich(local) else null

  /** @param line : normalized line */
  def intersects(line: Pga2dLine): Boolean =
    localAABB.intersects(motor.reverseSandwich(line))


object Pga2dOBB:
  def apply(aabb: Pga2dAABB): Pga2dOBB =
    Pga2dOBB(Pga2dMotor.addVector(aabb.center.toVectorUnsafe), aabb.halfSize)

  extension (m: Pga2dMotor)
    def sandwich(box: Pga2dOBB): Pga2dOBB =
      box.copy(motor = m.geometric(box.motor))

  extension (transform: Pga2dTransform)
    def sandwich(box: Pga2dOBB): Pga2dOBB =
      box.copy(motor = transform.motor.geometric(box.motor))

  extension (t: Pga2dTranslator)
    def sandwich(box: Pga2dOBB): Pga2dOBB =
      box.copy(motor = t.geometric(box.motor))

  extension (rotor: Pga2dRotor)
    def sandwich(box: Pga2dOBB): Pga2dOBB =
      box.copy(motor = rotor.geometric(box.motor))

  /** the separating axis theorem: 4 edge normals */
  def intersects(a: Pga2dOBB, b: Pga2dOBB): Boolean =
    a.localAABB.intersects(a.motor.reverse.sandwich(b).toAABB) &&
      b.localAABB.intersects(b.motor.reverse.sandwich(a).toAABB)
