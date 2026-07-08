package com.example.barcodewallet.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CodeDao {

    /** Emits a fresh list whenever the table changes. */
    @Query("SELECT * FROM code_items ORDER BY createdAt DESC")
    fun getAllCodes(): Flow<List<CodeItem>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCode(codeItem: CodeItem)

    @Delete
    suspend fun deleteCode(codeItem: CodeItem)
}
