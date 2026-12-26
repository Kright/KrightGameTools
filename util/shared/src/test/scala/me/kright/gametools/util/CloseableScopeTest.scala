package me.kright.gametools.util

import org.scalatest.funsuite.AnyFunSuite

import scala.collection.mutable.ArrayBuffer
import scala.util.boundary
import scala.util.boundary.break
import scala.util.control.Breaks


class CloseableScopeTest extends AnyFunSuite {
  private final class Journal {
    val closed: ArrayBuffer[String] = ArrayBuffer.empty[String]

    def resource(name: String): AutoCloseable = () => closed += name

    def broken(name: String): AutoCloseable = () => throw new IllegalStateException(name)
  }

  private final class Pair(journal: Journal, makeSecond: () => AutoCloseable) extends AutoCloseable {
    private val scope = new CloseableScope()
    val first: AutoCloseable = scope.addOrCloseScope(journal.resource("first"))
    val second: AutoCloseable = scope.addOrCloseScope(makeSecond())

    override def close(): Unit = scope.close()
  }

  test("fields are closed with the scope, the last one first") {
    val journal = new Journal
    new Pair(journal, () => journal.resource("second")).close()
    assert(journal.closed == ArrayBuffer("second", "first"))
  }

  test("when a field cannot be made, those before it are closed and the cause is thrown") {
    val journal = new Journal
    val cause = new IllegalArgumentException("cause")
    assert(intercept[IllegalArgumentException](new Pair(journal, () => throw cause)) eq cause)
    assert(journal.closed == ArrayBuffer("first"))
  }

  test("onClose runs the action once, in its turn among the resources") {
    val journal = new Journal
    val scope = new CloseableScope()
    scope(journal.resource("before"))
    scope.onClose(journal.closed += "action")
    scope(journal.resource("after"))
    scope.close()
    scope.close()
    assert(journal.closed == ArrayBuffer("after", "action", "before"))
  }

  test("close() closes the rest when two resources throw the same exception") {
    val journal = new Journal
    val cause = new IllegalStateException("cause")
    val scope = new CloseableScope()
    scope(journal.resource("a"))
    scope.onClose(throw cause)
    scope.onClose(throw cause)
    assert(intercept[IllegalStateException](scope.close()) eq cause)
    assert(journal.closed == ArrayBuffer("a"))
  }

  test("closeOnFailure leaves the resource open when the steps succeed, and gives their result") {
    val journal = new Journal
    assert(journal.resource("a").closeOnFailure(42) == 42)
    assert(journal.closed.isEmpty)
  }

  test("closeOnFailure closes the resource and throws the cause, with the failure of close() suppressed") {
    val journal = new Journal
    val cause = new IllegalArgumentException("cause")
    assert(intercept[IllegalArgumentException](journal.resource("a").closeOnFailure(throw cause)) eq cause)
    assert(journal.closed == ArrayBuffer("a") && cause.getSuppressed.isEmpty)

    assert(intercept[IllegalArgumentException](journal.broken("b").closeOnFailure(throw cause)) eq cause)
    assert(cause.getSuppressed.map(_.getMessage).sameElements(Array("b")))
  }

  test("closeOnFailure throws the cause when close() throws it again") {
    val cause = new IllegalArgumentException("cause")
    val resource: AutoCloseable = () => throw cause
    assert(intercept[IllegalArgumentException](resource.closeOnFailure(throw cause)) eq cause)
  }

  test("a return from the enclosing method is not a failure") {
    val journal = new Journal

    def returnFromSteps(): Int = {
      journal.resource("a").closeOnFailure { return 1 }
      2
    }

    assert(returnFromSteps() == 1)
    assert(journal.closed.isEmpty)
  }

  test("a break is not a failure") {
    val journal = new Journal

    val found = boundary {
      journal.resource("a").closeOnFailure {
        for (i <- 0 to 10) if (i == 3) break(i)
        -1
      }
    }

    assert(found == 3)
    assert(journal.closed.isEmpty)
  }

  test("a break of scala.util.control.Breaks is not a failure") {
    val journal = new Journal

    Breaks.breakable {
      journal.resource("a").closeOnFailure {
        Breaks.break()
      }
    }

    assert(journal.closed.isEmpty)
  }
}
