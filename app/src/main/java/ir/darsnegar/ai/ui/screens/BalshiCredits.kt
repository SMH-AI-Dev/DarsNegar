package ir.darsnegar.ai.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun BalshiCredits() {
    Card(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp)) {
        Column(Modifier.padding(16.dp)) {
            Text("سرکار خانم مهندس بالشی", style = MaterialTheme.typography.titleMedium)
            Text("ایده‌پرداز، طراح بصری، طراح تجربه کاربری، مدیر هنری، مشاور طراحی حرکت")
            Text("Eng. Ms. Balshi", style = MaterialTheme.typography.titleMedium)
            Text("Ideator, Visual Designer, UX Designer, Art Director, Motion Design Consultant")
        }
    }
}
