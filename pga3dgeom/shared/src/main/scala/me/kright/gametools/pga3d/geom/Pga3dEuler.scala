package me.kright.gametools.pga3d.geom

import me.kright.arrayview.ArrayView2d
import me.kright.gametools.pga3d.Pga3dRotor

object Pga3dEuler:
  inline def yxz(y: Double, x: Double, z: Double): Pga3dEulerYXZ =
    Pga3dEulerYXZ(y, x, z)

  inline def yxz(rotor: Pga3dRotor): Pga3dEulerYXZ =
    Pga3dEulerYXZ(rotor)

  /** the matrix must have no scale and no mirroring, this is not checked, see [[Pga3dRotor.nearestTo]] */
  inline def yxz(matrix: ArrayView2d[Double]): Pga3dEulerYXZ =
    Pga3dEulerYXZ(matrix)

  inline def zyx(z: Double, y: Double, x: Double): Pga3dEulerZYX =
    Pga3dEulerZYX(z, y, x)

  inline def zyx(rotor: Pga3dRotor): Pga3dEulerZYX =
    Pga3dEulerZYX(rotor)

  /** the matrix must have no scale and no mirroring, this is not checked, see [[Pga3dRotor.nearestTo]] */
  inline def zyx(matrix: ArrayView2d[Double]): Pga3dEulerZYX =
    Pga3dEulerZYX(matrix)

  /**
   * For the order y, x, z. The vector a is cos - sin of the half of the middle angle, turned by the half sum
   * of the other two; b is cos + sin of it, turned by their half difference
   */
  private[geom] inline def of[T](s: Double, xy: Double, xz: Double, yz: Double)(inline make: (Double, Double, Double) => T): T =
    val bCos = s - yz
    val bSin = xz + xy
    var aCos = s + yz
    var aSin = xz - xy
    val a = aCos * aCos + aSin * aSin
    val b = bCos * bCos + bSin * bSin
    val middle = Math.atan2(2.0 * (xz * xy - s * yz), Math.sqrt(a * b))
    // closer than 2e-12 to the vertical the last angle is 0, the error of the rotation is up to 4e-12
    if (a < 1e-24 * b) {
      aCos = bCos
      aSin = bSin
    }
    if (b < 1e-24 * a) {
      make(Math.atan2(2.0 * aSin * aCos, aCos * aCos - aSin * aSin), middle, 0.0)
    } else {
      make(
        Math.atan2(aCos * bSin + aSin * bCos, aCos * bCos - aSin * bSin),
        middle,
        Math.atan2(aSin * bCos - aCos * bSin, aCos * bCos + aSin * bSin),
      )
    }
