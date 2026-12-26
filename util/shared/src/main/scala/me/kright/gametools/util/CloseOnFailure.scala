package me.kright.gametools.util

import scala.util.boundary
import scala.util.control.ControlThrowable


extension (resource: AutoCloseable) {
  inline def closeOnFailure[T](inline body: T): T = {
    try {
      body
    } catch {
      case control: (boundary.Break[?] | ControlThrowable) => throw control
      case failure: Throwable =>
        try {
          resource.close()
        } catch {
          case onCloseError: Throwable => if (onCloseError ne failure) failure.addSuppressed(onCloseError)
        }
        throw failure
    }
  }
}
