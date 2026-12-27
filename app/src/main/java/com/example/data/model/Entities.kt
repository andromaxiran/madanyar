package com.example.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "mines")
data class MineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val location: String,
    val projectCode: String = "",
    val defaultUtmZone: Int = 40,
    val description: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "app_users")
data class AppUserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fullName: String,
    val role: String = UserRole.SUPERVISOR.name,
    val canAccessBlasting: Boolean = false,
    val pinHash: String = "",
    val isActive: Boolean = true
)

@Entity(tableName = "contractors")
data class ContractorEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val companyName: String,
    val managerName: String = "",
    val phone: String = "",
    val activityType: String = "",
    val personnelCount: Int = 0,
    val equipmentSummary: String = "",
    val contractInfo: String = "",
    val notes: String = ""
)

@Entity(tableName = "equipment")
data class EquipmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mineId: Long = 0,
    val name: String,
    val type: String = EquipmentType.EXCAVATOR.name,
    val machineCode: String,
    val contractorId: Long = 0,
    val contractorName: String = "",
    val defaultOperator: String = "",
    val notes: String = ""
)

@Entity(
    tableName = "machine_logs",
    indices = [Index("mineId"), Index("dateJalali")]
)
data class MachineLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mineId: Long,
    val equipmentId: Long = 0,
    val equipmentName: String,
    val equipmentType: String = EquipmentType.EXCAVATOR.name,
    val machineCode: String,
    val contractorId: Long = 0,
    val contractorName: String = "",
    val operatorName: String = "",
    val dateJalali: String, // YYYY/MM/DD
    val shift: String = ShiftType.MORNING.name,
    val startTime: String = "07:00",
    val endTime: String = "15:00",
    val workingHours: Double = 0.0,
    val downtimeHours: Double = 0.0,
    val downtimeReason: String = "",
    val outputMeters: Double = 0.0,      // متر طول (ترانشه/راهسازی/حفاری)
    val outputCubicMeters: Double = 0.0, // مترمکعب (ترانشه/راهسازی/خاکبرداری)
    val fuelConsumedLiters: Double = 0.0,
    val notes: String = "",
    val photoPaths: String = "" // |-separated internal paths
)

@Entity(
    tableName = "boreholes",
    indices = [Index("mineId"), Index("dateJalali"), Index("boreholeCode")]
)
data class BoreholeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mineId: Long,
    val boreholeCode: String,
    val boreholeType: String = "مغزه‌گیری (DD)",
    val dateJalali: String,
    val contractorName: String = "",
    val drillRig: String = "",
    val operatorName: String = "",
    val utmZone: Int = 40,
    val utmEasting: Double = 0.0,
    val utmNorthing: Double = 0.0,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val elevation: Double = 0.0,
    val finalDepth: Double = 0.0,
    val dailyDrilledMeters: Double = 0.0,
    val cumulativeMeters: Double = 0.0,
    val diameterMm: Double = 0.0,
    val rockFormation: String = "",
    val status: String = BoreholeStatus.IN_PROGRESS.name,
    val notes: String = ""
)

@Entity(
    tableName = "geology_logs",
    foreignKeys = [
        ForeignKey(
            entity = BoreholeEntity::class,
            parentColumns = ["id"],
            childColumns = ["boreholeId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("boreholeId")]
)
data class GeologyLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val boreholeId: Long,
    val depthFrom: Double = 0.0,
    val depthTo: Double = 0.0,
    val lithology: String = "",
    val fractureStatus: String = "",
    val rqdPercent: Double = 0.0,
    val coreRecoveryPercent: Double = 0.0,
    val description: String = "",
    val corePhotoPaths: String = "",
    val logFileNote: String = ""
)

@Entity(
    tableName = "blasting_logs",
    indices = [Index("mineId"), Index("dateJalali")]
)
data class BlastingLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mineId: Long,
    val dateJalali: String,
    val location: String = "",
    val contractorName: String = "",
    val blockName: String = "",
    val holeCount: Int = 0,
    val drilledMeters: Double = 0.0,
    val brokenVolumeM3: Double = 0.0,
    val progressPercent: Double = 0.0,
    val notes: String = "",
    val photoPaths: String = "",
    // Sensitive blasting execution fields (gated by authorized user role)
    val explosiveType: String = "",
    val explosiveAmountKg: Double = 0.0,
    val firingTime: String = "",
    val blastingOfficer: String = "",
    val safetyPerimeterNote: String = ""
)

@Entity(
    tableName = "fuel_logs",
    indices = [Index("mineId"), Index("dateJalali")]
)
data class FuelLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mineId: Long,
    val dateJalali: String,
    val machineCode: String = "",
    val equipmentName: String = "",
    val contractorName: String = "",
    val operatorName: String = "",
    val fuelType: String = FuelType.DIESEL.name,
    val deliveredLiters: Double = 0.0,
    val consumedLiters: Double = 0.0,
    val workingHours: Double = 0.0,
    val odometerKm: Double = 0.0,
    val operationVolumeM3: Double = 0.0,
    val tankBalanceLiters: Double = 0.0,
    val deliveredBy: String = "",
    val receivedBy: String = "",
    val notes: String = ""
)

@Entity(tableName = "personnel")
data class PersonnelEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mineId: Long = 0,
    val fullName: String,
    val personnelCode: String,
    val position: String = "",
    val contractorName: String = "",
    val phone: String = "",
    val isActive: Boolean = true
)

@Entity(
    tableName = "attendance_logs",
    indices = [Index("mineId"), Index("dateJalali"), Index("personnelId")]
)
data class AttendanceLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mineId: Long,
    val personnelId: Long,
    val fullName: String,
    val personnelCode: String,
    val position: String = "",
    val contractorName: String = "",
    val dateJalali: String,
    val shift: String = ShiftType.MORNING.name,
    val checkIn: String = "07:00",
    val checkOut: String = "15:00",
    val status: String = AttendanceStatus.PRESENT.name,
    val notes: String = ""
)

@Entity(
    tableName = "coordinate_points",
    indices = [Index("mineId")]
)
data class CoordinatePointEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mineId: Long,
    val areaName: String,
    val operationType: String = OperationCategory.SURVEY.name,
    val referenceCode: String = "",
    val utmZone: Int = 40,
    val utmEasting: Double = 0.0,
    val utmNorthing: Double = 0.0,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val elevation: Double = 0.0,
    val notes: String = "",
    val dateJalali: String = ""
)

@Entity(
    tableName = "daily_reports",
    indices = [Index(value = ["mineId", "dateJalali"], unique = true)]
)
data class DailyReportEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mineId: Long,
    val dateJalali: String,
    val reportNumber: String = "",
    val weather: String = WeatherType.SUNNY.name,
    val shift: String = ShiftType.MORNING.name,
    val operationsSummary: String = "",
    val issuesAndDowntime: String = "",
    val safetyStatus: String = SafetyStatus.SAFE.name,
    val safetyNotes: String = "",
    val supervisorNotes: String = "",
    val preparedBy: String = "",
    val photoPaths: String = "",
    val signaturePath: String = "",
    val isApproved: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)
