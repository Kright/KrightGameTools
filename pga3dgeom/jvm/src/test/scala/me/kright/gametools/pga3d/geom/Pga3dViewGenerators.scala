package me.kright.gametools.pga3d.geom

import org.scalacheck.Gen

object Pga3dViewGenerators:
  val windows: Gen[Pga3dViewWindow] =
    for {
      left <- Gen.choose(-2.0, 1.0)
      bottom <- Gen.choose(-2.0, 1.0)
      width <- Gen.choose(0.1, 3.0)
      height <- Gen.choose(0.1, 3.0)
    } yield Pga3dViewWindow(left = left, right = left + width, bottom = bottom, top = bottom + height)
