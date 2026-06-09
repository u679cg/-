package com.example.kpappercutting.data.model

data class AppVersionInfo(
    val latestVersionCode: Long,
    val latestVersionName: String,
    val apkUrl: String,
    val releaseNotes: String = "",
    val forceUpdate: Boolean = false
)
