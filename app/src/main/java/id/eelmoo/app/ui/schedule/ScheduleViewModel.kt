package id.eelmoo.app.ui.schedule

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import id.eelmoo.app.AppContainer
import id.eelmoo.app.data.entity.CourseEntity
import id.eelmoo.app.data.entity.DeadlineEntity
import id.eelmoo.app.data.entity.SemesterEntity
import id.eelmoo.app.core.feedback.Feedback
import id.eelmoo.app.data.repository.CourseRepository
import id.eelmoo.app.data.repository.DeadlineRepository
import id.eelmoo.app.data.repository.ProfileRepository
import id.eelmoo.app.data.repository.SemesterRepository
import id.eelmoo.app.domain.model.KrsCourseRow
import id.eelmoo.app.domain.model.ScheduleItem
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SemesterOptionUi(
    val id: Long,
    val label: String,
    val isActive: Boolean,
)

data class ScheduleEntryUi(
    val slotId: Long,
    val courseId: Long,
    val courseName: String,
    val timeLabel: String,
    val room: String,
    val lecturer: String?,
    val sks: Int?,
    val startMinutes: Int,
    val endMinutes: Int,
)

data class ScheduleDayUi(
    val dayOfWeek: Int,
    val label: String,
    val isToday: Boolean,
    val entries: List<ScheduleEntryUi>,
)

data class ScheduleCourseUi(
    val courseId: Long,
    val courseName: String,
    val room: String,
    val lecturer: String?,
)

data class ScheduleTaskUi(
    val id: Long,
    val title: String,
    val courseName: String,
    val dueAt: Long,
    val dueLabel: String,
    val timeLabel: String,
    val isDone: Boolean,
    val overdue: Boolean,
    val urgent: Boolean,
    val url: String?,
)

data class ScheduleUiState(
    val semesterOptions: List<SemesterOptionUi> = emptyList(),
    val selectedSemesterId: Long? = null,
    val selectedSemesterLabel: String = "Semester belum diatur",
    val selectedDayOfWeek: Int = 1,
    val isReadOnly: Boolean = false,
    val days: List<ScheduleDayUi> = emptyList(),
    val unscheduled: List<ScheduleCourseUi> = emptyList(),
    val empty: Boolean = true,
    val semesterMissing: Boolean = false,
    val profileName: String = "",
    val courseCount: Int = 0,
    val totalSks: Int = 0,
    val tasks: List<ScheduleTaskUi> = emptyList(),
)

@OptIn(ExperimentalCoroutinesApi::class)
class ScheduleViewModel(
    private val semesterRepository: SemesterRepository,
    private val courseRepository: CourseRepository,
    private val profileRepository: ProfileRepository,
    private val deadlineRepository: DeadlineRepository,
    private val nowProvider: () -> Long = { System.currentTimeMillis() },
    private val zone: ZoneId = ZoneId.systemDefault(),
) : ViewModel() {
    private val selectedSemesterId = MutableStateFlow<Long?>(null)
    private val selectedDay = MutableStateFlow(defaultDayOfWeek(zone))

    private val semesters: Flow<List<SemesterEntity>> = combine(
        semesterRepository.observeActive(),
        semesterRepository.observeArchived(),
    ) { active, archived -> listOfNotNull(active) + archived }

    private val schedule: Flow<Pair<List<CourseEntity>, List<ScheduleItem>>> =
        combine(semesters, selectedSemesterId) { all, selected -> all to selected }
            .flatMapLatest { (all, selected) ->
                val semester = all.find { it.id == selected }
                    ?: all.firstOrNull { it.isActive }
                    ?: all.firstOrNull()
                if (semester == null) {
                    flowOf(emptyList<CourseEntity>() to emptyList())
                } else {
                    combine(
                        courseRepository.observeCourses(semester.id),
                        courseRepository.observeWeeklySchedule(semester.id),
                    ) { courses, slots -> courses to slots }
                }
            }

    private val deadlines: Flow<List<DeadlineEntity>> =
        combine(semesters, selectedSemesterId) { all, selected -> all to selected }
            .flatMapLatest { (all, selected) ->
                val semester = all.find { it.id == selected }
                    ?: all.firstOrNull { it.isActive }
                    ?: all.firstOrNull()
                if (semester == null) {
                    flowOf(emptyList())
                } else {
                    deadlineRepository.observeDeadlines(semester.id)
                }
            }

    val uiState: StateFlow<ScheduleUiState> = combine(
        semesters,
        selectedSemesterId,
        schedule,
        profileRepository.observeProfile(),
        selectedDay,
    ) { all, selected, data, profile, day ->
        val semester = all.find { it.id == selected }
            ?: all.firstOrNull { it.isActive }
            ?: all.firstOrNull()
        val today = LocalDate.now(zone).dayOfWeek.value
        val courses = data.first
        val items = data.second
        ScheduleUiState(
            semesterOptions = all.map {
                SemesterOptionUi(
                    id = it.id,
                    label = semesterLabel(it),
                    isActive = it.isActive,
                )
            },
             selectedSemesterId = semester?.id,
             selectedSemesterLabel = semester?.let(::semesterLabel) ?: "Semester belum diatur",
             selectedDayOfWeek = day,
             isReadOnly = semester != null && !semester.isActive,
            days = items
                .groupBy { it.dayOfWeek }
                .toSortedMap()
                .map { (day, entries) ->
                    ScheduleDayUi(
                        dayOfWeek = day,
                        label = dayLabel(day),
                        isToday = day == today,
                        entries = entries.map {
                            ScheduleEntryUi(
                                slotId = it.slotId,
                                courseId = it.courseId,
                                courseName = it.courseName,
                                timeLabel = "${formatMinutes(it.startMinutes)}–${formatMinutes(it.endMinutes)}",
                                room = it.room,
                                lecturer = it.lecturer,
                                sks = it.sks,
                                startMinutes = it.startMinutes,
                                endMinutes = it.endMinutes,
                            )
                        },
                    )
                },
            unscheduled = courses
                .filter { course -> items.none { it.courseId == course.id && it.dayOfWeek in 1..5 } }
                .map {
                    ScheduleCourseUi(
                        courseId = it.id,
                        courseName = it.nama,
                        room = it.ruang.orEmpty(),
                        lecturer = it.dosen,
                    )
                },
            empty = items.isEmpty() && courses.isEmpty(),
            semesterMissing = semester == null,
            profileName = profile?.nama.orEmpty(),
            courseCount = courses.size,
            totalSks = courses.sumOf { it.sks ?: 0 },
            tasks = emptyList(),
        )
    }.combine(deadlines) { state, rows ->
        state.copy(tasks = rows.map(::taskUi))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = ScheduleUiState(),
    )

    private fun taskUi(entity: DeadlineEntity): ScheduleTaskUi {
        val now = nowProvider()
        val due = Instant.ofEpochMilli(entity.dueAt).atZone(zone)
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        val dayDiff = due.toLocalDate().toEpochDay() - today.toEpochDay()
        val dayPrefix = when {
            dayDiff < 0 -> "TERLAMBAT"
            dayDiff == 0L -> "HARI INI"
            dayDiff == 1L -> "BESOK"
            else -> due.format(DAY_FORMAT).uppercase(Locale.forLanguageTag("id-ID"))
        }
        return ScheduleTaskUi(
            id = entity.id,
            title = entity.title,
            courseName = entity.ilmuCourseName.orEmpty(),
            dueAt = entity.dueAt,
            dueLabel = "$dayPrefix • ${due.format(TIME_FORMAT)}",
            timeLabel = due.format(TIME_FORMAT),
            isDone = entity.isDone,
            overdue = !entity.isDone && entity.dueAt < now,
            urgent = !entity.isDone && entity.dueAt <= now + URGENT_WINDOW_MS,
            url = entity.url,
        )
    }

    fun setTaskDone(deadlineId: Long, done: Boolean) {
        viewModelScope.launch {
            runCatching { deadlineRepository.setDone(deadlineId, done) }
                .onSuccess {
                    Feedback.bus.success(
                        if (done) "Tugas ditandai selesai" else "Tugas diaktifkan kembali",
                    )
                }
                .onFailure {
                    Feedback.bus.error("Gagal memperbarui tugas")
                }
        }
    }

    init {
        viewModelScope.launch { semesterRepository.ensureInitial(nowProvider()) }
        viewModelScope.launch {
            semesters.collect { all ->
                val ids = all.map { it.id }.toSet()
                if (selectedSemesterId.value == null || selectedSemesterId.value !in ids) {
                    selectedSemesterId.value = all.firstOrNull { it.isActive }?.id ?: all.firstOrNull()?.id
                }
            }
        }
    }

    fun selectSemester(id: Long) {
        selectedSemesterId.value = id
    }

    fun selectDay(dayOfWeek: Int) {
        if (dayOfWeek in 1..5) selectedDay.value = dayOfWeek
    }

    private fun semesterLabel(semester: SemesterEntity): String =
        "Semester ${semester.number} · ${semester.academicYear} ${semester.term.label}"

    companion object {
        private fun defaultDayOfWeek(zone: ZoneId): Int {
            val day = LocalDate.now(zone).dayOfWeek.value
            return if (day in 1..5) day else 1
        }

        private val TIME_FORMAT = DateTimeFormatter.ofPattern("HH.mm", Locale.forLanguageTag("id-ID"))
        private val DAY_FORMAT = DateTimeFormatter.ofPattern("EEE, d MMM", Locale.forLanguageTag("id-ID"))
        private const val URGENT_WINDOW_MS = 24L * 60 * 60 * 1000

        fun factory(container: AppContainer): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = ScheduleViewModel(
                semesterRepository = container.semesterRepository,
                courseRepository = container.courseRepository,
                profileRepository = container.profileRepository,
                deadlineRepository = container.deadlineRepository,
            ) as T
        }
    }
}

enum class ScheduleCourseField { KODE, NAMA, SKS, KELAS, RUANG, DOSEN }

data class ScheduleSlotEditUi(
    val slotId: Long? = null,
    val dayOfWeek: Int? = null,
    val startMinutes: Int? = null,
    val endMinutes: Int? = null,
    val room: String = "",
)

data class ScheduleConflictUi(
    val courseName: String,
    val dayLabel: String,
    val timeLabel: String,
)

data class ScheduleEditorUiState(
    val isNew: Boolean = true,
    val isLoading: Boolean = true,
    val kode: String = "",
    val nama: String = "",
    val sks: String = "",
    val kelas: String = "",
    val ruang: String = "",
    val dosen: String = "",
    val slots: List<ScheduleSlotEditUi> = emptyList(),
    val removedSlotIds: List<Long> = emptyList(),
    val error: String? = null,
    val errorNonce: Int = 0,
    val conflict: ScheduleConflictUi? = null,
    val isSaving: Boolean = false,
    val saved: Boolean = false,
    val deleted: Boolean = false,
)

class ScheduleEditorViewModel(
    private val semesterRepository: SemesterRepository,
    private val courseRepository: CourseRepository,
    private val courseId: Long?,
    private val nowProvider: () -> Long = { System.currentTimeMillis() },
    private val zone: ZoneId = ZoneId.systemDefault(),
) : ViewModel() {
    private val _uiState = MutableStateFlow(ScheduleEditorUiState(isNew = courseId == null))
    val uiState: StateFlow<ScheduleEditorUiState> = _uiState
    private var semesterId: Long? = null

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            try {
                val semester = semesterRepository.getActive()
                    ?: semesterRepository.ensureInitial(nowProvider())
                semesterId = semester.id
                if (courseId == null) {
                    _uiState.value = _uiState.value.copy(isLoading = false)
                    return@launch
                }
                val course = courseRepository.observeCourses(semester.id).first()
                    .firstOrNull { it.id == courseId }
                if (course == null) {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = "Data mata kuliah tidak ditemukan",
                    )
                    return@launch
                }
                val slots = courseRepository.observeWeeklySchedule(semester.id).first()
                    .filter { it.courseId == courseId }
                    .map {
                        ScheduleSlotEditUi(
                            slotId = it.slotId,
                            dayOfWeek = it.dayOfWeek,
                            startMinutes = it.startMinutes,
                            endMinutes = it.endMinutes,
                            room = it.room,
                        )
                    }
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    kode = course.kode.orEmpty(),
                    nama = course.nama,
                    sks = course.sks?.toString().orEmpty(),
                    kelas = course.kelas.orEmpty(),
                    ruang = course.ruang.orEmpty(),
                    dosen = course.dosen.orEmpty(),
                    slots = slots,
                    error = null,
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message ?: "Data mata kuliah tidak dapat dimuat",
                    errorNonce = _uiState.value.errorNonce + 1,
                )
            }
        }
    }

    fun updateField(field: ScheduleCourseField, value: String) {
        _uiState.value = when (field) {
            ScheduleCourseField.KODE -> _uiState.value.copy(kode = value)
            ScheduleCourseField.NAMA -> _uiState.value.copy(nama = value)
            ScheduleCourseField.SKS -> _uiState.value.copy(sks = value.filter(Char::isDigit))
            ScheduleCourseField.KELAS -> _uiState.value.copy(kelas = value)
            ScheduleCourseField.RUANG -> _uiState.value.copy(ruang = value)
            ScheduleCourseField.DOSEN -> _uiState.value.copy(dosen = value)
        }.copy(error = null, conflict = null)
    }

    fun addSlot() {
        val state = _uiState.value
        _uiState.value = state.copy(
            slots = state.slots + ScheduleSlotEditUi(
                dayOfWeek = weekdayOf(LocalDate.now(zone)),
                startMinutes = 480,
                endMinutes = 600,
                room = state.ruang,
            ),
            error = null,
            conflict = null,
        )
    }

    fun updateSlot(index: Int, slot: ScheduleSlotEditUi) {
        val state = _uiState.value
        if (index !in state.slots.indices) return
        _uiState.value = state.copy(
            slots = state.slots.toMutableList().apply { this[index] = slot },
            error = null,
            conflict = null,
        )
    }

    fun removeSlot(index: Int) {
        val state = _uiState.value
        if (index !in state.slots.indices) return
        val removed = state.slots[index]
        _uiState.value = state.copy(
            slots = state.slots.toMutableList().apply { removeAt(index) },
            removedSlotIds = removed.slotId?.let { state.removedSlotIds + it } ?: state.removedSlotIds,
            error = null,
            conflict = null,
        )
    }

    fun dismissConflict() {
        _uiState.value = _uiState.value.copy(conflict = null)
    }

    fun saveAnyway() {
        val state = _uiState.value
        if (state.isSaving) return
        _uiState.value = state.copy(conflict = null, error = null, isSaving = true)
        viewModelScope.launch { persist(state.copy(conflict = null)) }
    }

    fun save() {
        val state = _uiState.value
        if (state.isSaving) return
        val validation = validate(state)
        if (validation != null) {
            _uiState.value = state.copy(
                error = validation,
                errorNonce = state.errorNonce + 1,
                conflict = null,
            )
            return
        }
        val semester = semesterId ?: return
        _uiState.value = state.copy(isSaving = true, error = null, conflict = null)
        viewModelScope.launch {
            val conflict = findConflict(semester, state)
            if (conflict != null) {
                _uiState.value = _uiState.value.copy(
                    isSaving = false,
                    conflict = conflict,
                    error = "Jadwal bentrok dengan ${conflict.courseName}.",
                    errorNonce = _uiState.value.errorNonce + 1,
                )
                return@launch
            }
            persist(state)
        }
    }

    private suspend fun findConflict(
        semester: Long,
        state: ScheduleEditorUiState,
    ): ScheduleConflictUi? {
        val existing = courseRepository.observeWeeklySchedule(semester).first()
        val removed = state.removedSlotIds.toSet()
        state.slots.forEach { slot ->
            val day = slot.dayOfWeek ?: return@forEach
            val start = slot.startMinutes ?: return@forEach
            val end = slot.endMinutes ?: return@forEach
            val hit = existing.firstOrNull { item ->
                item.dayOfWeek == day &&
                    item.slotId !in removed &&
                    item.slotId != slot.slotId &&
                    scheduleOverlaps(start, end, item.startMinutes, item.endMinutes)
            }
            if (hit != null) {
                return ScheduleConflictUi(
                    courseName = hit.courseName,
                    dayLabel = dayLabel(day),
                    timeLabel = "${formatMinutes(hit.startMinutes)}–${formatMinutes(hit.endMinutes)}",
                )
            }
        }
        return null
    }

    private suspend fun persist(state: ScheduleEditorUiState) {
        val semester = semesterId ?: return
        val sks = state.sks.trim().takeIf { it.isNotEmpty() }?.toIntOrNull()
        val row = KrsCourseRow(
            kode = state.kode.trim().takeIf { it.isNotEmpty() },
            nama = state.nama.trim(),
            sks = sks,
            kelas = state.kelas.trim().takeIf { it.isNotEmpty() },
            ruang = state.ruang.trim().takeIf { it.isNotEmpty() },
            dosen = state.dosen.trim().takeIf { it.isNotEmpty() },
        )
        try {
            if (courseId == null) {
                val newId = courseRepository.addCourse(semester, row)
                state.slots.forEach { slot ->
                    courseRepository.addScheduleSlot(
                        courseId = newId,
                        dayOfWeek = slot.dayOfWeek!!,
                        startMinutes = slot.startMinutes!!,
                        endMinutes = slot.endMinutes!!,
                        room = slot.room.trim().takeIf { it.isNotEmpty() } ?: row.ruang,
                        note = null,
                    )
                }
            } else {
                courseRepository.updateCourse(
                    courseId,
                    row.copy(dayOfWeek = null, startMinutes = null, endMinutes = null),
                )
                state.removedSlotIds.forEach { courseRepository.deleteScheduleSlot(it) }
                state.slots.forEach { slot ->
                    if (slot.slotId == null) {
                        courseRepository.addScheduleSlot(
                            courseId = courseId,
                            dayOfWeek = slot.dayOfWeek!!,
                            startMinutes = slot.startMinutes!!,
                            endMinutes = slot.endMinutes!!,
                            room = slot.room.trim().takeIf { it.isNotEmpty() } ?: row.ruang,
                            note = null,
                        )
                    } else {
                        courseRepository.updateScheduleSlot(
                            slotId = slot.slotId,
                            dayOfWeek = slot.dayOfWeek!!,
                            startMinutes = slot.startMinutes!!,
                            endMinutes = slot.endMinutes!!,
                            room = slot.room.trim().takeIf { it.isNotEmpty() } ?: row.ruang,
                            note = null,
                        )
                    }
                }
            }
            Feedback.bus.success("Mata kuliah disimpan")
            _uiState.value = _uiState.value.copy(isSaving = false, saved = true, error = null)
        } catch (e: Exception) {
            Feedback.bus.error("Mata kuliah gagal disimpan")
            _uiState.value = _uiState.value.copy(
                isSaving = false,
                error = e.message ?: "Mata kuliah gagal disimpan",
                errorNonce = _uiState.value.errorNonce + 1,
            )
        }
    }

    fun delete() {
        val id = courseId ?: return
        if (_uiState.value.isSaving) return
        _uiState.value = _uiState.value.copy(isSaving = true, error = null)
        viewModelScope.launch {
                try {
                    courseRepository.deleteCourse(id)
                    Feedback.bus.success("Mata kuliah dihapus")
                    _uiState.value = _uiState.value.copy(isSaving = false, deleted = true)
                } catch (e: Exception) {
                    Feedback.bus.error("Mata kuliah gagal dihapus")
                    _uiState.value = _uiState.value.copy(
                        isSaving = false,
                        error = e.message ?: "Mata kuliah gagal dihapus",
                    )
                }
        }
    }

    private fun validate(state: ScheduleEditorUiState): String? {
        if (state.nama.isBlank()) return "Nama mata kuliah wajib diisi"
        if (state.sks.isNotBlank() && state.sks.toIntOrNull() !in 1..24) {
            return "SKS harus antara 1 dan 24"
        }
        if (state.slots.any { !validSchedule(it.dayOfWeek, it.startMinutes, it.endMinutes) }) {
            return "Lengkapi hari, jam mulai, dan jam selesai"
        }
        return null
    }

    companion object {
        fun factory(container: AppContainer, courseId: Long?): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T = ScheduleEditorViewModel(
                    semesterRepository = container.semesterRepository,
                    courseRepository = container.courseRepository,
                    courseId = courseId,
                ) as T
            }
    }
}
