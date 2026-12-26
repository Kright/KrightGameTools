package me.kright.gametools.util

import org.scalatest.funsuite.AnyFunSuite

import java.util.concurrent.locks.ReentrantLock


class LockOpsTest extends AnyFunSuite {

  test("withLock holds the lock during the body") {
    val lock = new ReentrantLock()
    assert(lock.withLock(lock.isLocked))
    assert(!lock.isLocked)
  }

  test("the lock is released when the body throws") {
    val lock = new ReentrantLock()
    assertThrows[IllegalStateException](lock.withLock(throw new IllegalStateException()))
    assert(!lock.isLocked)
  }

  test("the lock is released when the body returns from the enclosing method") {
    val lock = new ReentrantLock()

    def returnUnderLock(): Int = {
      lock.withLock { return 1 }
      2
    }

    assert(returnUnderLock() == 1)
    assert(!lock.isLocked)
  }
}
