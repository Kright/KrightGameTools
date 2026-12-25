package me.kright.gametools.pga3d.geom

import me.kright.arrayview.ArrayView2d
import me.kright.gametools.flatarray.FlatDoubleSerializer
import me.kright.gametools.mathutil.CanEqualWithEps
import me.kright.gametools.pga3d.Pga3dRotor

/** Turns in radians by the right hand about the own axes: z, then the new y, then the new x. The same as x, y, z about the fixed axes */
case class Pga3dEulerZYX(z: Double,
                         y: Double,
                         x: Double) derives CanEqual, CanEqualWithEps, FlatDoubleSerializer:

  def toRotor: Pga3dRotor =
    val cz = Math.cos(z * 0.5)
    val sz = Math.sin(z * 0.5)
    val cy = Math.cos(y * 0.5)
    val sy = Math.sin(y * 0.5)
    val cx = Math.cos(x * 0.5)
    val sx = Math.sin(x * 0.5)
    Pga3dRotor(
      s = cz * cy * cx + sz * sy * sx,
      xy = cz * sy * sx - sz * cy * cx,
      xz = cz * sy * cx + sz * cy * sx,
      yz = sz * sy * cx - cz * cy * sx,
    )


object Pga3dEulerZYX:
  /** `y` is within ±π/2, and at ±π/2 `x` is 0 */
  def apply(rotor: Pga3dRotor): Pga3dEulerZYX =
    // the axes y, x, z shifted cyclically to z, y, x
    Pga3dEuler.of(rotor.s, rotor.yz, -rotor.xy, -rotor.xz)((first, middle, last) => new Pga3dEulerZYX(first, middle, last))

  /** the matrix must have no scale and no mirroring, this is not checked, see [[Pga3dRotor.nearestTo]] */
  def apply(matrix: ArrayView2d[Double]): Pga3dEulerZYX =
    Pga3dEulerZYX(Pga3dRotor.fromMatrix(matrix))
