package nz.mckenzie.stacks

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import nz.mckenzie.stacks.ui.StacksRoot
import nz.mckenzie.stacks.ui.StacksViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: StacksViewModel = viewModel()
            StacksRoot(vm)
        }
    }
}
