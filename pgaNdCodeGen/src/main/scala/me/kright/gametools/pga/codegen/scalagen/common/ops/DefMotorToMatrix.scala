package me.kright.gametools.pga.codegen.scalagen.common.ops

import me.kright.gametools.ga.MultiVector
import me.kright.gametools.pga.codegen.scalagen.common.{GeneratedCode, MultivectorUnaryOp, ScalaCodeBuilder, ScalaPgaAlgebra}
import me.kright.gametools.symbolic.Sym

object DefMotorToMatrix:
  def apply()(using algebra: ScalaPgaAlgebra): MultivectorUnaryOp =
    MultivectorUnaryOp { (cls, motor) =>
      GeneratedCode { code =>
        if (cls == algebra.motor) {
          generateMethod(code, sandwichRows(motor).map(_.map(_.groupMultipliers().toString)), entriesSeparator = ",\n")
        }
      }
    }

  /** the matrix of `motor.sandwich(projectivePoint)` */
  def sandwichRows(motor: MultiVector[Sym])(using algebra: ScalaPgaAlgebra): Seq[Seq[Sym]] =
    val fields = algebra.projectivePoint.variableFields
    val columns = fields.map(f => motor.sandwich(MultiVector[Sym](algebra.pga, f.basisBladeWithSign)))
    fields.map(f => columns.map(_.apply(f.basisBladeWithSign)))

  def generateMethod(code: ScalaCodeBuilder, rows: Seq[Seq[String]], entriesSeparator: String): Unit =
    val matrixName = s"Matrix${rows.size}d"
    code(s"\ndef to$matrixName: ArrayView2dFlat[Double] =")
    code.block {
      code(s"$matrixName(Array(")
      code.block {
        rows.foreach(row => code(row.mkString("", entriesSeparator, ",")))
      }
      code("))")
    }

  def imports(using algebra: ScalaPgaAlgebra): String =
    s"""import me.kright.arrayview.ArrayView2dFlat
       |import me.kright.gametools.matrix.Matrix${algebra.projectivePoint.variableFields.size}d
       |""".stripMargin
