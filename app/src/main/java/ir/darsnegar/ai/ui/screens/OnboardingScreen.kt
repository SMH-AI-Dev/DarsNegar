package ir.darsnegar.ai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ir.darsnegar.ai.core.Amber
import ir.darsnegar.ai.core.Cloud
import ir.darsnegar.ai.core.Navy
import ir.darsnegar.ai.core.Teal

@Composable
fun OnboardingScreen(
    existingName: String,
    existingSchool: String,
    existingGrade: Int = 5,
    onComplete: (String, String, Int, String) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(existingName) }
    var school by rememberSaveable { mutableStateOf(existingSchool) }
    var grade by rememberSaveable { mutableStateOf(existingGrade) }
    var classMenuOpen by remember { mutableStateOf(false) }
    var gender by rememberSaveable { mutableStateOf("نامشخص") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Navy, Color(0xFF13233F), Color(0xFF0C1530)),
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 26.dp, vertical = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(Teal.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.MenuBook,
                    contentDescription = null,
                    tint = Teal,
                    modifier = Modifier.size(48.dp),
                )
            }
            Spacer(Modifier.height(20.dp))
            Text(
                "درس‌نگار",
                style = MaterialTheme.typography.displaySmall,
                color = Cloud,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Text(
                "استودیوی هوشمند ویدیوی آموزشی برای معلم‌ها",
                style = MaterialTheme.typography.bodyMedium,
                color = Teal,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(34.dp))

            Text(
                "خوش آمدید! لطفاً نام خود را وارد کنید تا پروژه‌ها و گزارش‌هایتان با نام شما ثبت شود.",
                style = MaterialTheme.typography.bodyMedium,
                color = Cloud.copy(alpha = 0.92f),
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(22.dp))

            OutlinedTextField(
                colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                    focusedTextColor = androidx.compose.ui.graphics.Color.White,
                    unfocusedTextColor = androidx.compose.ui.graphics.Color.White,
                    cursorColor = androidx.compose.ui.graphics.Color.White,
                ),
                value = name,
                onValueChange = { name = it },
                label = { Text("نام و نام خانوادگی معلم") },
                leadingIcon = { Icon(Icons.Filled.School, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color.White),
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                    focusedTextColor = androidx.compose.ui.graphics.Color.White,
                    unfocusedTextColor = androidx.compose.ui.graphics.Color.White,
                    cursorColor = androidx.compose.ui.graphics.Color.White,
                ),
                value = school,
                onValueChange = { school = it },
                label = { Text("نام مدرسه (اختیاری)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color.White),
            )
            Spacer(Modifier.height(16.dp))

            Text("کلاس دورهٔ تحصیلی", style = MaterialTheme.typography.labelLarge, color = Cloud)
            Box(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                    focusedTextColor = androidx.compose.ui.graphics.Color.White,
                    unfocusedTextColor = androidx.compose.ui.graphics.Color.White,
                    cursorColor = androidx.compose.ui.graphics.Color.White,
                ),
                    value = grade.toString(),
                    onValueChange = { },
                    readOnly = true,
                    label = { Text("کلاس دورهٔ تحصیلی") },
                    trailingIcon = { Icon(Icons.Filled.ArrowDropDown, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth(),
                )
                DropdownMenu(
                    expanded = classMenuOpen,
                    onDismissRequest = { classMenuOpen = false },
                ) {
                    listOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12).forEach { level ->
                        DropdownMenuItem(
                            text = { Text("کلاس ${level}") },
                            onClick = { grade = level; classMenuOpen = false },
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            Text("جنسیت معلم", style = MaterialTheme.typography.labelLarge, color = Cloud)
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GenderChip("خانم", gender == "خانم") { gender = "خانم" }
                GenderChip("آقا", gender == "آقا") { gender = "آقا" }
                GenderChip("نامشخص", gender == "نامشخص") { gender = "نامشخص" }
            }

            Spacer(Modifier.height(22.dp))

            Button(
                onClick = { onComplete(name, school, grade, gender) },
                enabled = name.trim().length >= 2,
                modifier = Modifier.fillMaxWidth().height(54.dp),
            ) {
                Text("شروع کار با درس‌نگار", fontWeight = FontWeight.Bold)
            }

            Spacer(Modifier.height(10.dp))
            Text(
                "طراح ایده پرداز محقق اپ : سرکار خانم مهندس بالشی",
                style = MaterialTheme.typography.labelMedium,
                color = Amber,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun GenderChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(
                if (selected) Teal.copy(alpha = 0.20f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) Teal else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
