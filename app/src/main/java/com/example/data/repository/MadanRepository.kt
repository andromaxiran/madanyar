package com.example.data.repository

import com.example.data.local.AppPreferences
import com.example.data.local.MadanDao
import com.example.data.local.SettingsDataStore
import com.example.data.model.*
import com.example.util.PersianCalendar
import com.example.util.SecurityUtils
import com.example.util.UtmConverter
import kotlinx.coroutines.flow.Flow

data class CopyDayResult(
    val machineLogsCopied: Int = 0,
    val attendanceCopied: Int = 0,
    val reportHeaderCopied: Boolean = false,
    val sourceDate: String? = null
)

class MadanRepository(
    private val dao: MadanDao,
    val settings: SettingsDataStore
) {
    val preferences: Flow<AppPreferences> = settings.preferences

    val mines: Flow<List<MineEntity>> = dao.observeMines()
    val users: Flow<List<AppUserEntity>> = dao.observeUsers()
    val contractors: Flow<List<ContractorEntity>> = dao.observeContractors()
    val equipment: Flow<List<EquipmentEntity>> = dao.observeEquipment()
    val machineLogs: Flow<List<MachineLogEntity>> = dao.observeAllMachineLogs()
    val boreholes: Flow<List<BoreholeEntity>> = dao.observeAllBoreholes()
    val geologyLogs: Flow<List<GeologyLogEntity>> = dao.observeAllGeologyLogs()
    val blastingLogs: Flow<List<BlastingLogEntity>> = dao.observeAllBlastingLogs()
    val fuelLogs: Flow<List<FuelLogEntity>> = dao.observeAllFuelLogs()
    val personnel: Flow<List<PersonnelEntity>> = dao.observePersonnel()
    val attendanceLogs: Flow<List<AttendanceLogEntity>> = dao.observeAllAttendance()
    val coordinatePoints: Flow<List<CoordinatePointEntity>> = dao.observeAllCoordinates()
    val dailyReports: Flow<List<DailyReportEntity>> = dao.observeAllDailyReports()

    suspend fun saveMine(mine: MineEntity): Long {
        val id = dao.insertMine(mine)
        if (mine.id == 0L) settings.setActiveMineId(id)
        return id
    }
    suspend fun deleteMine(mine: MineEntity) = dao.deleteMine(mine)

    suspend fun saveUser(user: AppUserEntity): Long = dao.insertUser(user)
    suspend fun deleteUser(user: AppUserEntity) = dao.deleteUser(user)

    suspend fun saveContractor(contractor: ContractorEntity): Long = dao.insertContractor(contractor)
    suspend fun deleteContractor(contractor: ContractorEntity) = dao.deleteContractor(contractor)

    suspend fun saveEquipment(item: EquipmentEntity): Long = dao.insertEquipment(item)
    suspend fun deleteEquipment(item: EquipmentEntity) = dao.deleteEquipment(item)

    suspend fun saveMachineLog(log: MachineLogEntity): Long = dao.insertMachineLog(log)
    suspend fun deleteMachineLog(log: MachineLogEntity) = dao.deleteMachineLog(log)

    suspend fun saveBorehole(borehole: BoreholeEntity): Long {
        val enriched = if (borehole.utmEasting > 0 && borehole.utmNorthing > 0 &&
            (borehole.latitude == 0.0 || borehole.longitude == 0.0)
        ) {
            val ll = UtmConverter.utmToLatLng(borehole.utmZone, borehole.utmEasting, borehole.utmNorthing)
            if (ll != null) borehole.copy(latitude = ll.latitude, longitude = ll.longitude) else borehole
        } else if (borehole.latitude != 0.0 && borehole.longitude != 0.0 &&
            (borehole.utmEasting == 0.0 || borehole.utmNorthing == 0.0)
        ) {
            val utm = UtmConverter.latLngToUtm(borehole.latitude, borehole.longitude)
            if (utm != null) borehole.copy(utmZone = utm.zone, utmEasting = utm.easting, utmNorthing = utm.northing) else borehole
        } else borehole
        return dao.insertBorehole(enriched)
    }
    suspend fun deleteBorehole(borehole: BoreholeEntity) = dao.deleteBorehole(borehole)

    suspend fun saveGeologyLog(log: GeologyLogEntity): Long = dao.insertGeologyLog(log)
    suspend fun deleteGeologyLog(log: GeologyLogEntity) = dao.deleteGeologyLog(log)

    suspend fun saveBlastingLog(log: BlastingLogEntity): Long = dao.insertBlastingLog(log)
    suspend fun deleteBlastingLog(log: BlastingLogEntity) = dao.deleteBlastingLog(log)

    suspend fun saveFuelLog(log: FuelLogEntity): Long = dao.insertFuelLog(log)
    suspend fun deleteFuelLog(log: FuelLogEntity) = dao.deleteFuelLog(log)

    suspend fun savePersonnel(person: PersonnelEntity): Long = dao.insertPersonnel(person)
    suspend fun deletePersonnel(person: PersonnelEntity) = dao.deletePersonnel(person)

    suspend fun saveAttendance(log: AttendanceLogEntity): Long {
        dao.deleteAttendanceForPersonDate(log.mineId, log.dateJalali, log.personnelId)
        return dao.insertAttendance(log)
    }

    suspend fun saveAttendanceBatch(mineId: Long, dateJalali: String, logs: List<AttendanceLogEntity>) {
        logs.forEach { dao.deleteAttendanceForPersonDate(mineId, dateJalali, it.personnelId) }
        dao.insertAttendanceBatch(logs)
    }

    suspend fun deleteAttendance(log: AttendanceLogEntity) = dao.deleteAttendance(log)

    suspend fun saveCoordinate(point: CoordinatePointEntity): Long {
        val enriched = if (point.utmEasting > 0 && point.utmNorthing > 0 &&
            (point.latitude == 0.0 || point.longitude == 0.0)
        ) {
            val ll = UtmConverter.utmToLatLng(point.utmZone, point.utmEasting, point.utmNorthing)
            if (ll != null) point.copy(latitude = ll.latitude, longitude = ll.longitude) else point
        } else if (point.latitude != 0.0 && point.longitude != 0.0 &&
            (point.utmEasting == 0.0 || point.utmNorthing == 0.0)
        ) {
            val utm = UtmConverter.latLngToUtm(point.latitude, point.longitude)
            if (utm != null) point.copy(utmZone = utm.zone, utmEasting = utm.easting, utmNorthing = utm.northing) else point
        } else point
        return dao.insertCoordinate(enriched)
    }
    suspend fun deleteCoordinate(point: CoordinatePointEntity) = dao.deleteCoordinate(point)

    suspend fun saveDailyReport(report: DailyReportEntity): Long {
        val existing = dao.getDailyReport(report.mineId, report.dateJalali)
        val merged = report.copy(
            id = if (report.id != 0L) report.id else existing?.id ?: 0L,
            updatedAt = System.currentTimeMillis()
        )
        return dao.insertDailyReport(merged)
    }

    suspend fun copyPreviousDay(mineId: Long, targetDate: String): CopyDayResult {
        val prevMachineDate = dao.getPreviousMachineLogDate(mineId, targetDate)
        val prevAttDate = dao.getPreviousAttendanceDate(mineId, targetDate)
        val prevReport = dao.getPreviousDailyReport(mineId, targetDate)

        var mCount = 0
        var aCount = 0
        var reportCopied = false
        val srcDate = listOfNotNull(prevMachineDate, prevAttDate, prevReport?.dateJalali).maxOrNull()

        if (prevMachineDate != null) {
            val prevLogs = dao.getMachineLogsForDate(mineId, prevMachineDate)
            val copies = prevLogs.map {
                it.copy(
                    id = 0,
                    dateJalali = targetDate,
                    downtimeHours = 0.0,
                    downtimeReason = "",
                    photoPaths = "",
                    notes = if (it.notes.isBlank()) "کپی از $prevMachineDate" else it.notes
                )
            }
            if (copies.isNotEmpty()) {
                dao.insertMachineLogs(copies)
                mCount = copies.size
            }
        }

        if (prevAttDate != null) {
            val prevAtt = dao.getAttendanceForDate(mineId, prevAttDate)
            if (prevAtt.isNotEmpty()) {
                val existingIds = dao.getAttendanceForDate(mineId, targetDate).map { it.personnelId }.toSet()
                val copies = prevAtt
                    .filter { it.personnelId !in existingIds }
                    .map { it.copy(id = 0, dateJalali = targetDate) }
                if (copies.isNotEmpty()) {
                    dao.insertAttendanceBatch(copies)
                    aCount = copies.size
                }
            }
        }

        if (prevReport != null && dao.getDailyReport(mineId, targetDate) == null) {
            dao.insertDailyReport(
                prevReport.copy(
                    id = 0,
                    dateJalali = targetDate,
                    reportNumber = "DR-${targetDate.replace("/", "")}",
                    photoPaths = "",
                    signaturePath = "",
                    isApproved = false,
                    updatedAt = System.currentTimeMillis()
                )
            )
            reportCopied = true
        }

        return CopyDayResult(
            machineLogsCopied = mCount,
            attendanceCopied = aCount,
            reportHeaderCopied = reportCopied,
            sourceDate = srcDate
        )
    }

    suspend fun clearAllData() {
        dao.clearGeologyLogs()
        dao.clearBoreholes()
        dao.clearMachineLogs()
        dao.clearBlastingLogs()
        dao.clearFuelLogs()
        dao.clearAttendance()
        dao.clearPersonnel()
        dao.clearEquipment()
        dao.clearContractors()
        dao.clearCoordinates()
        dao.clearDailyReports()
        dao.clearMines()
        dao.clearUsers()
        settings.setActiveMineId(0L)
        settings.setActiveUserId(0L)
    }

    suspend fun loadSampleData(): Long {
        return SampleDataGenerator.populate(dao, settings)
    }

    // Direct list getters for exporters & backup
    suspend fun getSnapshot(): DatabaseSnapshot = DatabaseSnapshot(
        mines = dao.getAllMines(),
        users = dao.getAllUsers(),
        contractors = dao.getAllContractors(),
        equipment = dao.getAllEquipment(),
        machineLogs = dao.getAllMachineLogs(),
        boreholes = dao.getAllBoreholes(),
        geologyLogs = dao.getAllGeologyLogs(),
        blastingLogs = dao.getAllBlastingLogs(),
        fuelLogs = dao.getAllFuelLogs(),
        personnel = dao.getAllPersonnel(),
        attendanceLogs = dao.getAllAttendance(),
        coordinatePoints = dao.getAllCoordinates(),
        dailyReports = dao.getAllDailyReports()
    )

    suspend fun restoreSnapshot(snapshot: DatabaseSnapshot) {
        clearAllData()
        snapshot.mines.forEach { dao.insertMine(it) }
        snapshot.users.forEach { dao.insertUser(it) }
        snapshot.contractors.forEach { dao.insertContractor(it) }
        snapshot.equipment.forEach { dao.insertEquipment(it) }
        snapshot.machineLogs.forEach { dao.insertMachineLog(it) }
        snapshot.boreholes.forEach { dao.insertBorehole(it) }
        snapshot.geologyLogs.forEach { dao.insertGeologyLog(it) }
        snapshot.blastingLogs.forEach { dao.insertBlastingLog(it) }
        snapshot.fuelLogs.forEach { dao.insertFuelLog(it) }
        snapshot.personnel.forEach { dao.insertPersonnel(it) }
        snapshot.attendanceLogs.forEach { dao.insertAttendance(it) }
        snapshot.coordinatePoints.forEach { dao.insertCoordinate(it) }
        snapshot.dailyReports.forEach { dao.insertDailyReport(it) }
        snapshot.mines.firstOrNull()?.let { settings.setActiveMineId(it.id) }
    }

    suspend fun ensureDefaultAdminPinIfMissing(defaultPin: String) {
        val currentUsers = dao.getAllUsers()
        if (currentUsers.isEmpty()) {
            dao.insertUser(
                AppUserEntity(
                    fullName = "مدیر معدن",
                    role = UserRole.MANAGER.name,
                    canAccessBlasting = true,
                    pinHash = SecurityUtils.hashPin(defaultPin),
                    isActive = true
                )
            )
        }
    }

    fun todayKey(): String = PersianCalendar.today().toKey()
}

data class DatabaseSnapshot(
    val mines: List<MineEntity>,
    val users: List<AppUserEntity>,
    val contractors: List<ContractorEntity>,
    val equipment: List<EquipmentEntity>,
    val machineLogs: List<MachineLogEntity>,
    val boreholes: List<BoreholeEntity>,
    val geologyLogs: List<GeologyLogEntity>,
    val blastingLogs: List<BlastingLogEntity>,
    val fuelLogs: List<FuelLogEntity>,
    val personnel: List<PersonnelEntity>,
    val attendanceLogs: List<AttendanceLogEntity>,
    val coordinatePoints: List<CoordinatePointEntity>,
    val dailyReports: List<DailyReportEntity>
)
