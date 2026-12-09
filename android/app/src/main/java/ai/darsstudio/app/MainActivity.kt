package ai.darsstudio.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); setContent { DarsStudioHome() } }
}

@Composable
fun DarsStudioHome() {
    MaterialTheme {
        Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("درس‌استودیو", style = MaterialTheme.typography.headlineLarge)
            Text("استودیوی هوشمند تولید محتوای آموزشی")
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("پایه پنجم ابتدایی", style = MaterialTheme.typography.titleLarge)
                    Text("ایجاد و مدیریت پروژه‌های آموزشی")
                    Button(onClick = { /* Stage 2: project creation flow */ }) { Text("ایجاد پروژه جدید") }
                }
            }
            Text("موتورهای محلی: Ollama · LM Studio · Local TTS")
            Text("پروژه‌های اخیر: هنوز پروژه‌ای ساخته نشده است")
        }
    }
}
