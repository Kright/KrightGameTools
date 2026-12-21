package me.kright.gametools.pga3d.geom

import me.kright.gametools.flatarray.FlatDoubleSerializer
import me.kright.gametools.mathutil.{CanEqualWithEps, MathUtil}
import me.kright.gametools.pga3d.Pga3dPoint

/**
 * The rectangle that a perspective view cuts out of the plane z = 1 of its view space (the eye at the origin,
 * x to the right, y up, z forward): the coordinates of its sides there, which are the tangents of the angles
 * from the view's axis to the sides.
 */
case class Pga3dViewWindow(left: Double,
                           right: Double,
                           bottom: Double,
                           top: Double) derives CanEqual, CanEqualWithEps, FlatDoubleSerializer:

  def width: Double =
    right - left

  def height: Double =
    top - bottom

  /** in the coordinates of the picture: (-1, -1) is the left bottom corner of this window, (1, 1) is its right top one */
  def part(fromX: Double, toX: Double, fromY: Double, toY: Double): Pga3dViewWindow =
    Pga3dViewWindow(
      left = MathUtil.interpolate(left, right, (fromX + 1.0) * 0.5),
      right = MathUtil.interpolate(left, right, (toX + 1.0) * 0.5),
      bottom = MathUtil.interpolate(bottom, top, (fromY + 1.0) * 0.5),
      top = MathUtil.interpolate(bottom, top, (toY + 1.0) * 0.5),
    )


object Pga3dViewWindow:
  def symmetric(fovY: Double, aspect: Double): Pga3dViewWindow =
    val tanY = Math.tan(fovY * 0.5)
    Pga3dViewWindow(
      left = -tanY * aspect,
      right = tanY * aspect,
      bottom = -tanY,
      top = tanY,
    )

  def fromAngles(left: Double, right: Double, bottom: Double, top: Double): Pga3dViewWindow =
    Pga3dViewWindow(
      left = Math.tan(left),
      right = Math.tan(right),
      bottom = Math.tan(bottom),
      top = Math.tan(top),
    )

  /**
   * in the view from the eye that looks along `-rectangle.normal` with `rectangle.halfUp` up; the eye is on
   * the side that the normal of the rectangle points to, which is not checked
   */
  def through(rectangle: Pga3dRectangle, eye: Pga3dPoint): Pga3dViewWindow =
    val halfWidth = rectangle.halfRight.norm
    val halfHeight = rectangle.halfUp.norm
    val toCenter = rectangle.center - eye
    val x = toCenter.antiDotI(rectangle.halfRight) / halfWidth
    val y = toCenter.antiDotI(rectangle.halfUp) / halfHeight
    val distance = eye v rectangle.normalizedPlane
    Pga3dViewWindow(
      left = (x - halfWidth) / distance,
      right = (x + halfWidth) / distance,
      bottom = (y - halfHeight) / distance,
      top = (y + halfHeight) / distance,
    )
