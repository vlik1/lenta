package ua.news.lenta

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.format.DateUtils
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val colors = if (isSystemInDarkTheme())
                darkColorScheme(primary = Color(0xFF8AA8FF), background = Color(0xFF101114), surface = Color(0xFF101114))
            else
                lightColorScheme(primary = Color(0xFF1F4FD8), background = Color(0xFFFCFCFD), surface = Color(0xFFFCFCFD))
            MaterialTheme(colorScheme = colors) { Surface(Modifier.fillMaxSize()) { App() } }
        }
    }
}

@Composable
fun App(vm: NewsViewModel = viewModel()) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var openedLink by rememberSaveable { mutableStateOf<String?>(null) }
    val screens = rememberSaveableStateHolder() // сохраняет прокрутку списка
    val opened = (vm.saved + vm.feed).firstOrNull { it.link == openedLink }

    if (opened != null) {
        BackHandler { openedLink = null }
        Reader(opened, vm.saved.any { it.link == opened.link }, { openedLink = null }) { vm.toggleSaved(opened) }
        return
    }
    Scaffold(bottomBar = {
        NavigationBar {
            listOf("Лента" to "📰", "Избранное" to "★", "Источники" to "⚙").forEachIndexed { i, (label, icon) ->
                NavigationBarItem(tab == i, { tab = i }, { Text(icon) }, label = { Text(label) })
            }
        }
    }) { padding ->
        Box(Modifier.padding(padding)) {
            screens.SaveableStateProvider(tab) {
                when (tab) {
                    0 -> Feed(vm) { openedLink = it }
                    1 -> Articles(vm.saved, "Пока ничего не сохранено") { openedLink = it }
                    else -> Sources(vm)
                }
            }
        }
    }
}

@Composable
fun Feed(vm: NewsViewModel, open: (String) -> Unit) {
    var category by rememberSaveable { mutableStateOf("Все") }
    var query by rememberSaveable { mutableStateOf("") }
    val list = vm.feed.filter {
        (category == "Все" || it.category == category) &&
            (it.title.contains(query.trim(), true) || it.summary.contains(query.trim(), true))
    }
    Column {
        Row(Modifier.padding(start = 20.dp, end = 8.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Лента", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            TextButton({ vm.refresh() }, enabled = !vm.loading) { Text("Обновить") }
        }
        OutlinedTextField(
            query, { query = it }, placeholder = { Text("Поиск") }, singleLine = true,
            shape = RoundedCornerShape(28.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
        )
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(listOf("Все") + categories) { c ->
                FilterChip(category == c, { category = c }, { Text(c) })
            }
        }
        if (vm.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
        vm.message?.let {
            Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp))
        }
        Articles(list, if (vm.loading) "Загружаю…" else "Новостей нет", open)
    }
}

private fun meta(a: Article): String =
    if (a.time == 0L) a.source
    else a.source + " · " + DateUtils.getRelativeTimeSpanString(a.time)

@Composable
fun Articles(list: List<Article>, empty: String, open: (String) -> Unit) {
    if (list.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text(empty) }
        return
    }
    LazyColumn(Modifier.fillMaxSize()) {
        items(list, key = { it.link }) { a ->
            Row(Modifier.clickable { open(a.link) }.padding(horizontal = 20.dp, vertical = 14.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(meta(a), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(4.dp))
                    Text(a.title, style = MaterialTheme.typography.titleMedium, maxLines = 3, overflow = TextOverflow.Ellipsis)
                }
                a.image?.let {
                    AsyncImage(
                        it, null, contentScale = ContentScale.Crop,
                        modifier = Modifier.padding(start = 16.dp).size(84.dp).clip(RoundedCornerShape(12.dp))
                    )
                }
            }
            HorizontalDivider(Modifier.padding(horizontal = 20.dp), thickness = 0.5.dp)
        }
    }
}

@Composable
fun Reader(a: Article, isSaved: Boolean, back: () -> Unit, toggle: () -> Unit) {
    val context = LocalContext.current
    var full by remember(a.link) { mutableStateOf<String?>(null) }
    var loading by remember(a.link) { mutableStateOf(true) }
    LaunchedEffect(a.link) {
        full = withContext(Dispatchers.IO) { FullText.load(context.filesDir, a.link) }
        loading = false
    }
    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(back) { Text("← Назад") }
            TextButton(toggle) { Text(if (isSaved) "★ Сохранено" else "☆ Сохранить") }
        }
        Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(meta(a), color = MaterialTheme.colorScheme.primary)
            Text(a.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            a.image?.let {
                AsyncImage(it, null, contentScale = ContentScale.FillWidth,
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)))
            }
            if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
            // Если страницу разобрать не удалось, остаётся анонс из RSS
            val body = full?.takeIf { it.length > a.summary.length } ?: a.summary
            SelectionContainer { Text(body, style = MaterialTheme.typography.bodyLarge) }
            if (!loading && full == null) {
                Text("Полный текст загрузить не удалось", color = MaterialTheme.colorScheme.error)
            }
            Button({
                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(a.link))) }
            }) { Text("Открыть на сайте") }
        }
    }
}

@Composable
fun Sources(vm: NewsViewModel) {
    var name by rememberSaveable { mutableStateOf("") }
    var url by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf("Другое") }
    Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Языки", style = MaterialTheme.typography.titleLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip("uk" in vm.languages, { vm.toggleLanguage("uk") }, { Text("Українська") })
            FilterChip("ru" in vm.languages, { vm.toggleLanguage("ru") }, { Text("Русский") })
        }
        Text("Источники", style = MaterialTheme.typography.titleLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton({ vm.selectAll(true) }) { Text("Выбрать все") }
            TextButton({ vm.selectAll(false) }) { Text("Снять все") }
        }
        val available = vm.availableSources()
        categories.forEach { group ->
            val inGroup = available.filter { it.category == group }
            if (inGroup.isNotEmpty()) {
                Text(group, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                inGroup.forEach { s ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(s.name, Modifier.weight(1f))
                        Switch(s.url !in vm.disabled, { vm.toggleSource(s) })
                    }
                }
            }
        }
        Text("Свои RSS-ленты", style = MaterialTheme.typography.titleLarge)
        vm.custom.forEach { s ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${s.name} · ${s.category}", Modifier.weight(1f))
                TextButton({ vm.removeSource(s) }) { Text("Удалить") }
            }
        }
        OutlinedTextField(name, { name = it }, label = { Text("Название") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(url, { url = it }, label = { Text("Адрес RSS") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(categories) { c -> FilterChip(category == c, { category = c }, { Text(c) }) }
        }
        Button({ vm.addSource(name, url, category); name = ""; url = "" }, enabled = name.isNotBlank() && url.isNotBlank()) {
            Text("Добавить")
        }
        vm.message?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    }
}
