package me.kright.gametools.util

import scala.collection.mutable.ArrayBuffer


final class CloseableScope extends AutoCloseable:
  val resources: ArrayBuffer[AutoCloseable] = ArrayBuffer.empty[AutoCloseable]

  def apply[T <: AutoCloseable](resource: T): resource.type =
    resources += resource
    resource

  inline def addOrCloseScope[T <: AutoCloseable](inline make: T): T =
    this.closeOnFailure {
      this (make)
    }

  inline def onClose(inline callback: => Unit): Unit =
    resources += (() => callback)

  def detach(resource: AutoCloseable): Boolean =
    val i = resources.lastIndexWhere(_ eq resource)
    if (i < 0) return false
    resources.remove(i)
    true

  def detachAll(): Array[AutoCloseable] = {
    val result = resources.toArray
    resources.clear()
    result
  }

  override def close(): Unit =
    CloseableScope.close(resources)


object CloseableScope:
  private given CanEqual[Throwable | Null, Null] = CanEqual.derived

  /** closes every resource in reversed order even when some of them throw, rethrows after */
  def close(resources: ArrayBuffer[? <: AutoCloseable]): Unit =
    var failure: Throwable | Null = null
    try {
      var i = resources.length - 1
      while (i >= 0) {
        try {
          resources(i).close()
        } catch {
          case e: Throwable =>
            if (failure == null) failure = e
            else if (e ne failure) failure.addSuppressed(e)
        }
        i -= 1
      }
    } finally resources.clear()
    if (failure != null) throw failure
