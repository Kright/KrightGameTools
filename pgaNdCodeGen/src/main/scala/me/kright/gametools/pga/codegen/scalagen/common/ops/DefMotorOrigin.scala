package me.kright.gametools.pga.codegen.scalagen.common.ops

import me.kright.gametools.pga.codegen.scalagen.common.{GeneratedCode, MultivectorUnaryOp, ScalaPgaAlgebra}

object DefMotorOrigin:
  def apply()(using algebra: ScalaPgaAlgebra): MultivectorUnaryOp =
    MultivectorUnaryOp { (cls, _) =>
      GeneratedCode { code =>
        if (cls == algebra.motor) {
          code(
            s"""
               |def origin: ${algebra.point.typeName} =
               |  sandwich(${algebra.pointCenter.name}).toPoint""".stripMargin
          )
        }
      }
    }
