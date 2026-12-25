package me.kright.gametools.pga3d.geom

import me.kright.gametools.flatarray.FlatDoubleSerializer
import me.kright.gametools.mathutil.CanEqualWithEps
import me.kright.gametools.pga3d.{Pga3dMotor, Pga3dPoint, Pga3dRotor, Pga3dTransform, Pga3dTranslator, Pga3dVector}

case class Pga3dSphere(center: Pga3dPoint,
                       r: Double) derives CanEqual, CanEqualWithEps, FlatDoubleSerializer:

  def toAABB: Pga3dAABB =
    Pga3dAABB(this)

  def expand(dr: Double): Pga3dSphere =
    Pga3dSphere(center, this.r + dr)

  def intersects(sphere: Pga3dSphere): Boolean =
    val rSum = r + sphere.r
    (center - sphere.center).normSquare <= rSum * rSum

  def intersects(capsule: Pga3dCapsule): Boolean =
    capsule.intersects(this)

  def intersects(triangle: Pga3dTriangle): Boolean =
    triangle.distanceSquareTo(center) <= r * r

  /**
   * the contact with the triangle, if any: the nearest point of the triangle to the sphere
   * center, the unit normal pointing from that point towards the center, and the
   * penetration depth `r - distance`.
   * When the center lies exactly on the triangle, the normal falls back to the triangle's
   * plane normal (its sign follows the vertex winding); for the pathological combination
   * "center exactly on a degenerate triangle" no normal is defined and null is returned
   */
  def deepestContact(triangle: Pga3dTriangle): Pga3dContact | Null = {
    val nearest = triangle.getNearestPoint(center)
    val toCenter = center - nearest
    val distSquare = toCenter.normSquare
    if (!(distSquare <= r * r)) return null // NaN input also lands here

    if (distSquare > 0.0) {
      val dist = Math.sqrt(distSquare)
      Pga3dContact(nearest, toCenter * (1.0 / dist), r - dist)
    } else {
      val plane = triangle.normalizedPlane
      val normal = Pga3dVector(plane.x, plane.y, plane.z)
      // a degenerate triangle has a NaN plane; NaN fails the check below
      if (normal.normSquare > 0.5) Pga3dContact(nearest, normal, r) else null
    }
  }


object Pga3dSphere:
  extension (motor: Pga3dMotor)
    def sandwich(sphere: Pga3dSphere): Pga3dSphere =
      sphere.copy(center = motor.sandwich(sphere.center).toPointUnsafe)

  extension (transform: Pga3dTransform)
    def sandwich(sphere: Pga3dSphere): Pga3dSphere =
      sphere.copy(center = transform.sandwich(sphere.center))

  extension (translator: Pga3dTranslator)
    def sandwich(sphere: Pga3dSphere): Pga3dSphere =
      sphere.copy(center = translator.sandwich(sphere.center))

  extension (rotor: Pga3dRotor)
    def sandwich(sphere: Pga3dSphere): Pga3dSphere =
      sphere.copy(center = rotor.sandwich(sphere.center).toPointUnsafe)
