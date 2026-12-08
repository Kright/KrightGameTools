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

