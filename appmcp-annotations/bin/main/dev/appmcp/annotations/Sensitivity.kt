package dev.appmcp.annotations

enum class Sensitivity {
    /** Show a simple bottom-sheet with Allow / Deny */
    STANDARD,

    /** Add a warning about data sensitivity; show Allow once / Allow for session / Deny */
    ELEVATED,

    /** Require biometric authentication before granting */
    HIGH,
}
