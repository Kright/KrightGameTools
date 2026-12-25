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

  def generateRotorFromMatrix(code: ScalaCodeBuilder)(using algebra: ScalaPgaAlgebra): Unit =
    val axes = algebra.vector.variableFields.map(_.name)
    val size = axes.size
    code("\n/** the matrix must have no scale and no mirroring, this is not checked, see [[nearestTo]] */")
    code(s"def fromMatrix(m: ArrayView2d[Double]): ${algebra.rotor.name} =")
    code.block {
      code(s"require(m.shape0 == m.shape1 && (m.shape0 == $size || m.shape0 == ${size + 1}))")
      code("")
      code("fromAxes(")
      code.block {
        for ((axis, column) <- axes.zipWithIndex) {
          code(s"axis${axis.toUpperCase} = ${vectorFromColumn(column)},")
        }
      }
      code(")")
    }

  def generateMotorFromMatrix(code: ScalaCodeBuilder)(using algebra: ScalaPgaAlgebra): Unit =
    val size = algebra.vector.variableFields.size
    val lastRow = ("0" * size + "1").mkString(", ")
    code(s"\n/** the matrix must have no scale, no mirroring and the last row ($lastRow), this is not checked, see [[${algebra.rotor.name}.nearestTo]] */")
    code(s"def fromMatrix(m: ArrayView2d[Double]): ${algebra.motor.name} =")
    code.block {
      code(s"require(m.shape0 == ${size + 1} && m.shape1 == ${size + 1})")
      code("")
      code(s"${algebra.translator.name}.addVector(${vectorFromColumn(size)}).geometric(${algebra.rotor.name}.fromMatrix(m))")
    }

  private def vectorFromColumn(column: Int)(using algebra: ScalaPgaAlgebra): String =
    algebra.vector.variableFields.indices.map(row => s"m($row, $column)").mkString(s"${algebra.vector.name}(", ", ", ")")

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

  private def imports(views: String, matrices: String): String =
    s"""import me.kright.arrayview.$views
       |import me.kright.gametools.matrix.$matrices
       |""".stripMargin

  def transformImports(using algebra: ScalaPgaAlgebra): String =
    imports("ArrayView2dFlat", s"Matrix${algebra.projectivePoint.variableFields.size}d")

  def motorImports(using algebra: ScalaPgaAlgebra): String =
    imports("{ArrayView2d, ArrayView2dFlat}", s"Matrix${algebra.projectivePoint.variableFields.size}d")

  def rotorImports(using algebra: ScalaPgaAlgebra): String =
    val size = algebra.vector.variableFields.size
    val eigen = if (size == 3) ", SymmetricMatrixDiagonalization" else ""
    imports("{ArrayView2d, ArrayView2dFlat}", s"{Matrix${size}d, Matrix${size + 1}d$eigen}")
