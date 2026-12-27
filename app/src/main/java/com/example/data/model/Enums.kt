package com.example.data.model

enum class EquipmentType(val label: String) {
    EXCAVATOR("بیل مکانیکی"),
    TRENCHER("بیل ترانشه"),
    LOADER("لودر"),
    BULLDOZER("بلدوزر"),
    GRADER("گریدر"),
    TRUCK("کامیون و دامپتراک"),
    DRILL_RIG("دستگاه حفاری"),
    COMPRESSOR("کمپرسور"),
    ROAD_MACHINERY("ماشین‌آلات راهسازی"),
    OTHER("سایر تجهیزات معدنی");

    companion object {
        fun fromName(name: String): EquipmentType =
            entries.firstOrNull { it.name == name || it.label == name } ?: OTHER
    }
}

enum class ShiftType(val label: String) {
    MORNING("شیفت صبح"),
    AFTERNOON("شیفت عصر"),
    NIGHT("شیفت شب"),
    FULL_DAY("تمام‌وقت");

    companion object {
        fun fromName(name: String): ShiftType =
            entries.firstOrNull { it.name == name || it.label == name } ?: MORNING
    }
}

enum class WeatherType(val label: String) {
    SUNNY("آفتابی"),
    PARTLY_CLOUDY("نیمه‌ابری"),
    CLOUDY("ابری"),
    WINDY("باد شدید"),
    DUSTY("گردوغبار"),
    RAINY("بارانی"),
    SNOWY("برفی");

    companion object {
        fun fromName(name: String): WeatherType =
            entries.firstOrNull { it.name == name || it.label == name } ?: SUNNY
    }
}

enum class BoreholeStatus(val label: String) {
    IN_PROGRESS("در حال حفاری"),
    COMPLETED("تکمیل‌شده"),
    PAUSED("متوقف"),
    PLANNED("برنامه‌ریزی‌شده");

    companion object {
        fun fromName(name: String): BoreholeStatus =
            entries.firstOrNull { it.name == name || it.label == name } ?: IN_PROGRESS
    }
}

enum class AttendanceStatus(val label: String) {
    PRESENT("حاضر"),
    ABSENT("غایب"),
    LEAVE("مرخصی"),
    MISSION("مأموریت"),
    LATE("تأخیر"),
    HALF_DAY("نیمه‌وقت");

    companion object {
        fun fromName(name: String): AttendanceStatus =
            entries.firstOrNull { it.name == name || it.label == name } ?: PRESENT
    }
}

enum class UserRole(val label: String, val canViewBlastingByDefault: Boolean) {
    MANAGER("مدیر معدن", true),
    SUPERVISOR("سرپرست معدن", true),
    BLASTING_AUTHORIZED("کارشناس آتشباری مجاز", true),
    VIEWER("ناظر / مهمان", false);

    companion object {
        fun fromName(name: String): UserRole =
            entries.firstOrNull { it.name == name || it.label == name } ?: SUPERVISOR
    }
}

enum class FuelType(val label: String) {
    DIESEL("گازوئیل"),
    GASOLINE("بنزین"),
    HYDRAULIC_OIL("روغن هیدرولیک"),
    ENGINE_OIL("روغن موتور");

    companion object {
        fun fromName(name: String): FuelType =
            entries.firstOrNull { it.name == name || it.label == name } ?: DIESEL
    }
}

enum class OperationCategory(val label: String) {
    DRILLING("حفاری و گمانه"),
    TRENCHING("ترانشه‌زنی"),
    ROAD_BUILDING("راهسازی"),
    BLASTING("سنگ‌شکافی و آتشباری"),
    EXCAVATION("خاکبرداری و بارگیری"),
    SURVEY("نقشه‌برداری");

    companion object {
        fun fromName(name: String): OperationCategory =
            entries.firstOrNull { it.name == name || it.label == name } ?: SURVEY
    }
}

enum class SafetyStatus(val label: String) {
    SAFE("ایمن و بدون حادثه"),
    NEAR_MISS("شبه حادثه گزارش‌شده"),
    MINOR_INCIDENT("حادثه جزئی"),
    ALERT("هشدار ایمنی فعال");

    companion object {
        fun fromName(name: String): SafetyStatus =
            entries.firstOrNull { it.name == name || it.label == name } ?: SAFE
    }
}
