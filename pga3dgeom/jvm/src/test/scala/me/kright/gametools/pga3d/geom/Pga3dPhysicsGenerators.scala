package me.kright.gametools.pga3d.geom

import me.kright.gametools.pga3d.{Pga3dGenerators, Pga3dPoint, Pga3dTranslator, Pga3dVector}
import org.scalacheck.Gen

object Pga3dPhysicsGenerators:
  def pointIn(box: Pga3dAABB): Gen[Pga3dPoint] =
    for {
      x <- Pga3dVectorMathGenerators.doubleInRange(box.min.x, box.max.x)
      y <- Pga3dVectorMathGenerators.doubleInRange(box.min.y, box.max.y)
      z <- Pga3dVectorMathGenerators.doubleInRange(box.min.z, box.max.z)
    } yield Pga3dPoint(x, y, z)

  def vectorIn(box: Pga3dAABB): Gen[Pga3dVector] =
    pointIn(box).map(_.toVectorUnsafe)

  def aabbIn(aabb: Pga3dAABB): Gen[Pga3dAABB] =
    for {
      a <- pointIn(aabb)
      b <- pointIn(aabb)
    } yield Pga3dAABB(a).union(b)

  def obbWithCenterIn(aabb: Pga3dAABB): Gen[Pga3dOBB] =
    for {
      center <- pointIn(aabb)
      rotor <- Pga3dGenerators.normalizedRotors
      halfSize <- vectorIn(Pga3dAABB(Pga3dPoint(0, 0, 0), Pga3dPoint(3, 3, 3)))
    } yield Pga3dOBB(Pga3dTranslator.addVector(center.toVectorUnsafe).geometric(rotor), halfSize)

  def edgeIn(aabb: Pga3dAABB): Gen[Pga3dEdge] =
    for {
      a <- pointIn(aabb)
      b <- pointIn(aabb)
    } yield Pga3dEdge(a, b)

  def triangleIn(aabb: Pga3dAABB): Gen[Pga3dTriangle] =
    for {
      a <- pointIn(aabb)
      b <- pointIn(aabb)
      c <- pointIn(aabb)
    } yield Pga3dTriangle(a, b, c)

  def rectangleWithCenterIn(aabb: Pga3dAABB): Gen[Pga3dRectangle] =
    for {
      center <- pointIn(aabb)
      rotor <- Pga3dGenerators.normalizedRotors
      halfWidth <- Gen.choose(0.1, 3.0)
      halfHeight <- Gen.choose(0.1, 3.0)
    } yield Pga3dRectangle(center, halfRight = rotor.axisX * halfWidth, halfUp = rotor.axisY * halfHeight)
