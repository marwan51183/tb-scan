package com.example.data.local

import com.example.data.model.ScreeningResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.io.File

class ScanHistoryRepository(private val scanDao: ScanDao) {

    val allScans: Flow<List<ScreeningResult>> =
        scanDao.observeAllScans().map { entities -> entities.map { it.toDomain() } }

    val latestScan: Flow<ScreeningResult?> =
        scanDao.observeLatestScan().map { it?.toDomain() }

    suspend fun saveScan(result: ScreeningResult): Long {
        return scanDao.insertScan(ScanRecordEntity.fromDomain(result))
    }

    suspend fun getScanById(id: Long): ScreeningResult? {
        return scanDao.getScanById(id)?.toDomain()
    }

    suspend fun deleteScan(result: ScreeningResult) {
        result.audioFilePath?.let { path ->
            runCatching { File(path).delete() }
        }
        scanDao.deleteScanById(result.id)
    }

    suspend fun deleteAllScans(currentScans: List<ScreeningResult>) {
        currentScans.forEach { scan ->
            scan.audioFilePath?.let { path ->
                runCatching { File(path).delete() }
            }
        }
        scanDao.deleteAllScans()
    }
}
