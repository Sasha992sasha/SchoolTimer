package com.schooltimer.app

import android.app.*
import android.content.*
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import android.os.Build
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.Locale

class ScheduleStore(context: Context) {
    private val prefs = context.getSharedPreferences("school_timer", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true; prettyPrint = true }
    fun load(): Schedule? = prefs.getString("schedule", null)?.let { runCatching { json.decodeFromString<Schedule>(it) }.getOrNull() }
    fun save(schedule: Schedule) { prefs.edit().putString("schedule", json.encodeToString(schedule)).putBoolean("has_schedule", true).apply() }
    fun loadTemporary(): Schedule? = prefs.getString("temporary_schedule", null)?.let { runCatching { json.decodeFromString<Schedule>(it) }.getOrNull() }
    fun saveTemporary(schedule: Schedule) { prefs.edit().putString("temporary_schedule", json.encodeToString(schedule)).apply() }
    fun clear() { prefs.edit().remove("schedule").putBoolean("has_schedule", false).apply() }
    fun loadJson(): String = prefs.getString("schedule", "") ?: ""
    fun dark(): Boolean = prefs.getBoolean("dark", false)
    fun setDark(v: Boolean) { prefs.edit().putBoolean("dark", v).apply() }
    fun accent(): Int = prefs.getInt("accent", 0)
    fun setAccent(v: Int) { prefs.edit().putInt("accent", v).apply() }
}

class MainViewModel(private val context: Context): ViewModel() {
    private val store = ScheduleStore(context)
    private val _schedule = MutableStateFlow(store.load())
    val schedule = _schedule.asStateFlow()
    private val _temporarySchedule = MutableStateFlow(store.loadTemporary())
    val temporarySchedule = _temporarySchedule.asStateFlow()
    private val _now = MutableStateFlow(System.currentTimeMillis())
    val now = _now.asStateFlow()
    var dark by mutableStateOf(store.dark()); private set
    var accent by mutableIntStateOf(store.accent()); private set

    fun setSchedule(s: Schedule) { store.save(s); _schedule.value = s; SchoolWidget.updateAll(context) }
    fun setTemporarySchedule(s: Schedule) { store.saveTemporary(s); _temporarySchedule.value = s }
    fun loadJson(text: String): Result<Schedule> = runCatching { parseScheduleJson(text) }
    fun toggleDark() { dark = !dark; store.setDark(dark) }
    fun updateAccent(v: Int) { accent = v; store.setAccent(v) }
    init { viewModelScope.launch { while (true) { _now.value = System.currentTimeMillis(); delay(1000) } } }
}

@Suppress("UNCHECKED_CAST")
class MainVmFactory(private val context:Context): androidx.lifecycle.ViewModelProvider.Factory {
    override fun <T:ViewModel> create(modelClass:Class<T>):T = MainViewModel(context.applicationContext) as T
}

fun formatDate(date: LocalDate): String = date.format(DateTimeFormatter.ofPattern("d MMMM", Locale.forLanguageTag("uk-UA")))

fun parseScheduleJson(text: String): Schedule {
    require(text.isNotBlank()) { "Файл порожній" }
    val imported = Json { ignoreUnknownKeys = true }.decodeFromString<Schedule>(text)
    validateSchedule(imported)?.let { error(it) }
    return imported
}

@Composable
fun SchoolTimerTheme(dark: Boolean = true, accent: Int = 0, content: @Composable () -> Unit) {
    val accentColor = Color(accentColors[accent.coerceIn(0, accentColors.lastIndex)])
    val base = when {
        Build.VERSION.SDK_INT >= 31 && dark -> dynamicDarkColorScheme(LocalContext.current)
        Build.VERSION.SDK_INT >= 31 && !dark -> dynamicLightColorScheme(LocalContext.current)
        dark -> darkColorScheme(primary = accentColor)
        else -> lightColorScheme(primary = accentColor)
    }
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !dark
                isAppearanceLightNavigationBars = !dark
            }
            window.statusBarColor = Color.Transparent.toArgb()
            window.navigationBarColor = base.background.toArgb()
        }
    }
    MaterialTheme(colorScheme = base.copy(primary = accentColor), content = content)
}

@Composable
fun MainApp(vm: MainViewModel) {
    var tab by remember { mutableIntStateOf(0) }
    val schedule by vm.schedule.collectAsState()
    val nowMs by vm.now.collectAsState()
    val z = Instant.ofEpochMilli(nowMs).atZone(ZoneId.systemDefault())
    val date = z.toLocalDate()
    val time = z.toLocalTime()
    SchoolTimerTheme(vm.dark, vm.accent) {
        Scaffold(bottomBar = {
            if (schedule != null) {
                NavigationBar {
                    listOf(
                        "Головна" to Icons.Default.Home,
                        "Розклад" to Icons.Default.CalendarMonth,
                        "Тимчасовий розклад" to Icons.Default.EventNote,
                        "Налаштування" to Icons.Default.Settings
                    ).forEachIndexed { i, p ->
                        NavigationBarItem(
                            selected = tab == i,
                            onClick = { tab = i },
                            icon = { Icon(p.second, contentDescription = p.first) },
                            label = { Text(p.first) }
                        )
                    }
                }
            }
        }) { pad ->
            Box(Modifier.fillMaxSize().padding(pad)) {
                if (schedule == null) Onboarding(vm) else when (tab) {
                    0 -> HomeScreen(schedule!!, date, time)
                    1 -> ScheduleScreen(schedule!!, date)
                    2 -> TemporaryScheduleScreen(vm, vm.temporarySchedule.collectAsState().value, date, time)
                    else -> SettingsScreen(vm, schedule!!)
                }
            }
        }
    }
}

@Composable
fun Onboarding(vm: MainViewModel) {
    var showImport by remember { mutableStateOf(false) }
    Column(
        Modifier.fillMaxSize().padding(28.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(Icons.Default.CalendarMonth, null, Modifier.size(76.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(20.dp));Text("До кінця уроку", fontSize = 34.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp));Text(
        "Твій розклад завжди під рукою. Імпортуй JSON або створи його вручну.",
        textAlign = TextAlign.Center,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
        Spacer(Modifier.height(26.dp));Button({ showImport = true }, Modifier.fillMaxWidth()) {
        Icon(Icons.Default.FileOpen, null);Spacer(Modifier.width(8.dp));Text("Імпортувати JSON")
    }
        Spacer(Modifier.height(10.dp));OutlinedButton(
        { vm.setSchedule(Schedule(schedule = dayKeys.associateWith { emptyList() })) },
        Modifier.fillMaxWidth()
    ) { Text("Створити порожній розклад") }
    }
    if (showImport) JsonImportDialog(vm, onDismiss = { showImport = false })
}

@Composable
fun HomeScreen(schedule:Schedule,date:LocalDate,time:LocalTime, modifier: Modifier = Modifier){
    val state=calculate(schedule,time,date); val key=dayKeys[date.dayOfWeek.value-1]
    val todayLessons = schedule.schedule[key].orEmpty().mapIndexedNotNull { i, subject ->
        schedule.lessonTimes.getOrNull(i)?.let { timeSlot ->
            if (!subject.isNullOrBlank()) timeSlot to subject else null
        }
    }
    LazyColumn(modifier.fillMaxSize().padding(horizontal=20.dp),verticalArrangement=Arrangement.spacedBy(14.dp),contentPadding=PaddingValues(top=24.dp,bottom=24.dp)){
        item{Text(dayUk[date.dayOfWeek.value-1],fontSize=30.sp,fontWeight=FontWeight.Bold);Text(formatDate(date),color=MaterialTheme.colorScheme.onSurfaceVariant)}
        item{AnimatedContent(state.state,label="state"){s->when(s){
            SchoolState.LESSON->InfoCard("ЗАРАЗ",state.currentSubject?:("-"),"До кінця уроку",formatDuration(state.remaining),state.progress,"Далі"+": "+(state.nextSubject?:"-"))
            SchoolState.BREAK->InfoCard("ПЕРЕРВА","Відпочивай 😎","До наступного уроку",formatDuration(state.remaining),state.progress,state.nextSubject?:"-")
            SchoolState.BEFORE->InfoCard("СЬОГОДНІ","Уроки ще не почались","Перший урок через",formatDuration(state.remaining),0f,state.nextSubject?:"-")
            SchoolState.AFTER->InfoCard("НА СЬОГОДНІ ВСЕ","Уроків більше немає 🎉","","",1f,null)
            SchoolState.EMPTY->InfoCard("СЬОГОДНІ","Немає уроків","","",1f,null)
        }}}
        if(state.next!=null)item{Card(shape=RoundedCornerShape(28.dp),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surfaceVariant),modifier=Modifier.fillMaxWidth()){Column(Modifier.padding(20.dp)){Text("НАСТУПНИЙ УРОК",style=MaterialTheme.typography.labelLarge,color=MaterialTheme.colorScheme.primary);Spacer(Modifier.height(6.dp));Text(state.nextSubject?:"-",fontSize=24.sp,fontWeight=FontWeight.SemiBold);Text("${state.next.start} - ${state.next.end}",color=MaterialTheme.colorScheme.onSurfaceVariant)}}}
        item{Row(verticalAlignment=Alignment.CenterVertically){Text("Сьогодні",style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold,modifier=Modifier.weight(1f));Text("${state.completed}/${state.total}",color=MaterialTheme.colorScheme.onSurfaceVariant)}}
        if (todayLessons.isEmpty()) {
            item {
                Card(Modifier.fillMaxWidth()) {
                    Text("На цей день уроків немає", Modifier.padding(20.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            items(todayLessons) { (t, s) ->
                ListItem(
                    leadingContent = { Text("${t.number}", fontWeight = FontWeight.Bold) },
                    headlineContent = { Text(s) },
                    supportingContent = { Text("${t.start} – ${t.end}") }
                )
            }
        }
    }
}

@Composable
fun TemporaryScheduleScreen(vm: MainViewModel, temporary: Schedule?, date: LocalDate, time: LocalTime) {
    val context = LocalContext.current
    var showActions by remember { mutableStateOf(false) }
    var showEditor by remember { mutableStateOf(false) }
    var showJson by remember { mutableStateOf(false) }
    var jsonInitialText by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null && temporary != null) runCatching {
            val out = Json { prettyPrint = true }.encodeToString(temporary)
            requireNotNull(context.contentResolver.openOutputStream(uri)).use { it.write(out.toByteArray()) }
        }.onSuccess { message = "Тимчасовий розклад експортовано" }
            .onFailure { message = "Не вдалося експортувати розклад" }
    }

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 18.dp)) {
            Text("Тимчасовий розклад", fontSize = 30.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            Button({ showActions = true }, Modifier.fillMaxWidth()) {
                Icon(Icons.Default.Edit, null)
                Spacer(Modifier.width(8.dp))
                Text("Змінити розклад")
            }
        }
        if (message.isNotEmpty()) {
            Text(message, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp))
        }
        if (temporary == null) {
            Column(
                Modifier.fillMaxSize().padding(28.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Default.EventNote, null, Modifier.size(64.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(16.dp))
                Text("Тимчасовий розклад ще не створено", style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
                Spacer(Modifier.height(8.dp))
                Text("Імпортуй JSON або створи окрему версію вручну.", textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            HomeScreen(temporary, date, time, Modifier.weight(1f))
        }
    }

    if (showActions) {
        AlertDialog(
            onDismissRequest = { showActions = false },
            title = { Text("Змінити розклад") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button({ showActions = false; showEditor = true }, Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.Edit, null); Spacer(Modifier.width(8.dp)); Text("Редагувати вручну")
                    }
                    OutlinedButton({
                        showActions = false
                        jsonInitialText = temporary?.let { Json { prettyPrint = true }.encodeToString(it) } ?: ""
                        showJson = true
                    }, Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.Code, null); Spacer(Modifier.width(8.dp)); Text("Переглянути та змінити JSON")
                    }
                    OutlinedButton({
                        showActions = false
                        jsonInitialText = ""
                        showJson = true
                    }, Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.FileOpen, null); Spacer(Modifier.width(8.dp)); Text("Імпортувати JSON")
                    }
                    if (temporary != null) {
                        OutlinedButton({ showActions = false; export.launch("temporary-school-timer.json") }, Modifier.fillMaxWidth()) {
                            Icon(Icons.Default.FileDownload, null); Spacer(Modifier.width(8.dp)); Text("Експортувати JSON")
                        }
                    }
                }
            },
            confirmButton = { TextButton({ showActions = false }) { Text("Закрити") } }
        )
    }
    if (showEditor) {
        ScheduleEditor(temporary ?: Schedule(schedule = dayKeys.associateWith { emptyList() }), vm::setTemporarySchedule) { showEditor = false }
    }
    if (showJson) {
        ScheduleJsonDialog(jsonInitialText, vm::setTemporarySchedule) { showJson = false }
    }
}

@Composable
fun InfoCard(title:String,subject:String,caption:String,value:String,progress:Float,next:String?){Card(shape=RoundedCornerShape(30.dp),modifier=Modifier.fillMaxWidth()){Column(Modifier.padding(24.dp)){Text(title,style=MaterialTheme.typography.labelLarge,color=MaterialTheme.colorScheme.primary);Spacer(Modifier.height(6.dp));Text(subject,fontSize=30.sp,fontWeight=FontWeight.Bold);if(caption.isNotEmpty()){Spacer(Modifier.height(16.dp));Text(caption,color=MaterialTheme.colorScheme.onSurfaceVariant)};if(value.isNotEmpty()){Text(value,fontSize=42.sp,fontWeight=FontWeight.Bold);Spacer(Modifier.height(14.dp));LinearProgressIndicator(progress = { progress.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth().height(8.dp))};if(next!=null){Spacer(Modifier.height(10.dp));Text(next,color=MaterialTheme.colorScheme.onSurfaceVariant)}}}}

@Composable
fun ScheduleScreen(schedule: Schedule, date: LocalDate) {
    var selected by remember { mutableIntStateOf(date.dayOfWeek.value - 1) }
    val names = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Нд")
    val key = dayKeys[selected]
    val lessons = schedule.schedule[key].orEmpty().mapIndexedNotNull { index, subject ->
        schedule.lessonTimes.getOrNull(index)?.let { lesson ->
            if (!subject.isNullOrBlank()) Triple(lesson.number, lesson, subject) else null
        }
    }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Розклад", fontSize = 30.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            items(names.size) { index ->
                FilterChip(
                    selected = selected == index,
                    onClick = { selected = index },
                    label = { Text(names[index]) }
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (lessons.isEmpty()) {
                item {
                    Text(
                        "На цей день уроків немає",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                items(lessons) { (number, lesson, subject) ->
                    ElevatedCard(
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ListItem(
                            leadingContent = { Text("$number", fontWeight = FontWeight.Bold, fontSize = 20.sp) },
                            headlineContent = { Text(subject, fontWeight = FontWeight.SemiBold) },
                            supportingContent = { Text("${lesson.start} – ${lesson.end}") }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(vm: MainViewModel, schedule: Schedule) {
    val context = LocalContext.current
    var editor by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var showImport by remember { mutableStateOf(false) }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) runCatching {
            val out = Json { prettyPrint = true }.encodeToString(schedule)
            requireNotNull(context.contentResolver.openOutputStream(uri)).use { it.write(out.toByteArray()) }
        }.onSuccess {
            message = "Розклад експортовано"
        }.onFailure {
            message = "Не вдалося експортувати розклад"
        }
    }
    LazyColumn(
        Modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(bottom = 30.dp)
    ) {
        item { Text("Налаштування", fontSize = 30.sp, fontWeight = FontWeight.Bold) }
        item {
            Card(shape = RoundedCornerShape(24.dp)) {
                Column(Modifier.padding(18.dp)) {
                    Text("Оформлення", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Темна тема", Modifier.weight(1f))
                        Switch(vm.dark, { vm.toggleDark() })
                    }
                }
            }
        }
        item {
            Card(shape = RoundedCornerShape(24.dp)) {
                Column(Modifier.padding(18.dp)) {
                    Text("Колір акценту", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        accentColors.forEachIndexed { i, c ->
                            Box(
                                Modifier.size(44.dp).clip(CircleShape).background(Color(c)).clickable { vm.updateAccent(i) }
                                    .semantics { contentDescription = "Акцентний колір ${i + 1}" },
                                contentAlignment = Alignment.Center
                            ) {
                                if (vm.accent == i) Icon(Icons.Default.Check, contentDescription = "Вибрано", tint = Color.Black)
                            }
                        }
                    }
                }
            }
        }
        item {
            Card(shape = RoundedCornerShape(24.dp)) {
                Column(Modifier.padding(18.dp)) {
                    Text("Розклад", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Button({ editor = true }, Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.Edit, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Редагувати розклад")
                    }
                    OutlinedButton({ showImport = true }, Modifier.fillMaxWidth()) { Text("Імпортувати JSON") }
                    OutlinedButton({ export.launch("school-timer.json") }, Modifier.fillMaxWidth()) { Text("Експортувати JSON") }
                }
            }
        }
        if (message.isNotEmpty()) item { Text(message, color = MaterialTheme.colorScheme.primary) }
        item { Text("До кінця уроку 1.3 • дєлав Батуревич", color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
    if (editor) ScheduleEditor(schedule, vm::setSchedule) { editor = false }
    if (showImport) JsonImportDialog(vm) { showImport = false }
}

@Composable
fun JsonImportDialog(vm: MainViewModel, onDismiss: () -> Unit) {
    ScheduleJsonDialog("", vm::setSchedule, onDismiss)
}

@Composable
fun ScheduleJsonDialog(initialText: String, onImport: (Schedule) -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var text by remember(initialText) { mutableStateOf(initialText) }
    var error by remember { mutableStateOf("") }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) runCatching { context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: "" }
            .onSuccess { loaded -> text = loaded; error = "" }.onFailure { error = "Не вдалося відкрити файл" }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("JSON") },
        text = {
            Column(Modifier.fillMaxWidth()) {
                OutlinedButton({ picker.launch(arrayOf("application/json", "text/plain")) }, Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.FileOpen, null);Spacer(Modifier.width(8.dp));Text("Відкрити JSON-файл")
                }
                Spacer(Modifier.height(10.dp));OutlinedTextField(
                text, { text = it; error = "" },
                modifier = Modifier.fillMaxWidth().height(240.dp),
                placeholder = { Text("Вставте JSON…") },
                isError = error.isNotEmpty(),
                supportingText = { if (error.isNotEmpty()) Text(error) })
            }
        },
        confirmButton = {
            Button({
                runCatching { parseScheduleJson(text) }
                    .onSuccess { onImport(it); onDismiss() }
                    .onFailure { error = "Некоректний JSON: ${it.message?.take(100)}" }
            }) { Text("Імпортувати") }
        },
        dismissButton = { TextButton(onDismiss) { Text("Скасувати") } })
}

@Composable
fun ScheduleEditor(original: Schedule, onSave: (Schedule) -> Unit, close: () -> Unit) {
    var schoolName by remember { mutableStateOf(original.schoolName) }
    var times by remember { mutableStateOf(original.lessonTimes) }
    var days by remember { mutableStateOf(original.schedule) }
    var day by remember { mutableIntStateOf(0) }
    var error by remember { mutableStateOf<String?>(null) }

    fun updateSubject(index: Int, value: String) {
        val key = dayKeys[day]
        val list = days[key].orEmpty().toMutableList()
        while (list.size <= index) list.add("")
        list[index] = value
        days = days.toMutableMap().apply { put(key, list) }
    }

    fun validate(): String? = validateSchedule(Schedule(lessonTimes = times, schedule = days))

    AlertDialog(
        onDismissRequest = close,
        title = { Text("Редактор розкладу") },
        text = {
            Column(
                Modifier.fillMaxWidth().heightIn(max = 620.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    schoolName, { schoolName = it },
                    label = { Text("Назва школи / клас") },
                    modifier = Modifier.fillMaxWidth(), singleLine = true
                )
                Text("День", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    dayUk.forEachIndexed { i, name ->
                        FilterChip(selected = day == i, onClick = { day = i }, label = { Text(name.take(2)) })
                    }
                }

                times.forEachIndexed { i, lesson ->
                    val subject = days[dayKeys[day]].orEmpty().getOrNull(i).orEmpty()
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Урок ${i + 1}", modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold)
                                IconButton({
                                    if (times.size > 1) {
                                        times = times.filterIndexed { index, _ -> index != i }
                                        days = days.mapValues { (_, subjects) -> subjects.filterIndexed { index, _ -> index != i } }
                                    }
                                }) { Icon(Icons.Default.Delete, "Видалити") }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedTextField(
                                    lesson.start,
                                    { value -> times = times.toMutableList().also { it[i] = lesson.copy(start = value) } },
                                    label = { Text("Початок") }, modifier = Modifier.weight(1f), singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                                )
                                OutlinedTextField(
                                    lesson.end,
                                    { value -> times = times.toMutableList().also { it[i] = lesson.copy(end = value) } },
                                    label = { Text("Кінець") }, modifier = Modifier.weight(1f), singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                                )
                            }
                            OutlinedTextField(
                                subject, { updateSubject(i, it) },
                                label = { Text("Предмет (порожньо = немає уроку)") },
                                modifier = Modifier.fillMaxWidth(), singleLine = true
                            )
                        }
                    }
                }

                OutlinedButton({
                    val n = times.size + 1
                    times = times + LessonTime(n, "16:00", "16:45")
                }, Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Add, null); Spacer(Modifier.width(8.dp)); Text("Додати урок")
                }
                if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            Button({
                error = validate()
                if (error == null) {
                    val normalizedTimes = times.mapIndexed { i, t -> t.copy(number = i + 1) }
                    val normalizedDays = dayKeys.associateWith { key ->
                        days[key].orEmpty().take(normalizedTimes.size).let { list ->
                            list + List((normalizedTimes.size - list.size).coerceAtLeast(0)) { "" }
                        }
                    }
                    onSave(Schedule(version = 2, schoolName = schoolName.trim(), lessonTimes = normalizedTimes, schedule = normalizedDays))
                    close()
                }
            }) { Text("Зберегти") }
        },
        dismissButton = { TextButton(close) { Text("Скасувати") } }
    )
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val vm: MainViewModel = viewModel(factory = MainVmFactory(applicationContext))
            MainApp(vm)
        }
    }
}
