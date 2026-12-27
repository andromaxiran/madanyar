package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.*

@Database(
    entities = [
        MineEntity::class,
        AppUserEntity::class,
        ContractorEntity::class,
        EquipmentEntity::class,
        MachineLogEntity::class,
        BoreholeEntity::class,
        GeologyLogEntity::class,
        BlastingLogEntity::class,
        FuelLogEntity::class,
        PersonnelEntity::class,
        AttendanceLogEntity::class,
        CoordinatePointEntity::class,
        DailyReportEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class MadanDatabase : RoomDatabase() {
    abstract fun madanDao(): MadanDao

    companion object {
        @Volatile
        private var INSTANCE: MadanDatabase? = null

        fun getInstance(context: Context): MadanDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MadanDatabase::class.java,
                    "madanyar_operations.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
