package com.example.export

import android.content.Context
import com.example.data.model.*
import com.example.data.repository.DatabaseSnapshot
import com.example.util.FileHelper
import com.example.util.PersianCalendar
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

object BackupExporter {

    fun exportJsonBackup(context: Context, snapshot: DatabaseSnapshot): File {
        val root = JSONObject()
        root.put("app", "MadanYar")
        root.put("version", 1)
        root.put("exportedAt", System.currentTimeMillis())

        root.put("mines", JSONArray().apply {
            snapshot.mines.forEach {
                put(JSONObject().apply {
                    put("id", it.id); put("name", it.name); put("location", it.location)
                    put("projectCode", it.projectCode); put("defaultUtmZone", it.defaultUtmZone)
                    put("description", it.description); put("createdAt", it.createdAt)
                })
            }
        })
        root.put("users", JSONArray().apply {
            snapshot.users.forEach {
                put(JSONObject().apply {
                    put("id", it.id); put("fullName", it.fullName); put("role", it.role)
                    put("canAccessBlasting", it.canAccessBlasting); put("pinHash", it.pinHash)
                    put("isActive", it.isActive)
                })
            }
        })
        root.put("contractors", JSONArray().apply {
            snapshot.contractors.forEach {
                put(JSONObject().apply {
                    put("id", it.id); put("companyName", it.companyName); put("managerName", it.managerName)
                    put("phone", it.phone); put("activityType", it.activityType)
                    put("personnelCount", it.personnelCount); put("equipmentSummary", it.equipmentSummary)
                    put("contractInfo", it.contractInfo); put("notes", it.notes)
                })
            }
        })
        root.put("equipment", JSONArray().apply {
            snapshot.equipment.forEach {
                put(JSONObject().apply {
                    put("id", it.id); put("mineId", it.mineId); put("name", it.name); put("type", it.type)
                    put("machineCode", it.machineCode); put("contractorId", it.contractorId)
                    put("contractorName", it.contractorName); put("defaultOperator", it.defaultOperator)
                    put("notes", it.notes)
                })
            }
        })
        root.put("machineLogs", JSONArray().apply {
            snapshot.machineLogs.forEach {
                put(JSONObject().apply {
                    put("id", it.id); put("mineId", it.mineId); put("equipmentId", it.equipmentId)
                    put("equipmentName", it.equipmentName); put("equipmentType", it.equipmentType)
                    put("machineCode", it.machineCode); put("contractorId", it.contractorId)
                    put("contractorName", it.contractorName); put("operatorName", it.operatorName)
                    put("dateJalali", it.dateJalali); put("shift", it.shift)
                    put("startTime", it.startTime); put("endTime", it.endTime)
                    put("workingHours", it.workingHours); put("downtimeHours", it.downtimeHours)
                    put("downtimeReason", it.downtimeReason); put("outputMeters", it.outputMeters)
                    put("outputCubicMeters", it.outputCubicMeters)
                    put("fuelConsumedLiters", it.fuelConsumedLiters); put("notes", it.notes)
                    put("photoPaths", it.photoPaths)
                })
            }
        })
        root.put("boreholes", JSONArray().apply {
            snapshot.boreholes.forEach {
                put(JSONObject().apply {
                    put("id", it.id); put("mineId", it.mineId); put("boreholeCode", it.boreholeCode)
                    put("boreholeType", it.boreholeType); put("dateJalali", it.dateJalali)
                    put("contractorName", it.contractorName); put("drillRig", it.drillRig)
                    put("operatorName", it.operatorName); put("utmZone", it.utmZone)
                    put("utmEasting", it.utmEasting); put("utmNorthing", it.utmNorthing)
                    put("latitude", it.latitude); put("longitude", it.longitude)
                    put("elevation", it.elevation); put("finalDepth", it.finalDepth)
                    put("dailyDrilledMeters", it.dailyDrilledMeters); put("cumulativeMeters", it.cumulativeMeters)
                    put("diameterMm", it.diameterMm); put("rockFormation", it.rockFormation)
                    put("status", it.status); put("notes", it.notes)
                })
            }
        })
        root.put("geologyLogs", JSONArray().apply {
            snapshot.geologyLogs.forEach {
                put(JSONObject().apply {
                    put("id", it.id); put("boreholeId", it.boreholeId); put("depthFrom", it.depthFrom)
                    put("depthTo", it.depthTo); put("lithology", it.lithology)
                    put("fractureStatus", it.fractureStatus); put("rqdPercent", it.rqdPercent)
                    put("coreRecoveryPercent", it.coreRecoveryPercent); put("description", it.description)
                    put("corePhotoPaths", it.corePhotoPaths); put("logFileNote", it.logFileNote)
                })
            }
        })
        root.put("blastingLogs", JSONArray().apply {
            snapshot.blastingLogs.forEach {
                put(JSONObject().apply {
                    put("id", it.id); put("mineId", it.mineId); put("dateJalali", it.dateJalali)
                    put("location", it.location); put("contractorName", it.contractorName)
                    put("blockName", it.blockName); put("holeCount", it.holeCount)
                    put("drilledMeters", it.drilledMeters); put("brokenVolumeM3", it.brokenVolumeM3)
                    put("progressPercent", it.progressPercent); put("notes", it.notes)
                    put("photoPaths", it.photoPaths); put("explosiveType", it.explosiveType)
                    put("explosiveAmountKg", it.explosiveAmountKg); put("firingTime", it.firingTime)
                    put("blastingOfficer", it.blastingOfficer); put("safetyPerimeterNote", it.safetyPerimeterNote)
                })
            }
        })
        root.put("fuelLogs", JSONArray().apply {
            snapshot.fuelLogs.forEach {
                put(JSONObject().apply {
                    put("id", it.id); put("mineId", it.mineId); put("dateJalali", it.dateJalali)
                    put("machineCode", it.machineCode); put("equipmentName", it.equipmentName)
                    put("contractorName", it.contractorName); put("operatorName", it.operatorName)
                    put("fuelType", it.fuelType); put("deliveredLiters", it.deliveredLiters)
                    put("consumedLiters", it.consumedLiters); put("workingHours", it.workingHours)
                    put("odometerKm", it.odometerKm); put("operationVolumeM3", it.operationVolumeM3)
                    put("tankBalanceLiters", it.tankBalanceLiters); put("deliveredBy", it.deliveredBy)
                    put("receivedBy", it.receivedBy); put("notes", it.notes)
                })
            }
        })
        root.put("personnel", JSONArray().apply {
            snapshot.personnel.forEach {
                put(JSONObject().apply {
                    put("id", it.id); put("mineId", it.mineId); put("fullName", it.fullName)
                    put("personnelCode", it.personnelCode); put("position", it.position)
                    put("contractorName", it.contractorName); put("phone", it.phone)
                    put("isActive", it.isActive)
                })
            }
        })
        root.put("attendanceLogs", JSONArray().apply {
            snapshot.attendanceLogs.forEach {
                put(JSONObject().apply {
                    put("id", it.id); put("mineId", it.mineId); put("personnelId", it.personnelId)
                    put("fullName", it.fullName); put("personnelCode", it.personnelCode)
                    put("position", it.position); put("contractorName", it.contractorName)
                    put("dateJalali", it.dateJalali); put("shift", it.shift)
                    put("checkIn", it.checkIn); put("checkOut", it.checkOut)
                    put("status", it.status); put("notes", it.notes)
                })
            }
        })
        root.put("coordinatePoints", JSONArray().apply {
            snapshot.coordinatePoints.forEach {
                put(JSONObject().apply {
                    put("id", it.id); put("mineId", it.mineId); put("areaName", it.areaName)
                    put("operationType", it.operationType); put("referenceCode", it.referenceCode)
                    put("utmZone", it.utmZone); put("utmEasting", it.utmEasting)
                    put("utmNorthing", it.utmNorthing); put("latitude", it.latitude)
                    put("longitude", it.longitude); put("elevation", it.elevation)
                    put("notes", it.notes); put("dateJalali", it.dateJalali)
                })
            }
        })
        root.put("dailyReports", JSONArray().apply {
            snapshot.dailyReports.forEach {
                put(JSONObject().apply {
                    put("id", it.id); put("mineId", it.mineId); put("dateJalali", it.dateJalali)
                    put("reportNumber", it.reportNumber); put("weather", it.weather)
                    put("shift", it.shift); put("operationsSummary", it.operationsSummary)
                    put("issuesAndDowntime", it.issuesAndDowntime); put("safetyStatus", it.safetyStatus)
                    put("safetyNotes", it.safetyNotes); put("supervisorNotes", it.supervisorNotes)
                    put("preparedBy", it.preparedBy); put("photoPaths", it.photoPaths)
                    put("signaturePath", it.signaturePath); put("isApproved", it.isApproved)
                    put("updatedAt", it.updatedAt)
                })
            }
        })

        val stamp = PersianCalendar.today().toKey().replace("/", "-")
        val file = File(FileHelper.backupsDir(context), "MadanYar_Backup_$stamp.json")
        file.writeText(root.toString(2), Charsets.UTF_8)
        return file
    }

    fun parseJsonBackup(jsonText: String): DatabaseSnapshot {
        val root = JSONObject(jsonText)
        fun <T> JSONArray?.mapObj(transform: (JSONObject) -> T): List<T> {
            if (this == null) return emptyList()
            val list = ArrayList<T>(length())
            for (i in 0 until length()) list.add(transform(getJSONObject(i)))
            return list
        }
        return DatabaseSnapshot(
            mines = root.optJSONArray("mines").mapObj {
                MineEntity(
                    id = it.optLong("id"), name = it.optString("name"), location = it.optString("location"),
                    projectCode = it.optString("projectCode"), defaultUtmZone = it.optInt("defaultUtmZone", 40),
                    description = it.optString("description"), createdAt = it.optLong("createdAt")
                )
            },
            users = root.optJSONArray("users").mapObj {
                AppUserEntity(
                    id = it.optLong("id"), fullName = it.optString("fullName"), role = it.optString("role"),
                    canAccessBlasting = it.optBoolean("canAccessBlasting"), pinHash = it.optString("pinHash"),
                    isActive = it.optBoolean("isActive", true)
                )
            },
            contractors = root.optJSONArray("contractors").mapObj {
                ContractorEntity(
                    id = it.optLong("id"), companyName = it.optString("companyName"),
                    managerName = it.optString("managerName"), phone = it.optString("phone"),
                    activityType = it.optString("activityType"), personnelCount = it.optInt("personnelCount"),
                    equipmentSummary = it.optString("equipmentSummary"), contractInfo = it.optString("contractInfo"),
                    notes = it.optString("notes")
                )
            },
            equipment = root.optJSONArray("equipment").mapObj {
                EquipmentEntity(
                    id = it.optLong("id"), mineId = it.optLong("mineId"), name = it.optString("name"),
                    type = it.optString("type"), machineCode = it.optString("machineCode"),
                    contractorId = it.optLong("contractorId"), contractorName = it.optString("contractorName"),
                    defaultOperator = it.optString("defaultOperator"), notes = it.optString("notes")
                )
            },
            machineLogs = root.optJSONArray("machineLogs").mapObj {
                MachineLogEntity(
                    id = it.optLong("id"), mineId = it.optLong("mineId"), equipmentId = it.optLong("equipmentId"),
                    equipmentName = it.optString("equipmentName"), equipmentType = it.optString("equipmentType"),
                    machineCode = it.optString("machineCode"), contractorId = it.optLong("contractorId"),
                    contractorName = it.optString("contractorName"), operatorName = it.optString("operatorName"),
                    dateJalali = it.optString("dateJalali"), shift = it.optString("shift"),
                    startTime = it.optString("startTime"), endTime = it.optString("endTime"),
                    workingHours = it.optDouble("workingHours", 0.0), downtimeHours = it.optDouble("downtimeHours", 0.0),
                    downtimeReason = it.optString("downtimeReason"), outputMeters = it.optDouble("outputMeters", 0.0),
                    outputCubicMeters = it.optDouble("outputCubicMeters", 0.0),
                    fuelConsumedLiters = it.optDouble("fuelConsumedLiters", 0.0), notes = it.optString("notes"),
                    photoPaths = it.optString("photoPaths")
                )
            },
            boreholes = root.optJSONArray("boreholes").mapObj {
                BoreholeEntity(
                    id = it.optLong("id"), mineId = it.optLong("mineId"), boreholeCode = it.optString("boreholeCode"),
                    boreholeType = it.optString("boreholeType"), dateJalali = it.optString("dateJalali"),
                    contractorName = it.optString("contractorName"), drillRig = it.optString("drillRig"),
                    operatorName = it.optString("operatorName"), utmZone = it.optInt("utmZone", 40),
                    utmEasting = it.optDouble("utmEasting", 0.0), utmNorthing = it.optDouble("utmNorthing", 0.0),
                    latitude = it.optDouble("latitude", 0.0), longitude = it.optDouble("longitude", 0.0),
                    elevation = it.optDouble("elevation", 0.0), finalDepth = it.optDouble("finalDepth", 0.0),
                    dailyDrilledMeters = it.optDouble("dailyDrilledMeters", 0.0),
                    cumulativeMeters = it.optDouble("cumulativeMeters", 0.0),
                    diameterMm = it.optDouble("diameterMm", 0.0), rockFormation = it.optString("rockFormation"),
                    status = it.optString("status"), notes = it.optString("notes")
                )
            },
            geologyLogs = root.optJSONArray("geologyLogs").mapObj {
                GeologyLogEntity(
                    id = it.optLong("id"), boreholeId = it.optLong("boreholeId"),
                    depthFrom = it.optDouble("depthFrom", 0.0), depthTo = it.optDouble("depthTo", 0.0),
                    lithology = it.optString("lithology"), fractureStatus = it.optString("fractureStatus"),
                    rqdPercent = it.optDouble("rqdPercent", 0.0),
                    coreRecoveryPercent = it.optDouble("coreRecoveryPercent", 0.0),
                    description = it.optString("description"), corePhotoPaths = it.optString("corePhotoPaths"),
                    logFileNote = it.optString("logFileNote")
                )
            },
            blastingLogs = root.optJSONArray("blastingLogs").mapObj {
                BlastingLogEntity(
                    id = it.optLong("id"), mineId = it.optLong("mineId"), dateJalali = it.optString("dateJalali"),
                    location = it.optString("location"), contractorName = it.optString("contractorName"),
                    blockName = it.optString("blockName"), holeCount = it.optInt("holeCount"),
                    drilledMeters = it.optDouble("drilledMeters", 0.0),
                    brokenVolumeM3 = it.optDouble("brokenVolumeM3", 0.0),
                    progressPercent = it.optDouble("progressPercent", 0.0), notes = it.optString("notes"),
                    photoPaths = it.optString("photoPaths"), explosiveType = it.optString("explosiveType"),
                    explosiveAmountKg = it.optDouble("explosiveAmountKg", 0.0),
                    firingTime = it.optString("firingTime"), blastingOfficer = it.optString("blastingOfficer"),
                    safetyPerimeterNote = it.optString("safetyPerimeterNote")
                )
            },
            fuelLogs = root.optJSONArray("fuelLogs").mapObj {
                FuelLogEntity(
                    id = it.optLong("id"), mineId = it.optLong("mineId"), dateJalali = it.optString("dateJalali"),
                    machineCode = it.optString("machineCode"), equipmentName = it.optString("equipmentName"),
                    contractorName = it.optString("contractorName"), operatorName = it.optString("operatorName"),
                    fuelType = it.optString("fuelType"), deliveredLiters = it.optDouble("deliveredLiters", 0.0),
                    consumedLiters = it.optDouble("consumedLiters", 0.0),
                    workingHours = it.optDouble("workingHours", 0.0),
                    odometerKm = it.optDouble("odometerKm", 0.0),
                    operationVolumeM3 = it.optDouble("operationVolumeM3", 0.0),
                    tankBalanceLiters = it.optDouble("tankBalanceLiters", 0.0),
                    deliveredBy = it.optString("deliveredBy"), receivedBy = it.optString("receivedBy"),
                    notes = it.optString("notes")
                )
            },
            personnel = root.optJSONArray("personnel").mapObj {
                PersonnelEntity(
                    id = it.optLong("id"), mineId = it.optLong("mineId"), fullName = it.optString("fullName"),
                    personnelCode = it.optString("personnelCode"), position = it.optString("position"),
                    contractorName = it.optString("contractorName"), phone = it.optString("phone"),
                    isActive = it.optBoolean("isActive", true)
                )
            },
            attendanceLogs = root.optJSONArray("attendanceLogs").mapObj {
                AttendanceLogEntity(
                    id = it.optLong("id"), mineId = it.optLong("mineId"), personnelId = it.optLong("personnelId"),
                    fullName = it.optString("fullName"), personnelCode = it.optString("personnelCode"),
                    position = it.optString("position"), contractorName = it.optString("contractorName"),
                    dateJalali = it.optString("dateJalali"), shift = it.optString("shift"),
                    checkIn = it.optString("checkIn"), checkOut = it.optString("checkOut"),
                    status = it.optString("status"), notes = it.optString("notes")
                )
            },
            coordinatePoints = root.optJSONArray("coordinatePoints").mapObj {
                CoordinatePointEntity(
                    id = it.optLong("id"), mineId = it.optLong("mineId"), areaName = it.optString("areaName"),
                    operationType = it.optString("operationType"), referenceCode = it.optString("referenceCode"),
                    utmZone = it.optInt("utmZone", 40), utmEasting = it.optDouble("utmEasting", 0.0),
                    utmNorthing = it.optDouble("utmNorthing", 0.0), latitude = it.optDouble("latitude", 0.0),
                    longitude = it.optDouble("longitude", 0.0), elevation = it.optDouble("elevation", 0.0),
                    notes = it.optString("notes"), dateJalali = it.optString("dateJalali")
                )
            },
            dailyReports = root.optJSONArray("dailyReports").mapObj {
                DailyReportEntity(
                    id = it.optLong("id"), mineId = it.optLong("mineId"), dateJalali = it.optString("dateJalali"),
                    reportNumber = it.optString("reportNumber"), weather = it.optString("weather"),
                    shift = it.optString("shift"), operationsSummary = it.optString("operationsSummary"),
                    issuesAndDowntime = it.optString("issuesAndDowntime"), safetyStatus = it.optString("safetyStatus"),
                    safetyNotes = it.optString("safetyNotes"), supervisorNotes = it.optString("supervisorNotes"),
                    preparedBy = it.optString("preparedBy"), photoPaths = it.optString("photoPaths"),
                    signaturePath = it.optString("signaturePath"), isApproved = it.optBoolean("isApproved"),
                    updatedAt = it.optLong("updatedAt")
                )
            }
        )
    }

    fun exportCoordinatesCsv(context: Context, points: List<CoordinatePointEntity>, mineName: String): File {
        val sb = StringBuilder()
        sb.append('\uFEFF') // UTF-8 BOM so Excel reads Persian properly
        sb.appendLine("نام محدوده,نوع عملیات,کد مرجع,Zone,Easting,Northing,عرض جغرافیایی,طول جغرافیایی,ارتفاع,تاریخ,توضیحات")
        points.forEach { p ->
            fun esc(v: String) = "\"" + v.replace("\"", "\"\"") + "\""
            sb.appendLine(
                listOf(
                    esc(p.areaName),
                    esc(OperationCategory.fromName(p.operationType).label),
                    esc(p.referenceCode),
                    p.utmZone.toString(),
                    p.utmEasting.toString(),
                    p.utmNorthing.toString(),
                    p.latitude.toString(),
                    p.longitude.toString(),
                    p.elevation.toString(),
                    esc(p.dateJalali),
                    esc(p.notes)
                ).joinToString(",")
            )
        }
        val cleanName = mineName.replace(Regex("[^\\p{L}\\p{N}_-]"), "_").ifBlank { "Mine" }
        val file = File(FileHelper.exportsDir(context), "UTM_Coords_${cleanName}.csv")
        file.writeText(sb.toString(), Charsets.UTF_8)
        return file
    }
}
