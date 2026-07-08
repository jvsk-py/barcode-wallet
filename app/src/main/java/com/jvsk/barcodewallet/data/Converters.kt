package com.example.barcodewallet.data

import androidx.room.TypeConverter

class Converters {
    @TypeConverter
    fun fromCodeType(value: CodeType): String = value.name

    @TypeConverter
    fun toCodeType(value: String): CodeType = CodeType.valueOf(value)
}
