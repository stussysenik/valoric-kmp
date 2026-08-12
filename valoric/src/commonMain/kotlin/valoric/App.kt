package valoric

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun ValoricApp() {
    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            Text("valoric kernel online", Modifier.padding(24.dp))
        }
    }
}
