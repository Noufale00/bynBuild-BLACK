package com.blackmodifier.ultimate

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.blackmodifier.ultimate.ui.BlackModifierApp
import com.blackmodifier.ultimate.ui.theme.BlackModifierTheme
import com.blackmodifier.ultimate.viewmodel.ModifierViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: ModifierViewModel = viewModel()
            BlackModifierTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = BlackModifierTheme.colors.voidBlack) {
                    BlackModifierApp(viewModel = vm)
                }
            }
        }
    }
}
