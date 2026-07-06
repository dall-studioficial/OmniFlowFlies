# Implementation Plan - Fix Ktor Assignment Type Mismatch

The project is failing to compile because of a type mismatch in `EmbeddedServer.kt`. The `embeddedServer` function in Ktor 3.x returns an `EmbeddedServer` object, but the code is trying to assign it to a variable of type `ApplicationEngine?`.

## User Review Required

> [!IMPORTANT]
> The local class is named `EmbeddedServer`, which conflicts with `io.ktor.server.engine.EmbeddedServer`. I will resolve this by using the `.engine` property of the Ktor server to maintain the `ApplicationEngine` type for the `server` variable, avoiding the need to use fully qualified names for the Ktor server type.

## Proposed Changes

### Módulo Core-Server

#### [MODIFY] [EmbeddedServer.kt](file:///C:/Users/dalls/AndroidStudioProjects/OmniFlow/core-server/src/main/java/dall/app/omniflow/core/server/EmbeddedServer.kt)

- Update the `start` function to access the `.engine` property after starting the server. This ensures the assigned value matches the `ApplicationEngine?` type of the `server` variable.

```kotlin
// Before
server = embeddedServer(Netty, port = port) {
    configureServer()
}.start(wait = false)

// After
server = embeddedServer(Netty, port = port) {
    configureServer()
}.start(wait = false).engine
```

## Verification Plan

### Automated Tests
- Run the build command to verify compilation:
  `./gradlew :core-server:compileDebugKotlin`

### Manual Verification
- None required as this is a syntax/type fix that prevents compilation.
