package ke.wulfzzbyte.machoplus.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val MachoColors = darkColorScheme(
    primary = Color(0xFFE4B84D), onPrimary = Color(0xFF211A09),
    secondary = Color(0xFFB7C3D0), background = Color(0xFF101114),
    surface = Color(0xFF191B20), surfaceVariant = Color(0xFF252932),
    onBackground = Color(0xFFF2F2F2), onSurface = Color(0xFFF2F2F2),
    onSurfaceVariant = Color(0xFFB6BBC4)
)

@Composable
fun MachoPlusTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = MachoColors, content = content)
}
