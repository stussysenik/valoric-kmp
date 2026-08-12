package valoric

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import valoric.sample.SampleApp
import valoric.ui.theme.ValoricTheme
import valoric.ui.workspace.Workspace

@Composable
fun ValoricApp() {
    ValoricTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            Workspace(SampleApp.build())
        }
    }
}
