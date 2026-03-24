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
