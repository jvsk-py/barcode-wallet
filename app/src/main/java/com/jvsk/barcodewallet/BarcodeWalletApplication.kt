package com.example.barcodewallet

import android.app.Application
import com.example.barcodewallet.data.CodeDatabase
import com.example.barcodewallet.data.CodeRepository

class BarcodeWalletApplication : Application() {
    val database by lazy { CodeDatabase.getDatabase(this) }
    val repository by lazy { CodeRepository(database.codeDao()) }
}
