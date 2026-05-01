package dall.app.omniflow.tv

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.tv.material3.ExperimentalTvMaterial3Api
import dall.app.omniflow.core.model.DeviceType
import dall.app.omniflow.core.viewmodel.LocalFileViewModel
import dall.app.omniflow.core.viewmodel.ServerViewModel
import dall.app.omniflow.tv.ui.TvMainScreen
import dall.app.omniflow.tv.ui.theme.OmniFlowTvTheme
import androidx.tv.material3.Text
import dall.app.omniflow.core.R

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

        if (hasStoragePermission()) {
            setupMainContent()
        } else {
            requestStoragePermission()
        }
    }

    private fun hasStoragePermission(): Boolean {
        val permission = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_IMAGES // O READ_MEDIA_VIDEO/AUDIO según necesidad
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        return ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED
    }

    private fun requestStoragePermission() {
        val permission = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_IMAGES // O el permiso específico que necesites
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        requestPermissionLauncher.launch(permission)
    }

    private fun setupMainContent() {
        setContent {
            OmniFlowTvTheme {
                TvMainScreen(
                    serverViewModel = serverViewModel,
                    fileViewModel = fileViewModel
                )
            }
        }
    }

    @OptIn(ExperimentalTvMaterial3Api::class)
    private fun showPermissionDeniedContent() {
        setContent {
            OmniFlowTvTheme {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = stringResource(id = R.string.permission_denied_message))
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        serverViewModel.checkNetworkStatus()
        if (hasStoragePermission()) {
            fileViewModel.refresh()
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 101) { // Un código de solicitud que puedes definir
            if (hasStoragePermission()) {
                setupMainContent()
                fileViewModel.refresh()
            } else {
                showPermissionDeniedContent()
            }
        }
    }
}
