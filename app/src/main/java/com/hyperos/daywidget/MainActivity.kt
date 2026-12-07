package com.hyperos.daywidget

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.appwidget.updateAll
import com.hyperos.daywidget.ai.GeminiClient
import com.hyperos.daywidget.data.AppStorage
import com.hyperos.daywidget.data.UserPrefs
import com.hyperos.daywidget.widget.BellAlarmScheduler
import com.hyperos.daywidget.widget.DayGlanceWidget
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        BellAlarmScheduler.scheduleNextBell(this)
        val autoOpenCamera = intent?.getBooleanExtra("OPEN_CAMERA", false) == true

        setContent {
            HyperDayApp(autoOpenCamera = autoOpenCamera)
        }
    }
}

@Composable
fun HyperDayApp(autoOpenCamera: Boolean) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var prefs by remember { mutableStateOf(UserPrefs()) }
    var tabIndex by remember { mutableIntStateOf(0) }

    var capturedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var promptText by remember { mutableStateOf("") }
    var aiResponse by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var requestCounter by remember { mutableIntStateOf(0) }

    fun analyzeNewBitmap(bmp: Bitmap?) {
        capturedBitmap = bmp
        aiResponse = ""
        val reqId = ++requestCounter
        isLoading = true
        scope.launch {
            val res = GeminiClient.ask(prefs.apiKey, prefs.modelName, promptText, bmp)
            if (reqId == requestCounter) {
                aiResponse = res
                isLoading = false
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicturePreview()
    ) { bmp ->
        if (bmp != null) analyzeNewBitmap(bmp)
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            val bmp = if (Build.VERSION.SDK_INT >= 28) {
                ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri))
            } else {
                @Suppress("DEPRECATION")
                MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
            }
            analyzeNewBitmap(bmp)
        }
    }

    LaunchedEffect(Unit) {
        prefs = AppStorage.load(context)
        DayGlanceWidget().updateAll(context)
        if (autoOpenCamera) {
            cameraLauncher.launch(null)
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color(0xFF0A0A0A),
        contentColor = Color.White
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            Text("HYPERDAY // OS", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("ИИ / Фото", "План дня", "Настройки").forEachIndexed { idx, label ->
                    Button(
                        onClick = { tabIndex = idx },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (tabIndex == idx) Color.White else Color(0xFF1A1A1A),
                            contentColor = if (tabIndex == idx) Color.Black else Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            when (tabIndex) {
                0 -> {
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { cameraLauncher.launch(null) },
                                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("📸 Сфоткать", fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = { galleryLauncher.launch("image/*") },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1F1F1F), contentColor = Color.White),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Галерея")
                            }
                        }

                        if (capturedBitmap != null) {
                            Spacer(Modifier.height(12.dp))
                            Image(
                                bitmap = capturedBitmap!!.asImageBitmap(),
                                contentDescription = null,
                                modifier = Modifier.fillMaxWidth().height(180.dp)
                            )
                        }

                        Spacer(Modifier.height(12.dp))
                        OutlinedTextField(
                            value = promptText,
                            onValueChange = { promptText = it },
                            placeholder = { Text("Вопрос или уточнение...", color = Color.Gray) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = { analyzeNewBitmap(capturedBitmap) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Отправить запрос", fontWeight = FontWeight.Bold)
                        }

                        Spacer(Modifier.height(16.dp))
                        if (isLoading) {
                            Text("Решаю задание...", color = Color.LightGray)
                        } else if (aiResponse.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFF161616), RoundedCornerShape(14.dp))
                                    .padding(14.dp)
                            ) {
                                Text(aiResponse, color = Color.White, fontSize = 14.sp)
                            }
                        }
                    }
                }

                1 -> {
                    var newTask by remember { mutableStateOf("") }
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = newTask,
                                onValueChange = { newTask = it },
                                placeholder = { Text("Например: 16:00 QA / Python", color = Color.Gray) },
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    scope.launch {
                                        AppStorage.addTask(context, newTask)
                                        newTask = ""
                                        prefs = AppStorage.load(context)
                                        DayGlanceWidget().updateAll(context)
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black)
                            ) {
                                Text("+")
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        if (prefs.planTasks.isEmpty()) {
                            Text("План дня пуст. Добавь свои задачи выше.", color = Color.Gray, fontSize = 13.sp)
                        } else {
                            prefs.planTasks.forEach { task ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                        .background(Color(0xFF161616), RoundedCornerShape(10.dp))
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(task, modifier = Modifier.weight(1f))
                                    TextButton(onClick = {
                                        scope.launch {
                                            AppStorage.removeTask(context, task)
                                            prefs = AppStorage.load(context)
                                            DayGlanceWidget().updateAll(context)
                                        }
                                    }) {
                                        Text("✕", color = Color.Gray)
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    var keyInput by remember(prefs.apiKey) { mutableStateOf(prefs.apiKey) }
                    var modelInput by remember(prefs.modelName) { mutableStateOf(prefs.modelName) }
                    var eng1 by remember(prefs.engGroup1) { mutableStateOf(prefs.engGroup1) }
                    var tech1 by remember(prefs.techGroup1) { mutableStateOf(prefs.techGroup1) }
                    var infoG by remember(prefs.infoGroup) { mutableStateOf(prefs.infoGroup) }

                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        Text("Gemini API Key (Google AI Studio):", fontSize = 12.sp, color = Color.Gray)
                        OutlinedTextField(
                            value = keyInput,
                            onValueChange = { keyInput = it },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(10.dp))
                        Text("Модель (например gemini-2.5-flash или gemini-2.5-pro):", fontSize = 12.sp, color = Color.Gray)
                        OutlinedTextField(
                            value = modelInput,
                            onValueChange = { modelInput = it },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = eng1, onCheckedChange = { eng1 = it })
                            Text("Английский: 1 подгруппа (каб. 110)")
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = tech1, onCheckedChange = { tech1 = it })
                            Text("Труд: 1 подгруппа (каб. 103)")
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = infoG, onCheckedChange = { infoG = it })
                            Text("Пт 2-й / Ср 5-й урок: Информатика (каб. 112)")
                        }
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = {
                                scope.launch {
                                    AppStorage.saveSettings(context, keyInput, modelInput, eng1, tech1, infoG)
                                    prefs = AppStorage.load(context)
                                    DayGlanceWidget().updateAll(context)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Сохранить настройки", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
