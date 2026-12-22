package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "diagnostic_snapshots")
data class DiagnosticSnapshotEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMs: Long,
    val deviceModel: String,
    val androidVersion: String,
    val sdkInt: Int,
    val emuiVersion: String,
    val primaryAbi: String,
    val gmsInstalled: Boolean,
    val gmsVersion: String,
    val hmsCoreInstalled: Boolean,
    val hmsCoreVersion: String,
    val hmsLbsInstalled: Boolean,
    val inDriveInstalled: Boolean,
    val inDriveVersion: String,
    val webViewInfo: String,
    val systemLocationEnabled: Boolean,
    val gpsProviderEnabled: Boolean,
    val fineLocationGranted: Boolean,
    val unresolvedCount: Int,
    val overallStatusKey: String, // "OK", "PARTIAL", "BLOCKED"
    val summary: String,
    val reportText: String,
    val reportJson: String
)
