
package my.lspmi.usk

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.security.MessageDigest

data class User(
    val id: Long = 0,
    val username: String,
    val name: String,
    val password: String,
    val phone: String
)

class DatabaseHelper private constructor(context: Context) :
    SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        private const val DATABASE_NAME = "users.db"
        private const val DATABASE_VERSION = 1

        const val TABLE_USERS = "users"
        const val COLUMN_ID = "id"
        const val COLUMN_USERNAME = "username"
        const val COLUMN_NAME = "name"
        const val COLUMN_PASSWORD = "password"
        const val COLUMN_PHONE = "phone"

        @Volatile
        private var instance: DatabaseHelper? = null

        fun getInstance(context: Context): DatabaseHelper {
            return instance ?: synchronized(this) {
                instance ?: DatabaseHelper(context.applicationContext).also {
                    instance = it
                    it.writableDatabase
                }
            }
        }
    }

    override fun onCreate(db: SQLiteDatabase) {
        val createTableQuery = """
            CREATE TABLE $TABLE_USERS (
                $COLUMN_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COLUMN_USERNAME TEXT UNIQUE NOT NULL,
                $COLUMN_NAME TEXT NOT NULL,
                $COLUMN_PASSWORD TEXT NOT NULL,
                $COLUMN_PHONE TEXT NOT NULL
            )
        """.trimIndent()

        db.execSQL(createTableQuery)
    }

    override fun onUpgrade(
        db: SQLiteDatabase,
        oldVersion: Int,
        newVersion: Int
    ) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_USERS")
        onCreate(db)
    }

    fun registerUser(user: User): Boolean {
        val db = writableDatabase

        val values = ContentValues().apply {
            put(COLUMN_USERNAME, user.username)
            put(COLUMN_NAME, user.name)
            put(COLUMN_PASSWORD, user.password)
            put(COLUMN_PHONE, user.phone)
        }

        return db.insert(TABLE_USERS, null, values) != -1L
    }

    fun isUsernameTaken(username: String): Boolean {
        val db = readableDatabase

        val cursor = db.query(
            TABLE_USERS,
            arrayOf(COLUMN_ID),
            "$COLUMN_USERNAME = ?",
            arrayOf(username),
            null,
            null,
            null
        )

        val exists = cursor.use { it.moveToFirst() }
        return exists
    }

    fun loginUser(key: String, password: String): User? {
        val db = readableDatabase

        val cursor = db.query(
            TABLE_USERS,
            arrayOf(
                COLUMN_ID,
                COLUMN_USERNAME,
                COLUMN_NAME,
                COLUMN_PASSWORD,
                COLUMN_PHONE
            ),
            "$COLUMN_USERNAME = ? AND $COLUMN_PASSWORD = ?",
            arrayOf(key, password),
            null,
            null,
            null
        )

        return cursor.use {
            if (it.moveToFirst()) {
                User(
                    id = it.getLong(it.getColumnIndexOrThrow(COLUMN_ID)),
                    username = it.getString(it.getColumnIndexOrThrow(COLUMN_USERNAME)),
                    name = it.getString(it.getColumnIndexOrThrow(COLUMN_NAME)),
                    password = it.getString(it.getColumnIndexOrThrow(COLUMN_PASSWORD)),
                    phone = it.getString(it.getColumnIndexOrThrow(COLUMN_PHONE))
                )
            } else {
                null
            }
        }
    }

    fun getUserByUsername(username: String): User? {
        val db = readableDatabase

        val cursor = db.query(
            TABLE_USERS,
            arrayOf(
                COLUMN_ID,
                COLUMN_USERNAME,
                COLUMN_NAME,
                COLUMN_PASSWORD,
                COLUMN_PHONE
            ),
            "$COLUMN_USERNAME = ?",
            arrayOf(username),
            null,
            null,
            null
        )

        return cursor.use {
            if (it.moveToFirst()) {
                User(
                    id = it.getLong(it.getColumnIndexOrThrow(COLUMN_ID)),
                    username = it.getString(it.getColumnIndexOrThrow(COLUMN_USERNAME)),
                    name = it.getString(it.getColumnIndexOrThrow(COLUMN_NAME)),
                    password = it.getString(it.getColumnIndexOrThrow(COLUMN_PASSWORD)),
                    phone = it.getString(it.getColumnIndexOrThrow(COLUMN_PHONE))
                )
            } else {
                null
            }
        }
    }

    fun updateUser(
        username: String,
        newName: String,
        newPhone: String
    ): Boolean {
        val db = writableDatabase

        val values = ContentValues().apply {
            put(COLUMN_NAME, newName)
            put(COLUMN_PHONE, newPhone)
        }

        val rows = db.update(
            TABLE_USERS,
            values,
            "$COLUMN_USERNAME = ?",
            arrayOf(username)
        )

        return rows > 0
    }

    // Menghapus akun berdasarkan username yang sedang login
    fun deleteUser(username: String): Boolean {
        val db = writableDatabase

        val rows = db.delete(
            TABLE_USERS,
            "$COLUMN_USERNAME = ?",
            arrayOf(username)
        )

        return rows > 0
    }
}

fun String.hashWith(algorithm: String): String {
    val bytes = MessageDigest
        .getInstance(algorithm)
        .digest(this.toByteArray(Charsets.UTF_8))

    return bytes.joinToString("") { "%02x".format(it) }
}
