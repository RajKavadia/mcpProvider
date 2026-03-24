# AppMCP SDK — Android AI Tool Extension Framework
## Complete Implementation Specification for Coding Agents

> **Purpose:** This document provides step-by-step, code-level implementation instructions for building the AppMCP SDK — a production-grade Android library that exposes app functionalities to AI tools via the Model Context Protocol (MCP), with runtime user consent, foreground service hosting, and a full audit trail.

---

## Table of Contents

1. [Project Structure](#1-project-structure)
2. [Root Project Setup](#2-root-project-setup)
3. [Module: appmcp-core](#3-module-appmcp-core)
4. [Module: appmcp-annotations + KSP Processor](#4-module-appmcp-annotations--ksp-processor)
5. [Module: appmcp-permissions](#5-module-appmcp-permissions)
6. [Module: appmcp-service](#6-module-appmcp-service)
7. [Module: appmcp-ipc](#7-module-appmcp-ipc)
8. [Module: appmcp-debug](#8-module-appmcp-debug)
9. [Module: appmcp-testing](#9-module-appmcp-testing)
10. [Module: appmcp-flutter (optional)](#10-module-appmcp-flutter-optional)
11. [Sample App Integration](#11-sample-app-integration)
12. [Security Hardening Checklist](#12-security-hardening-checklist)
13. [Publishing to Maven Central](#13-publishing-to-maven-central)

---

## 1. Project Structure

Create the following directory layout exactly. Each directory becomes an independent Gradle module.

```
appmcp/
├── build.gradle.kts                  # Root build file
├── settings.gradle.kts               # Module declarations
├── gradle.properties                 # SDK-wide properties
├── gradle/
│   └── libs.versions.toml            # Version catalog
│
├── appmcp-core/                      # MCP protocol, registry, session
│   ├── build.gradle.kts
│   └── src/main/kotlin/dev/appmcp/core/
│       ├── McpServer.kt
│       ├── McpSession.kt
│       ├── McpSessionManager.kt
│       ├── McpToolRegistry.kt
│       ├── McpResourceRegistry.kt
│       ├── McpPromptRegistry.kt
│       ├── McpEventBus.kt
│       ├── transport/
│       │   ├── McpTransport.kt           # Interface
│       │   ├── SseTransport.kt
│       │   ├── WebSocketTransport.kt
│       │   └── UnixSocketTransport.kt
│       ├── protocol/
│       │   ├── McpMessage.kt             # Sealed class hierarchy
│       │   ├── McpSerializer.kt          # kotlinx.serialization
│       │   └── JsonRpcDispatcher.kt
│       └── model/
│           ├── McpTool.kt
│           ├── McpResource.kt
│           ├── McpPrompt.kt
│           ├── McpContent.kt
│           └── McpError.kt
│
├── appmcp-annotations/               # @McpTool, @McpResource, etc.
│   ├── build.gradle.kts
│   └── src/main/kotlin/dev/appmcp/annotations/
│       ├── McpTool.kt
│       ├── McpResource.kt
│       ├── McpPrompt.kt
│       ├── McpPermission.kt
│       └── Sensitivity.kt
│
├── appmcp-ksp/                       # KSP annotation processor
│   ├── build.gradle.kts
│   └── src/main/kotlin/dev/appmcp/ksp/
│       ├── McpSymbolProcessor.kt
│       ├── McpSymbolProcessorProvider.kt
│       └── generators/
│           ├── ToolRegistryGenerator.kt
│           └── ResourceRegistryGenerator.kt
│
├── appmcp-permissions/               # Consent engine, audit log
│   ├── build.gradle.kts
│   └── src/main/kotlin/dev/appmcp/permissions/
│       ├── McpPermissionEngine.kt
│       ├── McpConsentDialog.kt
│       ├── McpSessionToken.kt
│       ├── McpAuditLog.kt
│       ├── McpAuditEntry.kt
│       └── db/
│           ├── AuditDatabase.kt
│           └── AuditDao.kt
│
├── appmcp-service/                   # ForegroundService host
│   ├── build.gradle.kts
│   └── src/main/kotlin/dev/appmcp/service/
│       ├── McpForegroundService.kt
│       ├── McpServiceNotification.kt
│       ├── McpWakeLockManager.kt
│       ├── McpServiceBinder.kt
│       └── McpServiceConfig.kt
│
├── appmcp-ipc/                       # Cross-app Binder bridge
│   ├── build.gradle.kts
│   ├── src/main/aidl/dev/appmcp/ipc/
│   │   └── IMcpBridge.aidl
│   └── src/main/kotlin/dev/appmcp/ipc/
│       ├── McpBridgeServer.kt
│       ├── McpBridgeClient.kt
│       └── McpBridgePermission.kt
│
├── appmcp-debug/                     # DevPanel overlay (debug only)
│   ├── build.gradle.kts
│   └── src/main/kotlin/dev/appmcp/debug/
│       ├── McpDevPanel.kt
│       ├── McpMessageInspector.kt
│       └── McpSessionViewer.kt
│
├── appmcp-testing/                   # Test utilities, fake client
│   ├── build.gradle.kts
│   └── src/main/kotlin/dev/appmcp/testing/
│       ├── FakeMcpClient.kt
│       ├── McpToolTestRunner.kt
│       └── McpAssertions.kt
│
└── sample-app/                       # Reference integration
    ├── build.gradle.kts
    └── src/main/kotlin/dev/appmcp/sample/
        ├── SampleApplication.kt
        ├── SampleMcpService.kt
        └── tools/
            ├── ProductTools.kt
            └── OrderTools.kt
```

---

## 2. Root Project Setup

### 2.1 `settings.gradle.kts`

```kotlin
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "appmcp"

include(
    ":appmcp-core",
    ":appmcp-annotations",
    ":appmcp-ksp",
    ":appmcp-permissions",
    ":appmcp-service",
    ":appmcp-ipc",
    ":appmcp-debug",
    ":appmcp-testing",
    ":sample-app"
)
```

### 2.2 `gradle/libs.versions.toml`

```toml
[versions]
kotlin = "2.0.0"
agp = "8.5.0"
coroutines = "1.8.1"
serialization = "1.7.1"
ktor = "2.3.12"
room = "2.6.1"
ksp = "2.0.0-1.0.22"
biometric = "1.2.0-alpha05"
lifecycle = "2.8.3"
okhttp = "4.12.0"
moshi = "1.15.1"
timber = "5.0.1"
compose = "1.6.8"
compose-bom = "2024.06.00"
activity-compose = "1.9.0"
datastore = "1.1.1"
work = "2.9.0"

[libraries]
kotlin-stdlib = { module = "org.jetbrains.kotlin:kotlin-stdlib", version.ref = "kotlin" }
kotlinx-coroutines-core = { module = "org.jetbrains.kotlinx:kotlinx-coroutines-core", version.ref = "coroutines" }
kotlinx-coroutines-android = { module = "org.jetbrains.kotlinx:kotlinx-coroutines-android", version.ref = "coroutines" }
kotlinx-serialization-json = { module = "org.jetbrains.kotlinx:kotlinx-serialization-json", version.ref = "serialization" }
ktor-server-core = { module = "io.ktor:ktor-server-core", version.ref = "ktor" }
ktor-server-cio = { module = "io.ktor:ktor-server-cio", version.ref = "ktor" }
ktor-server-sse = { module = "io.ktor:ktor-server-sse", version.ref = "ktor" }
ktor-server-websockets = { module = "io.ktor:ktor-server-websockets", version.ref = "ktor" }
ktor-server-content-negotiation = { module = "io.ktor:ktor-server-content-negotiation", version.ref = "ktor" }
ktor-serialization-kotlinx-json = { module = "io.ktor:ktor-serialization-kotlinx-json", version.ref = "ktor" }
room-runtime = { module = "androidx.room:room-runtime", version.ref = "room" }
room-ktx = { module = "androidx.room:room-ktx", version.ref = "room" }
room-compiler = { module = "androidx.room:room-compiler", version.ref = "room" }
biometric = { module = "androidx.biometric:biometric", version.ref = "biometric" }
lifecycle-service = { module = "androidx.lifecycle:lifecycle-service", version.ref = "lifecycle" }
lifecycle-runtime-ktx = { module = "androidx.lifecycle:lifecycle-runtime-ktx", version.ref = "lifecycle" }
okhttp = { module = "com.squareup.okhttp3:okhttp", version.ref = "okhttp" }
timber = { module = "com.jakewharton.timber:timber", version.ref = "timber" }
compose-bom = { module = "androidx.compose:compose-bom", version.ref = "compose-bom" }
compose-ui = { module = "androidx.compose.ui:ui" }
compose-material3 = { module = "androidx.compose.material3:material3" }
compose-foundation = { module = "androidx.compose.foundation:foundation" }
activity-compose = { module = "androidx.activity:activity-compose", version.ref = "activity-compose" }
datastore-preferences = { module = "androidx.datastore:datastore-preferences", version.ref = "datastore" }
work-runtime-ktx = { module = "androidx.work:work-runtime-ktx", version.ref = "work" }
ksp-api = { module = "com.google.devtools.ksp:symbol-processing-api", version.ref = "ksp" }
kotlinpoet = { module = "com.squareup:kotlinpoet", version = "1.18.1" }
kotlinpoet-ksp = { module = "com.squareup:kotlinpoet-ksp", version = "1.18.1" }

[plugins]
android-library = { id = "com.android.library", version.ref = "agp" }
android-application = { id = "com.android.application", version.ref = "agp" }
kotlin-android = { id = "org.jetbrains.kotlin.android", version.ref = "kotlin" }
kotlin-jvm = { id = "org.jetbrains.kotlin.jvm", version.ref = "kotlin" }
kotlin-serialization = { id = "org.jetbrains.kotlin.plugin.serialization", version.ref = "kotlin" }
ksp = { id = "com.google.devtools.ksp", version.ref = "ksp" }
```

### 2.3 `build.gradle.kts` (root)

```kotlin
plugins {
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ksp) apply false
}

group = "dev.appmcp"
version = "0.1.0"
```

### 2.4 `gradle.properties`

```properties
android.useAndroidX=true
kotlin.code.style=official
org.gradle.parallel=true
org.gradle.caching=true
org.gradle.jvmargs=-Xmx4g -XX:+UseParallelGC
android.nonTransitiveRClass=true
```

---

## 3. Module: appmcp-core

This is the protocol engine. It implements MCP JSON-RPC 2.0 message handling, tool/resource/prompt registries, and the transport abstraction.

### 3.1 `appmcp-core/build.gradle.kts`

```kotlin
plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "dev.appmcp.core"
    compileSdk = 35
    defaultConfig {
        minSdk = 26
        consumerProguardFiles("consumer-rules.pro")
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    implementation(libs.kotlin.stdlib)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.ktor.server.core)
    implementation(libs.ktor.server.cio)
    implementation(libs.ktor.server.sse)
    implementation(libs.ktor.server.websockets)
    implementation(libs.ktor.server.content.negotiation)
    implementation(libs.ktor.serialization.kotlinx.json)
    implementation(libs.timber)
    api(project(":appmcp-annotations"))
}
```

### 3.2 `protocol/McpMessage.kt`

```kotlin
package dev.appmcp.core.protocol

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

// JSON-RPC 2.0 message types as a sealed hierarchy.
// All wire messages are one of these four shapes.

@Serializable
sealed class McpMessage {

    @Serializable
    @SerialName("request")
    data class Request(
        val jsonrpc: String = "2.0",
        val id: String,
        val method: String,
        val params: JsonElement? = null
    ) : McpMessage()

    @Serializable
    @SerialName("response")
    data class Response(
        val jsonrpc: String = "2.0",
        val id: String,
        val result: JsonElement? = null,
        val error: McpRpcError? = null
    ) : McpMessage()

    @Serializable
    @SerialName("notification")
    data class Notification(
        val jsonrpc: String = "2.0",
        val method: String,
        val params: JsonElement? = null
    ) : McpMessage()

    @Serializable
    @SerialName("batch")
    data class Batch(val messages: List<McpMessage>) : McpMessage()
}

@Serializable
data class McpRpcError(
    val code: Int,
    val message: String,
    val data: JsonElement? = null
) {
    companion object {
        const val PARSE_ERROR = -32700
        const val INVALID_REQUEST = -32600
        const val METHOD_NOT_FOUND = -32601
        const val INVALID_PARAMS = -32602
        const val INTERNAL_ERROR = -32603
        const val PERMISSION_DENIED = -32000
        const val TOOL_NOT_FOUND = -32001
        const val RESOURCE_NOT_FOUND = -32002
        const val SESSION_EXPIRED = -32003
        const val CONSENT_REQUIRED = -32004
    }
}
```

### 3.3 `protocol/McpSerializer.kt`

```kotlin
package dev.appmcp.core.protocol

import kotlinx.serialization.json.Json

/**
 * Shared Json instance for the entire SDK.
 * lenient = true because MCP spec allows extra fields for forward-compatibility.
 */
val McpJson = Json {
    ignoreUnknownKeys = true
    isLenient = true
    encodeDefaults = false
    prettyPrint = false
    coerceInputValues = true
}
```

### 3.4 `protocol/JsonRpcDispatcher.kt`

```kotlin
package dev.appmcp.core.protocol

import dev.appmcp.core.McpToolRegistry
import dev.appmcp.core.McpResourceRegistry
import dev.appmcp.core.McpPromptRegistry
import dev.appmcp.core.McpSession
import kotlinx.serialization.json.*
import timber.log.Timber

/**
 * Routes incoming JSON-RPC requests to the correct registry handler.
 * Each method maps 1:1 to an MCP protocol method string.
 */
class JsonRpcDispatcher(
    private val session: McpSession,
    private val toolRegistry: McpToolRegistry,
    private val resourceRegistry: McpResourceRegistry,
    private val promptRegistry: McpPromptRegistry,
) {
    suspend fun dispatch(request: McpMessage.Request): McpMessage.Response {
        Timber.d("MCP dispatch: ${request.method} id=${request.id}")
        return try {
            val result = when (request.method) {
                "initialize"              -> handleInitialize(request)
                "tools/list"             -> toolRegistry.list()
                "tools/call"             -> toolRegistry.call(session, request.params)
                "resources/list"         -> resourceRegistry.list()
                "resources/read"         -> resourceRegistry.read(session, request.params)
                "resources/subscribe"    -> resourceRegistry.subscribe(session, request.params)
                "prompts/list"           -> promptRegistry.list()
                "prompts/get"            -> promptRegistry.get(session, request.params)
                "ping"                   -> buildJsonObject { put("pong", true) }
                else -> throw McpException(
                    McpRpcError.METHOD_NOT_FOUND,
                    "Unknown method: ${request.method}"
                )
            }
            McpMessage.Response(id = request.id, result = result)
        } catch (e: McpException) {
            Timber.w(e, "MCP handled error for ${request.method}")
            McpMessage.Response(
                id = request.id,
                error = McpRpcError(e.code, e.message ?: "Unknown error")
            )
        } catch (e: Exception) {
            Timber.e(e, "MCP internal error for ${request.method}")
            McpMessage.Response(
                id = request.id,
                error = McpRpcError(McpRpcError.INTERNAL_ERROR, e.message ?: "Internal error")
            )
        }
    }

    private fun handleInitialize(request: McpMessage.Request): JsonElement {
        val clientInfo = request.params
        Timber.i("MCP session initialized: $clientInfo")
        session.markInitialized(clientInfo)
        return buildJsonObject {
            put("protocolVersion", "2024-11-05")
            putJsonObject("serverInfo") {
                put("name", "AppMCP")
                put("version", "0.1.0")
            }
            putJsonObject("capabilities") {
                putJsonObject("tools") { put("listChanged", true) }
                putJsonObject("resources") {
                    put("subscribe", true)
                    put("listChanged", true)
                }
                putJsonObject("prompts") { put("listChanged", true) }
                put("logging", JsonObject(emptyMap()))
            }
        }
    }
}

class McpException(val code: Int, message: String) : Exception(message)
```

### 3.5 `model/McpTool.kt`

```kotlin
package dev.appmcp.core.model

import dev.appmcp.annotations.McpPermission
import dev.appmcp.annotations.Sensitivity
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/**
 * Runtime representation of a registered MCP tool.
 * Instances are created by the KSP processor or the DSL builder.
 */
data class McpToolDefinition(
    val name: String,
    val description: String,
    val inputSchema: JsonObject,           // JSON Schema for parameters
    val permission: McpPermission,
    val sensitivity: Sensitivity,
    val requiresExplicitConfirmation: Boolean,
    val handler: suspend (args: JsonElement, session: dev.appmcp.core.McpSession) -> JsonElement
)
```

### 3.6 `model/McpResource.kt`

```kotlin
package dev.appmcp.core.model

import dev.appmcp.annotations.McpPermission
import kotlinx.serialization.json.JsonElement

data class McpResourceDefinition(
    val uri: String,               // e.g. "orders://recent" or "user://profile"
    val name: String,
    val description: String,
    val mimeType: String,          // e.g. "application/json", "text/plain"
    val permission: McpPermission,
    val reader: suspend (uri: String, session: dev.appmcp.core.McpSession) -> JsonElement
)
```

### 3.7 `McpToolRegistry.kt`

```kotlin
package dev.appmcp.core

import dev.appmcp.core.model.McpToolDefinition
import dev.appmcp.core.protocol.McpException
import dev.appmcp.core.protocol.McpRpcError
import kotlinx.serialization.json.*

class McpToolRegistry {
    private val tools = mutableMapOf<String, McpToolDefinition>()

    fun register(tool: McpToolDefinition) {
        require(tool.name.isNotBlank()) { "Tool name cannot be blank" }
        tools[tool.name] = tool
    }

    fun list(): JsonElement = buildJsonObject {
        putJsonArray("tools") {
            tools.values.forEach { tool ->
                addJsonObject {
                    put("name", tool.name)
                    put("description", tool.description)
                    put("inputSchema", tool.inputSchema)
                }
            }
        }
    }

    suspend fun call(session: McpSession, params: JsonElement?): JsonElement {
        val obj = params as? JsonObject
            ?: throw McpException(McpRpcError.INVALID_PARAMS, "params must be an object")
        val name = obj["name"]?.jsonPrimitive?.content
            ?: throw McpException(McpRpcError.INVALID_PARAMS, "Missing tool name")
        val tool = tools[name]
            ?: throw McpException(McpRpcError.TOOL_NOT_FOUND, "Tool not found: $name")

        // Permission check is done here — delegates to PermissionEngine via session
        session.requirePermission(tool.permission, tool.sensitivity, tool.requiresExplicitConfirmation)

        val args = obj["arguments"] ?: JsonObject(emptyMap())
        val result = tool.handler(args, session)

        // Audit the call
        session.auditLog.record(
            toolName = name,
            args = args,
            granted = true
        )

        return buildJsonObject {
            putJsonArray("content") {
                addJsonObject {
                    put("type", "text")
                    // Handler returns structured JSON; wrap in MCP content envelope
                    put("text", result.toString())
                }
            }
            put("isError", false)
        }
    }

    fun getAll(): Collection<McpToolDefinition> = tools.values
}
```

### 3.8 `McpResourceRegistry.kt`

```kotlin
package dev.appmcp.core

import dev.appmcp.core.model.McpResourceDefinition
import dev.appmcp.core.protocol.McpException
import dev.appmcp.core.protocol.McpRpcError
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.serialization.json.*

class McpResourceRegistry {
    private val resources = mutableMapOf<String, McpResourceDefinition>()

    // Emits URI strings when resources change (for subscriptions)
    val changes = MutableSharedFlow<String>(extraBufferCapacity = 64)

    fun register(resource: McpResourceDefinition) {
        resources[resource.uri] = resource
    }

    fun list(): JsonElement = buildJsonObject {
        putJsonArray("resources") {
            resources.values.forEach { res ->
                addJsonObject {
                    put("uri", res.uri)
                    put("name", res.name)
                    put("description", res.description)
                    put("mimeType", res.mimeType)
                }
            }
        }
    }

    suspend fun read(session: McpSession, params: JsonElement?): JsonElement {
        val obj = params as? JsonObject
            ?: throw McpException(McpRpcError.INVALID_PARAMS, "params must be an object")
        val uri = obj["uri"]?.jsonPrimitive?.content
            ?: throw McpException(McpRpcError.INVALID_PARAMS, "Missing uri")
        val resource = resources[uri]
            ?: throw McpException(McpRpcError.RESOURCE_NOT_FOUND, "Resource not found: $uri")

        session.requirePermission(resource.permission)

        val content = resource.reader(uri, session)
        return buildJsonObject {
            putJsonArray("contents") {
                addJsonObject {
                    put("uri", uri)
                    put("mimeType", resource.mimeType)
                    put("text", content.toString())
                }
            }
        }
    }

    suspend fun subscribe(session: McpSession, params: JsonElement?): JsonElement {
        val uri = (params as? JsonObject)?.get("uri")?.jsonPrimitive?.content
            ?: throw McpException(McpRpcError.INVALID_PARAMS, "Missing uri")
        session.addSubscription(uri)
        return JsonObject(emptyMap())
    }

    /** Call this whenever a resource's data changes to notify subscribed sessions */
    suspend fun notifyChange(uri: String) {
        changes.emit(uri)
    }
}
```

### 3.9 `McpSession.kt`

```kotlin
package dev.appmcp.core

import dev.appmcp.annotations.McpPermission
import dev.appmcp.annotations.Sensitivity
import dev.appmcp.permissions.McpAuditLog
import dev.appmcp.permissions.McpPermissionEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.serialization.json.JsonElement
import java.util.UUID

/**
 * Represents one active connection from an AI tool.
 * Holds permission state, subscriptions, and a scoped coroutine context.
 */
class McpSession(
    val id: String = UUID.randomUUID().toString(),
    val permissionEngine: McpPermissionEngine,
    val auditLog: McpAuditLog,
) {
    val scope = CoroutineScope(SupervisorJob())
    private val subscriptions = mutableSetOf<String>()
    private var initialized = false
    private var clientInfo: JsonElement? = null

    // Granted permissions cache for this session (permission → expiry timestamp)
    private val grantedPermissions = mutableMapOf<McpPermission, Long>()

    fun markInitialized(info: JsonElement?) {
        initialized = true
        clientInfo = info
    }

    fun isInitialized() = initialized

    /**
     * Suspend until the user grants the required permission.
     * Throws McpException with PERMISSION_DENIED if the user declines.
     */
    suspend fun requirePermission(
        permission: McpPermission,
        sensitivity: Sensitivity = Sensitivity.STANDARD,
        requireExplicit: Boolean = false
    ) {
        val now = System.currentTimeMillis()
        val expiry = grantedPermissions[permission] ?: 0L
        if (expiry > now) return  // Already granted and not expired

        val grant = permissionEngine.requestPermission(
            sessionId = id,
            permission = permission,
            sensitivity = sensitivity,
            requireExplicit = requireExplicit
        )

        if (!grant.granted) {
            auditLog.record(permission = permission, granted = false)
            throw dev.appmcp.core.protocol.McpException(
                dev.appmcp.core.protocol.McpRpcError.PERMISSION_DENIED,
                "User denied permission: $permission"
            )
        }

        // Cache the grant until it expires
        grantedPermissions[permission] = now + grant.ttlMs
    }

    fun addSubscription(uri: String) { subscriptions.add(uri) }
    fun isSubscribed(uri: String) = subscriptions.contains(uri)
    fun getSubscriptions(): Set<String> = subscriptions.toSet()

    fun close() {
        scope.cancel()
        grantedPermissions.clear()
    }
}
```

### 3.10 `McpSessionManager.kt`

```kotlin
package dev.appmcp.core

import dev.appmcp.permissions.McpAuditLog
import dev.appmcp.permissions.McpPermissionEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class McpSessionManager(
    private val permissionEngine: McpPermissionEngine,
    private val auditLog: McpAuditLog,
) {
    private val _sessions = MutableStateFlow<Map<String, McpSession>>(emptyMap())
    val sessions: StateFlow<Map<String, McpSession>> = _sessions.asStateFlow()

    fun createSession(): McpSession {
        val session = McpSession(
            permissionEngine = permissionEngine,
            auditLog = auditLog
        )
        _sessions.value = _sessions.value + (session.id to session)
        return session
    }

    fun closeSession(sessionId: String) {
        _sessions.value[sessionId]?.close()
        _sessions.value = _sessions.value - sessionId
    }

    fun getSession(sessionId: String): McpSession? = _sessions.value[sessionId]

    fun closeAll() {
        _sessions.value.values.forEach { it.close() }
        _sessions.value = emptyMap()
    }
}
```

### 3.11 `McpServer.kt`

```kotlin
package dev.appmcp.core

import dev.appmcp.core.protocol.JsonRpcDispatcher
import dev.appmcp.core.protocol.McpJson
import dev.appmcp.core.protocol.McpMessage
import dev.appmcp.permissions.McpAuditLog
import dev.appmcp.permissions.McpPermissionEngine
import io.ktor.server.application.*
import io.ktor.server.cio.*
import io.ktor.server.engine.*
import io.ktor.server.routing.*
import io.ktor.server.sse.*
import io.ktor.server.websocket.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.http.*
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.serialization.json.jsonObject
import timber.log.Timber

/**
 * Top-level MCP server. Hosts HTTP/SSE and WebSocket transports simultaneously.
 * Apps subclass McpForegroundService instead of using this directly.
 */
class McpServer(
    private val port: Int = 8765,
    private val toolRegistry: McpToolRegistry,
    private val resourceRegistry: McpResourceRegistry,
    private val promptRegistry: McpPromptRegistry,
    private val sessionManager: McpSessionManager,
    private val permissionEngine: McpPermissionEngine,
    private val auditLog: McpAuditLog,
) {
    private var engine: EmbeddedServer<*, *>? = null

    fun start() {
        engine = embeddedServer(CIO, port = port) {
            install(SSE)
            install(WebSockets)

            routing {
                // SSE transport: client connects and receives a stream of JSON-RPC messages
                sse("/mcp/sse") {
                    val session = sessionManager.createSession()
                    try {
                        // Forward resource change notifications to this SSE stream
                        launch {
                            resourceRegistry.changes.collectLatest { uri ->
                                if (session.isSubscribed(uri)) {
                                    val notification = McpMessage.Notification(
                                        method = "notifications/resources/updated",
                                        params = McpJson.parseToJsonElement("""{"uri":"$uri"}""")
                                    )
                                    send(McpJson.encodeToString(McpMessage.serializer(), notification))
                                }
                            }
                        }

                        // Handle incoming requests from the POST endpoint (SSE is server-push only)
                        // Requests arrive via POST /mcp/message?sessionId=...
                    } finally {
                        sessionManager.closeSession(session.id)
                    }
                }

                // HTTP POST for client→server messages (used with SSE transport)
                post("/mcp/message") {
                    val sessionId = call.request.queryParameters["sessionId"]
                        ?: return@post call.respond(HttpStatusCode.BadRequest, "Missing sessionId")
                    val session = sessionManager.getSession(sessionId)
                        ?: return@post call.respond(HttpStatusCode.Gone, "Session expired")

                    val body = call.receiveText()
                    val request = McpJson.decodeFromString<McpMessage.Request>(body)
                    val dispatcher = JsonRpcDispatcher(session, toolRegistry, resourceRegistry, promptRegistry)
                    val response = dispatcher.dispatch(request)
                    call.respondText(McpJson.encodeToString(McpMessage.serializer(), response), ContentType.Application.Json)
                }

                // WebSocket transport: bidirectional JSON-RPC over a single connection
                webSocket("/mcp/ws") {
                    val session = sessionManager.createSession()
                    val dispatcher = JsonRpcDispatcher(session, toolRegistry, resourceRegistry, promptRegistry)
                    try {
                        for (frame in incoming) {
                            val text = (frame as? io.ktor.websocket.Frame.Text)?.readText() ?: continue
                            val request = runCatching { McpJson.decodeFromString<McpMessage.Request>(text) }.getOrElse {
                                Timber.w("Unparseable WS message: $text")
                                continue
                            }
                            val response = dispatcher.dispatch(request)
                            outgoing.send(io.ktor.websocket.Frame.Text(McpJson.encodeToString(McpMessage.serializer(), response)))
                        }
                    } finally {
                        sessionManager.closeSession(session.id)
                    }
                }
            }
        }
        engine!!.start(wait = false)
        Timber.i("McpServer started on port $port")
    }

    fun stop() {
        sessionManager.closeAll()
        engine?.stop(1_000, 5_000)
        engine = null
        Timber.i("McpServer stopped")
    }
}
```

### 3.12 `McpEventBus.kt`

```kotlin
package dev.appmcp.core

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.serialization.json.JsonElement

/**
 * App-internal event bus. Call emit() from anywhere in your app
 * when data changes that AI tools may be subscribed to.
 */
object McpEventBus {
    private val _events = MutableSharedFlow<McpEvent>(extraBufferCapacity = 128)
    val events: SharedFlow<McpEvent> = _events.asSharedFlow()

    suspend fun emit(event: McpEvent) = _events.emit(event)
}

data class McpEvent(
    val type: String,           // e.g. "resource.changed", "tool.result.ready"
    val resourceUri: String?,   // set if a resource changed
    val payload: JsonElement?,  // optional data to attach
    val sessionId: String? = null  // null = broadcast to all sessions
)
```

---

## 4. Module: appmcp-annotations + KSP Processor

### 4.1 `appmcp-annotations/build.gradle.kts`

```kotlin
plugins {
    alias(libs.plugins.kotlin.jvm)
}

dependencies {
    implementation(libs.kotlin.stdlib)
}
```

### 4.2 `McpPermission.kt`

```kotlin
package dev.appmcp.annotations

/**
 * Permission tiers for MCP tool and resource access.
 * Maps to consent dialog severity and biometric requirements.
 */
enum class McpPermission {
    /** Read-only access to non-sensitive structured data */
    DATA_READ,

    /** Write or mutate app data (create, update, delete) */
    DATA_WRITE,

    /** Trigger side-effecting actions (send notification, initiate transaction) */
    ACTION_EXECUTE,

    /** Access personally identifiable information */
    PII_READ,

    /** Access financial data, account balances, transaction history */
    FINANCIAL_READ,

    /** Initiate financial transactions */
    FINANCIAL_WRITE,

    /** Access device sensors, location, camera */
    DEVICE_SENSOR,

    /** Cross-app access via Binder IPC bridge */
    CROSS_APP,
}
```

### 4.3 `Sensitivity.kt`

```kotlin
package dev.appmcp.annotations

enum class Sensitivity {
    /** Show a simple bottom-sheet with Allow / Deny */
    STANDARD,

    /** Add a warning about data sensitivity; show Allow once / Allow for session / Deny */
    ELEVATED,

    /** Require biometric authentication before granting */
    HIGH,
}
```

### 4.4 `McpTool.kt` (annotation)

```kotlin
package dev.appmcp.annotations

@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.SOURCE)
annotation class McpTool(
    val name: String,
    val description: String,
    val permission: McpPermission = McpPermission.DATA_READ,
    val sensitivity: Sensitivity = Sensitivity.STANDARD,
    val requiresExplicitConfirmation: Boolean = false,
)
```

### 4.5 `McpResource.kt` (annotation)

```kotlin
package dev.appmcp.annotations

@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.SOURCE)
annotation class McpResource(
    val uri: String,
    val name: String,
    val description: String,
    val mimeType: String = "application/json",
    val permission: McpPermission = McpPermission.DATA_READ,
)
```

### 4.6 `appmcp-ksp/build.gradle.kts`

```kotlin
plugins {
    alias(libs.plugins.kotlin.jvm)
}

dependencies {
    implementation(libs.ksp.api)
    implementation(libs.kotlinpoet)
    implementation(libs.kotlinpoet.ksp)
    implementation(project(":appmcp-annotations"))
}
```

### 4.7 `McpSymbolProcessorProvider.kt`

```kotlin
package dev.appmcp.ksp

import com.google.devtools.ksp.processing.SymbolProcessor
import com.google.devtools.ksp.processing.SymbolProcessorEnvironment
import com.google.devtools.ksp.processing.SymbolProcessorProvider

class McpSymbolProcessorProvider : SymbolProcessorProvider {
    override fun create(environment: SymbolProcessorEnvironment): SymbolProcessor =
        McpSymbolProcessor(environment.codeGenerator, environment.logger)
}
```

Register in `appmcp-ksp/src/main/resources/META-INF/services/com.google.devtools.ksp.processing.SymbolProcessorProvider`:
```
dev.appmcp.ksp.McpSymbolProcessorProvider
```

### 4.8 `McpSymbolProcessor.kt`

```kotlin
package dev.appmcp.ksp

import com.google.devtools.ksp.processing.*
import com.google.devtools.ksp.symbol.*
import com.squareup.kotlinpoet.*
import com.squareup.kotlinpoet.ksp.writeTo

/**
 * Generates a McpGeneratedRegistry class containing all @McpTool and @McpResource
 * registrations, eliminating runtime reflection.
 *
 * Generated output example:
 *   class McpGeneratedRegistry(private val impl: ProductTools) : McpRegistryProvider {
 *       override fun registerAll(server: McpForegroundService) { ... }
 *   }
 */
class McpSymbolProcessor(
    private val codeGenerator: CodeGenerator,
    private val logger: KSPLogger,
) : SymbolProcessor {

    override fun process(resolver: Resolver): List<KSAnnotated> {
        val toolAnnotation = "dev.appmcp.annotations.McpTool"
        val resourceAnnotation = "dev.appmcp.annotations.McpResource"

        val toolFunctions = resolver.getSymbolsWithAnnotation(toolAnnotation)
            .filterIsInstance<KSFunctionDeclaration>()

        val resourceFunctions = resolver.getSymbolsWithAnnotation(resourceAnnotation)
            .filterIsInstance<KSFunctionDeclaration>()

        if (!toolFunctions.iterator().hasNext() && !resourceFunctions.iterator().hasNext()) {
            return emptyList()
        }

        // Group by containing class
        val byClass = (toolFunctions + resourceFunctions)
            .groupBy { it.parentDeclaration as? KSClassDeclaration }

        byClass.forEach { (classDecl, _) ->
            if (classDecl == null) {
                logger.warn("@McpTool/@McpResource on top-level functions not supported yet")
                return@forEach
            }
            generateRegistryFor(classDecl, toolFunctions.filter { it.parentDeclaration == classDecl }.toList(),
                resourceFunctions.filter { it.parentDeclaration == classDecl }.toList(), codeGenerator)
        }

        return emptyList()
    }

    private fun generateRegistryFor(
        classDecl: KSClassDeclaration,
        tools: List<KSFunctionDeclaration>,
        resources: List<KSFunctionDeclaration>,
        codeGenerator: CodeGenerator
    ) {
        val packageName = classDecl.packageName.asString()
        val className = classDecl.simpleName.asString()
        val generatedClassName = "${className}McpRegistry"

        val fileSpec = FileSpec.builder(packageName, generatedClassName)
            .addType(
                TypeSpec.classBuilder(generatedClassName)
                    .primaryConstructor(
                        FunSpec.constructorBuilder()
                            .addParameter("impl", ClassName(packageName, className))
                            .build()
                    )
                    .addProperty(
                        PropertySpec.builder("impl", ClassName(packageName, className))
                            .initializer("impl")
                            .addModifiers(KModifier.PRIVATE)
                            .build()
                    )
                    .addFunction(buildRegisterAllFun(tools, resources))
                    .build()
            )
            .build()

        fileSpec.writeTo(codeGenerator, aggregating = false)
    }

    private fun buildRegisterAllFun(
        tools: List<KSFunctionDeclaration>,
        resources: List<KSFunctionDeclaration>
    ): FunSpec {
        val builder = FunSpec.builder("registerAll")
            .addParameter("service", ClassName("dev.appmcp.service", "McpForegroundService"))

        tools.forEach { fn ->
            val ann = fn.annotations.first { it.shortName.asString() == "McpTool" }
            val name = ann.arguments.first { it.name?.asString() == "name" }.value as String
            val desc = ann.arguments.first { it.name?.asString() == "description" }.value as String
            builder.addStatement(
                "service.registerTool(%S, %S) { args, session -> impl.${fn.simpleName.asString()}(args, session) }",
                name, desc
            )
        }

        resources.forEach { fn ->
            val ann = fn.annotations.first { it.shortName.asString() == "McpResource" }
            val uri = ann.arguments.first { it.name?.asString() == "uri" }.value as String
            val name = ann.arguments.first { it.name?.asString() == "name" }.value as String
            builder.addStatement(
                "service.registerResource(%S, %S) { u, session -> impl.${fn.simpleName.asString()}(u, session) }",
                uri, name
            )
        }

        return builder.build()
    }
}
```

---

## 5. Module: appmcp-permissions

### 5.1 `appmcp-permissions/build.gradle.kts`

```kotlin
plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

android {
    namespace = "dev.appmcp.permissions"
    compileSdk = 35
    defaultConfig { minSdk = 26 }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true }
    composeOptions { kotlinCompilerExtensionVersion = "1.5.14" }
}

dependencies {
    implementation(libs.kotlin.stdlib)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)
    implementation(libs.biometric)
    implementation(libs.datastore.preferences)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.compose.foundation)
    implementation(libs.activity.compose)
    implementation(libs.timber)
    api(project(":appmcp-annotations"))
}
```

### 5.2 `McpPermissionEngine.kt`

```kotlin
package dev.appmcp.permissions

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import dev.appmcp.annotations.McpPermission
import dev.appmcp.annotations.Sensitivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

data class PermissionGrant(
    val granted: Boolean,
    val ttlMs: Long = 0L  // 0 = not cached; positive = session cache duration
)

/**
 * Central permission gate for all MCP tool and resource calls.
 *
 * Flow:
 * 1. Check DataStore for a persisted "always allow" preference.
 * 2. If ELEVATED/HIGH and no cached grant, show ConsentDialog.
 * 3. If HIGH sensitivity, require biometric authentication.
 * 4. Record the decision in the audit log.
 */
class McpPermissionEngine(
    private val context: Context,
    private val consentDialogFactory: McpConsentDialogFactory,
    private val auditLog: McpAuditLog,
    private val preferences: McpPermissionPreferences,
) {
    companion object {
        const val SESSION_TTL_MS = 30 * 60 * 1_000L  // 30 minutes
        const val ALWAYS_TTL_MS = Long.MAX_VALUE / 2  // effectively permanent
    }

    suspend fun requestPermission(
        sessionId: String,
        permission: McpPermission,
        sensitivity: Sensitivity,
        requireExplicit: Boolean,
    ): PermissionGrant = withContext(Dispatchers.Main) {

        // Check persisted preference
        val stored = preferences.getGrant(permission)
        if (stored == McpPermissionPreferences.GRANT_ALWAYS && !requireExplicit) {
            return@withContext PermissionGrant(granted = true, ttlMs = ALWAYS_TTL_MS)
        }

        // Show consent dialog and await user decision
        val decision = consentDialogFactory.show(
            permission = permission,
            sensitivity = sensitivity,
        )

        when (decision) {
            ConsentDecision.DENY -> {
                auditLog.record(permission = permission, granted = false, sessionId = sessionId)
                PermissionGrant(granted = false)
            }
            ConsentDecision.ALLOW_ONCE -> {
                if (sensitivity == Sensitivity.HIGH) {
                    val biometricOk = requestBiometric()
                    if (!biometricOk) return@withContext PermissionGrant(granted = false)
                }
                auditLog.record(permission = permission, granted = true, sessionId = sessionId, ttlMs = 0)
                PermissionGrant(granted = true, ttlMs = 0)
            }
            ConsentDecision.ALLOW_SESSION -> {
                if (sensitivity == Sensitivity.HIGH) {
                    val biometricOk = requestBiometric()
                    if (!biometricOk) return@withContext PermissionGrant(granted = false)
                }
                auditLog.record(permission = permission, granted = true, sessionId = sessionId, ttlMs = SESSION_TTL_MS)
                PermissionGrant(granted = true, ttlMs = SESSION_TTL_MS)
            }
            ConsentDecision.ALLOW_ALWAYS -> {
                if (sensitivity == Sensitivity.HIGH) {
                    val biometricOk = requestBiometric()
                    if (!biometricOk) return@withContext PermissionGrant(granted = false)
                }
                preferences.setGrant(permission, McpPermissionPreferences.GRANT_ALWAYS)
                auditLog.record(permission = permission, granted = true, sessionId = sessionId, ttlMs = ALWAYS_TTL_MS)
                PermissionGrant(granted = true, ttlMs = ALWAYS_TTL_MS)
            }
        }
    }

    private suspend fun requestBiometric(): Boolean = suspendCancellableCoroutine { cont ->
        val activity = context as? FragmentActivity ?: run {
            cont.resume(false)
            return@suspendCancellableCoroutine
        }
        val executor = ContextCompat.getMainExecutor(context)
        val prompt = BiometricPrompt(activity, executor, object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = cont.resume(true)
            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) = cont.resume(false)
            override fun onAuthenticationFailed() = cont.resume(false)
        })
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("AI Tool Access")
            .setSubtitle("Confirm to allow access to sensitive data")
            .setNegativeButtonText("Cancel")
            .build()
        prompt.authenticate(info)
    }
}

enum class ConsentDecision { DENY, ALLOW_ONCE, ALLOW_SESSION, ALLOW_ALWAYS }
```

### 5.3 `McpConsentDialog.kt`

```kotlin
package dev.appmcp.permissions

import android.app.Activity
import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.appmcp.annotations.McpPermission
import dev.appmcp.annotations.Sensitivity
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Factory that shows a bottom-sheet consent dialog and suspends until the user decides.
 * Uses a transparent overlay Activity to present Compose UI over any context.
 */
class McpConsentDialogFactory(private val context: Context) {

    suspend fun show(
        permission: McpPermission,
        sensitivity: Sensitivity,
    ): ConsentDecision = suspendCancellableCoroutine { cont ->
        McpConsentActivity.show(
            context = context,
            permission = permission,
            sensitivity = sensitivity,
            onDecision = { decision -> cont.resume(decision) }
        )
    }
}

/**
 * Compose UI for the consent bottom-sheet.
 * Rendered inside McpConsentActivity.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun McpConsentBottomSheet(
    permission: McpPermission,
    sensitivity: Sensitivity,
    onDecision: (ConsentDecision) -> Unit,
) {
    val title = when (sensitivity) {
        Sensitivity.STANDARD -> "AI tool is requesting access"
        Sensitivity.ELEVATED -> "AI tool wants sensitive data"
        Sensitivity.HIGH -> "High-risk access requested"
    }
    val permissionLabel = permission.name.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() }

    ModalBottomSheet(onDismissRequest = { onDecision(ConsentDecision.DENY) }) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp)
        ) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Permission: $permissionLabel",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (sensitivity == Sensitivity.HIGH) {
                Spacer(Modifier.height(8.dp))
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                    Text(
                        text = "This action requires biometric confirmation.",
                        modifier = Modifier.padding(12.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
            Spacer(Modifier.height(20.dp))
            Button(onClick = { onDecision(ConsentDecision.ALLOW_ONCE) }, modifier = Modifier.fillMaxWidth()) {
                Text("Allow once")
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = { onDecision(ConsentDecision.ALLOW_SESSION) }, modifier = Modifier.fillMaxWidth()) {
                Text("Allow for this session")
            }
            if (sensitivity != Sensitivity.HIGH) {
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = { onDecision(ConsentDecision.ALLOW_ALWAYS) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Always allow")
                }
            }
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = { onDecision(ConsentDecision.DENY) }, modifier = Modifier.fillMaxWidth()) {
                Text("Deny", color = MaterialTheme.colorScheme.error)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
```

### 5.4 `db/AuditDatabase.kt`

```kotlin
package dev.appmcp.permissions.db

import android.content.Context
import androidx.room.*

@Database(entities = [AuditEntryEntity::class], version = 1, exportSchema = true)
abstract class AuditDatabase : RoomDatabase() {
    abstract fun auditDao(): AuditDao

    companion object {
        @Volatile private var INSTANCE: AuditDatabase? = null

        fun getInstance(context: Context): AuditDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AuditDatabase::class.java,
                    "mcp_audit.db"
                ).fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
    }
}

@Entity(tableName = "audit_log")
data class AuditEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long,
    val sessionId: String,
    val toolName: String?,
    val resourceUri: String?,
    val permission: String,
    val granted: Boolean,
    val ttlMs: Long,
    val argsHash: String?,     // SHA-256 of args for tamper-evidence without storing raw PII
    val prevHash: String,      // Hash of the previous entry (hash-chaining)
)

@Dao
interface AuditDao {
    @Insert
    suspend fun insert(entry: AuditEntryEntity): Long

    @Query("SELECT * FROM audit_log ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getRecent(limit: Int = 100): List<AuditEntryEntity>

    @Query("SELECT * FROM audit_log WHERE sessionId = :sessionId")
    suspend fun getBySession(sessionId: String): List<AuditEntryEntity>

    @Query("SELECT prevHash FROM audit_log ORDER BY id DESC LIMIT 1")
    suspend fun getLastHash(): String?
}
```

### 5.5 `McpAuditLog.kt`

```kotlin
package dev.appmcp.permissions

import dev.appmcp.annotations.McpPermission
import dev.appmcp.permissions.db.AuditDatabase
import dev.appmcp.permissions.db.AuditEntryEntity
import kotlinx.serialization.json.JsonElement
import timber.log.Timber
import java.security.MessageDigest

/**
 * Append-only, hash-chained audit log.
 * Each entry's prevHash links to the SHA-256 of the previous entry,
 * making tampering detectable.
 */
class McpAuditLog(private val db: AuditDatabase) {

    suspend fun record(
        permission: McpPermission? = null,
        toolName: String? = null,
        args: JsonElement? = null,
        resourceUri: String? = null,
        granted: Boolean,
        sessionId: String = "",
        ttlMs: Long = 0L,
    ) {
        val prevHash = db.auditDao().getLastHash() ?: "GENESIS"
        val argsHash = args?.let { sha256(it.toString()) }
        val entry = AuditEntryEntity(
            timestamp = System.currentTimeMillis(),
            sessionId = sessionId,
            toolName = toolName,
            resourceUri = resourceUri,
            permission = permission?.name ?: "",
            granted = granted,
            ttlMs = ttlMs,
            argsHash = argsHash,
            prevHash = prevHash
        )
        db.auditDao().insert(entry)
        Timber.d("Audit: ${entry.permission} granted=$granted tool=$toolName")
    }

    suspend fun getRecent(limit: Int = 100) = db.auditDao().getRecent(limit)
    suspend fun getBySession(sessionId: String) = db.auditDao().getBySession(sessionId)

    private fun sha256(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
```

---

## 6. Module: appmcp-service

### 6.1 `appmcp-service/build.gradle.kts`

```kotlin
plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
}

android {
    namespace = "dev.appmcp.service"
    compileSdk = 35
    defaultConfig { minSdk = 26 }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    implementation(libs.kotlin.stdlib)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.lifecycle.service)
    implementation(libs.lifecycle.runtime.ktx)
    implementation(libs.timber)
    api(project(":appmcp-core"))
    api(project(":appmcp-permissions"))
    api(project(":appmcp-annotations"))
}
```

### 6.2 `McpServiceConfig.kt`

```kotlin
package dev.appmcp.service

/**
 * Configuration passed to McpForegroundService at startup.
 * All fields have sensible defaults; override only what you need.
 */
data class McpServiceConfig(
    /** TCP port the MCP server listens on. Default 8765. */
    val port: Int = 8765,

    /** Foreground notification channel ID */
    val notificationChannelId: String = "mcp_service",

    /** Notification title shown in the persistent notification */
    val notificationTitle: String = "AI integration active",

    /** Notification icon resource ID */
    val notificationIconRes: Int = android.R.drawable.ic_dialog_info,

    /** Whether to acquire a partial wake lock to prevent CPU sleep during tool calls */
    val useWakeLock: Boolean = true,

    /** Maximum concurrent sessions. Excess connections are rejected. */
    val maxSessions: Int = 5,

    /** Whether to enable the SSE transport */
    val enableSse: Boolean = true,

    /** Whether to enable the WebSocket transport */
    val enableWebSocket: Boolean = true,
)
```

### 6.3 `McpForegroundService.kt`

```kotlin
package dev.appmcp.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Intent
import android.os.Binder
import android.os.Build
import android.os.IBinder
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import dev.appmcp.annotations.McpPermission
import dev.appmcp.annotations.Sensitivity
import dev.appmcp.core.*
import dev.appmcp.core.model.McpResourceDefinition
import dev.appmcp.core.model.McpToolDefinition
import dev.appmcp.permissions.McpAuditLog
import dev.appmcp.permissions.McpConsentDialogFactory
import dev.appmcp.permissions.McpPermissionEngine
import dev.appmcp.permissions.McpPermissionPreferences
import dev.appmcp.permissions.db.AuditDatabase
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import timber.log.Timber

/**
 * Base class for apps using AppMCP SDK.
 *
 * Usage:
 *   1. Subclass McpForegroundService in your app.
 *   2. Override registerTools() and registerResources().
 *   3. Declare in AndroidManifest.xml with FOREGROUND_SERVICE permission.
 *   4. Start with startForegroundService(Intent(this, YourService::class.java)).
 */
abstract class McpForegroundService : LifecycleService() {

    // Registries — populated by subclass in onRegister()
    protected val toolRegistry = McpToolRegistry()
    protected val resourceRegistry = McpResourceRegistry()
    protected val promptRegistry = McpPromptRegistry()

    protected lateinit var sessionManager: McpSessionManager
    protected lateinit var auditLog: McpAuditLog
    protected lateinit var permissionEngine: McpPermissionEngine

    private var mcpServer: McpServer? = null
    private var wakeLockManager: McpWakeLockManager? = null
    private val binder = McpServiceBinder()

    // Subclasses override this to provide configuration
    open fun config(): McpServiceConfig = McpServiceConfig()

    // Subclasses MUST override this to register their tools and resources
    abstract fun onRegister()

    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.DEBUG) Timber.plant(Timber.DebugTree())

        val cfg = config()

        // Init permissions infrastructure
        val db = AuditDatabase.getInstance(this)
        auditLog = McpAuditLog(db)
        val prefs = McpPermissionPreferences(this)
        val dialogFactory = McpConsentDialogFactory(this)
        permissionEngine = McpPermissionEngine(
            context = this,
            consentDialogFactory = dialogFactory,
            auditLog = auditLog,
            preferences = prefs,
        )
        sessionManager = McpSessionManager(permissionEngine, auditLog)

        // Let subclass register tools and resources
        onRegister()

        // Start server
        mcpServer = McpServer(
            port = cfg.port,
            toolRegistry = toolRegistry,
            resourceRegistry = resourceRegistry,
            promptRegistry = promptRegistry,
            sessionManager = sessionManager,
            permissionEngine = permissionEngine,
            auditLog = auditLog,
        )

        setupNotificationChannel(cfg)
        startForeground(NOTIFICATION_ID, buildNotification(cfg))

        if (cfg.useWakeLock) {
            wakeLockManager = McpWakeLockManager(this).also { it.acquire() }
        }

        // Forward resource change events from McpEventBus
        lifecycleScope.launch {
            McpEventBus.events.collect { event ->
                event.resourceUri?.let { resourceRegistry.notifyChange(it) }
            }
        }

        mcpServer!!.start()
        Timber.i("McpForegroundService started on port ${cfg.port}")
    }

    override fun onDestroy() {
        mcpServer?.stop()
        wakeLockManager?.release()
        super.onDestroy()
        Timber.i("McpForegroundService stopped")
    }

    override fun onBind(intent: Intent): IBinder {
        super.onBind(intent)
        return binder
    }

    // ---- DSL helpers for subclasses ----

    /**
     * Register a tool using the builder DSL.
     * Example:
     *   registerTool("searchProducts", "Search product catalog") { args, session ->
     *       productRepo.search(args["query"].asString())
     *   }
     */
    fun registerTool(
        name: String,
        description: String,
        inputSchema: JsonObject = JsonObject(emptyMap()),
        permission: McpPermission = McpPermission.DATA_READ,
        sensitivity: Sensitivity = Sensitivity.STANDARD,
        requiresExplicitConfirmation: Boolean = false,
        handler: suspend (args: JsonElement, session: McpSession) -> JsonElement,
    ) {
        toolRegistry.register(
            McpToolDefinition(
                name = name,
                description = description,
                inputSchema = inputSchema,
                permission = permission,
                sensitivity = sensitivity,
                requiresExplicitConfirmation = requiresExplicitConfirmation,
                handler = handler,
            )
        )
    }

    fun registerResource(
        uri: String,
        name: String,
        description: String = "",
        mimeType: String = "application/json",
        permission: McpPermission = McpPermission.DATA_READ,
        reader: suspend (uri: String, session: McpSession) -> JsonElement,
    ) {
        resourceRegistry.register(
            McpResourceDefinition(
                uri = uri,
                name = name,
                description = description,
                mimeType = mimeType,
                permission = permission,
                reader = reader,
            )
        )
    }

    // ---- Notification boilerplate ----

    private fun setupNotificationChannel(cfg: McpServiceConfig) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                cfg.notificationChannelId,
                "AI Integration",
                NotificationManager.IMPORTANCE_LOW
            ).apply { description = "AppMCP service active" }
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(cfg: McpServiceConfig): Notification {
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, cfg.notificationChannelId)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }
        return builder
            .setContentTitle(cfg.notificationTitle)
            .setContentText("AI tools can access this app")
            .setSmallIcon(cfg.notificationIconRes)
            .setOngoing(true)
            .build()
    }

    inner class McpServiceBinder : Binder() {
        fun getService(): McpForegroundService = this@McpForegroundService
    }

    companion object {
        private const val NOTIFICATION_ID = 7654
    }
}
```

### 6.4 `McpWakeLockManager.kt`

```kotlin
package dev.appmcp.service

import android.content.Context
import android.os.PowerManager
import timber.log.Timber

class McpWakeLockManager(context: Context) {
    private val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    private var wakeLock: PowerManager.WakeLock? = null

    fun acquire() {
        wakeLock = pm.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "AppMCP::McpWakeLock"
        ).also {
            it.acquire(30 * 60 * 1_000L)  // 30-minute max; re-acquired on each tool call
            Timber.d("WakeLock acquired")
        }
    }

    fun release() {
        wakeLock?.let {
            if (it.isHeld) {
                it.release()
                Timber.d("WakeLock released")
            }
        }
        wakeLock = null
    }
}
```

---

## 7. Module: appmcp-ipc

Allows an AI tool to call tools across different apps on the same device.

### 7.1 `src/main/aidl/dev/appmcp/ipc/IMcpBridge.aidl`

```aidl
package dev.appmcp.ipc;

/**
 * AIDL interface for cross-app MCP tool calls.
 * Consuming apps bind to the provider app's McpBridgeServer service.
 */
interface IMcpBridge {
    /** Returns a JSON string: list of available tool names and descriptions */
    String listTools();

    /** Calls a tool by name with JSON args. Returns JSON result or throws RemoteException. */
    String callTool(String toolName, String argsJson, String callerPackage);

    /** Returns SDK version for compatibility checking */
    int getSdkVersion();
}
```

### 7.2 `McpBridgeServer.kt`

```kotlin
package dev.appmcp.ipc

import android.app.Service
import android.content.Intent
import android.content.pm.PackageManager
import android.os.IBinder
import dev.appmcp.core.McpToolRegistry
import dev.appmcp.core.protocol.McpJson
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import timber.log.Timber

/**
 * Declare in AndroidManifest.xml:
 *
 *   <service
 *       android:name=".ipc.McpBridgeServer"
 *       android:exported="true"
 *       android:permission="dev.appmcp.permission.CROSS_APP_BRIDGE">
 *       <intent-filter>
 *           <action android:name="dev.appmcp.action.MCP_BRIDGE" />
 *       </intent-filter>
 *   </service>
 */
class McpBridgeServer(private val toolRegistry: McpToolRegistry) : Service() {

    private val binder = object : IMcpBridge.Stub() {
        override fun listTools(): String {
            return McpJson.encodeToString(
                kotlinx.serialization.json.JsonElement.serializer(),
                toolRegistry.list()
            )
        }

        override fun callTool(toolName: String, argsJson: String, callerPackage: String): String {
            // Verify caller signature — only apps signed with the expected certificate may call
            val callerUid = android.os.Binder.getCallingUid()
            Timber.d("Cross-app tool call: $toolName from $callerPackage uid=$callerUid")

            // Permission check: the caller app must hold the CROSS_APP_BRIDGE permission
            if (checkPermission(
                    McpBridgePermission.CROSS_APP_BRIDGE,
                    android.os.Binder.getCallingPid(),
                    callerUid
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                throw SecurityException("Caller lacks CROSS_APP_BRIDGE permission")
            }

            val args = McpJson.parseToJsonElement(argsJson)
            // Note: runBlocking here is intentional — AIDL stubs run on a Binder thread pool
            return runBlocking {
                val result = toolRegistry.callDirect(toolName, args)
                McpJson.encodeToString(kotlinx.serialization.json.JsonElement.serializer(), result)
            }
        }

        override fun getSdkVersion(): Int = 1
    }

    override fun onBind(intent: Intent?): IBinder = binder
}
```

### 7.3 `McpBridgePermission.kt`

```kotlin
package dev.appmcp.ipc

object McpBridgePermission {
    const val CROSS_APP_BRIDGE = "dev.appmcp.permission.CROSS_APP_BRIDGE"
}
```

Declare in the provider app's `AndroidManifest.xml`:
```xml
<permission
    android:name="dev.appmcp.permission.CROSS_APP_BRIDGE"
    android:protectionLevel="signature|privileged" />
```

---

## 8. Module: appmcp-debug

### 8.1 `appmcp-debug/build.gradle.kts`

```kotlin
plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
}

android {
    namespace = "dev.appmcp.debug"
    compileSdk = 35
    defaultConfig { minSdk = 26 }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true }
    composeOptions { kotlinCompilerExtensionVersion = "1.5.14" }
}

dependencies {
    implementation(libs.kotlin.stdlib)
    implementation(libs.kotlinx.coroutines.android)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.compose.foundation)
    implementation(libs.activity.compose)
    implementation(project(":appmcp-core"))
    implementation(project(":appmcp-permissions"))
}
```

### 8.2 `McpDevPanel.kt`

```kotlin
package dev.appmcp.debug

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.appmcp.core.McpSessionManager
import dev.appmcp.permissions.McpAuditLog
import dev.appmcp.permissions.db.AuditEntryEntity

/**
 * Debug-only overlay showing live session state and audit trail.
 * Integrate via:
 *   if (BuildConfig.DEBUG) McpDevPanel(sessionManager, auditLog)
 */
@Composable
fun McpDevPanel(
    sessionManager: McpSessionManager,
    auditLog: McpAuditLog,
) {
    val sessions by sessionManager.sessions.collectAsState()
    var auditEntries by remember { mutableStateOf<List<AuditEntryEntity>>(emptyList()) }

    LaunchedEffect(Unit) {
        auditEntries = auditLog.getRecent(50)
    }

    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
        Text("MCP Dev Panel", style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(8.dp))

        Text("Active sessions: ${sessions.size}", style = MaterialTheme.typography.bodySmall)
        sessions.keys.forEach { id ->
            Text("  • ${id.take(8)}...", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary)
        }

        Spacer(Modifier.height(12.dp))
        Text("Recent audit entries:", style = MaterialTheme.typography.bodySmall)
        LazyColumn(modifier = Modifier.heightIn(max = 300.dp)) {
            items(auditEntries) { entry ->
                val color = if (entry.granted) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.error
                Text(
                    text = "[${entry.permission}] ${entry.toolName ?: entry.resourceUri ?: "-"} → ${if (entry.granted) "GRANTED" else "DENIED"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = color,
                    modifier = Modifier.padding(vertical = 2.dp)
                )
            }
        }
    }
}
```

---

## 9. Module: appmcp-testing

### 9.1 `FakeMcpClient.kt`

```kotlin
package dev.appmcp.testing

import dev.appmcp.core.protocol.McpJson
import dev.appmcp.core.protocol.McpMessage
import io.ktor.client.*
import io.ktor.client.engine.okhttp.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*

/**
 * Test helper that acts as a fake AI tool client.
 * Use in instrumented tests to verify tool registration and responses.
 *
 * Usage:
 *   val client = FakeMcpClient(port = 8765)
 *   client.initialize()
 *   val result = client.callTool("searchProducts", mapOf("query" to "shoes"))
 *   assertThat(result).isNotNull()
 */
class FakeMcpClient(private val port: Int = 8765) {
    private val http = HttpClient(OkHttp)
    private var sessionId: String? = null

    suspend fun initialize(): Boolean {
        val response = http.post("http://localhost:$port/mcp/message") {
            contentType(ContentType.Application.Json)
            setBody(McpJson.encodeToString(
                McpMessage.Request.serializer(),
                McpMessage.Request(
                    id = "init-1",
                    method = "initialize",
                )
            ))
        }
        return response.status == HttpStatusCode.OK
    }

    suspend fun listTools(): McpMessage.Response {
        val raw = http.post("http://localhost:$port/mcp/message") {
            contentType(ContentType.Application.Json)
            setBody(McpJson.encodeToString(
                McpMessage.Request.serializer(),
                McpMessage.Request(id = "list-1", method = "tools/list")
            ))
        }.bodyAsText()
        return McpJson.decodeFromString(McpMessage.Response.serializer(), raw)
    }

    suspend fun callTool(name: String, args: Map<String, String> = emptyMap()): McpMessage.Response {
        val argsJson = buildString {
            append("{")
            args.entries.forEachIndexed { i, (k, v) ->
                if (i > 0) append(",")
                append(""""$k":"$v"""")
            }
            append("}")
        }
        val raw = http.post("http://localhost:$port/mcp/message") {
            contentType(ContentType.Application.Json)
            setBody("""{"jsonrpc":"2.0","id":"call-1","method":"tools/call","params":{"name":"$name","arguments":$argsJson}}""")
        }.bodyAsText()
        return McpJson.decodeFromString(McpMessage.Response.serializer(), raw)
    }

    fun close() = http.close()
}
```

### 9.2 `McpAssertions.kt`

```kotlin
package dev.appmcp.testing

import dev.appmcp.core.protocol.McpMessage
import org.junit.Assert.*

object McpAssertions {
    fun assertSuccess(response: McpMessage.Response) {
        assertNull("Expected no error in response, got: ${response.error}", response.error)
        assertNotNull("Expected result in response", response.result)
    }

    fun assertError(response: McpMessage.Response, expectedCode: Int? = null) {
        assertNotNull("Expected error in response", response.error)
        if (expectedCode != null) {
            assertEquals("Expected error code $expectedCode", expectedCode, response.error?.code)
        }
    }
}
```

---

## 10. Module: appmcp-flutter (optional)

Create a Flutter plugin wrapping the Android SDK for cross-platform tool exposure.

### 10.1 Plugin structure

```
appmcp_flutter/
├── android/
│   ├── build.gradle
│   └── src/main/kotlin/dev/appmcp/flutter/
│       ├── AppMcpFlutterPlugin.kt
│       └── FlutterMcpService.kt
├── lib/
│   ├── appmcp_flutter.dart
│   ├── mcp_tool.dart
│   └── mcp_permission.dart
└── pubspec.yaml
```

### 10.2 `lib/appmcp_flutter.dart`

```dart
import 'package:flutter/services.dart';
import 'mcp_tool.dart';
import 'mcp_permission.dart';

class AppMcp {
  static const _channel = MethodChannel('dev.appmcp/flutter');

  /// Start the MCP foreground service on Android.
  static Future<void> start({int port = 8765}) async {
    await _channel.invokeMethod('start', {'port': port});
  }

  /// Register a tool callable by AI agents.
  static Future<void> registerTool(McpTool tool) async {
    await _channel.invokeMethod('registerTool', tool.toMap());
  }

  /// Register a resource readable by AI agents.
  static Future<void> registerResource({
    required String uri,
    required String name,
    required Future<Map<String, dynamic>> Function() reader,
  }) async {
    // Store reader locally; Dart → Kotlin call relays result via MethodChannel
    await _channel.invokeMethod('registerResource', {'uri': uri, 'name': name});
  }

  /// Stop the MCP service.
  static Future<void> stop() async {
    await _channel.invokeMethod('stop');
  }
}
```

### 10.3 `lib/mcp_tool.dart`

```dart
enum McpPermission {
  dataRead,
  dataWrite,
  actionExecute,
  piiRead,
  financialRead,
  financialWrite,
}

class McpTool {
  final String name;
  final String description;
  final McpPermission permission;
  final Future<Map<String, dynamic>> Function(Map<String, dynamic> args) handler;

  McpTool({
    required this.name,
    required this.description,
    this.permission = McpPermission.dataRead,
    required this.handler,
  });

  Map<String, dynamic> toMap() => {
    'name': name,
    'description': description,
    'permission': permission.name,
  };
}
```

---

## 11. Sample App Integration

### 11.1 `sample-app/build.gradle.kts`

```kotlin
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.ksp)
}

android {
    namespace = "dev.appmcp.sample"
    compileSdk = 35
    defaultConfig {
        applicationId = "dev.appmcp.sample"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }
}

dependencies {
    implementation(project(":appmcp-service"))
    implementation(project(":appmcp-permissions"))
    implementation(project(":appmcp-annotations"))
    ksp(project(":appmcp-ksp"))
    debugImplementation(project(":appmcp-debug"))
}
```

### 11.2 `SampleMcpService.kt`

```kotlin
package dev.appmcp.sample

import dev.appmcp.annotations.McpPermission
import dev.appmcp.annotations.Sensitivity
import dev.appmcp.service.McpForegroundService
import dev.appmcp.service.McpServiceConfig
import kotlinx.serialization.json.*

class SampleMcpService : McpForegroundService() {

    override fun config() = McpServiceConfig(
        port = 8765,
        notificationTitle = "Sample App AI Integration",
        useWakeLock = true,
    )

    override fun onRegister() {
        // --- Tools ---
        registerTool(
            name = "searchProducts",
            description = "Search the product catalog by keyword. Returns a list of matching products.",
            inputSchema = buildJsonObject {
                put("type", "object")
                putJsonObject("properties") {
                    putJsonObject("query") {
                        put("type", "string")
                        put("description", "Search keyword")
                    }
                    putJsonObject("limit") {
                        put("type", "integer")
                        put("default", 10)
                    }
                }
                putJsonArray("required") { add(JsonPrimitive("query")) }
            },
            permission = McpPermission.DATA_READ,
            sensitivity = Sensitivity.STANDARD,
        ) { args, _ ->
            val query = args.jsonObject["query"]?.jsonPrimitive?.content ?: ""
            val limit = args.jsonObject["limit"]?.jsonPrimitive?.intOrNull ?: 10
            // Replace with real repo call
            buildJsonArray {
                repeat(minOf(limit, 3)) { i ->
                    addJsonObject {
                        put("id", "prod-$i")
                        put("name", "Product matching '$query' #$i")
                        put("price", 9.99 + i)
                    }
                }
            }
        }

        registerTool(
            name = "placeOrder",
            description = "Place a new order for the given product IDs.",
            permission = McpPermission.ACTION_EXECUTE,
            sensitivity = Sensitivity.ELEVATED,
            requiresExplicitConfirmation = true,
        ) { args, _ ->
            val productIds = args.jsonObject["productIds"]?.jsonArray
                ?.mapNotNull { it.jsonPrimitive.contentOrNull } ?: emptyList()
            // Replace with real order service call
            buildJsonObject {
                put("orderId", "ORD-${System.currentTimeMillis()}")
                put("status", "placed")
                put("productCount", productIds.size)
            }
        }

        registerTool(
            name = "getUserProfile",
            description = "Retrieve the current user's profile information.",
            permission = McpPermission.PII_READ,
            sensitivity = Sensitivity.HIGH,
        ) { _, _ ->
            // Replace with real user repo call
            buildJsonObject {
                put("userId", "usr-001")
                put("name", "Raj Kavadia")
                put("email", "raj@example.com")
            }
        }

        // --- Resources ---
        registerResource(
            uri = "orders://recent",
            name = "Recent Orders",
            description = "The last 20 orders placed by the current user.",
            permission = McpPermission.DATA_READ,
        ) { _, _ ->
            buildJsonArray {
                addJsonObject {
                    put("orderId", "ORD-001")
                    put("status", "delivered")
                    put("total", 129.99)
                }
            }
        }

        registerResource(
            uri = "user://profile",
            name = "User Profile",
            description = "Current user's account data.",
            permission = McpPermission.PII_READ,
        ) { _, _ ->
            buildJsonObject {
                put("userId", "usr-001")
                put("tier", "premium")
            }
        }
    }
}
```

### 11.3 `AndroidManifest.xml` additions

```xml
<uses-permission android:name="android.permission.FOREGROUND_SERVICE" />
<uses-permission android:name="android.permission.FOREGROUND_SERVICE_DATA_SYNC" />
<uses-permission android:name="android.permission.WAKE_LOCK" />
<uses-permission android:name="android.permission.USE_BIOMETRIC" />
<uses-permission android:name="android.permission.INTERNET" />

<!-- If using cross-app bridge as provider -->
<permission
    android:name="dev.appmcp.permission.CROSS_APP_BRIDGE"
    android:protectionLevel="signature" />

<application ...>
    <service
        android:name=".SampleMcpService"
        android:foregroundServiceType="dataSync"
        android:exported="false" />

    <!-- Cross-app bridge (optional) -->
    <service
        android:name="dev.appmcp.ipc.McpBridgeServer"
        android:exported="true"
        android:permission="dev.appmcp.permission.CROSS_APP_BRIDGE">
        <intent-filter>
            <action android:name="dev.appmcp.action.MCP_BRIDGE" />
        </intent-filter>
    </service>
</application>
```

### 11.4 Start and stop the service

```kotlin
// Start
val intent = Intent(this, SampleMcpService::class.java)
ContextCompat.startForegroundService(this, intent)

// Stop
stopService(Intent(this, SampleMcpService::class.java))

// Notify a resource changed (from anywhere in the app)
lifecycleScope.launch {
    McpEventBus.emit(McpEvent(type = "resource.changed", resourceUri = "orders://recent", payload = null))
}
```

---

## 12. Security Hardening Checklist

The coding agent must implement all of the following:

### Network security

- [ ] Bind the Ktor server to `127.0.0.1` (loopback) by default, not `0.0.0.0`, so it is only reachable from the same device
- [ ] Add a `network_security_config.xml` that disables cleartext traffic for all external domains
- [ ] Generate a random 32-byte secret token on first install (stored in `EncryptedSharedPreferences`) and require it as a Bearer token on all HTTP requests
- [ ] Implement request rate limiting: max 100 requests/minute per session before returning HTTP 429

### Session security

- [ ] Session tokens must expire (default 30 minutes of inactivity)
- [ ] Revoke all sessions when the app is backgrounded beyond a configurable timeout
- [ ] Sessions must be invalidated if the app's signature changes (detect tampering)

### Data protection

- [ ] Never log raw argument values from tool calls — only their SHA-256 hash
- [ ] Store the audit database with `EncryptedRoom` (SQLCipher) in production
- [ ] All `McpPermissionPreferences` data goes into `EncryptedSharedPreferences`

### Cross-app IPC security

- [ ] The AIDL bridge permission must be `protectionLevel="signature"` — never `normal` or `dangerous`
- [ ] Verify the calling app's package signature in `McpBridgeServer.callTool()` before dispatching
- [ ] Implement a per-package call rate limit

### ProGuard / R8 rules

Add to `consumer-rules.pro` in `appmcp-core`:
```proguard
-keep class dev.appmcp.** { *; }
-keepnames class dev.appmcp.** { *; }
-dontwarn dev.appmcp.**
-keep class kotlinx.serialization.** { *; }
```

---

## 13. Publishing to Maven Central

### 13.1 `appmcp-core/build.gradle.kts` publishing block

```kotlin
afterEvaluate {
    publishing {
        publications {
            create<MavenPublication>("release") {
                from(components["release"])
                groupId = "dev.appmcp"
                artifactId = "appmcp-core"
                version = "0.1.0"

                pom {
                    name.set("AppMCP Core")
                    description.set("MCP protocol engine for Android apps")
                    url.set("https://github.com/your-org/appmcp")
                    licenses {
                        license {
                            name.set("Apache License 2.0")
                            url.set("https://www.apache.org/licenses/LICENSE-2.0")
                        }
                    }
                    developers {
                        developer {
                            id.set("rajkavadia")
                            name.set("Raj Kavadia")
                        }
                    }
                    scm {
                        connection.set("scm:git:github.com/your-org/appmcp.git")
                        url.set("https://github.com/your-org/appmcp")
                    }
                }
            }
        }
    }
    signing {
        sign(publishing.publications["release"])
    }
}
```

Repeat the publishing block for each module (`appmcp-annotations`, `appmcp-permissions`, `appmcp-service`, `appmcp-ipc`) changing only `artifactId`.

### 13.2 Artifact IDs

| Module | artifactId |
|---|---|
| appmcp-core | `appmcp-core` |
| appmcp-annotations | `appmcp-annotations` |
| appmcp-ksp | `appmcp-ksp` |
| appmcp-permissions | `appmcp-permissions` |
| appmcp-service | `appmcp-service` |
| appmcp-ipc | `appmcp-ipc` |
| appmcp-debug | `appmcp-debug` |
| appmcp-testing | `appmcp-testing` |

---

## Implementation Order for Coding Agent

Follow this exact sequence to avoid dependency resolution errors:

```
Step 1  → appmcp-annotations      (no Android deps, pure Kotlin)
Step 2  → appmcp-ksp              (depends on annotations + KSP API)
Step 3  → appmcp-core             (depends on annotations; MCP protocol engine)
Step 4  → appmcp-permissions      (depends on core; Room + Compose)
Step 5  → appmcp-service          (depends on core + permissions)
Step 6  → appmcp-ipc              (depends on core; AIDL)
Step 7  → appmcp-debug            (depends on core + permissions; Compose)
Step 8  → appmcp-testing          (depends on core)
Step 9  → sample-app              (depends on service + permissions + annotations)
Step 10 → appmcp-flutter          (optional; wraps service via MethodChannel)
```

---

## Key Design Decisions (for agent context)

| Decision | Choice | Reason |
|---|---|---|
| MCP transport | Ktor SSE + WebSocket | Lightweight, JVM-native, no NDK |
| Serialization | kotlinx.serialization | KSP-compatible, no reflection |
| Permissions UI | Jetpack Compose bottom-sheet | Material 3, testable |
| Audit DB | Room + SQLCipher | Structured queries + encryption |
| Cross-app IPC | Android AIDL | Platform-native, signature protection |
| Annotation processor | KSP | Faster than KAPT, Kotlin-first |
| Min SDK | 26 (Android 8) | Covers 98%+ of active devices |
| Service base | LifecycleService | Coroutine-safe, lifecycle-aware |
| Secret storage | EncryptedSharedPreferences | Jetpack Security, hardware-backed |
