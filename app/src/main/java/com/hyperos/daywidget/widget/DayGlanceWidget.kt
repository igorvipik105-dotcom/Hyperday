package com.hyperos.daywidget.widget

import android.content.Context
import android.content.Intent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.*
import androidx.glance.action.ActionParameters
import androidx.glance.action.clickable
import androidx.glance.appwidget.*
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.layout.*
import androidx.glance.text.*
import androidx.glance.unit.ColorProvider
import com.hyperos.daywidget.MainActivity
import com.hyperos.daywidget.data.AppStorage
import com.hyperos.daywidget.domain.DayStateCalculator
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

class DayGlanceWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = DayGlanceWidget()
}

class ToggleSleepAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        AppStorage.toggleSleep(context)
        DayGlanceWidget().updateAll(context)
    }
}

class DayGlanceWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val prefs = AppStorage.load(context)
        val now = LocalDateTime.now()
        val state = DayStateCalculator.calculate(
            now = now,
            engGroup1 = prefs.engGroup1,
            techGroup1 = prefs.techGroup1,
            infoGroup = prefs.infoGroup,
            nextPlanTask = prefs.planTasks.firstOrNull()
        )
        val timeStr = now.format(DateTimeFormatter.ofPattern("HH:mm"))
        val cameraIntent = Intent(context, MainActivity::class.java).apply {
            putExtra("OPEN_CAMERA", true)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        provideContent {
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(ColorProvider(Color(0xFF0D0D0D)))
                    .cornerRadius(24.dp)
                    .padding(14.dp),
                verticalAlignment = Alignment.SpaceBetween
            ) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$timeStr · ${state.badge}",
                        style = TextStyle(
                            color = ColorProvider(Color(0xFFA0A0A0)),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = GlanceModifier.defaultWeight()
                    )
                    Box(
                        modifier = GlanceModifier
                            .background(ColorProvider(Color.White))
                            .cornerRadius(12.dp)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                            .clickable(actionStartActivity(cameraIntent))
                    ) {
                        Text(
                            text = "📷 AI",
                            style = TextStyle(
                                color = ColorProvider(Color.Black),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }

                Column {
                    Text(
                        text = state.title,
                        style = TextStyle(
                            color = ColorProvider(Color.White),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                    Spacer(GlanceModifier.height(2.dp))
                    Text(
                        text = state.subtitle,
                        style = TextStyle(
                            color = ColorProvider(Color(0xFFE0E0E0)),
                            fontSize = 12.sp
                        ),
                        maxLines = 1
                    )
                    Text(
                        text = state.nextLine,
                        style = TextStyle(
                            color = ColorProvider(Color(0xFF888888)),
                            fontSize = 11.sp
                        ),
                        maxLines = 1
                    )
                }

                Row(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .background(ColorProvider(Color(0xFF1A1A1A)))
                        .cornerRadius(14.dp)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "СОН: ${prefs.lastSleepSummary}",
                        style = TextStyle(
                            color = ColorProvider(Color(0xFFD0D0D0)),
                            fontSize = 11.sp
                        ),
                        maxLines = 1,
                        modifier = GlanceModifier.defaultWeight()
                    )
                    Box(
                        modifier = GlanceModifier
                            .background(ColorProvider(if (prefs.isSleeping) Color(0xFF333333) else Color.White))
                            .cornerRadius(10.dp)
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                            .clickable(actionRunCallback<ToggleSleepAction>())
                    ) {
                        Text(
                            text = if (prefs.isSleeping) "Проснулся" else "Лёг спать",
                            style = TextStyle(
                                color = ColorProvider(if (prefs.isSleeping) Color.White else Color.Black),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }
        }
    }
}
