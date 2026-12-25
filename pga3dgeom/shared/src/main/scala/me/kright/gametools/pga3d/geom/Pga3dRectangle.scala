package me.kright.gametools.pga3d.geom

import me.kright.gametools.flatarray.FlatDoubleSerializer
import me.kright.gametools.mathutil.CanEqualWithEps
import me.kright.gametools.pga3d.{Pga3dMotor, Pga3dPlane, Pga3dPoint, Pga3dRotor, Pga3dTransform, Pga3dTranslator, Pga3dVector}

/** `halfRight` and `halfUp` are perpendicular, which is not checked */
case class Pga3dRectangle(center: Pga3dPoint,
                          halfRight: Pga3dVector,
                          halfUp: Pga3dVector) derives CanEqual, CanEqualWithEps, FlatDoubleSerializer:

  def normal: Pga3dVector =
    Pga3dVector.crossRightHanded(halfRight, halfUp)

  def normalizedNormal: Pga3dVector =
    normal.normalizedByNorm

  /** `point v plane` is positive on the side that [[normal]] points to */
  def plane: Pga3dPlane =
    val n = normal
    Pga3dPlane(
      x = n.x,
      y = n.y,
      z = n.z,
      w = -n.antiDotI(center),
    )

  def normalizedPlane: Pga3dPlane =
    plane.normalizedByBulk

  def pointAt(x: Double, y: Double): Pga3dPoint =
    center + halfRight * x + halfUp * y

  def vertices: Array[Pga3dPoint] =
    Array(
      pointAt(-1.0, -1.0),
      pointAt(1.0, -1.0),
      pointAt(1.0, 1.0),
      pointAt(-1.0, 1.0),
    )

  def toAABB: Pga3dAABB =
    Pga3dAABB(this)


object Pga3dRectangle:
  extension (m: Pga3dMotor)
    def sandwich(rectangle: Pga3dRectangle): Pga3dRectangle =
      Pga3dRectangle(
        center = m.sandwich(rectangle.center).toPointUnsafe,
        halfRight = m.sandwich(rectangle.halfRight),
        halfUp = m.sandwich(rectangle.halfUp),
      )

  extension (transform: Pga3dTransform)
    def sandwich(rectangle: Pga3dRectangle): Pga3dRectangle =
      Pga3dRectangle(
        center = transform.sandwich(rectangle.center),
        halfRight = transform.sandwich(rectangle.halfRight),
        halfUp = transform.sandwich(rectangle.halfUp),
      )

  extension (t: Pga3dTranslator)
    def sandwich(rectangle: Pga3dRectangle): Pga3dRectangle =
      rectangle.copy(center = t.sandwich(rectangle.center))

  extension (rotor: Pga3dRotor)
    def sandwich(rectangle: Pga3dRectangle): Pga3dRectangle =
      Pga3dRectangle(
        center = rotor.sandwich(rectangle.center).toPointUnsafe,
        halfRight = rotor.sandwich(rectangle.halfRight),
        halfUp = rotor.sandwich(rectangle.halfUp),
      )
