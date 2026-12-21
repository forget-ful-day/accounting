package com.example.util

import com.example.BuildConfig

object AppVersionInfo {
    const val VERSION_NAME: String = BuildConfig.VERSION_NAME
    const val VERSION_CODE: Int = BuildConfig.VERSION_CODE
    const val DATABASE_VERSION: Int = 9
    const val BACKUP_FORMAT_VERSION: Int = 9

    val shortTag: String
        get() = "v$VERSION_NAME"

    const val SUPPORTED_FORMATS_LABEL: String = "v1–v7.2"
}
