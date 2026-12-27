package com.hovrah.filewander

import android.annotation.SuppressLint
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hovrah.filewander.ui.components.FileItemContainer
import com.hovrah.filewander.ui.theme.FileWanderTheme
import com.hovrah.filewander.viewmodel.MainViewModel
import com.hovrah.filewander.viewmodel.SortOrder
import com.hovrah.filewander.viewmodel.SortType
import dagger.hilt.android.AndroidEntryPoint
@AndroidEntryPoint // разрешает в этом классе получать зависимости через hilt (то есть, во всем MainActivity)
class MainActivity : ComponentActivity() {
    @SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FileWanderTheme {
                val viewModel: MainViewModel = hiltViewModel()
                val state by viewModel.state.collectAsStateWithLifecycle()

                // для проверки доступа к MANAGE_EXTERNAL_STORAGE не перезагружая приложение полностью
                LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
                    viewModel.checkStorage()
                }

                //viewModel.changeSort(SortType.SIZE, SortOrder.DESCENDING)
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    FileItemContainer(
                        files = state.files,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        onFileClick = {
                            viewModel.clickFile(it)
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    Text(
        text = "Hello $name!",
        modifier = modifier
    )
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    FileWanderTheme {
        Greeting("Android")
    }
}