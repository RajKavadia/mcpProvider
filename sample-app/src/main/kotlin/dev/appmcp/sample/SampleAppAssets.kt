package dev.appmcp.sample

import android.app.Application
import dev.appmcp.annotations.McpPermission
import dev.appmcp.annotations.Sensitivity
import dev.appmcp.service.McpForegroundService
import dev.appmcp.service.McpServiceConfig
import kotlinx.serialization.json.*
import timber.log.Timber

class SampleApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        Timber.plant(Timber.DebugTree())
    }
}

class SampleMcpService : McpForegroundService() {

    override fun config() = McpServiceConfig(
        port = 8765,
        notificationTitle = "Sample App AI Integration",
        useWakeLock = true,
    )

    override fun onRegister() {
        registerTool(
            name = "searchProducts",
            description = "Search the product catalog by keyword.",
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
            buildJsonObject {
                put("userId", "usr-001")
                put("name", "Raj Kavadia")
                put("email", "raj@example.com")
            }
        }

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
    }
}
