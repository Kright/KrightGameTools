# Changelog

All notable changes to this project are documented in this file.
The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## [0.13.2] - 2026-12-26

### Added

- util: `AutoCloseable.closeOnFailure`, `CloseableScope.addOrCloseScope`, `CloseableScope.onClose`.
- mathutil: `MathUtil.smoothStep`, `clamp` and `square` for `Float`, `SrgbCurve`, `SrgbCurvePrecomputed`.

### Fixed

- util: `CloseableScope.close()` closes the rest when two resources throw the same exception.

## [0.13.1] - 2026-12-26

### Added

- util: `Lock.withLock`.

## [0.13.0] - 2026-12-25

### Added

- New module **util** (`gametools-util`) with `CloseableScope`.
- physics1d: universal ODE solvers and the contract of the objects they integrate, so that
  other objects of a world (a wheel spin, engine revolutions) go through the same stages as the
  rigid bodies.
  - `Integrable` - an object with a state of `stateSize` doubles (a `val`, fixed for the life of
    the object): `saveState` / `loadState` / `saveDerivative` into a caller-owned
    `Array[Double]` at an offset, `resetAccum` before every force callback. `loadState` receives
    a raw linear combination and is the place to project the state back onto its manifold
    (a unit vector, a motor).
  - `IntegrableArray[T]` - several objects of an `Array[T]` as one `Integrable`, packed one
    after another: a trait with the public `elements` and `offsetOf`; the arrays nest.
  - `IntegrableAnyArray[T]` - for objects of any types and state sizes.
  - `IntegrableUniformArray[T]` - for objects of one type and one state size, with the
    public `elementSize`. `IntegrableUniformArray(array, elementSize)` is inlined: every call
    site gets its own implementation with the loops for its element type.
  - `Integrable(a, b, c)` / `Integrable(array)` - the plain way to join objects, gives an
    `IntegrableAnyArray`; `Integrable.uniformElementSize(array, elementSize)` - the same as
    `IntegrableUniformArray(...)`; `Integrable.empty` - the object without a state.
  - `OdeSolverCache` - the work buffers of a solver, kept between the steps:
    `getArrays(groupSize, size)` gives all the stage arrays of a step by one call.
  - `OdeConstraintResolver` - hard constraints for a solver: `addConstraintForces()` after the
    force callback of every derivative evaluation, `project()` after the completed step.
  - `OdeSolver.step(system, dt, addForces, cache: OdeSolverCache | Null = null, resolver:
    OdeConstraintResolver | Null = null)` (without a cache a solver creates new arrays on every
    step) and the solvers `OdeSolverEuler`,
    `OdeSolverMidPoint`, `OdeSolverHeun`, `OdeSolverRK4`, `OdeSolverRKF45` (with `lastErrors`, the
    error estimate of every double of the system), `OdeSolverGaussLegendre(iterations)`;
    `OdeSolverUtil` with their building blocks. Measured on two masses joined by a spring: every
    solver keeps its order (1.04 / 2.00 / 4.00-4.01).
- `Pga3dPhysicsBody` is an `Integrable` (the 14 doubles of `Pga3dBodyState`, new
  `Pga3dBodyState.componentsCount`): snapshots through `saveState` / `loadState`.
- benchmark: `Rk4BodiesCountBenchmark` - one RK4 step for 2, 10 and 100 bodies;
  `BodiesArrayDispatchBenchmark` - the bodies array against a uniform array with shared
  loops and `IntegrableAnyArray`.
- pga3d, pga2d: `toMatrix4d` of `Pga3dMotor`, `Pga3dTransform` and `Pga3dProjectiveTransform`, `toMatrix3d` in 2d.
- pga3d, pga2d: `toMatrix3d`, `toMatrix4d` and `fromMatrix` of `Pga3dRotor`, `toMatrix2d`, `toMatrix3d` and `fromMatrix` of `Pga2dRotor`.
- pga3d, pga2d: `Pga3dMotor.fromMatrix` and `Pga2dMotor.fromMatrix`.
- pga3d, pga2d: `nearestTo` of `Pga3dRotor` and `Pga2dRotor` - the rotation of a matrix with scale.
- pga2d: `Pga2dRotor.rotationXY` - a rotor from an angle.
- pga3dgeom, pga2dgeom: `sandwich` of shapes by `Pga3dTransform` and `Pga2dTransform`, and of triangles, spheres and circles.
- pga3dgeom: `Pga3dMatrix4d` - 4x4 matrices applied to points, vectors and planes.
- matrix: `Matrix4d.require4x4` is public.
- pga3dgeom, pga2dgeom: `Pga3dOBB` and `Pga2dOBB` - oriented bounding boxes.
- pga3dgeom: `Pga3dRectangle`.
- pga3dgeom: `Pga3dConvexVolume` for culling.
- pga3dgeom: `Pga3dViewWindow` - the window of a perspective view.
- pga3dgeom: `Pga3dViewMatrix4d` - the view and projection matrices of a camera that looks along -z.
- pga3dgeom: `Pga3dEulerYXZ` and `Pga3dEulerZYX` - Euler angles.
- mathutil: `Bisection` - the place where a condition stops holding, among `Double`s or integers.

### Changed (breaking)

- `Pga3dConstraintResolver` takes the bodies as its first constructor argument and the
  constraints as an `Array`, `Pga3dConstraintResolver(bodies, constraints)`, and is an
  `OdeConstraintResolver` for
  the universal solvers: `addConstraintForces()` (was `addConstraintForques(dynamicBodies)`),
  `project()`, `projectPositions()`, `projectVelocities()` have no arguments. The constraints
  refer to the bodies by their index in the array of the resolver.
- `Pga3dPhysicsSolverRKMK4` is renamed to `Pga3dOdeSolverRKMK4`: an `OdeSolver` and a class
  bound to its bodies,
  `Pga3dOdeSolverRKMK4(bodies).step(system, dt, addForces, cache, resolver)` (was an
  object with `step(dynamicBodies, dt, addForquesToBodies)`). The whole system goes through the
  classic RK4 stages over its flat state, and the motors of the given bodies get the group
  update, so other objects of the world, a cache and a constraint resolver work with it as with
  any other solver. Everything but these motors is exactly `OdeSolverRK4`; the trajectories
  differ from 0.12.0 in the last bits (one ulp of one double after a step), and a step is 22%
  slower: the flat motor of every stage is computed and thrown away.
- `Pga3dPhysicsSystem` takes an `OdeSolver` (was a `Pga3dPhysicsSolver`) and an optional
  `resolver: OdeConstraintResolver | Null`; it steps the `IntegrableUniformArray` of its bodies
  with its own `OdeSolverCache`. Its array of bodies is `bodies` (was `state`), the callback of
  `doStep` is `addForces` (was `addForquesToBodies`). `withStateDeepCopy` is removed: it could
  copy neither a subclass of the body nor a resolver.
- `Pga3dPhysicsSystem[T]`, `Pga3dConstraintResolver[T]` and `Pga3dOdeSolverRKMK4[T]` are generic
  in the class of the bodies, `T <: Pga3dPhysicsBody`, and keep the given `Array[T]` as `bodies`:
  an `Array[MyBody]` of a subclass fits all of them and comes back with its type.
- `Pga3dPhysicsSolverVerlet` and `Pga3dPhysicsSolverVerletConstrained` are renamed to
  `Pga3dVerletSolver` and `Pga3dVerletSolverConstrained`: the prefix was the name of the removed
  interface. The constraints of `Pga3dVerletSolverConstrained` are an `Array` (was a `Seq`), as
  in `Pga3dConstraintResolver`.
- `Pga3dPhysicsBody.motor_=` is removed, assign `body.transform = Pga3dTransform(motor)`.
- `Pga3dPhysicsBody.motorSandwich(...)` is removed, call `body.transform.sandwich(...)`.
- `Pga3dPhysicsBody.resetForqueAccum()` is renamed to `resetAccum()`, the method of `Integrable`
  that every solver calls before the force callback.
- `IwanFriction` and `Pga3dIwanFriction`: the constructor takes an `Array[IwanElement]` (was a
  `Seq`); `IwanFriction(element0, element1)` is unchanged.
- `Pga3dPhysicsBody` gained the final members `stateSize`, `saveState`, `loadState`,
  `saveDerivative`, `resetAccum`: a subclass cannot declare its own with these names.

### Removed

- `Pga3dPhysicsSolverEuler`, `MidPoint`, `Heun`, `RK4`, `RKF45` and `GaussLegendre`: use the
  universal solver of physics1d with the same suffix (`OdeSolverRK4`, ...) over
  `IntegrableUniformArray(bodies, Pga3dBodyState.componentsCount)`. The stages are kept in flat
  double arrays instead of arrays of `Pga3dBodyState`, with the order of the floating point
  operations preserved: the trajectories are bit-identical to 0.12.0. Instead of the per-body
  `lastMotorErrors` / `lastLocalBErrors` of RKF45 there is `lastErrors` of `OdeSolverRKF45`, one
  value per double of the system.
- `Pga3dPhysicsSolverConstrained`: pass the `Pga3dConstraintResolver` as the `resolver`
  argument of a universal solver.
- `Pga3dPhysicsSolverUtil`: the building blocks of the solvers over flat double arrays are in
  `OdeSolverUtil` of physics1d.
- `Pga3dPhysicsSolver`: every Runge-Kutta solver is an `OdeSolver` of physics1d.
- matrix: `Matrix4d.projectionCamera` and `projectionCameraZ10`, use `Pga3dViewMatrix4d.perspective` of
  pga3dgeom. It looks along -z, and its depth is reversed: 1 at the near plane, 0 at infinity.

### Changed

- pga3d: the rotor of `Pga3dRotor.fromAxes` is normalized, as in 2d.
- benchmark: `PhysicsSolverBenchmark` measures the universal solvers over an
  `IntegrableUniformArray` of bodies with a reused `OdeSolverCache`.
- Solvers.md states where `Pga3dOdeSolverRKMK4` is more accurate than RK4, with measurements
  kept as tests: a step with a twist constant in the body frame (a sphere, a spin about a
  principal axis) is exact, the advantage is 90x and 14x for nearly spherical bodies and fades
  to 1.0 for a tumbling asymmetric one. For RK4 it gives the rule for the step: the body loses
  the fraction `phi^4 / 5120` of its rotation, `phi` being the rotation per step.
- `Pga3dPhysicsBody` keeps the accumulated forque in its own six fields instead of a separate
  `Pga3dBivectorMutable`: an RK4 step takes the same time for 100 bodies, 2-6% less for 10'000
  and up to 30% less for 100'000, where the bodies do not fit into the cache.
- matrix depends on arrayview 0.4.2.
- mathutil: `FastRange` is a value class, a loop over it creates no object.

### Fixed

- pga3dphysics: the projection of constraints made up to 100 sweeps over rounding noise.
- matrix, mathutil: `equalsWithEps` of matrices and `MathUtil.isEquals` took NaN for equal to anything.
- pga3dgeom, pga2dgeom: `intersects(edge)` and `intersection(edge)` of a flat AABB missed edges that go through it.

## [0.12.0] - 2026-11-11

### Added

- `Pga3dHystereticFriction` (pga3dphysics): the 3d counterpart of the physics1d `HystereticFriction`
  contract for a point moving in a volume - pure `forceAt(x, y, z)` for the integrator stages,
  `advance(x, y, z)` once per completed step, `maxForce`, `tangentStiffness`, `deepCopy()`; the
  `Pga3dPoint` overloads are inlined on top. Two models under it, both rotation-invariant,
  rate-independent (substeps of one straight move compose exactly) and reducing exactly to their
  1d counterparts on a collinear path:
  - `Pga3dDahlFriction(maxForce, saturationTravel)` - the vector Dahl model, exponential relaxation
    towards `-maxForce * u` along a straight move, passive, three doubles of state;
  - `Pga3dIwanFriction(elements)` - the same `IwanElement`s as `IwanFriction`, each keeping a force
    vector inside its ball (flat storage, three doubles per element) and slipping along the great
    circle towards the move direction (the closed-form step of the Jenkins element on a straight
    path, unlike a plain radial return).
  Between commits the path is replaced by its chord: second order in the step while the step travel
  stays below the saturation travel, first order far beyond it.

### Changed (breaking)

- `AbsoluteRotationTracker` moved from mathutil to physics1d: the package is now
  `me.kright.gametools.physics1d`, the artifact is `gametools-physics1d`.

### Changed

- `DahlFriction` (physics1d) computes its step as `force + (target - force) * (1 - exp(...))` through
  `expm1`: a tiny move no longer loses half the digits of the force change or shakes the force by
  an ulp. `BergFriction` treats an overflowing `x - anchor` as deep saturation instead of a NaN.
  Edge-case tests for every 1d and 3d model: moves of 1e-320 .. 1e300 and degenerate parameters
  never produce a NaN or an infinity and never leave the force ball.
- matrix depends on arrayview 0.4.1 (the same code as 0.4.0, only the project URLs in the POM changed).
- The project URLs in the POM (`homepage`, `scm`) use `github.com/Kright/KrightGameTools` and the
  canonical `scm:git:` connection form.

## [0.11.0] - 2026-10-08

### Changed (breaking)

- Scala 3.9.0 (LTS): the artifacts need Scala 3.9 or newer; use 0.10.1 for older Scala 3.
- matrix depends on arrayview 0.4.0 (the arrayview release for Scala 3.9).

### Added

- New module **physics1d** (`gametools-physics1d`, depends only on mathutil): scalar 1d force
  models along one coordinate, all in the `Pga3dFriction` sign convention (a generalized force
  along r: negative decreases r), so the elastic, viscous and hysteretic terms of one joint sum
  directly:
  - `SpringElasticity(softK, softZoneTravel, stiffK)` - a spring curve with a soft zone
    blending parabolically into the stiff branch (C1 force, `maxStiffness` for the omega*dt
    budget), `SpringElasticity.linear(k)` for a plain spring;
  - `HystereticFriction` - rate-independent friction with memory: pure `forceAt(x)` for the
    integrator stages (frozen-force or stage-consistent reading), `advance(x)` once per
    completed step, `maxForce`, `tangentStiffness`, `deepCopy()`;
  - three models under it: `DahlFriction` (exact exponential step, the smallest state),
    `BergFriction` (the Berg 1997-1998 bushing friction, hyperbolic tails fitting measured
    rubber loops), `IwanFriction` (parallel Jenkins elements / Prandtl-Ishlinskii: Masing
    loops, exact saturation, near-constant loss factor when fitted at several amplitudes).
- `Pga3dForque.spring(current, another, k: SpringElasticity, springLength)` - the spring forque
  through a nonlinear elasticity curve; pga3dphysics now depends on physics1d.
- `AbsoluteRotationTracker.set(anotherTracker)` (mathutil).

### Changed

- `Pga3dInertiaLocal`: the fields `invMass`, `invMryz`, `invMrxz`, `invMrxy` are public.

## [0.10.1] - 2026-08-16

### Changed

- `Pga3dPhysicsSolver.step` accepts arrays of `Pga3dPhysicsBody` subclasses:
  `step[T <: Pga3dPhysicsBody](dynamicBodies: Array[T], ...)` (arrays are invariant, so
  `Array[MyBody]` did not fit the old signature). The helpers (`Pga3dPhysicsSolverUtil`,
  `Pga3dConstraintResolver`) take `Array[? <: Pga3dPhysicsBody]` - they only read from the
  array. Source- and binary-compatible: after erasure the signatures are unchanged, and the
  benchmarks match the pre-change baseline within noise. `Pga3dPhysicsSystem` deliberately
  stays non-generic.

## [0.10.0] - 2026-08-12

### Changed (breaking)

- Queries that may find nothing return `T | Null` instead of `Option[T]`: `intersection` on
  triangles and AABBs, `deepestContact` on sphere/capsule. No allocation on the BVH/raycast hot
  paths; the library is compiled with `-Yexplicit-nulls`, so the nullability stays in the type.
- Renames for one-name-per-concept consistency:
  - `hasIntersection` -> `intersects` (sphere, circle, rays vs AABB);
  - `dist` / `distSquare` -> `distance` / `distanceSquare` on the nearest-point accumulators;
  - `Pga3dQuaternion` alias removed - the class is `Pga3dRotor`; C++ `Quaternion` -> `Rotor`;
  - `PlaneIdeal` / `LineIdeal` -> `PlaneCentral` / `LineCentral` ("ideal" is reserved for the
    at-infinity part);
  - `Rotor.restore(axes...)` -> `fromAxes`; `log` / `exp` / `split` are parameterless without
    parentheses; the parameter of the generated binary operations is `r` (was `v`);
  - `VectorNd.^` -> `pow` (`^` is the wedge product everywhere else, and its precedence is a trap).
- pga2d types point-valued results as points: 39 generated methods return
  `Pga2dProjectivePoint` instead of `Pga2dRotor` (rotor sandwiches of the point family,
  `PointCenter * scalar`, projections onto central lines, `bulk` of points). Genuine rotors
  carry a scalar part and keep resolving to `Pga2dRotor`.
- Physics:
  - `Pga3dPhysicsSolver` loses its dead type parameter: `step(dynamicBodies: Array[Pga3dPhysicsBody], ...)`;
  - `Pga3dPhysicsBody` stores its pose as a `Pga3dTransform` (`var transform`; motor accessors
    kept, assigning renormalizes); `Pga3dInertiaMovedLocal` caches a transform too - its case
    fields and serialized layout stay motor + inertia. `Pga3dMotorWithMatrix` and
    `Pga3dMatrixForPoints` are replaced by the transform;
  - `Pga3dPhysicsSolverVerletConstrained.step` takes an optional `localBs` output - the honest
    node twists of the consumed poses (observers no longer pay a second `reconstructNode` with
    its force callback); `reconstructNode` writes into a caller array and returns the forques;
  - `Pga3dInertiaPrecomputed` is removed (and `toPrecomputed` with it): the summable's
    closed-form block apply and invert are ~3x faster than its 6x6 matrices and not less
    precise, so `toFastestRepresentation` returns `toSummable` (the diagonal forms still
    return themselves).
- Geometry:
  - `Pga3dCylinder` joins the capsule's shape protocol: `fromCenter`, `center` / `halfAxis` /
    `edge` (replacing the ad-hoc `ab` / `abNormalized` / `halfAb`), `map`, an exact `toAABB` +
    `Pga3dAABB(cylinder)`, sandwich extensions; `expand(dr)` grows the radius only (like sphere
    and capsule), lengthening is `expandAxis(d)` (replacing `expand`/`expandAB`/`expandR`);
  - `Pga3dRay` / `Pga2dRay`: `directionReciprocal` is a body val, not a case field -
    `copy(direction = ...)` can no longer desync it, and only origin + direction are
    serialized (6 doubles in 3d, 4 in 2d) and compared;
  - `AABB.intersects(triangle)` lost its muddled `eps` parameter - for a tolerance, expand the
    box once outside the loop: `aabb.expand(eps).intersects(triangle)`;
  - the nearest-point accumulators' `update` returns whether the candidate won, and is NaN-safe
    in both directions;
  - `getNearestPointsBinSearch` is removed (kept in test sources as a precision reference).
- matrix: the `Matrix` class is removed - and the name with it. Any `ArrayView2d[Double]` is a
  matrix via extension methods (import `me.kright.gametools.matrix.*`), so lazy views compose:
  `a * b.transposed` multiplies without a copy; new-matrix results are `ArrayView2dFlat[Double]`.
  Factories: `matrixFromValues(h, w)(values*)`, `identityMatrix(n)`, plain `ArrayView2dFlat[Double](h, w)`.
  Renames: `det()`/`inverted()` -> `determinant`/`inverted`, `setIdt()` -> `setIdentity()`;
  dropped as duplicates of the view API: `copy()`, `transposedCopy()`, `setZero()`, `isEquals`
  (use `equalsWithEps`), plus the dead `SquaredMatrix` and `Matrix2d/3d/4d.zero`/`id`.
- The symmetric eigendecomposition is `SymmetricMatrixDiagonalization.eigen(m): Eigen(diagonal, vectors)`
  with the eigenvalues as a 1d view (`diagonalMatrix(values)` builds the square form back); the
  old tuple-returning names and the Jacobi internals are gone from the public API.
  `Pga3dInertiaSummable` reuses the shared Jacobi loop through a rotor-accumulating callback.
- mathutil: `IEqualsWithEps` and `EqualityEps` are removed in favor of the `CanEqualWithEps`
  typeclass - pass eps explicitly: `a.equalsWithEps(b, eps)`.
- Numeric behavior: 2d `projectOntoLine` returns the positive-w representative (matching 3d);
  `normalizedByBulk`/`normalizedByNorm` of constant-norm classes return the class itself;
  `rotation(from, to)` switches to the exact-wedge branch at `dot <= -0.9`; the generated sums
  of 4+ terms are grouped in pairs and `cross` groups its mirrored summands (last-bit changes,
  see below). `gametools-pga3d` depends on `gametools-mathutil` at compile scope.

### Added

- `Pga3dTransform` / `Pga2dTransform` and `Pga3dProjectiveTransform` / `Pga2dProjectiveTransform`:
  a motor cached as precomputed sandwich matrices - build once, then every application is a
  plain matrix multiplication (3-6x faster than `motor.sandwich`, see `Pga3dTransformBenchmark`).
  The plain `Transform` requires a normalized motor (`apply` renormalizes, `fromNormalized`
  trusts the caller) and narrows the result types: a sandwich of a point is a point, of a
  translator - a translator. The `ProjectiveTransform` works for any motor and returns
  projective results scaled by `normSquare`. Generated symbolically like the rest of pga2d/pga3d.
- `dexp` / `dexpInv` on the grade-2 generator classes (2d and 3d): the closed-form left Jacobian
  of SE(2)/SE(3) and its inverse, accurate to a few ulps for every argument; slow series
  references live in the `ga` module and property-test the closed forms.
- Physics solvers:
  - `Pga3dPhysicsSolverVerlet`: position Verlet on the motor group - 2nd order, one force
    evaluation per step, no stored velocities (the state is two caller-owned pose arrays);
  - `Pga3dPhysicsSolverVerletConstrained`: RATTLE on the motor group - hard distance constraints
    inside the step, 2nd order, constraints may change between steps (contact-like usage);
  - `Pga3dDistanceConstraint` (rod / rope / strut), `Pga3dConstraintResolver` and
    `Pga3dPhysicsSolverConstrained(inner, resolver)` to add hard constraints to the RK-family
    solvers - constrained RK4 keeps the 4th order, rods hold to ~1e-15;
  - `Pga3dPhysicsSolverRKF45`: fixed-step Fehlberg 4(5) with an essentially exact per-body
    local-error estimate for mapping where the error lives;
  - `Pga3dPhysicsSolverRKMK4`: Runge-Kutta-Munthe-Kaas 4th order - integrates on the bivector
    Lie algebra via `dexpInv`, every stage is an exact motor by construction;
  - `benchmark/PhysicsSolverBenchmark`: per-step overhead of every solver (the numbers are cited
    in pga3dphysics/Solvers.md).
- Geometry:
  - `Pga3dCapsule` / `Pga2dCapsule` with `intersects(sphere/capsule/triangle)` and the 3d
    `deepestContact(triangle): Pga3dContact | Null` (`Pga3dContact(point, normal, depth)` is new);
  - sphere/circle collision queries: `intersects(triangle)`, 3d `deepestContact(triangle)`;
  - segment-triangle nearest pair: `Triangle.getNearestPoints(edge)` / `distanceSquareTo(edge)`;
  - `Pga3dEdge.intersects(other, eps)` (the missing 3d twin), `distanceSquareTo` companions of
    every `distanceTo`, `Triangle.fartherThan(p, maxDistance)` early reject, and a
    `Triangle.intersection(edge, cachedPlane, eps)` overload for precomputed static geometry.
- pga core: `Pga2dProjectivePoint.split` (the 2d sibling of `Pga3dBivector.split`), `pow(t)` on
  motors/rotors/translators, `Pga2dRotor.log`/`exp` and the axes accessors, `Rotor.zero`,
  point projections onto central hyperplanes, `Pga2dMatrix`,
  `Pga3dVector.crossRightHanded`/`crossLeftHanded`.
- Infrastructure: the derivable `CanEqualWithEps` typeclass (componentwise eps-equality, derived
  by every pga/geometry/physics class and the vectors); `FlatDoubleSerializer` derivation
  recurses into nested case classes; `mathutil.ExactArith` (`fma`, `diffOfProducts`).

### Changed

- Performance of the geometry hot paths, each with a JMH benchmark and the legacy implementation
  kept as a test reference:
  - `Triangle.getNearestPoint` rewritten via Voronoi regions - 4-11x faster, degenerate
    triangles fall back deterministically;
  - `AABB.intersects(triangle)` rewritten via SAT - 13x on the hard-miss path, allocation- and
    sqrt-free, exact for degenerate input;
  - `Triangle.intersection(edge)` early reject without AABB construction and without
    normalizing the direction.
- Performance of the physics solvers: poses are applied through cached transforms
  (`Pga3dPhysicsBody`, `Pga3dInertiaMovedLocal`, the VerletConstrained sweeps,
  `motor.sandwich(summable)`) - the pure solver overhead dropped 1.2-1.3x;
  `RKMK4` uses the honest closed-form `dexpInv` instead of a truncated series.
- `Pga3dInertiaSummable.invert` is solved in closed form on the 3x3 blocks of the spatial
  inertia (the public `Pga3dInertiaSummableInverse`, cached lazily: transport the momentum to
  the center of mass, apply the inverse of the inertia tensor about it, restore the velocity)
  instead of the moved-local route with its eigendecomposition. After the first call it costs
  the same as `apply`, and both are the fastest of all the representations
  (`InertiaBenchmark`); the apply-invert round trip is tight (~1e-13 relative).
- Numerics: the generated code groups long sums in parenthesized pairs (halves the dependency
  chains, ~10% on 6-term rows; results change in the last bits), `cross` groups mirrored
  summands (`u.cross(u)` is exactly zero, `a.cross(b) == -b.cross(a)` bit-exact), and the
  cancellation-prone dexp coefficients use wide polynomial windows (~4x cheaper than the
  trigonometric forms).

### Fixed

- `Pga3dCylinder.intersects(edge)` returned `true` for any edge whose axis projection partially
  overlapped the axis range (the final distance check was vacuous, which also hid two wrong
  clamping formulas). Now clamped to the exact cap-plane crossings and tested.
- The two-sided distance constraint (0 < min < max) in `Pga3dPhysicsSolverVerletConstrained`
  was never clamped: within a step an engaged lambda could flip to the opposite bound instead
  of releasing, and the Gauss-Seidel sweeps fought each other, leaving a distorted pose. A
  two-sided lambda now holds its engaged bound and releases through zero.
- The Jacobi eigendecomposition hung forever on a NaN input (and hit `0/0` on an all-zero
  submatrix): the loop got an internal rotation cap far above the measured convergence and
  returns best-effort - a NaN input yields a visible NaN result.
- The published Scala.js `gametools-matrix` could not link: `Math.fma` does not exist in the
  Scala.js javalib (only the linker catches this) - replaced with `ExactArith.fma`. Related:
  scalatest is wired with `%%%`, `sbt test` stays JVM-only (no Node needed, JS test code is
  compiled but not executed), and CI links the JS test code (`matrixJS/Test/fastLinkJS`) to
  catch missing-javalib references.
- `MathUtil.isEquals` did not compare the array lengths (a longer second array could compare
  equal); the `MathUtil.sign` extension silently shadowed `Double.sign` with different NaN
  semantics and is removed.
- Precision and degenerate cases: zero-length edges no longer produce NaN in distance queries;
  `rotation(from, to)` is accurate to ~1e-15 down to exactly antipodal inputs (2d, 3d, C++);
  the small-angle Taylor branches of `exp`/`log` had wrong second-order coefficients; C++
  `Motor::log` cancelled catastrophically for small angles; `Pga3dForque.getTorqueAroundCenter`
  was correct only for axis-aligned forces.

### Internal

- Scala 3.8.4.
- The code generator has single sources of truth shared by the Scala and C++ backends (field
  structure, norm/axis derivations, hand-written formulas); the package is `codegen.scalagen`;
  CI fails on generated-code drift. `pgaNdCodeGen` joined the root aggregate (still unpublished
  and independent of the generated modules).
- `Pga3dInertiaPrecisionTest` pins the accuracy of the moved and the summable inertia as a
  function of the center-of-mass offset against a BigDecimal reference (the moved form loses
  ~1e-16 * R, the summable ~1e-16 * R^2 on invert, energy and acceleration).
- `Seq(...)` literals are `ArraySeq(...)` across the codebase; `cpp/cmake-build-debug/` is
  git-ignored.
