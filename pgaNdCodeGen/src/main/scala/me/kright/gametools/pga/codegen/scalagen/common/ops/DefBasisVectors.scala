package me.kright.gametools.pga.codegen.scalagen.common.ops

import me.kright.gametools.pga.codegen.scalagen.common.{GeneratedCode, MultivectorUnaryOp, ScalaPgaAlgebra}

object DefBasisVectors:
  def apply()(using algebra: ScalaPgaAlgebra): MultivectorUnaryOp =
    MultivectorUnaryOp { (cls, _) =>
      GeneratedCode { code =>
        if (cls == algebra.vector) {
          code("")
          for ((field, i) <- cls.variableFields.zipWithIndex) {
            val args = cls.variableFields.indices.map(j => if (j == i) "1.0" else "0.0").mkString(", ")
            code(s"val ${field.name}: ${cls.typeName} = ${cls.typeName}($args)")
          }
        }
      }
    }
