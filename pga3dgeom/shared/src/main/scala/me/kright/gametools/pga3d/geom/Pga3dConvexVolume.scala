package me.kright.gametools.pga3d.geom

import me.kright.gametools.flatarray.FlatArray
import me.kright.gametools.pga3d.{Pga3dPlane, Pga3dPoint, Pga3dVector}

/**
 * The intersection of half-spaces: a point is inside when `point v plane >= 0` for every plane, so the
 * normals of the planes point inwards. The planes are normalized by bulk, the test of a sphere relies on it.
 *
 * `mayIntersect` is false only for a shape that is wholly outside one of the planes: it is never false for
 * a shape that reaches the volume, and it is true for some shapes beside an edge or a corner that do not.
 */
final class Pga3dConvexVolume private(val planes: FlatArray[Pga3dPlane]):

  def contains(p: Pga3dPoint): Boolean =
    planes.foreach { plane =>
      if (!((p v plane) >= 0.0)) return false
    }
    true

  def mayIntersectSphere(x: Double, y: Double, z: Double, r: Double): Boolean =
    val center = Pga3dPoint(x, y, z)
    planes.foreach { plane =>
      if ((center v plane) < -r) return false
    }
    true

  inline def mayIntersect(sphere: Pga3dSphere): Boolean =
    mayIntersectSphere(sphere.center.x, sphere.center.y, sphere.center.z, sphere.r)

  def mayIntersect(aabb: Pga3dAABB): Boolean =
    planes.foreach { plane =>
      val innermostVertex = Pga3dPoint(
        x = if (plane.x >= 0.0) aabb.max.x else aabb.min.x,
        y = if (plane.y >= 0.0) aabb.max.y else aabb.min.y,
        z = if (plane.z >= 0.0) aabb.max.z else aabb.min.z,
      )
      if ((innermostVertex v plane) < 0.0) return false
    }
    true

  def mayIntersect(box: Pga3dOBB): Boolean =
    val center = box.center
    val ox = box.motor.axisX
    val oy = box.motor.axisY
    val oz = box.motor.axisZ
    val h = box.halfSize
    planes.foreach { plane =>
      val normal = Pga3dVector(plane.x, plane.y, plane.z)
      val reach = Math.abs(normal.antiDotI(ox)) * h.x + Math.abs(normal.antiDotI(oy)) * h.y + Math.abs(normal.antiDotI(oz)) * h.z
      if ((center v plane) < -reach) return false
    }
    true


object Pga3dConvexVolume:
  def apply(planes: IterableOnce[Pga3dPlane]): Pga3dConvexVolume =
    new Pga3dConvexVolume(planes.iterator.map(_.normalizedByBulk).to(FlatArray))
