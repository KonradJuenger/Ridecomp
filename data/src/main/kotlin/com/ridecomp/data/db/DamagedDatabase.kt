package com.ridecomp.data.db

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteDatabaseCorruptException
import android.database.sqlite.SQLiteException
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import com.ridecomp.data.backup.PendingRestore
import java.io.File
import java.io.IOException

/**
 * Android deletes a database it finds damaged, and Room leaves it at that: one bad page would cost every ride
 * (DATA-02, T10.22). Here what can still be read of it becomes the database, and the file itself is set aside.
 */
internal class KeepingCallback(private val context: Context, private val callback: SupportSQLiteOpenHelper.Callback) :
    SupportSQLiteOpenHelper.Callback(callback.version) {
    private val live = context.getDatabasePath(DbNames.DATABASE_FILE)
    private var isHandled = false

    @Volatile
    private var isInUse = false

    override fun onConfigure(db: SupportSQLiteDatabase) = callback.onConfigure(db)

    override fun onCreate(db: SupportSQLiteDatabase) = callback.onCreate(db)

    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) =
        callback.onUpgrade(db, oldVersion, newVersion)

    override fun onDowngrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) =
        callback.onDowngrade(db, oldVersion, newVersion)

    override fun onOpen(db: SupportSQLiteDatabase) {
        callback.onOpen(db)
        if (DamagedDatabase.isKept(live)) seedWhatIsLost(db)
        isInUse = true
    }

    /** The app needs a profile and a bike; the damage may have been there. */
    private fun seedWhatIsLost(db: SupportSQLiteDatabase) {
        fun isEmpty(table: String) = db.query("SELECT 1 FROM `$table` LIMIT 1").use { !it.moveToFirst() }
        if (isEmpty(DbNames.TABLE_ACTIVITY_PROFILES)) ProfileSeed.insertBuiltIns(db)
        if (isEmpty(DbNames.TABLE_BIKES)) BikeSeed.insertFirstBike(db)
    }

    /**
     * Found while opening: rescued at once, and Android then opens the rescued file. Found later: the database stays
     * open, so a ride that is being recorded goes on, and the rescue waits for the next start. Closing it instead
     * would end the app, because Room holds on to the closed connection.
     */
    @Synchronized
    override fun onCorruption(db: SupportSQLiteDatabase) {
        if (isInUse) {
            DamagedDatabase.mark(live)
        } else if (!isHandled) {
            // Once: the rescued file is not taken away again.
            isHandled = true
            if (db.isOpen) db.close()
            DamagedDatabase.rescue(context)
        }
    }
}

internal object DamagedDatabase {
    /** The first ones are kept: they hold the most. */
    private const val MAX_KEPT = 3
    private const val DAMAGED_SUFFIX = ".damaged"
    private const val RESCUE_SUFFIX = ".rescue"
    private const val NOTICE_SUFFIX = ".notice"
    private const val MARK_SUFFIX = ".marked"
    private val SIDE_FILES = listOf("-wal", "-shm", "-journal")

    fun isKept(live: File): Boolean = File(live.path + DAMAGED_SUFFIX + 1).exists()

    /** An empty file that is there until the rider has seen that data was damaged. */
    fun notice(live: File): File = File(live.path + NOTICE_SUFFIX)

    fun mark(live: File) = File(live.path + MARK_SUFFIX).leave()

    private fun File.leave() {
        try {
            createNewFile()
        } catch (_: IOException) {
            // The phone is full. The rides matter more than this file; the next damage found tries again.
        }
    }

    /**
     * Before the database is opened; [isReplaced] when a restored backup has just taken its place. It still opens, so
     * it stays in use when nothing can be made of it now.
     */
    fun rescueIfMarked(context: Context, isReplaced: Boolean) {
        val live = context.getDatabasePath(DbNames.DATABASE_FILE)
        val mark = File(live.path + MARK_SUFFIX)
        if (!mark.exists()) return
        if (!isReplaced) {
            if (stageReadable(live) != Readable.STAGED) return
            replace(context, live)
        }
        mark.delete()
    }

    /** When the database does not open. What cannot be read at all is set aside too, and the app starts empty. */
    fun rescue(context: Context) {
        val live = context.getDatabasePath(DbNames.DATABASE_FILE)
        if (stageReadable(live) != Readable.LATER) replace(context, live)
    }

    /** The damaged file is moved last: when the app is closed before that, the next start does it over. */
    private fun replace(context: Context, live: File) {
        notice(live).leave()
        setAside(live)
        PendingRestore.applyIfPresent(context)
    }

    private fun setAside(live: File) {
        val kept = (1..MAX_KEPT).map { File(live.path + DAMAGED_SUFFIX + it) }
        val target = kept.firstOrNull { !it.exists() } ?: kept.last()
        SQLiteDatabase.deleteDatabase(target)
        (SIDE_FILES + "").forEach { File(live.path + it).renameTo(File(target.path + it)) }
    }

    private enum class Readable { STAGED, NOTHING, LATER }

    /** Copies what can be read of [live] to a new database that waits as a restore does ([PendingRestore]). */
    private fun stageReadable(live: File): Readable {
        val copy = File(live.path + RESCUE_SUFFIX)
        SQLiteDatabase.deleteDatabase(copy)
        val result = try {
            // An error handler that does nothing: the default one would delete the file here too.
            val isUsable = SQLiteDatabase.openDatabase(live.path, null, SQLiteDatabase.OPEN_READWRITE) {
            }.use { source ->
                SQLiteDatabase.openOrCreateDatabase(copy, null).use { DatabaseRescue(source, it).run() }
            }
            val isStaged = isUsable && copy.renameTo(File(live.path + PendingRestore.PENDING_SUFFIX))
            if (isStaged) Readable.STAGED else Readable.NOTHING
        } catch (_: SQLiteDatabaseCorruptException) {
            Readable.NOTHING
        } catch (_: SQLiteException) {
            // The phone is full, the file is in use, or the storage fails for a moment: says nothing about the rides.
            Readable.LATER
        }
        SQLiteDatabase.deleteDatabase(copy)
        return result
    }
}

/** Copies the tables of [source] to the empty [target], stepping over the pages that cannot be read. */
private class DatabaseRescue(private val source: SQLiteDatabase, private val target: SQLiteDatabase) {
    fun run(): Boolean {
        val tables = createTables()
        copy(tables)
        target.beginTransaction()
        try {
            removeOrphans()
            // Without its mark Room checks the tables themselves; an empty one it refuses.
            if (isEmpty(ROOM_TABLE)) target.execSQL("DROP TABLE IF EXISTS `$ROOM_TABLE`")
            target.version = source.version
            target.setTransactionSuccessful()
        } finally {
            target.endTransaction()
        }
        return target.version > 0 && DbNames.TABLE_ACTIVITIES in tables
    }

    /** Tables first, then their indices; names and SQL come from the app's own schema. */
    private fun createTables(): List<String> {
        val tables = mutableListOf<String>()
        source.rawQuery(SCHEMA, null).use { rows ->
            while (rows.moveToNext()) {
                target.execSQL(rows.getString(1))
                rows.getString(0)?.let(tables::add)
            }
        }
        return tables
    }

    /**
     * By SQLite itself, from file to file: many times faster than row by row, and the rider waits for it. Without a
     * transaction around it: SQLite writes nothing more in one in which it met damage. Nothing has to reach the
     * storage yet either; [run] ends with a transaction that does.
     */
    private fun copy(tables: List<String>) {
        source.execSQL("PRAGMA cell_size_check = ON")
        source.execSQL("ATTACH DATABASE ? AS rescue", arrayOf(target.path))
        source.execSQL("PRAGMA rescue.synchronous = OFF")
        tables.forEach(::copyRows)
        source.execSQL("DETACH DATABASE rescue")
    }

    /**
     * In rowid order. Where a page cannot be read the next place is looked for with ever larger steps, so about as
     * many rows are lost as were on that page.
     */
    private fun copyRows(table: String) {
        var from = Long.MIN_VALUE
        var step = 1L
        var size = BATCH
        while (true) {
            val last = try {
                copyBatch(table, from, size) ?: return
            } catch (_: SQLiteDatabaseCorruptException) {
                null
            }
            when {
                last != null -> {
                    from = last + 1
                    // Past the bad place.
                    if (step > 1) size = BATCH
                    step = 1
                }
                // Closer and closer to the bad place.
                size > 1 -> size /= 2
                step > MAX_STEP -> return
                else -> {
                    from = from.coerceAtLeast(0) + step
                    step *= 2
                }
            }
        }
    }

    /** The last rowid copied; null at the end of the table. */
    private fun copyBatch(table: String, from: Long, size: Int): Long? {
        val rowIds = "SELECT rowid FROM main.`$table` WHERE rowid >= $from ORDER BY rowid LIMIT $size"
        val last = source.rawQuery("SELECT MAX(rowid) FROM ($rowIds)", null).use {
            if (it.moveToFirst() && !it.isNull(0)) it.getLong(0) else null
        }
        if (last != null) {
            source.execSQL(
                "INSERT OR IGNORE INTO rescue.`$table` SELECT * FROM main.`$table` WHERE rowid BETWEEN $from AND $last",
            )
        }
        return last
    }

    /** Rows whose ride, route or bike is lost, or every later write to them would fail. */
    private fun removeOrphans() {
        val orphans = target.rawQuery("PRAGMA foreign_key_check", null).use { rows ->
            buildList { while (rows.moveToNext()) add(rows.getString(0) to rows.getLong(1)) }
        }
        orphans.forEach { (table, rowId) -> target.execSQL("DELETE FROM `$table` WHERE rowid = ?", arrayOf(rowId)) }
    }

    private fun isEmpty(table: String): Boolean =
        target.rawQuery("SELECT 1 FROM sqlite_master WHERE name = ?", arrayOf(table)).use { !it.moveToFirst() } ||
            target.rawQuery("SELECT 1 FROM `$table` LIMIT 1", null).use { !it.moveToFirst() }

    private companion object {
        const val BATCH = 4096
        const val MAX_STEP = 1L shl 40
        const val SCHEMA = "SELECT CASE type WHEN 'table' THEN name END, sql FROM sqlite_master " +
            "WHERE type IN ('table', 'index') AND sql IS NOT NULL " +
            "AND name NOT LIKE 'sqlite_%' AND name <> 'android_metadata' ORDER BY type DESC"
        const val ROOM_TABLE = "room_master_table"
    }
}
