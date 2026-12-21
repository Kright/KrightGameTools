package me.kright.gametools.matrix

import me.kright.arrayview.{ArrayView2d, ArrayView2dFlat}


/** the hardcoded formulas for 4x4 matrices; the arguments may be any views */
object Matrix4d:
  def apply(array: Array[Double]): ArrayView2dFlat[Double] =
    ArrayView2dFlat(array, 4, 4)

  private def minor(m: ArrayView2d[Double], y1: Int, y2: Int, y3: Int, x1: Int, x2: Int, x3: Int): Double =
    Matrix3d.determinant(
      m(y1, x1), m(y1, x2), m(y1, x3),
      m(y2, x1), m(y2, x2), m(y2, x3),
      m(y3, x1), m(y3, x2), m(y3, x3),
    )

  private def minor(m: ArrayView2d[Double], yExclude: Int, xExclude: Int): Double =
    minor(m,
      if (0 < yExclude) 0 else 1,
      if (1 < yExclude) 1 else 2,
      if (2 < yExclude) 2 else 3,
      if (0 < xExclude) 0 else 1,
      if (1 < xExclude) 1 else 2,
      if (2 < xExclude) 2 else 3,
    )

  def require4x4(m: ArrayView2d[Double]): Unit = {
    require(m.w == 4)
    require(m.h == 4)
  }

  def determinant(m: ArrayView2d[Double]): Double = {
    require4x4(m)

    val m00 = minor(m, 0, 0)
    val m01 = minor(m, 0, 1)
    val m02 = minor(m, 0, 2)
    val m03 = minor(m, 0, 3)

    m(0, 0) * m00 - m(0, 1) * m01 + m(0, 2) * m02 - m(0, 3) * m03
  }

  def inverted(m: ArrayView2d[Double]): ArrayView2dFlat[Double] =
    require4x4(m)

    val m00 = minor(m, 0, 0)
    val m01 = minor(m, 0, 1)
    val m02 = minor(m, 0, 2)
    val m03 = minor(m, 0, 3)

    val det = m(0, 0) * m00 - m(0, 1) * m01 + m(0, 2) * m02 - m(0, 3) * m03
    val d = 1.0 / det

    ArrayView2dFlat(Array(
      d * m00, -d * minor(m, 1, 0), d * minor(m, 2, 0), -d * minor(m, 3, 0),
      -d * m01, d * minor(m, 1, 1), -d * minor(m, 2, 1), d * minor(m, 3, 1),
      d * m02, -d * minor(m, 1, 2), d * minor(m, 2, 2), -d * minor(m, 3, 2),
      -d * m03, d * minor(m, 1, 3), -d * minor(m, 2, 3), d * minor(m, 3, 3),
    ), 4, 4)
