package com.example.barcodewallet.data

import kotlinx.coroutines.flow.Flow

class CodeRepository(private val codeDao: CodeDao) {

    val allCodes: Flow<List<CodeItem>> = codeDao.getAllCodes()

    suspend fun insertCode(codeItem: CodeItem) = codeDao.insertCode(codeItem)

    suspend fun deleteCode(codeItem: CodeItem) = codeDao.deleteCode(codeItem)
}
