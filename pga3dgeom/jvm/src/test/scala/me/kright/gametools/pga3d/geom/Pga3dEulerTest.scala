package me.kright.gametools.pga3d.geom

import me.kright.gametools.pga3d.{Pga3dGenerators, Pga3dRotor, Pga3dVector}
import org.scalacheck.Gen
import org.scalatest.funsuite.AnyFunSuiteLike
import org.scalatestplus.scalacheck.ScalaCheckPropertyChecks

import scala.collection.immutable.ArraySeq

class Pga3dEulerTest extends AnyFunSuiteLike with ScalaCheckPropertyChecks:
  private val halfPi = Math.PI / 2
  private val angles = Gen.oneOf(Gen.choose(-3.14, 3.14), Gen.oneOf(0.0, 1e-300, 1e-9, -1.0, halfPi))
  private val middles = Gen.choose(-1.5, 1.5)

  private def turn(from: Pga3dVector, to: Pga3dVector, angle: Double): Pga3dRotor =
    val half = Pga3dRotor.rotation(from, from * Math.cos(angle * 0.5) + to * Math.sin(angle * 0.5))
    half.geometric(half)

  private def aboutX(angle: Double): Pga3dRotor = turn(Pga3dVector.y, Pga3dVector.z, angle)

  private def aboutY(angle: Double): Pga3dRotor = turn(Pga3dVector.z, Pga3dVector.x, angle)

  private def aboutZ(angle: Double): Pga3dRotor = turn(Pga3dVector.x, Pga3dVector.y, angle)

  private def difference(a: Pga3dRotor, b: Pga3dRotor): Double =
    Math.max((a.axisX - b.axisX).norm, Math.max((a.axisY - b.axisY).norm, (a.axisZ - b.axisZ).norm))

  test("a quarter turn about an axis, by the right hand") {
    for (aboutYRotor <- ArraySeq(Pga3dEulerYXZ(y = halfPi, x = 0, z = 0).toRotor, Pga3dEulerZYX(z = 0, y = halfPi, x = 0).toRotor)) {
      assert(aboutYRotor.sandwich(Pga3dVector.z).equalsWithEps(Pga3dVector.x, 1e-15))
    }
    for (aboutXRotor <- ArraySeq(Pga3dEulerYXZ(y = 0, x = halfPi, z = 0).toRotor, Pga3dEulerZYX(z = 0, y = 0, x = halfPi).toRotor)) {
      assert(aboutXRotor.sandwich(Pga3dVector.y).equalsWithEps(Pga3dVector.z, 1e-15))
    }
    for (aboutZRotor <- ArraySeq(Pga3dEulerYXZ(y = 0, x = 0, z = halfPi).toRotor, Pga3dEulerZYX(z = halfPi, y = 0, x = 0).toRotor)) {
      assert(aboutZRotor.sandwich(Pga3dVector.x).equalsWithEps(Pga3dVector.y, 1e-15))
    }
  }

  test("angles from a matrix give the rotation of the matrix, near the vertical too") {
    val offsets = Gen.oneOf(1.0, 1e-3, 1e-7, 1e-10)
    forAll(angles, angles, offsets, Gen.oneOf(-1.0, 1.0), MinSuccessful(1000)) { (first, last, offset, up) =>
      val yxz = Pga3dEuler.yxz(first, up * (halfPi - offset), last).toRotor
      assert(difference(Pga3dEuler.yxz(yxz.toMatrix3d).toRotor, yxz) < 1e-14)
      val zyx = Pga3dEuler.zyx(first, up * (halfPi - offset), last).toRotor
      assert(difference(Pga3dEuler.zyx(zyx.toMatrix4d).toRotor, zyx) < 1e-14)
    }
  }

  checkOrder("YXZ", aboutY, aboutX, aboutZ, Pga3dEulerYXZ(_, _, _).toRotor, r => { val e = Pga3dEulerYXZ(r); (e.y, e.x, e.z) })
  checkOrder("ZYX", aboutZ, aboutY, aboutX, Pga3dEulerZYX(_, _, _).toRotor, r => { val e = Pga3dEulerZYX(r); (e.z, e.y, e.x) })

  private def checkOrder(name: String,
                         turnFirst: Double => Pga3dRotor,
                         turnMiddle: Double => Pga3dRotor,
                         turnLast: Double => Pga3dRotor,
                         toRotor: (Double, Double, Double) => Pga3dRotor,
                         toAngles: Pga3dRotor => (Double, Double, Double)): Unit =

    def errorOfRoundTrip(rotor: Pga3dRotor): Double =
      difference(toRotor.tupled(toAngles(rotor)), rotor)

    def assertAngles(rotor: Pga3dRotor, expected: (Double, Double, Double), eps: Double): Unit =
      val found = toAngles(rotor)
      assert(Math.abs(found._1 - expected._1) < eps && Math.abs(found._2 - expected._2) < eps && Math.abs(found._3 - expected._3) < eps,
        s"$found != $expected")

    test(s"$name: toRotor is the product of the three turns") {
      forAll(angles, angles, angles, MinSuccessful(1000)) { (first, middle, last) =>
        val product = turnFirst(first).geometric(turnMiddle(middle)).geometric(turnLast(last))
        assert(difference(toRotor(first, middle, last), product) < 1e-14)
      }
    }

    test(s"$name: angles to a rotor and back are the same, whatever the length and the sign of the rotor") {
      forAll(angles, middles, angles, Gen.oneOf(1.0, -1.0, 1e-3, -1e3), MinSuccessful(1000)) { (first, middle, last, factor) =>
        assertAngles(toRotor(first, middle, last) * factor, (first, middle, last), 1e-13)
      }
    }

    test(s"$name: a rotor to angles and back is the same rotation, the angles are within their limits") {
      forAll(Pga3dGenerators.normalizedRotors, MinSuccessful(1000)) { rotor =>
        val (first, middle, last) = toAngles(rotor)
        assert(Math.abs(middle) <= halfPi && Math.abs(first) <= Math.PI && Math.abs(last) <= Math.PI)
        assert(errorOfRoundTrip(rotor) < 4e-12)
      }
    }

    test(s"$name: near the vertical the rotation keeps its precision") {
      val offsets = Gen.oneOf(0.0, 1e-16, 1e-12, 1.9e-12, 2.1e-12, 1e-10, 1e-8, 1e-5)
      forAll(angles, angles, offsets, Gen.oneOf(-1.0, 1.0), Gen.oneOf(-1.0, 1.0), MinSuccessful(3000)) { (first, last, offset, up, side) =>
        val error = errorOfRoundTrip(toRotor(first, up * (halfPi + side * offset), last))
        assert(error < (if (offset < 2e-12) 4e-12 else 1e-14), s"$error at $offset")
      }
    }

    test(s"$name: at the vertical the last angle is 0") {
      forAll(angles, angles, Gen.oneOf(-1.0, 1.0), MinSuccessful(1000)) { (first, last, up) =>
        val (_, foundMiddle, foundLast) = toAngles(toRotor(first, up * halfPi, last))
        assert(foundLast == 0.0 && Math.abs(foundMiddle - up * halfPi) < 1e-15)
      }
    }

    test(s"$name: a turn about one axis leaves the other two angles 0") {
      forAll(middles, MinSuccessful(1000)) { angle =>
        assertAngles(turnFirst(angle), (angle, 0.0, 0.0), 1e-15)
        assertAngles(turnMiddle(angle), (0.0, angle, 0.0), 1e-15)
        assertAngles(turnLast(angle), (0.0, 0.0, angle), 1e-15)
      }
    }
