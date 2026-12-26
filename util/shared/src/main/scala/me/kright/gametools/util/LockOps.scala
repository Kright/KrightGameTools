package me.kright.gametools.util

import java.util.concurrent.locks.Lock


extension (lock: Lock) {
  inline def withLock[T](inline body: T): T = {
    lock.lock()
    try {
      body
    } finally {
      lock.unlock()
    }
  }
}
