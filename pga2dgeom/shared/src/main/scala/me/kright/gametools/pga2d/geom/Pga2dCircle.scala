package me.kright.gametools.pga2d.geom

import me.kright.gametools.flatarray.FlatDoubleSerializer
import me.kright.gametools.mathutil.CanEqualWithEps
import me.kright.gametools.pga2d.{Pga2dMotor, Pga2dPoint, Pga2dRotor, Pga2dTransform, Pga2dTranslator}

/**
 * the 2d sibling of Pga3dSphere
 */
case class Pga2dCircle(center: Pga2dPoint,
                       r: Double) derives CanEqual, CanEqualWithEps, FlatDoubleSerializer:

  def toAABB: Pga2dAABB =
    Pga2dAABB(this)

  def expand(dr: Double): Pga2dCircle =
    Pga2dCircle(center, this.r + dr)

  def intersects(circle: Pga2dCircle): Boolean =
    val rSum = r + circle.r
    (center - circle.center).normSquare <= rSum * rSum

  def intersects(capsule: Pga2dCapsule): Boolean =
    capsule.intersects(this)

  def intersects(triangle: Pga2dTriangle): Boolean =
    triangle.distanceSquareTo(center) <= r * r


object Pga2dCircle:
  extension (motor: Pga2dMotor)
    def sandwich(circle: Pga2dCircle): Pga2dCircle =
      circle.copy(center = motor.sandwich(circle.center).toPointUnsafe)

  extension (transform: Pga2dTransform)
    def sandwich(circle: Pga2dCircle): Pga2dCircle =
      circle.copy(center = transform.sandwich(circle.center))

  extension (translator: Pga2dTranslator)
    def sandwich(circle: Pga2dCircle): Pga2dCircle =
      circle.copy(center = translator.sandwich(circle.center))

  extension (rotor: Pga2dRotor)
    def sandwich(circle: Pga2dCircle): Pga2dCircle =
      circle.copy(center = rotor.sandwich(circle.center).toPointUnsafe)
