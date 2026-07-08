package com.example.barcodewallet.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [CodeItem::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class CodeDatabase : RoomDatabase() {

    abstract fun codeDao(): CodeDao

    companion object {
        @Volatile
        private var INSTANCE: CodeDatabase? = null

        fun getDatabase(context: Context): CodeDatabase {
            return INSTANCE ?: synchronized(this) {
                Room.databaseBuilder(
                    context.applicationContext,
                    CodeDatabase::class.java,
                    "barcode_wallet_database"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
