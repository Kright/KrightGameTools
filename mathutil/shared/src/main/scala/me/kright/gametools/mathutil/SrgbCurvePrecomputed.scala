package me.kright.gametools.mathutil

import me.kright.gametools.mathutil.MathUtil.clamp

/** [[SrgbCurve]] by tables of 17 KB, for the bytes of pictures */
final class SrgbCurvePrecomputed {
  private val lights: Array[Float] = Array.tabulate(256)(byte => SrgbCurve.toLinear(byte / 255.0).toFloat)

  private inline val steps = 16383

  // the darkest bytes of sRGB are 5 entries wide, so an entry moves the border between two of them by 1/10 of a byte
  private val bytes: Array[Byte] = Array.tabulate(steps + 1)(i => math.round(SrgbCurve.fromLinear(i.toDouble / steps) * 255).toByte)

  /** @param byte from 0 to 255 */
  def toLinear(byte: Int): Float =
    lights(byte)

  /** @param light less than 0 is 0, more than 1 is 255 */
  def fromLinear(light: Float): Int =
    bytes((light.clamp(0f, 1f) * steps + 0.5f).toInt) & 0xFF
}
