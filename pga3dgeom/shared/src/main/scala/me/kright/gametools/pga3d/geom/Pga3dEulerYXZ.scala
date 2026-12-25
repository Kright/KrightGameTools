package me.kright.gametools.pga3d.geom

import me.kright.arrayview.ArrayView2d
import me.kright.gametools.flatarray.FlatDoubleSerializer
import me.kright.gametools.mathutil.CanEqualWithEps
import me.kright.gametools.pga3d.Pga3dRotor

/** Turns in radians by the right hand about the own axes: y, then the new x, then the new z. The same as z, x, y about the fixed axes */
case class Pga3dEulerYXZ(y: Double,
                         x: Double,
                         z: Double) derives CanEqual, CanEqualWithEps, FlatDoubleSerializer:

  def toRotor: Pga3dRotor =
    val cy = Math.cos(y * 0.5)
    val sy = Math.sin(y * 0.5)
    val cx = Math.cos(x * 0.5)
    val sx = Math.sin(x * 0.5)
    val cz = Math.cos(z * 0.5)
    val sz = Math.sin(z * 0.5)
    Pga3dRotor(
      s = cy * cx * cz + sy * sx * sz,
      xy = sy * sx * cz - cy * cx * sz,
      xz = sy * cx * cz - cy * sx * sz,
      yz = -cy * sx * cz - sy * cx * sz,
    )


object Pga3dEulerYXZ:
  /** `x` is within ±π/2, and at ±π/2 `z` is 0 */
  def apply(rotor: Pga3dRotor): Pga3dEulerYXZ =
    Pga3dEuler.of(rotor.s, rotor.xy, rotor.xz, rotor.yz)((first, middle, last) => new Pga3dEulerYXZ(first, middle, last))

  /** the matrix must have no scale and no mirroring, this is not checked, see [[Pga3dRotor.nearestTo]] */
  def apply(matrix: ArrayView2d[Double]): Pga3dEulerYXZ =
    Pga3dEulerYXZ(Pga3dRotor.fromMatrix(matrix))
