package com.example.appshare.data

import android.net.Uri

data class BackedUpApk(
    val fileName: String,
    val filePath: String,
    val fileSize: Long,
    val formattedSize: String,
    val dateModified: Long,
    val formattedDate: String,
    val appName: String,
    val fileUri: Uri
)
