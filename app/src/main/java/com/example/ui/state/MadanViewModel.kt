package com.example.ui.state

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppPreferences
import com.example.data.local.MadanDatabase
import com.example.data.local.SettingsDataStore
import com.example.data.model.*
import com.example.data.repository.MadanRepository
import com.example.export.BackupExporter
import com.example.export.PdfReportExporter
import com.example.export.XlsxExporter
import com.example.util.FileHelper
import com.example.util.JalaliDate
import com.example.util.PersianCalendar
import com.example.util.SecurityUtils
import com.example.util.toPersianDigits
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class ExportedReportInfo(
    val file: File,
    val mimeType: String,
    val isPdf: Boolean,
    val savedLocation: String,
    val sizeBytes: Long
)

data class MadanUiState(
    val selectedDate: JalaliDate = PersianCalendar.today(),
    val preferences: AppPreferences = AppPreferences(),
    val mines: List<MineEntity> = emptyList(),
    val users: List<AppUserEntity> = emptyList(),
    val contractors: List<ContractorEntity> = emptyList(),
    val equipment: List<EquipmentEntity> = emptyList(),
    val machineLogs: List<MachineLogEntity> = emptyList(),
    val boreholes: List<BoreholeEntity> = emptyList(),
    val geologyLogs: List<GeologyLogEntity> = emptyList(),
    val blastingLogs: List<BlastingLogEntity> = emptyList(),
    val fuelLogs: List<FuelLogEntity> = emptyList(),
    val personnel: List<PersonnelEntity> = emptyList(),
    val attendanceLogs: List<AttendanceLogEntity> = emptyList(),
    val coordinatePoints: List<CoordinatePointEntity> = emptyList(),
    val dailyReports: List<DailyReportEntity> = emptyList(),
    val isAppUnlocked: Boolean = true,
    val isBlastingSessionUnlocked: Boolean = false,
    val isBusy: Boolean = false,
    val lastGeneratedFile: File? = null,
    val lastExportedReport: ExportedReportInfo? = null
) {
    val activeMine: MineEntity?
        get() = mines.firstOrNull { it.id == preferences.activeMineId } ?: mines.firstOrNull()

    val activeMineId: Long
        get() = activeMine?.id ?: 0L

    val activeUser: AppUserEntity?
        get() = users.firstOrNull { it.id == preferences.activeUserId } ?: users.firstOrNull()

    val canViewSensitiveBlasting: Boolean
        get() {
            if (isBlastingSessionUnlocked) return true
            val user = activeUser ?: return !preferences.appLockEnabled
            return if (preferences.appLockEnabled) user.canAccessBlasting && isAppUnlocked else user.canAccessBlasting
        }

    val dateKey: String get() = selectedDate.toKey()
    val hasAnyData: Boolean get() = mines.isNotEmpty() || machineLogs.isNotEmpty() || boreholes.isNotEmpty()
}

class MadanViewModel(application: Application) : AndroidViewModel(application) {
    private val db = MadanDatabase.getInstance(application)
    private val settings = SettingsDataStore(application)
    val repo = MadanRepository(db.madanDao(), settings)

    private val _selectedDate = MutableStateFlow(PersianCalendar.today())
    private val _isAppUnlocked = MutableStateFlow(true)
    private val _isBlastingUnlocked = MutableStateFlow(false)
    private val _isBusy = MutableStateFlow(false)
    private val _lastExportedReport = MutableStateFlow<ExportedReportInfo?>(null)
    private var initialLockChecked = false

    val messages = MutableSharedFlow<String>(extraBufferCapacity = 8)

    private val baseData = combine(
        repo.preferences,
        repo.mines,
        repo.users,
        repo.contractors,
        repo.equipment
    ) { prefs, mines, users, contractors, eq ->
        BaseDataBundle(prefs, mines, users, contractors, eq)
    }

    private val opsData = combine(
        repo.machineLogs,
        repo.boreholes,
        repo.geologyLogs,
        repo.blastingLogs,
        repo.fuelLogs
    ) { mLogs, bh, geo, blast, fuel ->
        OpsDataBundle(mLogs, bh, geo, blast, fuel)
    }

    private val peopleData = combine(
        repo.personnel,
        repo.attendanceLogs,
        repo.coordinatePoints,
        repo.dailyReports
    ) { p, att, coords, reports ->
        PeopleDataBundle(p, att, coords, reports)
    }

    private val sessionData = combine(
        _selectedDate,
        _isAppUnlocked,
        _isBlastingUnlocked,
        _isBusy,
        _lastExportedReport
    ) { date, appUn, blastUn, busy, reportInfo ->
        SessionBundle(date, appUn, blastUn, busy, reportInfo)
    }

    val uiState: StateFlow<MadanUiState> = combine(baseData, opsData, peopleData, sessionData) { b, o, p, s ->
        MadanUiState(
            selectedDate = s.date,
            preferences = b.prefs,
            mines = b.mines,
            users = b.users,
            contractors = b.contractors,
            equipment = b.eq,
            machineLogs = o.mLogs,
            boreholes = o.bh,
            geologyLogs = o.geo,
            blastingLogs = o.blast,
            fuelLogs = o.fuel,
            personnel = p.personnel,
            attendanceLogs = p.att,
            coordinatePoints = p.coords,
            dailyReports = p.reports,
            isAppUnlocked = s.appUnlocked,
            isBlastingSessionUnlocked = s.blastingUnlocked,
            isBusy = s.busy,
            lastGeneratedFile = s.lastReport?.file,
            lastExportedReport = s.lastReport
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MadanUiState())

    init {
        viewModelScope.launch {
            val prefs = repo.preferences.first()
            if (!initialLockChecked) {
                initialLockChecked = true
                if (prefs.appLockEnabled) {
                    _isAppUnlocked.value = false
                }
            }
        }
    }

    private fun toast(msg: String) {
        messages.tryEmit(msg)
    }

    fun selectDate(date: JalaliDate) {
        _selectedDate.value = date
    }

    fun shiftDate(deltaDays: Int) {
        _selectedDate.value = PersianCalendar.addDays(_selectedDate.value, deltaDays)
    }

    fun selectMine(id: Long) = viewModelScope.launch {
        settings.setActiveMineId(id)
    }

    fun setDarkMode(enabled: Boolean) = viewModelScope.launch {
        settings.setDarkMode(enabled)
    }

    fun setPersianDigits(enabled: Boolean) = viewModelScope.launch {
        settings.setPersianDigits(enabled)
    }

    fun setBiometricEnabled(enabled: Boolean) = viewModelScope.launch {
        settings.setBiometricEnabled(enabled)
    }

    fun lockAppNow() {
        _isAppUnlocked.value = false
        _isBlastingUnlocked.value = false
    }

    fun unlockApp() {
        _isAppUnlocked.value = true
    }

    fun unlockBlastingSession() {
        _isBlastingUnlocked.value = true
        toast("دسترسی بخش حساس آتشباری باز شد.")
    }

    fun lockBlastingSession() {
        _isBlastingUnlocked.value = false
        toast("بخش حساس آتشباری قفل شد.")
    }

    fun verifyPinForUnlock(pin: String, requireBlastingRole: Boolean): Boolean {
        val state = uiState.value
        val matchedUser = state.users.firstOrNull {
            it.isActive && it.pinHash.isNotBlank() && SecurityUtils.verifyPin(pin, it.pinHash)
        }
        if (matchedUser != null) {
            if (requireBlastingRole && !matchedUser.canAccessBlasting) {
                toast("کاربر «${matchedUser.fullName}» مجوز مشاهده اطلاعات حساس آتشباری را ندارد.")
                return false
            }
            viewModelScope.launch { settings.setActiveUserId(matchedUser.id) }
            if (requireBlastingRole) {
                _isBlastingUnlocked.value = true
                toast("دسترسی آتشباری برای ${matchedUser.fullName} تأیید شد.")
            } else {
                _isAppUnlocked.value = true
                toast("خوش آمدید، ${matchedUser.fullName}")
            }
            return true
        }
        val masterHash = state.preferences.masterPinHash
        if (masterHash.isNotBlank() && SecurityUtils.verifyPin(pin, masterHash)) {
            if (requireBlastingRole) {
                _isBlastingUnlocked.value = true
                toast("دسترسی آتشباری تأیید شد.")
            } else {
                _isAppUnlocked.value = true
            }
            return true
        }
        toast("رمز عبور / پین نادرست است.")
        return false
    }

    fun enableAppLockWithPin(pin: String) = viewModelScope.launch {
        if (pin.length < 4) {
            toast("پین باید حداقل ۴ رقم باشد.")
            return@launch
        }
        val hash = SecurityUtils.hashPin(pin)
        settings.setMasterPinHash(hash)
        settings.setAppLockEnabled(true)
        repo.ensureDefaultAdminPinIfMissing(pin)
        toast("قفل امنیتی برنامه فعال شد.")
    }

    fun disableAppLock() = viewModelScope.launch {
        settings.setAppLockEnabled(false)
        _isAppUnlocked.value = true
        toast("قفل امنیتی برنامه غیرفعال شد.")
    }

    fun switchUser(user: AppUserEntity) = viewModelScope.launch {
        settings.setActiveUserId(user.id)
        _isBlastingUnlocked.value = false
        toast("کاربر فعال تغییر کرد: ${user.fullName}")
    }

    // --- CRUD Wrappers ---
    fun ensureMineExistsAndSave(name: String, location: String, code: String, utmZone: Int, desc: String) = viewModelScope.launch {
        repo.saveMine(MineEntity(name = name, location = location, projectCode = code, defaultUtmZone = utmZone, description = desc))
        toast("معدن جدید ذخیره شد.")
    }

    fun saveMine(mine: MineEntity) = viewModelScope.launch {
        repo.saveMine(mine)
        toast("اطلاعات معدن ذخیره شد.")
    }

    fun deleteMine(mine: MineEntity) = viewModelScope.launch {
        repo.deleteMine(mine)
        toast("معدن حذف شد.")
    }

    fun saveUser(user: AppUserEntity) = viewModelScope.launch {
        repo.saveUser(user)
        toast("اطلاعات کاربر ذخیره شد.")
    }

    fun deleteUser(user: AppUserEntity) = viewModelScope.launch {
        repo.deleteUser(user)
        toast("کاربر حذف شد.")
    }

    fun saveContractor(c: ContractorEntity) = viewModelScope.launch {
        repo.saveContractor(c)
        toast("شرکت پیمانکار ذخیره شد.")
    }

    fun deleteContractor(c: ContractorEntity) = viewModelScope.launch {
        repo.deleteContractor(c)
        toast("پیمانکار حذف شد.")
    }

    fun saveEquipment(e: EquipmentEntity) = viewModelScope.launch {
        val mineId = ensureMineId(e.mineId)
        repo.saveEquipment(e.copy(mineId = mineId))
        toast("تجهیز / ماشین ثبت شد.")
    }

    fun deleteEquipment(e: EquipmentEntity) = viewModelScope.launch {
        repo.deleteEquipment(e)
        toast("تجهیز حذف شد.")
    }

    fun saveMachineLog(log: MachineLogEntity) = viewModelScope.launch {
        val mineId = ensureMineId(log.mineId)
        repo.saveMachineLog(log.copy(mineId = mineId))
        toast("کارکرد ماشین‌آلات ذخیره شد.")
    }

    fun deleteMachineLog(log: MachineLogEntity) = viewModelScope.launch {
        repo.deleteMachineLog(log)
        toast("رکورد کارکرد حذف شد.")
    }

    fun saveBorehole(b: BoreholeEntity) = viewModelScope.launch {
        val mineId = ensureMineId(b.mineId)
        repo.saveBorehole(b.copy(mineId = mineId))
        toast("اطلاعات گمانه ذخیره شد.")
    }

    fun deleteBorehole(b: BoreholeEntity) = viewModelScope.launch {
        repo.deleteBorehole(b)
        toast("گمانه حذف شد.")
    }

    fun saveGeologyLog(g: GeologyLogEntity) = viewModelScope.launch {
        repo.saveGeologyLog(g)
        toast("بازه لاگ زمین‌شناسی ثبت شد.")
    }

    fun deleteGeologyLog(g: GeologyLogEntity) = viewModelScope.launch {
        repo.deleteGeologyLog(g)
        toast("بازه لاگ حذف شد.")
    }

    fun saveBlastingLog(b: BlastingLogEntity) = viewModelScope.launch {
        val mineId = ensureMineId(b.mineId)
        repo.saveBlastingLog(b.copy(mineId = mineId))
        toast("گزارش سنگ‌شکافی ذخیره شد.")
    }

    fun deleteBlastingLog(b: BlastingLogEntity) = viewModelScope.launch {
        repo.deleteBlastingLog(b)
        toast("گزارش سنگ‌شکافی حذف شد.")
    }

    fun saveFuelLog(f: FuelLogEntity) = viewModelScope.launch {
        val mineId = ensureMineId(f.mineId)
        repo.saveFuelLog(f.copy(mineId = mineId))
        toast("رکورد سوخت ذخیره شد.")
    }

    fun deleteFuelLog(f: FuelLogEntity) = viewModelScope.launch {
        repo.deleteFuelLog(f)
        toast("رکورد سوخت حذف شد.")
    }

    fun savePersonnel(p: PersonnelEntity) = viewModelScope.launch {
        val mineId = ensureMineId(p.mineId)
        repo.savePersonnel(p.copy(mineId = mineId))
        toast("اطلاعات پرسنل ذخیره شد.")
    }

    fun deletePersonnel(p: PersonnelEntity) = viewModelScope.launch {
        repo.deletePersonnel(p)
        toast("پرسنل حذف شد.")
    }

    fun saveAttendance(a: AttendanceLogEntity) = viewModelScope.launch {
        val mineId = ensureMineId(a.mineId)
        repo.saveAttendance(a.copy(mineId = mineId))
        toast("حضور و غیاب ذخیره شد.")
    }

    fun saveQuickBulkAttendance(status: AttendanceStatus, shift: ShiftType, checkIn: String, checkOut: String) = viewModelScope.launch {
        val mineId = ensureMineId(uiState.value.activeMineId)
        val dateKey = uiState.value.dateKey
        val people = uiState.value.personnel.filter { it.isActive }
        if (people.isEmpty()) {
            toast("ابتدا پرسنل معدن را در بخش مدیریت تعریف کنید.")
            return@launch
        }
        val logs = people.map {
            AttendanceLogEntity(
                mineId = mineId, personnelId = it.id, fullName = it.fullName,
                personnelCode = it.personnelCode, position = it.position,
                contractorName = it.contractorName, dateJalali = dateKey,
                shift = shift.name, checkIn = checkIn, checkOut = checkOut, status = status.name
            )
        }
        repo.saveAttendanceBatch(mineId, dateKey, logs)
        toast("وضعیت «${status.label}» برای ${people.size.toPersianDigits()} نفر ثبت شد.")
    }

    fun deleteAttendance(a: AttendanceLogEntity) = viewModelScope.launch {
        repo.deleteAttendance(a)
        toast("رکورد حضور و غیاب حذف شد.")
    }

    fun saveCoordinate(c: CoordinatePointEntity) = viewModelScope.launch {
        val mineId = ensureMineId(c.mineId)
        repo.saveCoordinate(c.copy(mineId = mineId, dateJalali = c.dateJalali.ifBlank { uiState.value.dateKey }))
        toast("مختصات نقطه ذخیره شد.")
    }

    fun deleteCoordinate(c: CoordinatePointEntity) = viewModelScope.launch {
        repo.deleteCoordinate(c)
        toast("نقطه مختصات حذف شد.")
    }

    fun saveDailyReport(r: DailyReportEntity) = viewModelScope.launch {
        val mineId = ensureMineId(r.mineId)
        repo.saveDailyReport(r.copy(mineId = mineId))
        toast(if (r.isApproved) "گزارش روزانه ذخیره و تأیید شد." else "گزارش روزانه ذخیره شد.")
    }

    private suspend fun ensureMineId(requested: Long): Long {
        if (requested != 0L) return requested
        val existing = uiState.value.activeMineId
        if (existing != 0L) return existing
        return repo.saveMine(
            MineEntity(
                name = "معدن اصلی",
                location = "ثبت‌شده خودکار",
                projectCode = "MINE-01",
                defaultUtmZone = 40
            )
        )
    }

    // --- Quick Workflows ---
    fun copyPreviousDay() = viewModelScope.launch {
        val mineId = uiState.value.activeMineId
        if (mineId == 0L) {
            toast("هنوز معدنی ثبت نشده است.")
            return@launch
        }
        val res = repo.copyPreviousDay(mineId, uiState.value.dateKey)
        if (res.sourceDate == null) {
            toast("گزارش قبلی برای کپی یافت نشد.")
        } else {
            toast("کپی از ${res.sourceDate.toPersianDigits()}: ${res.machineLogsCopied.toPersianDigits()} ماشین، ${res.attendanceCopied.toPersianDigits()} حضور و غیاب")
        }
    }

    fun loadSampleData() = viewModelScope.launch {
        _isBusy.value = true
        try {
            repo.loadSampleData()
            toast("داده‌های آزمایشی معدن با موفقیت اضافه شد.")
        } catch (e: Exception) {
            toast("خطا در بارگذاری داده آزمایشی: ${e.message}")
        } finally {
            _isBusy.value = false
        }
    }

    fun clearAllData() = viewModelScope.launch {
        _isBusy.value = true
        try {
            repo.clearAllData()
            _isBlastingUnlocked.value = false
            toast("تمام اطلاعات دیتابیس پاک شد.")
        } finally {
            _isBusy.value = false
        }
    }

    // --- Exporters ---
    fun generatePdfReport(
        reportToSave: DailyReportEntity? = null,
        extraDates: List<String> = emptyList(),
        onReady: (File) -> Unit
    ) = viewModelScope.launch {
        val state = uiState.value
        if (state.activeMineId == 0L) {
            toast("ابتدا اطلاعات یک معدن را ثبت کنید یا داده آزمایشی بارگذاری کنید.")
            return@launch
        }
        _isBusy.value = true
        try {
            val mimeType = "application/pdf"
            val result = withContext(Dispatchers.IO) {
                val ctx = getApplication<Application>()
                if (reportToSave != null) {
                    val mineId = ensureMineId(reportToSave.mineId)
                    repo.saveDailyReport(reportToSave.copy(mineId = mineId))
                }
                val snap = repo.getSnapshot()
                val included = (extraDates + state.dateKey).distinct().sorted()
                val file = PdfReportExporter.generateDailyReportPdf(
                    context = ctx,
                    snapshot = snap,
                    mineId = state.activeMineId,
                    dateJalali = state.dateKey,
                    includeSensitiveBlasting = state.canViewSensitiveBlasting,
                    includedDates = included
                )
                val downloadsPath = FileHelper.saveCopyToDownloads(ctx, file, mimeType)
                val location = downloadsPath ?: "حافظه داخلی برنامه (exports/${file.name})"
                ExportedReportInfo(
                    file = file,
                    mimeType = mimeType,
                    isPdf = true,
                    savedLocation = location,
                    sizeBytes = file.length()
                ) to (downloadsPath != null)
            }
            _lastExportedReport.value = result.first
            toast(
                if (result.second) "گزارش PDF در پوشه Downloads/MadanYar ذخیره شد."
                else "گزارش PDF آماده اشتراک‌گذاری و ذخیره است."
            )
            onReady(result.first.file)
        } catch (e: Exception) {
            toast("خطا در تولید PDF: ${e.message}")
        } finally {
            _isBusy.value = false
        }
    }

    fun generateExcelWorkbook(reportToSave: DailyReportEntity? = null, onReady: (File) -> Unit) = viewModelScope.launch {
        val state = uiState.value
        if (state.activeMineId == 0L) {
            toast("ابتدا اطلاعات یک معدن را ثبت کنید یا داده آزمایشی بارگذاری کنید.")
            return@launch
        }
        _isBusy.value = true
        try {
            val mimeType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            val result = withContext(Dispatchers.IO) {
                val ctx = getApplication<Application>()
                if (reportToSave != null) {
                    val mineId = ensureMineId(reportToSave.mineId)
                    repo.saveDailyReport(reportToSave.copy(mineId = mineId))
                }
                val snap = repo.getSnapshot()
                val file = XlsxExporter.exportMineWorkbook(
                    context = ctx,
                    snapshot = snap,
                    mineId = state.activeMineId,
                    dateJalali = state.dateKey,
                    includeSensitiveBlasting = state.canViewSensitiveBlasting
                )
                val downloadsPath = FileHelper.saveCopyToDownloads(ctx, file, mimeType)
                val location = downloadsPath ?: "حافظه داخلی برنامه (exports/${file.name})"
                ExportedReportInfo(
                    file = file,
                    mimeType = mimeType,
                    isPdf = false,
                    savedLocation = location,
                    sizeBytes = file.length()
                ) to (downloadsPath != null)
            }
            _lastExportedReport.value = result.first
            toast(
                if (result.second) "فایل Excel در پوشه Downloads/MadanYar ذخیره شد."
                else "فایل Excel آماده اشتراک‌گذاری و ذخیره است."
            )
            onReady(result.first.file)
        } catch (e: Exception) {
            toast("خطا در تولید Excel: ${e.message}")
        } finally {
            _isBusy.value = false
        }
    }

    fun exportCoordinatesCsv(onReady: (File) -> Unit) = viewModelScope.launch {
        val state = uiState.value
        val pts = state.coordinatePoints.filter { state.activeMineId == 0L || it.mineId == state.activeMineId }
        if (pts.isEmpty()) {
            toast("نقطه مختصاتی برای خروجی وجود ندارد.")
            return@launch
        }
        _isBusy.value = true
        try {
            val (file, savedInDownloads) = withContext(Dispatchers.IO) {
                val ctx = getApplication<Application>()
                val f = BackupExporter.exportCoordinatesCsv(ctx, pts, state.activeMine?.name ?: "Mine")
                val dl = FileHelper.saveCopyToDownloads(ctx, f, "text/csv")
                f to (dl != null)
            }
            toast(
                if (savedInDownloads) "فایل CSV در Downloads/MadanYar ذخیره شد."
                else "فایل CSV مختصات آماده اشتراک‌گذاری است."
            )
            onReady(file)
        } catch (e: Exception) {
            toast("خطا در خروجی مختصات: ${e.message}")
        } finally {
            _isBusy.value = false
        }
    }

    fun exportBackupJson(onReady: (File) -> Unit) = viewModelScope.launch {
        _isBusy.value = true
        try {
            val (file, savedInDownloads) = withContext(Dispatchers.IO) {
                val ctx = getApplication<Application>()
                val snap = repo.getSnapshot()
                val f = BackupExporter.exportJsonBackup(ctx, snap)
                val dl = FileHelper.saveCopyToDownloads(ctx, f, "application/json")
                f to (dl != null)
            }
            settings.setLastBackupAt(System.currentTimeMillis())
            toast(
                if (savedInDownloads) "فایل پشتیبان JSON در Downloads/MadanYar ذخیره شد."
                else "فایل پشتیبان JSON با موفقیت ایجاد شد."
            )
            onReady(file)
        } catch (e: Exception) {
            toast("خطا در پشتیبان‌گیری: ${e.message}")
        } finally {
            _isBusy.value = false
        }
    }

    fun importBackupFromUri(uri: Uri) = viewModelScope.launch {
        _isBusy.value = true
        try {
            val ctx = getApplication<Application>()
            withContext(Dispatchers.IO) {
                val text = ctx.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                    ?: throw IllegalStateException("فایل خوانده نشد")
                val snap = BackupExporter.parseJsonBackup(text)
                repo.restoreSnapshot(snap)
            }
            toast("بازیابی اطلاعات با موفقیت انجام شد.")
        } catch (e: Exception) {
            toast("خطا در بازیابی بکاپ: ${e.message}")
        } finally {
            _isBusy.value = false
        }
    }

    fun shareFile(file: File, mimeType: String, title: String) {
        FileHelper.shareFile(getApplication(), file, mimeType, title)
    }

    private data class BaseDataBundle(
        val prefs: AppPreferences,
        val mines: List<MineEntity>,
        val users: List<AppUserEntity>,
        val contractors: List<ContractorEntity>,
        val eq: List<EquipmentEntity>
    )

    private data class OpsDataBundle(
        val mLogs: List<MachineLogEntity>,
        val bh: List<BoreholeEntity>,
        val geo: List<GeologyLogEntity>,
        val blast: List<BlastingLogEntity>,
        val fuel: List<FuelLogEntity>
    )

    private data class PeopleDataBundle(
        val personnel: List<PersonnelEntity>,
        val att: List<AttendanceLogEntity>,
        val coords: List<CoordinatePointEntity>,
        val reports: List<DailyReportEntity>
    )

    private data class SessionBundle(
        val date: JalaliDate,
        val appUnlocked: Boolean,
        val blastingUnlocked: Boolean,
        val busy: Boolean,
        val lastReport: ExportedReportInfo?
    )
}
