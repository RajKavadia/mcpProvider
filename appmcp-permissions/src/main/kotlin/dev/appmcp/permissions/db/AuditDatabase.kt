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
    val argsHash: String?,
    val prevHash: String,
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
