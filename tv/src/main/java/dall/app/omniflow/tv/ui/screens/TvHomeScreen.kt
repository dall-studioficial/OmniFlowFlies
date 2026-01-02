package dall.app.omniflow.tv.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import dall.app.omniflow.core.utils.StorageUtils
import dall.app.omniflow.tv.R

/**
 * Pantalla Home para TV con accesos rápidos y información de almacenamiento.
 * Diseño idéntico al modo tablet de Mobile, adaptado para navegación con D-pad.
 */
@Composable
fun TvHomeScreen(
    onNavigateToImages: () -> Unit,
    onNavigateToVideos: () -> Unit,
    onNavigateToDocuments: () -> Unit,
    onNavigateToServer: () -> Unit
) {
    val context = LocalContext.current
    
    // Obtener información real del almacenamiento
    val internalStorage = remember { StorageUtils.getInternalStorageInfo(context) }
    val externalStorage = remember { StorageUtils.getExternalStorageInfo() }
    val ramInfo = remember { StorageUtils.getRamInfo(context) }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF1A1A2E))
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 48.dp, vertical = 24.dp)
    ) {
        // Título
        Text(
            text = stringResource(R.string.nav_home),
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier.padding(bottom = 24.dp)
        )
        
        // Información de almacenamiento
        TvStorageInfoCard(
            title = internalStorage.name,
            free = internalStorage.freeFormatted,
            total = internalStorage.totalFormatted,
            progress = internalStorage.usagePercent
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        TvStorageInfoCard(
            title = externalStorage.name,
            free = externalStorage.freeFormatted,
            total = externalStorage.totalFormatted,
            progress = externalStorage.usagePercent
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        TvStorageInfoCard(
            title = ramInfo.name,
            free = ramInfo.freeFormatted,
            total = ramInfo.totalFormatted,
            progress = ramInfo.usagePercent
        )
        
        Spacer(modifier = Modifier.height(32.dp))
        
        // Sección LIBRARIES
        Text(
            text = stringResource(R.string.category_libraries),
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White.copy(alpha = 0.6f),
            modifier = Modifier.padding(bottom = 16.dp)
        )
        
        // Primera fila de accesos rápidos
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            TvQuickAccessButton(
                icon = Icons.Default.Image,
                label = stringResource(R.string.nav_images),
                onClick = onNavigateToImages,
                modifier = Modifier.weight(1f)
            )
            TvQuickAccessButton(
                icon = Icons.Default.VideoLibrary,
                label = stringResource(R.string.nav_videos),
                onClick = onNavigateToVideos,
                modifier = Modifier.weight(1f)
            )
            TvQuickAccessButton(
                icon = Icons.Default.Description,
                label = stringResource(R.string.nav_documents),
                onClick = onNavigateToDocuments,
                modifier = Modifier.weight(1f)
            )
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // Segunda fila de accesos rápidos
        // Los Spacers con weight mantienen la proporción del diseño tablet
        // donde los botones tienen el mismo ancho en ambas filas
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            TvQuickAccessButton(
                icon = Icons.Default.Cloud,
                label = stringResource(R.string.nav_server),
                onClick = onNavigateToServer,
                modifier = Modifier.weight(1f)
            )
            // Spacers para mantener el diseño equilibrado (3 columnas como en fila 1)
            Spacer(modifier = Modifier.weight(1f))
            Spacer(modifier = Modifier.weight(1f))
        }
        
        Spacer(modifier = Modifier.height(24.dp))
    }
}

/**
 * Tarjeta de información de almacenamiento para TV.
 */
@Composable
private fun TvStorageInfoCard(
    title: String,
    free: String,
    total: String,
    progress: Float
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF2A2A3E).copy(alpha = 0.7f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = title,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White
            )
            
            Spacer(modifier = Modifier.height(12.dp))
            
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = Color(0xFF00D9FF),
                trackColor = Color(0xFF1A1A2E),
            )
            
            Spacer(modifier = Modifier.height(12.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.storage_free, free),
                    fontSize = 14.sp,
                    color = Color.White.copy(alpha = 0.7f)
                )
                Text(
                    text = stringResource(R.string.storage_total, total),
                    fontSize = 14.sp,
                    color = Color.White.copy(alpha = 0.7f)
                )
            }
        }
    }
}

/**
 * Botón de acceso rápido para TV con navegación por D-pad.
 */
@Composable
private fun TvQuickAccessButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isFocused by remember { mutableStateOf(false) }
    
    val backgroundColor = if (isFocused) {
        Color(0xFF00D9FF).copy(alpha = 0.15f)
    } else {
        Color(0xFF2A2A3E).copy(alpha = 0.5f)
    }
    
    val borderColor = if (isFocused) {
        Color.White
    } else {
        Color.Transparent
    }
    
    val iconColor = if (isFocused) {
        Color(0xFF00D9FF)
    } else {
        Color.White.copy(alpha = 0.7f)
    }
    
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(backgroundColor)
            .border(
                width = if (isFocused) 2.dp else 0.dp,
                color = borderColor,
                shape = RoundedCornerShape(12.dp)
            )
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .onKeyEvent { event ->
                if (event.type == KeyEventType.KeyUp &&
                    (event.key == Key.Enter || event.key == Key.DirectionCenter)
                ) {
                    onClick()
                    true
                } else false
            }
            .padding(vertical = 20.dp, horizontal = 16.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            modifier = Modifier.size(48.dp),
            tint = iconColor
        )
        
        Spacer(modifier = Modifier.height(12.dp))
        
        Text(
            text = label,
            fontSize = 16.sp,
            fontWeight = if (isFocused) FontWeight.Bold else FontWeight.Normal,
            color = Color.White
        )
    }
}
