package com.example.data.local

import androidx.room.*
import com.example.data.model.*
import kotlinx.coroutines.flow.Flow

@Dao
interface MadanDao {
    // --- Mines ---
    @Query("SELECT * FROM mines ORDER BY id ASC")
    fun observeMines(): Flow<List<MineEntity>>

    @Query("SELECT * FROM mines ORDER BY id ASC")
    suspend fun getAllMines(): List<MineEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMine(mine: MineEntity): Long

    @Delete
    suspend fun deleteMine(mine: MineEntity)

    // --- App Users ---
    @Query("SELECT * FROM app_users ORDER BY id ASC")
    fun observeUsers(): Flow<List<AppUserEntity>>

    @Query("SELECT * FROM app_users ORDER BY id ASC")
    suspend fun getAllUsers(): List<AppUserEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: AppUserEntity): Long

    @Delete
    suspend fun deleteUser(user: AppUserEntity)

    // --- Contractors ---
    @Query("SELECT * FROM contractors ORDER BY companyName ASC")
    fun observeContractors(): Flow<List<ContractorEntity>>

    @Query("SELECT * FROM contractors ORDER BY companyName ASC")
    suspend fun getAllContractors(): List<ContractorEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContractor(contractor: ContractorEntity): Long

    @Delete
    suspend fun deleteContractor(contractor: ContractorEntity)

    // --- Equipment ---
    @Query("SELECT * FROM equipment ORDER BY machineCode ASC")
    fun observeEquipment(): Flow<List<EquipmentEntity>>

    @Query("SELECT * FROM equipment ORDER BY machineCode ASC")
    suspend fun getAllEquipment(): List<EquipmentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEquipment(equipment: EquipmentEntity): Long

    @Delete
    suspend fun deleteEquipment(equipment: EquipmentEntity)

    // --- Machine Logs ---
    @Query("SELECT * FROM machine_logs ORDER BY dateJalali DESC, id DESC")
    fun observeAllMachineLogs(): Flow<List<MachineLogEntity>>

    @Query("SELECT * FROM machine_logs ORDER BY dateJalali DESC, id DESC")
    suspend fun getAllMachineLogs(): List<MachineLogEntity>

    @Query("SELECT * FROM machine_logs WHERE mineId = :mineId AND dateJalali = :date ORDER BY id DESC")
    suspend fun getMachineLogsForDate(mineId: Long, date: String): List<MachineLogEntity>

    @Query("SELECT MAX(dateJalali) FROM machine_logs WHERE mineId = :mineId AND dateJalali < :beforeDate")
    suspend fun getPreviousMachineLogDate(mineId: Long, beforeDate: String): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMachineLog(log: MachineLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMachineLogs(logs: List<MachineLogEntity>)

    @Delete
    suspend fun deleteMachineLog(log: MachineLogEntity)

    // --- Boreholes ---
    @Query("SELECT * FROM boreholes ORDER BY dateJalali DESC, id DESC")
    fun observeAllBoreholes(): Flow<List<BoreholeEntity>>

    @Query("SELECT * FROM boreholes ORDER BY dateJalali DESC, id DESC")
    suspend fun getAllBoreholes(): List<BoreholeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBorehole(borehole: BoreholeEntity): Long

    @Delete
    suspend fun deleteBorehole(borehole: BoreholeEntity)

    // --- Geology Logs ---
    @Query("SELECT * FROM geology_logs ORDER BY boreholeId ASC, depthFrom ASC")
    fun observeAllGeologyLogs(): Flow<List<GeologyLogEntity>>

    @Query("SELECT * FROM geology_logs ORDER BY boreholeId ASC, depthFrom ASC")
    suspend fun getAllGeologyLogs(): List<GeologyLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGeologyLog(log: GeologyLogEntity): Long

    @Delete
    suspend fun deleteGeologyLog(log: GeologyLogEntity)

    // --- Blasting ---
    @Query("SELECT * FROM blasting_logs ORDER BY dateJalali DESC, id DESC")
    fun observeAllBlastingLogs(): Flow<List<BlastingLogEntity>>

    @Query("SELECT * FROM blasting_logs ORDER BY dateJalali DESC, id DESC")
    suspend fun getAllBlastingLogs(): List<BlastingLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBlastingLog(log: BlastingLogEntity): Long

    @Delete
    suspend fun deleteBlastingLog(log: BlastingLogEntity)

    // --- Fuel ---
    @Query("SELECT * FROM fuel_logs ORDER BY dateJalali DESC, id DESC")
    fun observeAllFuelLogs(): Flow<List<FuelLogEntity>>

    @Query("SELECT * FROM fuel_logs ORDER BY dateJalali DESC, id DESC")
    suspend fun getAllFuelLogs(): List<FuelLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFuelLog(log: FuelLogEntity): Long

    @Delete
    suspend fun deleteFuelLog(log: FuelLogEntity)

    // --- Personnel ---
    @Query("SELECT * FROM personnel ORDER BY fullName ASC")
    fun observePersonnel(): Flow<List<PersonnelEntity>>

    @Query("SELECT * FROM personnel ORDER BY fullName ASC")
    suspend fun getAllPersonnel(): List<PersonnelEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPersonnel(person: PersonnelEntity): Long

    @Delete
    suspend fun deletePersonnel(person: PersonnelEntity)

    // --- Attendance ---
    @Query("SELECT * FROM attendance_logs ORDER BY dateJalali DESC, fullName ASC")
    fun observeAllAttendance(): Flow<List<AttendanceLogEntity>>

    @Query("SELECT * FROM attendance_logs ORDER BY dateJalali DESC, fullName ASC")
    suspend fun getAllAttendance(): List<AttendanceLogEntity>

    @Query("SELECT * FROM attendance_logs WHERE mineId = :mineId AND dateJalali = :date")
    suspend fun getAttendanceForDate(mineId: Long, date: String): List<AttendanceLogEntity>

    @Query("SELECT MAX(dateJalali) FROM attendance_logs WHERE mineId = :mineId AND dateJalali < :beforeDate")
    suspend fun getPreviousAttendanceDate(mineId: Long, beforeDate: String): String?

    @Query("DELETE FROM attendance_logs WHERE mineId = :mineId AND dateJalali = :date AND personnelId = :personnelId")
    suspend fun deleteAttendanceForPersonDate(mineId: Long, date: String, personnelId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttendance(log: AttendanceLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttendanceBatch(logs: List<AttendanceLogEntity>)

    @Delete
    suspend fun deleteAttendance(log: AttendanceLogEntity)

    // --- Coordinates ---
    @Query("SELECT * FROM coordinate_points ORDER BY id DESC")
    fun observeAllCoordinates(): Flow<List<CoordinatePointEntity>>

    @Query("SELECT * FROM coordinate_points ORDER BY id DESC")
    suspend fun getAllCoordinates(): List<CoordinatePointEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCoordinate(point: CoordinatePointEntity): Long

    @Delete
    suspend fun deleteCoordinate(point: CoordinatePointEntity)

    // --- Daily Reports ---
    @Query("SELECT * FROM daily_reports ORDER BY dateJalali DESC")
    fun observeAllDailyReports(): Flow<List<DailyReportEntity>>

    @Query("SELECT * FROM daily_reports ORDER BY dateJalali DESC")
    suspend fun getAllDailyReports(): List<DailyReportEntity>

    @Query("SELECT * FROM daily_reports WHERE mineId = :mineId AND dateJalali = :date LIMIT 1")
    suspend fun getDailyReport(mineId: Long, date: String): DailyReportEntity?

    @Query("SELECT * FROM daily_reports WHERE mineId = :mineId AND dateJalali < :beforeDate ORDER BY dateJalali DESC LIMIT 1")
    suspend fun getPreviousDailyReport(mineId: Long, beforeDate: String): DailyReportEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDailyReport(report: DailyReportEntity): Long

    @Delete
    suspend fun deleteDailyReport(report: DailyReportEntity)

    // --- Clear all (for reset / restore) ---
    @Query("DELETE FROM geology_logs") suspend fun clearGeologyLogs()
    @Query("DELETE FROM boreholes") suspend fun clearBoreholes()
    @Query("DELETE FROM machine_logs") suspend fun clearMachineLogs()
    @Query("DELETE FROM blasting_logs") suspend fun clearBlastingLogs()
    @Query("DELETE FROM fuel_logs") suspend fun clearFuelLogs()
    @Query("DELETE FROM attendance_logs") suspend fun clearAttendance()
    @Query("DELETE FROM personnel") suspend fun clearPersonnel()
    @Query("DELETE FROM equipment") suspend fun clearEquipment()
    @Query("DELETE FROM contractors") suspend fun clearContractors()
    @Query("DELETE FROM coordinate_points") suspend fun clearCoordinates()
    @Query("DELETE FROM daily_reports") suspend fun clearDailyReports()
    @Query("DELETE FROM mines") suspend fun clearMines()
    @Query("DELETE FROM app_users") suspend fun clearUsers()
}
