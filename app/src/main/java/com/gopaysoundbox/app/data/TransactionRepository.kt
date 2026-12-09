package com.gopaysoundbox.app.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Calendar

data class PaymentRecord(
    val id: Long,
    val amount: Long,
    val outlet: String?,
    val title: String,
    val body: String,
    val timestampMs: Long,
    val spoken: Boolean,
    val notificationKey: String
)

object TransactionRepository {
    private const val DB_NAME = "soundbox.db"
    private const val DB_VERSION = 1
    private const val TABLE_TX = "transactions"

    @Volatile
    private var dbHelper: SoundboxDbHelper? = null

    private val _records = MutableStateFlow<List<PaymentRecord>>(emptyList())
    val records: StateFlow<List<PaymentRecord>> = _records.asStateFlow()

    private val _todayTotal = MutableStateFlow(0L)
    val todayTotal: StateFlow<Long> = _todayTotal.asStateFlow()

    private val _todayCount = MutableStateFlow(0)
    val todayCount: StateFlow<Int> = _todayCount.asStateFlow()

    fun init(context: Context) {
        if (dbHelper != null) return
        synchronized(this) {
            if (dbHelper != null) return
            dbHelper = SoundboxDbHelper(context.applicationContext)
            refresh()
        }
    }

    @Synchronized
    fun insert(
        amount: Long,
        outlet: String?,
        title: String,
        body: String,
        timestampMs: Long,
        spoken: Boolean,
        notificationKey: String
    ): Long {
        val db = dbHelper?.writableDatabase ?: return -1L
        val values = ContentValues().apply {
            put("amount", amount)
            put("outlet", outlet)
            put("title", title)
            put("body", body)
            put("timestamp_ms", timestampMs)
            put("spoken", if (spoken) 1 else 0)
            put("notification_key", notificationKey)
        }
        val rowId = db.insert(TABLE_TX, null, values)
        refresh()
        return rowId
    }

    @Synchronized
    fun clearAll() {
        val db = dbHelper?.writableDatabase ?: return
        db.delete(TABLE_TX, null, null)
        refresh()
    }

    @Synchronized
    fun refresh() {
        val db = dbHelper?.readableDatabase ?: return
        val list = ArrayList<PaymentRecord>()
        db.query(
            TABLE_TX,
            arrayOf("id", "amount", "outlet", "title", "body", "timestamp_ms", "spoken", "notification_key"),
            null,
            null,
            null,
            null,
            "timestamp_ms DESC, id DESC",
            "200"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                list.add(
                    PaymentRecord(
                        id = cursor.getLong(0),
                        amount = cursor.getLong(1),
                        outlet = cursor.getString(2),
                        title = cursor.getString(3),
                        body = cursor.getString(4),
                        timestampMs = cursor.getLong(5),
                        spoken = cursor.getInt(6) == 1,
                        notificationKey = cursor.getString(7)
                    )
                )
            }
        }
        _records.value = list

        val startOfDayMs = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        db.rawQuery(
            "SELECT COUNT(*), COALESCE(SUM(amount), 0) FROM $TABLE_TX WHERE timestamp_ms >= ?",
            arrayOf(startOfDayMs.toString())
        ).use { cursor ->
            if (cursor.moveToFirst()) {
                _todayCount.value = cursor.getInt(0)
                _todayTotal.value = cursor.getLong(1)
            }
        }
    }

    private class SoundboxDbHelper(context: Context) : SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {
        override fun onCreate(db: SQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE $TABLE_TX (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    amount INTEGER NOT NULL,
                    outlet TEXT,
                    title TEXT NOT NULL,
                    body TEXT NOT NULL,
                    timestamp_ms INTEGER NOT NULL,
                    spoken INTEGER NOT NULL,
                    notification_key TEXT NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX idx_tx_ts ON $TABLE_TX(timestamp_ms DESC)")
        }

        override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
            db.execSQL("DROP TABLE IF EXISTS $TABLE_TX")
            onCreate(db)
        }
    }
}
