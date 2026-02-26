package dall.app.omniflow.tv

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import dall.app.omniflow.core.model.DeviceType
import dall.app.omniflow.core.viewmodel.LocalFileViewModel
import dall.app.omniflow.core.viewmodel.ServerViewModel
import dall.app.omniflow.tv.ui.TvMainScreen
import dall.app.omniflow.tv.ui.theme.OmniFlowTvTheme

class TvActivity : ComponentActivity() {

    private val serverViewModel: ServerViewModel by viewModels()
    private val fileViewModel: LocalFileViewModel by viewModels()

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            fileViewModel.refresh()
            recreate() // Recargar la UI con los permisos concedidos
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        serverViewModel.deviceType = DeviceType.TV
        serverViewModel.notificationActivityClass = TvActivity::class.java

        setContent {
            OmniFlowTvTheme {
                TvMainScreen(
                    serverViewModel = serverViewModel,
                    fileViewModel = fileViewModel
                )
            }
        }

        checkAndRequestPermission()
    }

    private fun checkAndRequestPermission() {
        when {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.READ_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED -> {
                // Permiso ya concedido
            }
            else -> {
                requestPermissionLauncher.launch(Manifest.permission.READ_EXTERNAL_STORAGE)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        serverViewModel.checkNetworkStatus()
        fileViewModel.refresh()
    }
}
