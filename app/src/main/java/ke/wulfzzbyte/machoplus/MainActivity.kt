package ke.wulfzzbyte.machoplus

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import ke.wulfzzbyte.machoplus.ui.MachoApp
import ke.wulfzzbyte.machoplus.ui.theme.MachoPlusTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MachoPlusTheme { MachoApp() } }
    }
}
