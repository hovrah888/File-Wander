package com.hovrah.filewander

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hovrah.filewander.data.filesystem.ManageStorageResult
import com.hovrah.filewander.ui.components.FileItemContainer
import com.hovrah.filewander.ui.components.StorageWarningBanner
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
                val context = LocalContext.current
                // для проверки доступа к MANAGE_EXTERNAL_STORAGE не перезагружая приложение полностью
                LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
                    viewModel.checkStorage()
                }

                //viewModel.changeSort(SortType.SIZE, SortOrder.DESCENDING)
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (state.manageStorage == ManageStorageResult.DENIED) {
                            StorageWarningBanner(
                                onClick = { // с помощью Intent, при нажатии на полосу открываются настройки (управление MANAGE_EXTERNAL_STORAGE)
                                    val intent = Intent(
                                        Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                                        Uri.fromParts(
                                            "package",
                                            context.packageName,
                                            null
                                        ) // для какого приложения
                                    )
                                    try {
                                        context.startActivity(intent)
                                    } catch (_: ActivityNotFoundException) {
                                        context.startActivity(
                                            Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
                                        )
                                    }
                                }
                            )
                        }

                        FileItemContainer(
                            files = state.files,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            onFileClick = {
                                viewModel.clickFile(it)
                            }
                        )
                    }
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