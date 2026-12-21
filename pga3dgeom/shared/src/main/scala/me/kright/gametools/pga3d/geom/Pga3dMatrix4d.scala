package me.kright.gametools.pga3d.geom

import me.kright.arrayview.{ArrayView2d, ArrayView2dFlat}
import me.kright.gametools.matrix.Matrix4d
import me.kright.gametools.pga3d.{Pga3dPlane, Pga3dPoint, Pga3dProjectivePoint, Pga3dVector}

object Pga3dMatrix4d:
  def fromFrame(origin: Pga3dPoint, ox: Pga3dVector, oy: Pga3dVector, oz: Pga3dVector): ArrayView2dFlat[Double] =
    //@formatter:off
    Matrix4d(Array(
      ox.x, oy.x, oz.x, origin.x,
      ox.y, oy.y, oz.y, origin.y,
      ox.z, oy.z, oz.z, origin.z,
      0.0, 0.0, 0.0, 1.0,
    ))
    //@formatter:on

  def multiply(m: ArrayView2d[Double], p: Pga3dPoint): Pga3dProjectivePoint =
    Matrix4d.require4x4(m)

    Pga3dProjectivePoint(
      x = rowDot(m, 0, p),
      y = rowDot(m, 1, p),
      z = rowDot(m, 2, p),
      w = rowDot(m, 3, p),
    )

  def multiplyAffine(m: ArrayView2d[Double], p: Pga3dPoint): Pga3dPoint =
    Matrix4d.require4x4(m)

    Pga3dPoint(
      x = rowDot(m, 0, p),
      y = rowDot(m, 1, p),
      z = rowDot(m, 2, p),
    )

  def multiplyAffine(m: ArrayView2d[Double], v: Pga3dVector): Pga3dVector =
    Matrix4d.require4x4(m)

    Pga3dVector(
      x = rowDot(m, 0, v),
      y = rowDot(m, 1, v),
      z = rowDot(m, 2, v),
    )

  def preimage(m: ArrayView2d[Double], plane: Pga3dPlane): Pga3dPlane =
    Matrix4d.require4x4(m)

    Pga3dPlane(
      x = columnDot(m, 0, plane),
      y = columnDot(m, 1, plane),
      z = columnDot(m, 2, plane),
      w = columnDot(m, 3, plane),
    )

  private inline def rowDot(m: ArrayView2d[Double], row: Int, p: Pga3dPoint): Double =
    m(row, 0) * p.x + m(row, 1) * p.y + m(row, 2) * p.z + m(row, 3)

  private inline def rowDot(m: ArrayView2d[Double], row: Int, v: Pga3dVector): Double =
    m(row, 0) * v.x + m(row, 1) * v.y + m(row, 2) * v.z

  private inline def columnDot(m: ArrayView2d[Double], column: Int, plane: Pga3dPlane): Double =
    m(0, column) * plane.x + m(1, column) * plane.y + m(2, column) * plane.z + m(3, column) * plane.w
