package com.example.attendance.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.attendance.R
import com.example.attendance.data.local.AttendanceRecord
import com.example.attendance.ui.AttendanceViewModel
import com.example.attendance.ui.theme.StatusAbsent
import com.example.attendance.ui.theme.StatusLate
import com.example.attendance.ui.theme.StatusPresent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalyticsScreen(viewModel: AttendanceViewModel) {
    val records by viewModel.allRecords.collectAsState()

    val presentCount = records.count { it.status == AttendanceRecord.STATUS_PRESENT }
    val absentCount = records.count { it.status == AttendanceRecord.STATUS_ABSENT }
    val lateCount = records.count { it.status == AttendanceRecord.STATUS_LATE }
    val total = records.size

    val attendanceRate = if (total > 0) ((presentCount + lateCount).toFloat() / total * 100).toInt() else 0

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.analytics_title)) }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Overall Rate Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(R.string.attendance_rate),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "$attendanceRate%",
                        style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // Pie Chart Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(R.string.breakdown_chart),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    if (total == 0) {
                        Text(
                            text = stringResource(R.string.no_records_found),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    } else {
                        AttendancePieChart(
                            presentCount = presentCount,
                            absentCount = absentCount,
                            lateCount = lateCount,
                            total = total
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // Legend
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceAround
                        ) {
                            LegendItem(
                                label = stringResource(R.string.stat_present),
                                count = presentCount,
                                color = StatusPresent
                            )
                            LegendItem(
                                label = stringResource(R.string.stat_absent),
                                count = absentCount,
                                color = StatusAbsent
                            )
                            LegendItem(
                                label = stringResource(R.string.stat_late),
                                count = lateCount,
                                color = StatusLate
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AttendancePieChart(
    presentCount: Int,
    absentCount: Int,
    lateCount: Int,
    total: Int
) {
    val presentAngle = (presentCount.toFloat() / total) * 360f
    val absentAngle = (absentCount.toFloat() / total) * 360f
    val lateAngle = (lateCount.toFloat() / total) * 360f

    Canvas(modifier = Modifier.size(200.dp)) {
        var startAngle = -90f

        // Present Slice
        drawArc(
            color = StatusPresent,
            startAngle = startAngle,
            sweepAngle = presentAngle,
            useCenter = true,
            size = Size(size.width, size.height)
        )
        startAngle += presentAngle

        // Absent Slice
        drawArc(
            color = StatusAbsent,
            startAngle = startAngle,
            sweepAngle = absentAngle,
            useCenter = true,
            size = Size(size.width, size.height)
        )
        startAngle += absentAngle

        // Late Slice
        drawArc(
            color = StatusLate,
            startAngle = startAngle,
            sweepAngle = lateAngle,
            useCenter = true,
            size = Size(size.width, size.height)
        )
    }
}

@Composable
fun LegendItem(label: String, count: Int, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "$label: $count",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium
        )
    }
}