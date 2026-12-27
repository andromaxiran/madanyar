package com.example.data.repository

import com.example.data.local.MadanDao
import com.example.data.local.SettingsDataStore
import com.example.data.model.*
import com.example.util.PersianCalendar
import com.example.util.SecurityUtils
import com.example.util.UtmConverter

object SampleDataGenerator {
    /**
     * Populates a realistic Iranian open-pit copper/iron mining dataset ONLY when the user
     * explicitly chooses "افزودن داده آزمایشی".
     */
    suspend fun populate(dao: MadanDao, settings: SettingsDataStore): Long {
        val today = PersianCalendar.today()
        val d0 = today.toKey()
        val d1 = PersianCalendar.addDays(today, -1).toKey()
        val d2 = PersianCalendar.addDays(today, -2).toKey()
        val d3 = PersianCalendar.addDays(today, -3).toKey()

        val mine1 = dao.insertMine(
            MineEntity(
                name = "معدن مس و طلای چاه‌زرد",
                location = "استان کرمان، کیلومتر ۴۵ جاده شهر بابک",
                projectCode = "CZ-1405-01",
                defaultUtmZone = 40,
                description = "پروژه استخراج روباز، حفاری اکتشافی مغزه‌گیری و ترانشه‌برداری"
            )
        )
        dao.insertMine(
            MineEntity(
                name = "معدن سنگ‌آهن تنگه‌شرقی",
                location = "استان یزد، منطقه بافق",
                projectCode = "TS-1405-02",
                defaultUtmZone = 40,
                description = "عملیات باطله‌برداری و راهسازی دسترسی به پله‌های شمالی"
            )
        )

        if (dao.getAllUsers().isEmpty()) {
            dao.insertUser(
                AppUserEntity(
                    fullName = "مهندس علی رضایی",
                    role = UserRole.MANAGER.name,
                    canAccessBlasting = true,
                    pinHash = SecurityUtils.hashPin("1234")
                )
            )
            dao.insertUser(
                AppUserEntity(
                    fullName = "حسین کریمی",
                    role = UserRole.SUPERVISOR.name,
                    canAccessBlasting = true,
                    pinHash = SecurityUtils.hashPin("2222")
                )
            )
            dao.insertUser(
                AppUserEntity(
                    fullName = "سعید محمدی",
                    role = UserRole.VIEWER.name,
                    canAccessBlasting = false,
                    pinHash = SecurityUtils.hashPin("0000")
                )
            )
        }

        val c1 = dao.insertContractor(
            ContractorEntity(
                companyName = "پارس حفاری زاگرس",
                managerName = "مهندس کاظمی",
                phone = "09123456781",
                activityType = "حفاری اکتشافی و مغزه‌گیری",
                personnelCount = 18,
                equipmentSummary = "۲ دستگاه حفاری CS14، ۱ کمپرسور",
                contractInfo = "قرارداد شماره ۱۴۰۵/۱۱۲ - متری",
                notes = "پیمانکار فعال در زون شمالی"
            )
        )
        val c2 = dao.insertContractor(
            ContractorEntity(
                companyName = "راه‌سازی و خاکبرداری کویر",
                managerName = "مهدی صادقی",
                phone = "09131112233",
                activityType = "ترانشه‌زنی، راهسازی و حمل",
                personnelCount = 24,
                equipmentSummary = "بیل مکانیکی، بیل ترانشه، لودر، گریدر، ۳ دامپتراک",
                contractInfo = "قرارداد شماره ۱۴۰۵/۰۸۹ - حجمی و ساعتی",
                notes = "مسئول جاده دسترسی پله ۳ و ۴"
            )
        )
        val c3 = dao.insertContractor(
            ContractorEntity(
                companyName = "سنگ‌شکافان دقیق البرز",
                managerName = "مهندس توکلی",
                phone = "09128889900",
                activityType = "سنگ‌شکافی و آتشباری کنترل‌شده",
                personnelCount = 12,
                equipmentSummary = "دریل واگن، کمپرسور اسکرو، تیم انفجار",
                contractInfo = "قرارداد شماره ۱۴۰۵/۱۴۰ - بلوک‌بندی",
                notes = "دارای مجوز معتبر آتشباری معدن"
            )
        )

        val eqList = listOf(
            EquipmentEntity(mineId = mine1, name = "بیل مکانیکی کوماتسو PC400", type = EquipmentType.EXCAVATOR.name, machineCode = "EX-01", contractorId = c2, contractorName = "راه‌سازی و خاکبرداری کویر", defaultOperator = "رضا مرادی"),
            EquipmentEntity(mineId = mine1, name = "بیل ترانشه زنی CAT 330", type = EquipmentType.TRENCHER.name, machineCode = "TR-01", contractorId = c2, contractorName = "راه‌سازی و خاکبرداری کویر", defaultOperator = "مرتضی احمدی"),
            EquipmentEntity(mineId = mine1, name = "لودر کوماتسو WA470", type = EquipmentType.LOADER.name, machineCode = "LD-02", contractorId = c2, contractorName = "راه‌سازی و خاکبرداری کویر", defaultOperator = "حسن عباسی"),
            EquipmentEntity(mineId = mine1, name = "بلدوزر کوماتسو D155", type = EquipmentType.BULLDOZER.name, machineCode = "BD-01", contractorId = c2, contractorName = "راه‌سازی و خاکبرداری کویر", defaultOperator = "جواد رحیمی"),
            EquipmentEntity(mineId = mine1, name = "گریدر کوماتسو GD705", type = EquipmentType.GRADER.name, machineCode = "GR-01", contractorId = c2, contractorName = "راه‌سازی و خاکبرداری کویر", defaultOperator = "کریم ناصری"),
            EquipmentEntity(mineId = mine1, name = "دامپتراک ولوو FMX", type = EquipmentType.TRUCK.name, machineCode = "DT-05", contractorId = c2, contractorName = "راه‌سازی و خاکبرداری کویر", defaultOperator = "مجید یوسفی"),
            EquipmentEntity(mineId = mine1, name = "دستگاه حفاری اطلس CS14", type = EquipmentType.DRILL_RIG.name, machineCode = "DR-01", contractorId = c1, contractorName = "پارس حفاری زاگرس", defaultOperator = "محسن جعفری"),
            EquipmentEntity(mineId = mine1, name = "کمپرسور اینگرسولرند", type = EquipmentType.COMPRESSOR.name, machineCode = "CM-03", contractorId = c3, contractorName = "سنگ‌شکافان دقیق البرز", defaultOperator = "بهرام فرهادی")
        )
        val eqIds = eqList.map { dao.insertEquipment(it) }

        val logs = listOf(
            MachineLogEntity(mineId = mine1, equipmentId = eqIds[0], equipmentName = eqList[0].name, equipmentType = eqList[0].type, machineCode = "EX-01", contractorId = c2, contractorName = eqList[0].contractorName, operatorName = "رضا مرادی", dateJalali = d0, shift = ShiftType.MORNING.name, startTime = "07:00", endTime = "16:30", workingHours = 8.5, downtimeHours = 1.0, downtimeReason = "تعویض شلنگ هیدرولیک", outputMeters = 0.0, outputCubicMeters = 620.0, fuelConsumedLiters = 245.0, notes = "بارگیری باطله پله ۳ شمالی"),
            MachineLogEntity(mineId = mine1, equipmentId = eqIds[1], equipmentName = eqList[1].name, equipmentType = eqList[1].type, machineCode = "TR-01", contractorId = c2, contractorName = eqList[1].contractorName, operatorName = "مرتضی احمدی", dateJalali = d0, shift = ShiftType.MORNING.name, startTime = "07:00", endTime = "16:00", workingHours = 8.0, downtimeHours = 0.5, downtimeReason = "بازدید ناخن باکت", outputMeters = 48.0, outputCubicMeters = 195.0, fuelConsumedLiters = 178.0, notes = "حفر ترانشه اکتشافی T-14"),
            MachineLogEntity(mineId = mine1, equipmentId = eqIds[2], equipmentName = eqList[2].name, equipmentType = eqList[2].type, machineCode = "LD-02", contractorId = c2, contractorName = eqList[2].contractorName, operatorName = "حسن عباسی", dateJalali = d0, shift = ShiftType.AFTERNOON.name, startTime = "14:00", endTime = "21:30", workingHours = 7.0, downtimeHours = 0.5, downtimeReason = "سوخت‌گیری", outputMeters = 0.0, outputCubicMeters = 480.0, fuelConsumedLiters = 165.0, notes = "دپو و بارگیری کلوخه معدنی"),
            MachineLogEntity(mineId = mine1, equipmentId = eqIds[4], equipmentName = eqList[4].name, equipmentType = eqList[4].type, machineCode = "GR-01", contractorId = c2, contractorName = eqList[4].contractorName, operatorName = "کریم ناصری", dateJalali = d0, shift = ShiftType.MORNING.name, startTime = "07:30", endTime = "15:00", workingHours = 7.0, downtimeHours = 0.0, downtimeReason = "", outputMeters = 850.0, outputCubicMeters = 140.0, fuelConsumedLiters = 112.0, notes = "تسطیح و نگهداری جاده اصلی دسترسی"),
            MachineLogEntity(mineId = mine1, equipmentId = eqIds[6], equipmentName = eqList[6].name, equipmentType = eqList[6].type, machineCode = "DR-01", contractorId = c1, contractorName = eqList[6].contractorName, operatorName = "محسن جعفری", dateJalali = d0, shift = ShiftType.MORNING.name, startTime = "07:00", endTime = "17:00", workingHours = 9.0, downtimeHours = 1.0, downtimeReason = "جابجایی دکل به سکو", outputMeters = 32.5, outputCubicMeters = 0.0, fuelConsumedLiters = 138.0, notes = "حفاری گمانه BH-07"),
            // Previous days for trend charts & copy-yesterday testing
            MachineLogEntity(mineId = mine1, equipmentId = eqIds[0], equipmentName = eqList[0].name, equipmentType = eqList[0].type, machineCode = "EX-01", contractorId = c2, contractorName = eqList[0].contractorName, operatorName = "رضا مرادی", dateJalali = d1, shift = ShiftType.MORNING.name, startTime = "07:00", endTime = "16:00", workingHours = 8.0, downtimeHours = 1.0, downtimeReason = "سرویس دوره‌ای", outputMeters = 0.0, outputCubicMeters = 580.0, fuelConsumedLiters = 230.0, notes = "پله ۳"),
            MachineLogEntity(mineId = mine1, equipmentId = eqIds[1], equipmentName = eqList[1].name, equipmentType = eqList[1].type, machineCode = "TR-01", contractorId = c2, contractorName = eqList[1].contractorName, operatorName = "مرتضی احمدی", dateJalali = d1, shift = ShiftType.MORNING.name, startTime = "07:00", endTime = "15:30", workingHours = 7.5, downtimeHours = 0.5, downtimeReason = "", outputMeters = 42.0, outputCubicMeters = 170.0, fuelConsumedLiters = 162.0, notes = "ترانشه T-13"),
            MachineLogEntity(mineId = mine1, equipmentId = eqIds[6], equipmentName = eqList[6].name, equipmentType = eqList[6].type, machineCode = "DR-01", contractorId = c1, contractorName = eqList[6].contractorName, operatorName = "محسن جعفری", dateJalali = d2, shift = ShiftType.NIGHT.name, startTime = "20:00", endTime = "04:00", workingHours = 7.5, downtimeHours = 0.5, downtimeReason = "تعویض بیت", outputMeters = 28.0, outputCubicMeters = 0.0, fuelConsumedLiters = 122.0, notes = "شیفت شب گمانه BH-06"),
            MachineLogEntity(mineId = mine1, equipmentId = eqIds[3], equipmentName = eqList[3].name, equipmentType = eqList[3].type, machineCode = "BD-01", contractorId = c2, contractorName = eqList[3].contractorName, operatorName = "جواد رحیمی", dateJalali = d3, shift = ShiftType.MORNING.name, startTime = "07:00", endTime = "16:00", workingHours = 8.5, downtimeHours = 0.5, downtimeReason = "", outputMeters = 320.0, outputCubicMeters = 410.0, fuelConsumedLiters = 215.0, notes = "پاکسازی سکوی حفاری")
        )
        dao.insertMachineLogs(logs)

        // Boreholes with accurate UTM -> LatLng conversion (Zone 40N near Shahr-e Babak / Kerman)
        val bhData = listOf(
            Triple("BH-07", 342500.0, 3334800.0),
            Triple("BH-06", 342680.0, 3334950.0),
            Triple("BH-05", 342320.0, 3335120.0)
        )
        val bh1Ll = UtmConverter.utmToLatLng(40, bhData[0].second, bhData[0].third)
        val bh1 = dao.insertBorehole(
            BoreholeEntity(
                mineId = mine1, boreholeCode = "BH-07", boreholeType = "مغزه‌گیری (DD)", dateJalali = d0,
                contractorName = "پارس حفاری زاگرس", drillRig = "DR-01 (CS14)", operatorName = "محسن جعفری",
                utmZone = 40, utmEasting = bhData[0].second, utmNorthing = bhData[0].third,
                latitude = bh1Ll?.latitude ?: 0.0, longitude = bh1Ll?.longitude ?: 0.0, elevation = 1845.0,
                finalDepth = 220.0, dailyDrilledMeters = 32.5, cumulativeMeters = 148.5, diameterMm = 75.7,
                rockFormation = "آندزیت آلتره‌شده و رگچه‌های کوارتز-کالکوپیریت", status = BoreholeStatus.IN_PROGRESS.name,
                notes = "کانی‌سازی سولفیدی پراکنده در عمق ۱۲۰ تا ۱۴۸ متر مشاهده شد."
            )
        )
        val bh2Ll = UtmConverter.utmToLatLng(40, bhData[1].second, bhData[1].third)
        val bh2 = dao.insertBorehole(
            BoreholeEntity(
                mineId = mine1, boreholeCode = "BH-06", boreholeType = "مغزه‌گیری (DD)", dateJalali = d1,
                contractorName = "پارس حفاری زاگرس", drillRig = "DR-01 (CS14)", operatorName = "محسن جعفری",
                utmZone = 40, utmEasting = bhData[1].second, utmNorthing = bhData[1].third,
                latitude = bh2Ll?.latitude ?: 0.0, longitude = bh2Ll?.longitude ?: 0.0, elevation = 1862.0,
                finalDepth = 180.0, dailyDrilledMeters = 28.0, cumulativeMeters = 180.0, diameterMm = 75.7,
                rockFormation = "دیوریت پورفیری", status = BoreholeStatus.COMPLETED.name,
                notes = "گمانه با موفقیت تا عمق هدف حفاری و لاگ‌گیری شد."
            )
        )
        val bh3Ll = UtmConverter.utmToLatLng(40, bhData[2].second, bhData[2].third)
        dao.insertBorehole(
            BoreholeEntity(
                mineId = mine1, boreholeCode = "BH-05", boreholeType = "پودری (RC)", dateJalali = d2,
                contractorName = "پارس حفاری زاگرس", drillRig = "DR-02", operatorName = "رضا اکبری",
                utmZone = 40, utmEasting = bhData[2].second, utmNorthing = bhData[2].third,
                latitude = bh3Ll?.latitude ?: 0.0, longitude = bh3Ll?.longitude ?: 0.0, elevation = 1829.0,
                finalDepth = 120.0, dailyDrilledMeters = 40.0, cumulativeMeters = 120.0, diameterMm = 115.0,
                rockFormation = "توف و سنگ‌های آتشفشانی اکسیدی", status = BoreholeStatus.COMPLETED.name
            )
        )

        // Multi-interval geology logs
        dao.insertGeologyLog(GeologyLogEntity(boreholeId = bh1, depthFrom = 0.0, depthTo = 18.5, lithology = "آبرفت و سنگ‌ریزه‌های سطحی اکسیدشده", fractureStatus = "شدیداً خردشده", rqdPercent = 28.0, coreRecoveryPercent = 65.0, description = "زون هوازده سطحی"))
        dao.insertGeologyLog(GeologyLogEntity(boreholeId = bh1, depthFrom = 18.5, depthTo = 82.0, lithology = "آندزیت خاکستری با آلتره پروپیلیتیک", fractureStatus = "متوسط تا زیاد", rqdPercent = 58.0, coreRecoveryPercent = 88.0, description = "درزه‌دار با پرشدگی کلریت و کلسیت"))
        dao.insertGeologyLog(GeologyLogEntity(boreholeId = bh1, depthFrom = 82.0, depthTo = 148.5, lithology = "رگچه کوارتز-پیریت-کالکوپیریت در آندزیت", fractureStatus = "کم تا متوسط", rqdPercent = 76.0, coreRecoveryPercent = 96.0, description = "زون کانی‌سازی اصلی، نمونه‌برداری ۱ متری انجام شد", logFileNote = "LOG-BH07-S3.csv"))
        dao.insertGeologyLog(GeologyLogEntity(boreholeId = bh2, depthFrom = 0.0, depthTo = 90.0, lithology = "گرانودیوریت با آلتره سرسیتیک", fractureStatus = "متوسط", rqdPercent = 64.0, coreRecoveryPercent = 91.0, description = "ساختار یکنواخت"))
        dao.insertGeologyLog(GeologyLogEntity(boreholeId = bh2, depthFrom = 90.0, depthTo = 180.0, lithology = "دیوریت پورفیری تازه", fractureStatus = "کم", rqdPercent = 84.0, coreRecoveryPercent = 98.0, description = "مقاومت فشاری بالا"))

        // Blasting logs (with sensitive execution fields)
        dao.insertBlastingLog(
            BlastingLogEntity(
                mineId = mine1, dateJalali = d0, location = "پله ۳ - جبهه شمالی", contractorName = "سنگ‌شکافان دقیق البرز",
                blockName = "بلوک B-14", holeCount = 42, drilledMeters = 294.0, brokenVolumeM3 = 1850.0, progressPercent = 85.0,
                notes = "خردایش مناسب، بدون پرتاب سنگ فراتر از حریم ایمنی",
                explosiveType = "آنفو + امولایت پرایمر", explosiveAmountKg = 920.0, firingTime = "13:15",
                blastingOfficer = "مهندس توکلی (مجوز شماره ۴۰۲)", safetyPerimeterNote = "تخلیه شعاع ۴۰۰ متر تأیید شد"
            )
        )
        dao.insertBlastingLog(
            BlastingLogEntity(
                mineId = mine1, dateJalali = d2, location = "پله ۴ - زون شرقی", contractorName = "سنگ‌شکافان دقیق البرز",
                blockName = "بلوک B-12", holeCount = 35, drilledMeters = 245.0, brokenVolumeM3 = 1480.0, progressPercent = 100.0,
                notes = "عملیات کامل و پاکسازی انجام شد",
                explosiveType = "آنفو", explosiveAmountKg = 740.0, firingTime = "12:50",
                blastingOfficer = "مهندس توکلی (مجوز شماره ۴۰۲)", safetyPerimeterNote = "تخلیه شعاع ۳۵۰ متر"
            )
        )

        // Fuel logs
        dao.insertFuelLog(FuelLogEntity(mineId = mine1, dateJalali = d0, machineCode = "EX-01", equipmentName = "بیل مکانیکی PC400", contractorName = "راه‌سازی و خاکبرداری کویر", operatorName = "رضا مرادی", fuelType = FuelType.DIESEL.name, deliveredLiters = 300.0, consumedLiters = 245.0, workingHours = 8.5, operationVolumeM3 = 620.0, tankBalanceLiters = 6420.0, deliveredBy = "اکبر شریفی", receivedBy = "رضا مرادی"))
        dao.insertFuelLog(FuelLogEntity(mineId = mine1, dateJalali = d0, machineCode = "TR-01", equipmentName = "بیل ترانشه CAT 330", contractorName = "راه‌سازی و خاکبرداری کویر", operatorName = "مرتضی احمدی", fuelType = FuelType.DIESEL.name, deliveredLiters = 200.0, consumedLiters = 178.0, workingHours = 8.0, operationVolumeM3 = 195.0, tankBalanceLiters = 6220.0, deliveredBy = "اکبر شریفی", receivedBy = "مرتضی احمدی"))
        dao.insertFuelLog(FuelLogEntity(mineId = mine1, dateJalali = d0, machineCode = "DR-01", equipmentName = "دستگاه حفاری CS14", contractorName = "پارس حفاری زاگرس", operatorName = "محسن جعفری", fuelType = FuelType.DIESEL.name, deliveredLiters = 180.0, consumedLiters = 138.0, workingHours = 9.0, operationVolumeM3 = 0.0, tankBalanceLiters = 6040.0, deliveredBy = "اکبر شریفی", receivedBy = "محسن جعفری"))
        dao.insertFuelLog(FuelLogEntity(mineId = mine1, dateJalali = d1, machineCode = "LD-02", equipmentName = "لودر WA470", contractorName = "راه‌سازی و خاکبرداری کویر", operatorName = "حسن عباسی", fuelType = FuelType.DIESEL.name, deliveredLiters = 220.0, consumedLiters = 175.0, workingHours = 7.5, operationVolumeM3 = 490.0, tankBalanceLiters = 6720.0, deliveredBy = "اکبر شریفی", receivedBy = "حسن عباسی"))

        // Personnel & attendance
        val pDefs = listOf(
            Triple("رضا مرادی", "P-101", "اپراتور بیل مکانیکی" to "راه‌سازی و خاکبرداری کویر"),
            Triple("مرتضی احمدی", "P-102", "اپراتور بیل ترانشه" to "راه‌سازی و خاکبرداری کویر"),
            Triple("حسن عباسی", "P-103", "اپراتور لودر" to "راه‌سازی و خاکبرداری کویر"),
            Triple("کریم ناصری", "P-104", "اپراتور گریدر" to "راه‌سازی و خاکبرداری کویر"),
            Triple("جواد رحیمی", "P-105", "اپراتور بلدوزر" to "راه‌سازی و خاکبرداری کویر"),
            Triple("محسن جعفری", "P-201", "سرپرست دستگاه حفاری" to "پارس حفاری زاگرس"),
            Triple("رضا اکبری", "P-202", "کمک حفاری" to "پارس حفاری زاگرس"),
            Triple("فرهاد نوری", "P-203", "تکنسین لاگ زمین‌شناسی" to "پارس حفاری زاگرس"),
            Triple("بهرام فرهادی", "P-301", "تکنسین آتشباری" to "سنگ‌شکافان دقیق البرز"),
            Triple("اکبر شریفی", "P-401", "مسئول سوخت و انبار" to "کارفرما")
        )
        val pIds = pDefs.map { (name, code, posCont) ->
            dao.insertPersonnel(PersonnelEntity(mineId = mine1, fullName = name, personnelCode = code, position = posCont.first, contractorName = posCont.second))
        }
        val statuses = listOf(
            AttendanceStatus.PRESENT, AttendanceStatus.PRESENT, AttendanceStatus.PRESENT,
            AttendanceStatus.LATE, AttendanceStatus.LEAVE, AttendanceStatus.PRESENT,
            AttendanceStatus.PRESENT, AttendanceStatus.MISSION, AttendanceStatus.PRESENT,
            AttendanceStatus.ABSENT
        )
        pDefs.forEachIndexed { idx, (name, code, posCont) ->
            dao.insertAttendance(
                AttendanceLogEntity(
                    mineId = mine1, personnelId = pIds[idx], fullName = name, personnelCode = code,
                    position = posCont.first, contractorName = posCont.second, dateJalali = d0,
                    shift = ShiftType.MORNING.name, checkIn = if (statuses[idx] == AttendanceStatus.LATE) "08:10" else "07:00",
                    checkOut = "16:00", status = statuses[idx].name
                )
            )
            dao.insertAttendance(
                AttendanceLogEntity(
                    mineId = mine1, personnelId = pIds[idx], fullName = name, personnelCode = code,
                    position = posCont.first, contractorName = posCont.second, dateJalali = d1,
                    shift = ShiftType.MORNING.name, checkIn = "07:00", checkOut = "16:00", status = AttendanceStatus.PRESENT.name
                )
            )
        }

        // Coordinate points
        val coordDefs = listOf(
            Triple("سکوی گمانه BH-07", OperationCategory.DRILLING, Pair(342500.0, 3334800.0)),
            Triple("سکوی گمانه BH-06", OperationCategory.DRILLING, Pair(342680.0, 3334950.0)),
            Triple("ترانشه اکتشافی T-14", OperationCategory.TRENCHING, Pair(342180.0, 3334640.0)),
            Triple("بلوک آتشباری B-14", OperationCategory.BLASTING, Pair(342840.0, 3334520.0)),
            Triple("جاده پله ۳ شمالی", OperationCategory.ROAD_BUILDING, Pair(342410.0, 3335080.0))
        )
        coordDefs.forEachIndexed { i, (label, cat, en) ->
            val ll = UtmConverter.utmToLatLng(40, en.first, en.second)
            dao.insertCoordinate(
                CoordinatePointEntity(
                    mineId = mine1, areaName = label, operationType = cat.name, referenceCode = "PT-0${i + 1}",
                    utmZone = 40, utmEasting = en.first, utmNorthing = en.second,
                    latitude = ll?.latitude ?: 0.0, longitude = ll?.longitude ?: 0.0, elevation = 1830.0 + i * 12,
                    notes = "ثبت‌شده با GPS دستی در عملیات روزانه", dateJalali = d0
                )
            )
        }

        // Daily report
        dao.insertDailyReport(
            DailyReportEntity(
                mineId = mine1, dateJalali = d0, reportNumber = "DR-${d0.replace("/", "")}-01",
                weather = WeatherType.SUNNY.name, shift = ShiftType.MORNING.name,
                operationsSummary = "ادامه بارگیری باطله پله ۳، حفر ترانشه T-14 به طول ۴۸ متر، حفاری ۳۲.۵ متر در گمانه BH-07 و اجرای سنگ‌شکافی بلوک B-14.",
                issuesAndDowntime = "توقف ۱ ساعته بیل EX-01 جهت تعویض شلنگ هیدرولیک و توقف ۱ ساعته دکل حفاری برای جابجایی سکو.",
                safetyStatus = SafetyStatus.SAFE.name,
                safetyNotes = "تخلیه کامل حریم آتشباری پیش از انفجار و کنترل تجهیزات حفاظت فردی انجام شد.",
                supervisorNotes = "راندمان عملیات مطابق برنامه بود؛ تأمین لوله مغزه‌گیری ذخیره برای شیفت فردا پیگیری شود.",
                preparedBy = "حسین کریمی - سرپرست معدن",
                isApproved = false
            )
        )

        settings.setActiveMineId(mine1)
        return mine1
    }
}
