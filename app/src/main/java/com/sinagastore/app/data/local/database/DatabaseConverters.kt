package com.sinagastore.app.data.local.database

import androidx.room.TypeConverter
import com.sinagastore.app.data.local.entity.DocumentKind
import com.sinagastore.app.data.local.entity.PartyRole

class DatabaseConverters {

    @TypeConverter
    fun fromPartyRole(value: PartyRole?): String? {
        return value?.name
    }

    @TypeConverter
    fun toPartyRole(value: String?): PartyRole? {
        return value?.let {
            PartyRole.valueOf(it)
        }
    }

    @TypeConverter
    fun fromDocumentKind(value: DocumentKind?): String? {
        return value?.name
    }

    @TypeConverter
    fun toDocumentKind(value: String?): DocumentKind? {
        return value?.let {
            DocumentKind.valueOf(it)
        }
    }
}