package me.kright.gametools.pga.codegen.scalagen.pga3d.ops

import me.kright.gametools.ga.PGA3
import me.kright.gametools.pga.codegen.common.{FormulaTemplate, SharedFormulas}
import me.kright.gametools.pga.codegen.scalagen.common.{GeneratedCode, MultivectorUnaryOp}
import me.kright.gametools.pga.codegen.scalagen.common.ops.DefToMatrix
import me.kright.gametools.pga.codegen.scalagen.pga3d.Pga3dScalaAlgebra
import me.kright.gametools.pga.codegen.scalagen.pga3d.Pga3dScalaAlgebra.{planeCentral, rotor, vector}

object DefObjectMethodsForRotor:
  def apply()(using pga3: PGA3): MultivectorUnaryOp =
    MultivectorUnaryOp { (cls, v) =>
      GeneratedCode { code =>
        if (cls == rotor) {
          code(s"\nval id: ${cls.typeName} = ${cls.typeName}(1.0, 0.0, 0.0, 0.0)")

          code(s"\ndef rotation(from: ${planeCentral.name}, to: ${planeCentral.name}): ${cls.name} = {")
          code.block {
            code("import me.kright.gametools.mathutil.ExactArith.diffOfProducts")
            code("")
            code(FormulaTemplate.renderScala(SharedFormulas.rotorRotation, Pga3dScalaAlgebra.typeNamePrefix))
          }
          code("}")

          code(
            s"""
               |def rotation(from: ${vector.name}, to: ${vector.name}): ${cls.name} =
               |  rotation(from.dual, to.dual)
               |
               |def fromAxes(axisX: ${vector.name}, axisY: ${vector.name}, axisZ: ${vector.name}): ${cls.name} = {
               |  val m00 = axisX.x
               |  val m10 = axisX.y
               |  val m20 = axisX.z
               |  val m01 = axisY.x
               |  val m11 = axisY.y
               |  val m21 = axisY.z
               |  val m02 = axisZ.x
               |  val m12 = axisZ.y
               |  val m22 = axisZ.z
               |
               |  val tr = m00 + m11 + m22
               |  val max = Math.max(tr, Math.max(m00, Math.max(m11, m22)))
               |
               |  val rotor =
               |    if (tr == max) {
               |      val s = Math.sqrt(1.0 + tr)
               |      val invS = 0.5 / s
               |      ${cls.name}(
               |        s = 0.5 * s,
               |        xy = (m01 - m10) * invS,
               |        xz = (m02 - m20) * invS,
               |        yz = (m12 - m21) * invS
               |      )
               |    } else if (m00 == max) {
               |      val yz = Math.sqrt(1.0 + m00 - m11 - m22)
               |      val invYZ = 0.5 / yz
               |      ${cls.name}(
               |        s = (m12 - m21) * invYZ,
               |        xy = (m20 + m02) * invYZ,
               |        xz = -(m10 + m01) * invYZ,
               |        yz = 0.5 * yz
               |      )
               |    } else if (m11 == max) {
               |      val xz = Math.sqrt(1.0 - m00 + m11 - m22)
               |      val invXZ = 0.5 / xz
               |      ${cls.name}(
               |        s = (m02 - m20) * invXZ,
               |        xy = -(m12 + m21) * invXZ,
               |        xz = 0.5 * xz,
               |        yz = -(m10 + m01) * invXZ
               |      )
               |    } else {
               |      val xy = Math.sqrt(1.0 - m00 - m11 + m22)
               |      val invXY = 0.5 / xy
               |      ${cls.name}(
               |        s = (m01 - m10) * invXY,
               |        xy = 0.5 * xy,
               |        xz = -(m12 + m21) * invXY,
               |        yz = (m20 + m02) * invXY
               |      )
               |    }
               |
               |  rotor.normalizedByNorm
               |}""".stripMargin)

          DefToMatrix.generateRotorFromMatrix(code)(using Pga3dScalaAlgebra)

          code(
            s"""
               |/** the rotation nearest to a 3x3 or 4x4 matrix with any scale or stretch; a mirroring matrix or one whose smallest stretch is less than 1e-9 of their sum is rejected */
               |def nearestTo(m: ArrayView2d[Double]): ${cls.name} =
               |  require(m.shape0 == m.shape1 && (m.shape0 == 3 || m.shape0 == 4))
               |
               |  val m00 = m(0, 0)
               |  val m01 = m(0, 1)
               |  val m02 = m(0, 2)
               |  val m10 = m(1, 0)
               |  val m11 = m(1, 1)
               |  val m12 = m(1, 2)
               |  val m20 = m(2, 0)
               |  val m21 = m(2, 1)
               |  val m22 = m(2, 2)
               |
               |  // the dot product of the matrix and rotor.toMatrix3d is a quadratic form of (s, xy, xz, yz), the nearest rotor maximizes it
               |  val eigen = SymmetricMatrixDiagonalization.eigen(Matrix4d(Array(
               |    m00 + m11 + m22, m01 - m10, m02 - m20, m12 - m21,
               |    m01 - m10, m22 - m00 - m11, -(m12 + m21), m02 + m20,
               |    m02 - m20, -(m12 + m21), m11 - m00 - m22, -(m01 + m10),
               |    m12 - m21, m02 + m20, -(m01 + m10), m00 - m11 - m22,
               |  )))
               |  val biggest = (0 until 4).maxBy(eigen.diagonal(_))
               |  val smallest = (0 until 4).minBy(eigen.diagonal(_))
               |
               |  // the eigenvalues are the sums of the three stretches with an even number of minuses, the smallest stretch gets the minus of a mirroring
               |  val smallestStretch = 0.5 * (eigen.diagonal(biggest) + eigen.diagonal(smallest))
               |  require(smallestStretch > 1e-9 * eigen.diagonal(biggest), s"the matrix is mirroring or flattened: its smallest stretch is $$smallestStretch")
               |
               |  val v = eigen.vectors
               |  ${cls.name}(v(0, biggest), v(1, biggest), v(2, biggest), v(3, biggest)).normalizedByNorm""".stripMargin)
        }
      }
    }
