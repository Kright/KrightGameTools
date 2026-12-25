package me.kright.gametools.pga2d.geom

import me.kright.gametools.pga2d.{Pga2dGenerators, Pga2dPoint, Pga2dTranslator, Pga2dVector}
import org.scalacheck.Gen

object Pga2dPhysicsGenerators:
  def pointIn(box: Pga2dAABB): Gen[Pga2dPoint] =
    for {
      x <- Pga2dVectorMathGenerators.doubleInRange(box.min.x, box.max.x)
      y <- Pga2dVectorMathGenerators.doubleInRange(box.min.y, box.max.y)
    } yield Pga2dPoint(x, y)

  def vectorIn(box: Pga2dAABB): Gen[Pga2dVector] =
    pointIn(box).map(_.toVectorUnsafe)

  def aabbIn(aabb: Pga2dAABB): Gen[Pga2dAABB] =
    for {
      a <- pointIn(aabb)
      b <- pointIn(aabb)
    } yield Pga2dAABB(a).union(b)

  def obbWithCenterIn(aabb: Pga2dAABB): Gen[Pga2dOBB] =
    for {
      center <- pointIn(aabb)
      rotor <- Pga2dGenerators.normalizedRotors
      halfSize <- vectorIn(Pga2dAABB(Pga2dPoint(0, 0), Pga2dPoint(3, 3)))
    } yield Pga2dOBB(Pga2dTranslator.addVector(center.toVectorUnsafe).geometric(rotor), halfSize)

  def edgeIn(aabb: Pga2dAABB): Gen[Pga2dEdge] =
    for {
      a <- pointIn(aabb)
      b <- pointIn(aabb)
    } yield Pga2dEdge(a, b)

  def triangleIn(aabb: Pga2dAABB): Gen[Pga2dTriangle] =
    for {
      a <- pointIn(aabb)
      b <- pointIn(aabb)
      c <- pointIn(aabb)
    } yield Pga2dTriangle(a, b, c)
