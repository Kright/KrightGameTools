package me.kright.gametools.pga.codegen.scalagen.common.ops

import me.kright.gametools.ga.MultiVector
import me.kright.gametools.pga.codegen.scalagen.common.{GeneratedCode, MultivectorUnaryOp, ScalaCodeBuilder, ScalaPgaAlgebra}
import me.kright.gametools.symbolic.Sym

import scala.collection.immutable.ArraySeq

object DefToMatrix:
  def apply()(using algebra: ScalaPgaAlgebra): MultivectorUnaryOp =
    MultivectorUnaryOp { (cls, motor) =>
      GeneratedCode { code =>
        if (cls == algebra.motor) {
          generateMethod(code, sandwichRows(motor).map(_.map(_.groupMultipliers().toString)), entriesSeparator = ",\n")
        }
        if (cls == algebra.rotor) {
          generateFromAxes(code)
        }
      }
    }

  private def generateFromAxes(code: ScalaCodeBuilder)(using algebra: ScalaPgaAlgebra): Unit =
    val fields = algebra.vector.variableFields.map(_.name)
    val axes = fields.map(axis => s"val o$axis = axis${axis.toUpperCase}")
    val rotation = fields.map(row => fields.map(column => s"o$column.$row"))
    generateMethod(code, rotation, entriesSeparator = ", ", prelude = axes)
    generateMethod(code, rotation.map(_ :+ "0.0") :+ (fields.map(_ => "0.0") :+ "normSquare"), entriesSeparator = ", ", prelude = axes)

  def generateFromMatrix(code: ScalaCodeBuilder, fromAxesNormalizes: Boolean)(using algebra: ScalaPgaAlgebra): Unit =
    val rotor = algebra.rotor.name
    val axes = algebra.vector.variableFields.map(_.name)
    val size = axes.size
    code("\n/** the matrix must have no scale and no mirroring, this is not checked */")
    code(s"def fromMatrix(m: ArrayView2d[Double]): $rotor =")
    code.block {
      code(s"require(m.shape0 == m.shape1 && (m.shape0 == $size || m.shape0 == ${size + 1}))")
      code("")
      code("fromAxes(")
      code.block {
        for ((axis, column) <- axes.zipWithIndex) {
          code(s"axis${axis.toUpperCase} = ${algebra.vector.name}(${axes.indices.map(row => s"m($row, $column)").mkString(", ")}),")
        }
      }
      code(if (fromAxesNormalizes) ")" else ").normalizedByNorm")
    }

  /** the matrix of `motor.sandwich(projectivePoint)` */
  def sandwichRows(motor: MultiVector[Sym])(using algebra: ScalaPgaAlgebra): Seq[Seq[Sym]] =
    val fields = algebra.projectivePoint.variableFields
    val columns = fields.map(f => motor.sandwich(MultiVector[Sym](algebra.pga, f.basisBladeWithSign)))
    fields.map(f => columns.map(_.apply(f.basisBladeWithSign)))

  def generateMethod(code: ScalaCodeBuilder, rows: Seq[Seq[String]], entriesSeparator: String, prelude: Seq[String] = ArraySeq.empty): Unit =
    val matrixName = s"Matrix${rows.size}d"
    code(s"\ndef to$matrixName: ArrayView2dFlat[Double] =")
    code.block {
      prelude.foreach(code(_))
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

  def rotorImports(using algebra: ScalaPgaAlgebra): String =
    val size = algebra.vector.variableFields.size
    s"""import me.kright.arrayview.{ArrayView2d, ArrayView2dFlat}
       |import me.kright.gametools.matrix.{Matrix${size}d, Matrix${size + 1}d}
       |""".stripMargin
