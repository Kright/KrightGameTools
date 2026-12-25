package me.kright.gametools.pga3d.geom

import me.kright.gametools.flatarray.FlatDoubleSerializer
import me.kright.gametools.mathutil.CanEqualWithEps
import me.kright.gametools.pga3d.{Pga3dMotor, Pga3dPlane, Pga3dPoint, Pga3dRotor, Pga3dTransform, Pga3dTranslator, Pga3dVector}

/**
 * Oriented bounding box: [[localAABB]] moved by the motor, which is normalized (not checked).
 * Touching is decided by rounding: use `expand` for a tolerance
 */
case class Pga3dOBB(motor: Pga3dMotor,
                   halfSize: Pga3dVector) derives CanEqual, CanEqualWithEps, FlatDoubleSerializer:

  def localAABB: Pga3dAABB =
    Pga3dAABB(
      min = Pga3dPoint.center - halfSize,
      max = Pga3dPoint.center + halfSize,
    )

  /** from the world to the frame of the box */
  def toLocal(p: Pga3dPoint): Pga3dPoint =
    motor.reverseSandwich(p).toPointUnsafe

  def size: Pga3dVector =
    halfSize * 2.0

  def volume: Double =
    localAABB.volume

  def surfaceArea: Double =
    localAABB.surfaceArea

  def center: Pga3dPoint =
    motor.origin

  def vertices: Array[Pga3dPoint] =
    val transform = Pga3dTransform.fromNormalized(motor)
    localAABB.vertices.map(transform.sandwich)

  def edges: Array[Pga3dEdge] =
    val transform = Pga3dTransform.fromNormalized(motor)
    localAABB.edges.map(_.map(transform.sandwich))

  def toAABB: Pga3dAABB =
    Pga3dAABB(this)

  def clamp(p: Pga3dPoint): Pga3dPoint =
    motor.sandwich(localAABB.clamp(toLocal(p))).toPointUnsafe

  def distanceSquareTo(p: Pga3dPoint): Double =
    localAABB.distanceSquareTo(toLocal(p))

  def distanceTo(p: Pga3dPoint): Double =
    Math.sqrt(distanceSquareTo(p))

  def expand(amount: Double): Pga3dOBB =
    expand(Pga3dVector(amount, amount, amount))

  /** @param v : in the frame of the box */
  def expand(v: Pga3dVector): Pga3dOBB =
    Pga3dOBB(motor, halfSize + v)

  def contains(p: Pga3dPoint): Boolean =
    localAABB.contains(toLocal(p))

  def contains(p: Pga3dPoint, expand: Double): Boolean =
    localAABB.contains(toLocal(p), expand)

  def contains(p: Pga3dEdge): Boolean =
    localAABB.contains(p.map(toLocal))

  def contains(p: Pga3dEdge, expand: Double): Boolean =
    localAABB.contains(p.map(toLocal), expand)

  def contains(p: Pga3dTriangle): Boolean =
    localAABB.contains(p.map(toLocal))

  def contains(p: Pga3dTriangle, expand: Double): Boolean =
    localAABB.contains(p.map(toLocal), expand)

  def contains(box: Pga3dOBB): Boolean =
    localAABB.contains(motor.reverse.sandwich(box).toAABB)

  def contains(box: Pga3dOBB, expand: Double): Boolean =
    localAABB.contains(motor.reverse.sandwich(box).toAABB, expand)

  def contains(a: Pga3dAABB): Boolean =
    contains(Pga3dOBB(a))

  def contains(a: Pga3dAABB, expand: Double): Boolean =
    contains(Pga3dOBB(a), expand)

  def intersects(box: Pga3dOBB): Boolean =
    Pga3dOBB.intersects(this, box)

  def intersects(box: Pga3dOBB, expand: Double): Boolean =
    this.expand(expand).intersects(box)

  def intersects(a: Pga3dAABB): Boolean =
    intersects(Pga3dOBB(a))

  def intersects(a: Pga3dAABB, expand: Double): Boolean =
    intersects(Pga3dOBB(a), expand)

  def intersects(edge: Pga3dEdge): Boolean =
    localAABB.intersects(edge.map(toLocal))

  def intersects(triangle: Pga3dTriangle): Boolean =
    localAABB.intersects(triangle.map(toLocal))

  def intersection(edge: Pga3dEdge): Pga3dEdge | Null =
    if (contains(edge)) return edge

    val local = localAABB.intersection(edge.map(toLocal))
    if (local ne null) motor.sandwich(local) else null

  /** @param plane : normalized plane */
  def intersects(plane: Pga3dPlane): Boolean =
    localAABB.intersects(motor.reverseSandwich(plane))


object Pga3dOBB:
  def apply(aabb: Pga3dAABB): Pga3dOBB =
    Pga3dOBB(Pga3dMotor.addVector(aabb.center.toVectorUnsafe), aabb.halfSize)

  extension (m: Pga3dMotor)
    def sandwich(box: Pga3dOBB): Pga3dOBB =
      box.copy(motor = m.geometric(box.motor))

  extension (transform: Pga3dTransform)
    def sandwich(box: Pga3dOBB): Pga3dOBB =
      box.copy(motor = transform.motor.geometric(box.motor))

  extension (t: Pga3dTranslator)
    def sandwich(box: Pga3dOBB): Pga3dOBB =
      box.copy(motor = t.geometric(box.motor))

  extension (rotor: Pga3dRotor)
    def sandwich(box: Pga3dOBB): Pga3dOBB =
      box.copy(motor = rotor.geometric(box.motor))

  /** the separating axis theorem: 15 axes - 6 face normals and 9 cross products of the edges */
  def intersects(a: Pga3dOBB, b: Pga3dOBB): Boolean = {
    val bInA = a.motor.reverse.sandwich(b)
    if (!a.localAABB.intersects(bInA.toAABB)) return false

    val aInB = b.motor.reverse.sandwich(a)
    if (!b.localAABB.intersects(aInB.toAABB)) return false

    val d = bInA.center
    val u = bInA.motor.axisX
    val v = bInA.motor.axisY
    val w = bInA.motor.axisZ
    val h = b.halfSize

    !separatedByCrossProducts(a.halfSize, d, u, v, w, h.y, h.z) &&
      !separatedByCrossProducts(a.halfSize, d, v, w, u, h.z, h.x) &&
      !separatedByCrossProducts(a.halfSize, d, w, u, v, h.x, h.y)
  }

  /** the axes x × u, y × u, z × u; u, v, w are the axes of the other box, d is its center, hv and hw are its half sizes */
  private def separatedByCrossProducts(h: Pga3dVector, d: Pga3dPoint,
                                       u: Pga3dVector, v: Pga3dVector, w: Pga3dVector,
                                       hv: Double, hw: Double): Boolean = {
    // the cross product of parallel edges is rounding noise and must not separate
    val noise = 1e-14 * (h.x + h.y + h.z + hv + hw)

    val ux = Math.abs(u.x)
    val uy = Math.abs(u.y)
    val uz = Math.abs(u.z)

    Math.abs(d.z * u.y - d.y * u.z) > h.y * uz + h.z * uy + hv * Math.abs(w.x) + hw * Math.abs(v.x) + noise ||
      Math.abs(d.x * u.z - d.z * u.x) > h.x * uz + h.z * ux + hv * Math.abs(w.y) + hw * Math.abs(v.y) + noise ||
      Math.abs(d.y * u.x - d.x * u.y) > h.x * uy + h.y * ux + hv * Math.abs(w.z) + hw * Math.abs(v.z) + noise
  }
