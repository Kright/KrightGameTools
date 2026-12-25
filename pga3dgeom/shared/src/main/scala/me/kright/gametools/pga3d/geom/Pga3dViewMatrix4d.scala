package me.kright.gametools.pga3d.geom

import me.kright.arrayview.{ArrayView2d, ArrayView2dFlat}
import me.kright.gametools.matrix.Matrix4d
import me.kright.gametools.pga3d.{Pga3dPlane, Pga3dPoint, Pga3dVector}

import scala.collection.immutable.ArraySeq

/**
 * The matrices of a camera in a right-handed world. The conventions:
 *  - view space, as in OpenGL, Blender, glTF and OpenXR: x to the right, y up, forward along -z. It is right-handed:
 *    the view of a camera with the pose `motor` is `motor.reverse.toMatrix4d`;
 *  - clip space, as in Direct3D, Metal and WebGPU: x and y within ±w, z from 0 to w, y up;
 *  - the depth z / w is reversed: 1 at the near plane, falling to 0 at infinity for [[perspective]]
 *    and at the far side of the box for [[orthographic]].
 */
object Pga3dViewMatrix4d:
  /** `forward` and `up` are of any lengths and not parallel, which is not checked */
  def view(eye: Pga3dPoint, forward: Pga3dVector, up: Pga3dVector): ArrayView2dFlat[Double] =
    val forwardAxis = forward.normalizedByNorm
    val rightAxis = Pga3dVector.crossRightHanded(forwardAxis, up).normalizedByNorm
    val upAxis = Pga3dVector.crossRightHanded(rightAxis, forwardAxis)
    //@formatter:off
    Matrix4d(Array(
      rightAxis.x, rightAxis.y, rightAxis.z, -rightAxis.antiDotI(eye),
      upAxis.x, upAxis.y, upAxis.z, -upAxis.antiDotI(eye),
      -forwardAxis.x, -forwardAxis.y, -forwardAxis.z, forwardAxis.antiDotI(eye),
      0.0, 0.0, 0.0, 1.0,
    ))
    //@formatter:on

  def viewThrough(rectangle: Pga3dRectangle, eye: Pga3dPoint): ArrayView2dFlat[Double] =
    view(eye, forward = -rectangle.normal, up = rectangle.halfUp)

  def perspective(window: Pga3dViewWindow, near: Double): ArrayView2dFlat[Double] =
    val width = window.width
    val height = window.height
    //@formatter:off
    Matrix4d(Array(
      2.0 / width, 0.0, (window.right + window.left) / width, 0.0,
      0.0, 2.0 / height, (window.top + window.bottom) / height, 0.0,
      0.0, 0.0, 0.0, near,
      0.0, 0.0, -1.0, 0.0,
    ))
    //@formatter:on

  /** what is from near to far ahead of the eye has z from -far to -near */
  def orthographic(boxInViewSpace: Pga3dAABB): ArrayView2dFlat[Double] =
    val min = boxInViewSpace.min
    val max = boxInViewSpace.max
    val size = boxInViewSpace.size
    //@formatter:off
    Matrix4d(Array(
      2.0 / size.x, 0.0, 0.0, -(max.x + min.x) / size.x,
      0.0, 2.0 / size.y, 0.0, -(max.y + min.y) / size.y,
      0.0, 0.0, 1.0 / size.z, -min.z / size.z,
      0.0, 0.0, 0.0, 1.0,
    ))
    //@formatter:on

  /** the sides of the clip space, positive inside: left, right, bottom, top, near (z = w), far (z = 0) */
  val clipPlanes: ArraySeq[Pga3dPlane] = ArraySeq(
    Pga3dPlane(1.0, 0.0, 0.0, 1.0),
    Pga3dPlane(-1.0, 0.0, 0.0, 1.0),
    Pga3dPlane(0.0, 1.0, 0.0, 1.0),
    Pga3dPlane(0.0, -1.0, 0.0, 1.0),
    Pga3dPlane(0.0, 0.0, -1.0, 1.0),
    Pga3dPlane(0.0, 0.0, 1.0, 0.0),
  )

  /**
   * What is seen, in the space that the matrix takes to the clip space: the preimages of [[clipPlanes]], in
   * their order. A clip plane whose preimage is at infinity is left out: the far one of [[perspective]].
   * The matrix is in the conventions of this object, before a matrix that converts to other ones.
   */
  def viewVolume(toClipSpace: ArrayView2d[Double]): Pga3dConvexVolume =
    Pga3dConvexVolume(clipPlanes.iterator.map(Pga3dMatrix4d.preimage(toClipSpace, _)).filter(_.bulkNormSquare > 0.0))
