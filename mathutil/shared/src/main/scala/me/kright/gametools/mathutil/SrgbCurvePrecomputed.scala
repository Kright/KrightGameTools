package me.kright.gametools.mathutil

import me.kright.gametools.mathutil.MathUtil.clamp

/** [[SrgbCurve]] by tables, for the bytes of pictures
 *
 * @param steps the size of the table of `fromLinear`, in bytes. Its error is within 0.5 + 1650 / steps of a byte;
 *              from 3300 steps on every byte comes back after `toLinear` */
final class SrgbCurvePrecomputed(val steps: Int = 16383) {
  require(steps > 0)

  private val lights: Array[Float] = Array.tabulate(256)(byte => SrgbCurve.toLinear(byte / 255.0).toFloat)

  private val bytes: Array[Byte] = Array.tabulate(steps + 1)(i => math.round(SrgbCurve.fromLinear(i.toDouble / steps) * 255).toByte)

  /** @param byte from 0 to 255 */
  def toLinear(byte: Int): Float =
    lights(byte)

  /** @param light less than 0 is 0, more than 1 is 255 */
  def fromLinear(light: Float): Int =
    bytes((light.clamp(0f, 1f) * steps.toFloat + 0.5f).toInt) & 0xFF
}
