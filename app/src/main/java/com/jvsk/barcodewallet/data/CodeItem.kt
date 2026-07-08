package com.example.barcodewallet.data

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class CodeType {
    BARCODE, QR
}

/**
 * The core data model.
 *
 * [data]   — the raw decoded string (e.g. a URL, loyalty number, EAN digit sequence)
 * [format] — ZXing BarcodeFormat name (e.g. "QR_CODE", "EAN_13", "CODE_128")
 *             used to faithfully regenerate the original code type on the view screen
 * [type]   — broad category for display (BARCODE / QR)
 */
@Entity(tableName = "code_items")
data class CodeItem(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val name: String,
    val data: String,
    val type: CodeType,
    val format: String,
    val createdAt: Long = System.currentTimeMillis()
)
