# Util module

Small general-purpose helpers that are not about math. No external dependencies; cross-builds for JVM and Scala.js.

## CloseableScope

An owner of several `AutoCloseable`s registers each of them in a scope as it makes it and closes them all with one
`scope.close()`, instead of listing every field in a hand-written `close()`, where a forgotten one is a leak:

```scala
import me.kright.gametools.util.CloseableScope

final class Renderer extends AutoCloseable {
  private val scope = new CloseableScope()
  private val vertices = scope(new GpuBuffer(...))
  private val shader = scope(new Shader(...))

  override def close(): Unit = scope.close()
}
```

A constructor that throws halfway leaves nobody to call `close()`. A field made by `scope.addOrCloseScope` closes those before it then:

```scala
private val vertices = scope.addOrCloseScope(new GpuBuffer(...))
private val shader = scope.addOrCloseScope(new Shader(...))
```

Only a failure to make the field is caught: after an exception between the fields the scope stays open.

What is not an `AutoCloseable` is registered by its action: `scope.onClose(glDeleteBuffers(id))`.

## closeOnFailure

For the steps between making a resource and giving it away: if one of them throws, the resource is closed, and an exception of
that `close()` is added to the suppressed ones.

```scala
import me.kright.gametools.util.closeOnFailure

def load(file: Path): Texture = {
  val texture = new Texture(...)
  texture.closeOnFailure {
    texture.upload(read(file))
    texture
  }
}
```

## Locks

```scala
import me.kright.gametools.util.withLock

lock.withLock { queue.add(task) }

val value = readWriteLock.readLock.withLock { cache.get(key) }
readWriteLock.writeLock.withLock { cache.put(key, newValue) }
```

The method is inlined: the body does not become a lambda, and a `return` inside it is an ordinary one.
