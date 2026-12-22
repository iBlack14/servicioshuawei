package com.example.data

import com.example.core.FullDiagnosticReport
import kotlinx.coroutines.flow.Flow

class DiagnosticRepository(private val dao: DiagnosticSnapshotDao) {

    val historyFlow: Flow<List<DiagnosticSnapshotEntity>> = dao.observeAll()

    suspend fun saveReport(report: FullDiagnosticReport): Long {
        val entity = ReportSerializer.toSnapshotEntity(report)
        return dao.insert(entity)
    }

    suspend fun deleteById(id: Long) {
        dao.deleteById(id)
    }

    suspend fun clearAll() {
        dao.clearAll()
    }
}
