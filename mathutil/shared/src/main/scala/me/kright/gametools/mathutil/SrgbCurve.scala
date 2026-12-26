package me.kright.gametools.mathutil

/** between a value of sRGB and linear light, both from 0 to 1, by the standard IEC 61966-2-1 */
object SrgbCurve {
  def toLinear(srgb: Double): Double =
    if (srgb <= 0.04045) srgb / 12.92
    else math.pow((srgb + 0.055) / 1.055, 2.4)

  def fromLinear(light: Double): Double =
    if (light <= 0.0031308) light * 12.92
    else 1.055 * math.pow(light, 1 / 2.4) - 0.055
}
