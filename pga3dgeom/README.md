# PGA3D Geometry Module

## Features

### Geometric Primitives
- **Axis-Aligned Bounding Box (AABB)**: Fast collision detection and spatial partitioning
- **Oriented Bounding Box (OBB)**: The same with any orientation
- **Triangles**: 3D triangle representation with various geometric operations
- **Edges**: Line segments in 3D space with intersection testing
- **Spheres, Capsules and Cylinders**: Simple bounding volumes with collision queries
- **Rays**: Precomputed rays for efficient intersection tests against many AABBs (e.g. BVH traversal)
- **Rectangles**: With any orientation in space
- **Convex volumes**: Culling of spheres and boxes

### Matrices and Cameras
- **4x4 matrices**: From a frame, applied to points, vectors and planes
- **Cameras**: View, perspective and orthographic matrices

### Geometric Algorithms
- **Digital Differential Analyzer (DDA)**: Efficient ray traversal through a grid
- **Nearest Point Calculations**: Find the nearest point on geometric primitives
- **Intersection Testing**: Detect intersections between various geometric primitives
- **Contact Queries**: `deepestContact` returns the contact point, unit normal and penetration depth

The result of a query that may find nothing (`intersection`, `deepestContact`) is `T | Null` with
`null` for "no intersection" - no `Option` allocation on the hot path; the boolean `intersects`
methods are the cheap yes/no companions.

## Key Classes

### `Pga3dAABB`
Represents an Axis-Aligned Bounding Box in 3D space.
```scala
// Create an AABB from points
val aabb = Pga3dAABB(min, max)

// Create an AABB from a triangle
val triangleAabb = Pga3dAABB(triangle)

// Check if an AABB contains a point
val contains = aabb.contains(point)

// Check for intersection with another AABB
val intersects = aabb.intersects(otherAabb)

// Expand an AABB
val expanded = aabb.expand(amount)
```

### `Pga3dOBB`
An oriented bounding box: a normalized motor and the half size.
```scala
val bodyBox = Pga3dOBB(bodyMotor, halfSize)

// from an AABB; a motor turns it
val turned = motor.sandwich(Pga3dOBB(aabb))

val intersects = bodyBox.intersects(turned)
val t = ray.intersectionT(bodyBox)
```

### `Pga3dTriangle`
Represents a triangle in 3D space.
```scala
// Create a triangle from three points
val triangle = Pga3dTriangle(a, b, c)

// Get the plane of the triangle
val plane = triangle.plane

// Calculate the area of the triangle
val area = triangle.area

// Find the nearest point on the triangle to a given point
val nearest = triangle.getNearestPoint(point)

// Check for intersection with an edge
val intersects = triangle.intersects(edge, eps)

// The intersection point itself (null when there is none)
val point: Pga3dPoint | Null = triangle.intersection(edge, eps)
```

### `Pga3dEdge`
Represents an edge (line segment) in 3D space.
```scala
// Create an edge from two points
val edge = Pga3dEdge(a, b)

// Get the center of the edge
val center = edge.center

// Find the nearest point on the edge to a given point
val nearest = edge.getNearestPoint(point)
```

### `Pga3dSphere`
Represents a sphere.
```scala
val sphere = Pga3dSphere(center, r)

// Boolean overlap queries
val overlaps = sphere.intersects(otherSphere)
val touchesTriangle = sphere.intersects(triangle)
val touchesCapsule = sphere.intersects(capsule)

// Contact with a triangle: nearest triangle point, unit normal towards the center,
// penetration depth r - distance; null when there is no contact
val contact: Pga3dContact | Null = sphere.deepestContact(triangle)

// Bounding box of the sphere
val aabb = sphere.toAABB
```

### `Pga3dCapsule`
All points within `r` of the segment `[a, b]`, stored by the two hemisphere centers;
`a == b` degenerates to a sphere. `Pga3dContact(point, normal, depth)` is 7 flat doubles.
```scala
val capsule = Pga3dCapsule(a, b, r)
// or engine-style, from the center and the half axis
val fromCenter = Pga3dCapsule.fromCenter(center, halfAxis, r)

// Boolean overlap queries
val hitsSphere = capsule.intersects(sphere)
val hitsCapsule = capsule.intersects(otherCapsule)
val hitsTriangle = capsule.intersects(triangle)

// Contact with a triangle; when the axis pierces the triangle, the normal is the plane
// normal towards the larger part of the axis and pushing by depth fully separates
val contact: Pga3dContact | Null = capsule.deepestContact(triangle)

// The axis segment, the bounding box, widening
val axis = capsule.edge
val aabb = capsule.toAABB
val wider = capsule.expand(dr)
```

### `Pga3dCylinder`
All points within `r` of the axis segment `[a, b]`, cut by the two flat cap planes (unlike the
capsule there are no hemispherical caps); `a == b` degenerates to a flat disk. The same protocol
as the capsule: `fromCenter`, `center`/`halfAxis`/`edge`, `map`, `toAABB` (exact), the motor /
translator / rotor `sandwich` extensions.
```scala
val cylinder = Pga3dCylinder(a, b, r)
// or engine-style, from the center and the half axis
val fromCenter = Pga3dCylinder.fromCenter(center, halfAxis, r)

// Containment and intersection queries
val inside = cylinder.contains(point)
val hits = cylinder.intersects(edge)

// Widening (radius only, like the sphere and the capsule) and lengthening (both caps)
val wider = cylinder.expand(dr)
val longer = cylinder.expandAxis(d)

// Bounds
val aabb = cylinder.toAABB
val sphere = cylinder.boundingSphere
```

### `Pga3dRectangle`
A rectangle with any orientation in space. Its front is the side that `normal = halfRight x halfUp` points to.
```scala
// 0.6 wide and 0.34 high; right and up are perpendicular unit vectors
val screen = Pga3dRectangle(center, halfRight = right * 0.3, halfUp = up * 0.17)

// positive in front of the rectangle
val distance = point v screen.normalizedPlane

// (0, 0) is the center, (±1, ±1) are the vertices
val middleOfTheRightSide = screen.pointAt(1.0, 0.0)
```

### `Pga3dConvexVolume`
An intersection of half-spaces: `point v plane >= 0` for every plane. `mayIntersect` is conservative: it is
true for some shapes beside an edge or a corner that do not reach the volume.
```scala
// the slab -1 <= z <= 1
val slab = Pga3dConvexVolume(ArraySeq(Pga3dPlane(0, 0, 1, 1), Pga3dPlane(0, 0, -1, 1)))

val inside = slab.contains(point)
val worthDrawing = slab.mayIntersect(sphere)
val worthVisiting = slab.mayIntersect(aabb)
```

### `Pga3dRay`
A ray with a precomputed reciprocal of the direction for efficient intersection tests
against many AABBs, for example while traversing a BVH tree.
```scala
// direction is used as is: a point on the ray is origin + direction * t
val ray = Pga3dRay(origin, direction)

// or with a normalized direction, so t is the euclidean distance
val normalizedRay = Pga3dRay.normalized(origin, direction)

// Check for intersection with an AABB
val hits = ray.intersects(aabb)

// t of the entry point, 0.0 if origin is inside, Double.PositiveInfinity on miss
val t = ray.intersectionT(aabb)
```

### `Pga3dDigitalDifferentialAnalyzer`
Implements a Digital Differential Analyzer algorithm for 3D ray traversal through a grid.
```scala
// Create a DDA from an origin and direction
val dda = new Pga3dDigitalDifferentialAnalyzer(origin, direction)

// Step through the grid
dda.doStep()

// Access the current cell coordinates
val (x, y, z) = (dda.x, dda.y, dda.z)
```

### `Pga3dEulerYXZ` and `Pga3dEulerZYX`
Euler angles in radians, about the own axes of the body: `YXZ` for y up and forward along z,
`ZYX` for z up and forward along x.
```scala
val angles = Pga3dEulerYXZ(rotor)
val turned = angles.copy(y = angles.y + 0.1).toRotor
```

### `Pga3dMatrix4d`
4x4 matrices of the [matrix](../matrix/README.md) module, applied to the column (x, y, z, 1) of a point.
```scala
val bodyMatrix = motor.toMatrix4d
val frameMatrix = Pga3dMatrix4d.fromFrame(origin, ox, oy, oz)

val projective: Pga3dProjectivePoint = Pga3dMatrix4d.multiply(m, point)

// for a matrix with the last row (0, 0, 0, 1), which is not checked
val moved: Pga3dPoint = Pga3dMatrix4d.multiplyAffine(bodyMatrix, point)

// the plane that m takes onto the given one
val planeBefore = Pga3dMatrix4d.preimage(m, plane)
```

### `Pga3dViewWindow`
The sides of a perspective view in the plane one unit ahead of the eye.
```scala
val window = Pga3dViewWindow.symmetric(fovY = Math.toRadians(60), aspect = 16.0 / 9)

// from the angles to the sides, as a VR runtime gives them
val eyeWindow = Pga3dViewWindow.fromAngles(left = -0.9, right = 0.7, bottom = -0.8, top = 0.8)

// the right half of the picture
val rightHalf = window.part(fromX = 0, toX = 1, fromY = -1, toY = 1)
```

### `Pga3dViewMatrix4d`
The matrices of a camera in a right-handed world:
- view space, as in OpenGL, Blender, glTF and OpenXR: x to the right, y up, forward along -z;
- clip space, as in Direct3D, Metal and WebGPU: x and y within ±w, z from 0 to w, y up;
- reversed depth: 1 at the near plane, 0 at infinity. The depth test is "greater", the depth buffer is
  cleared with 0.
```scala
val view = Pga3dViewMatrix4d.view(eye, forward = lookDirection, up = Pga3dVector.z)
val projection = Pga3dViewMatrix4d.perspective(window, near = 0.1)
val viewProj = projection * view

// picking: x and y within ±1
val picked = Pga3dMatrix4d.multiply(viewProj.inverted, Pga3dPoint(x, y, depth)).toPoint

// culling
val worthDrawing = Pga3dViewMatrix4d.viewVolume(viewProj).mayIntersect(boundingSphere)
```
For another clip space multiply the projection from the left by a constant matrix:
```scala
// Vulkan: y down
val toVulkan = Matrix4d(Array[Double](1, 0, 0, 0,  0, -1, 0, 0,  0, 0, 1, 0,  0, 0, 0, 1))

// OpenGL without glClipControl: z from -w at the near plane to w at infinity, the depth test is "less"
val toOpenGl = Matrix4d(Array[Double](1, 0, 0, 0,  0, 1, 0, 0,  0, 0, -2, 1,  0, 0, 0, 1))
```

A monitor as a window into the world, seen from a head off its axis:
```scala
// the front of the monitor faces the head
val viewProj =
  Pga3dViewMatrix4d.perspective(Pga3dViewWindow.through(monitor, head), near = 0.1) *
    Pga3dViewMatrix4d.viewThrough(monitor, head)
```
