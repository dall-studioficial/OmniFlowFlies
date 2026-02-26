package dall.app.omniflow.wear.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material.Button
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Text
import dall.app.omniflow.wear.R

@Composable
fun WearAboutScreen(onClose: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "ℹ️",
            style = MaterialTheme.typography.title2,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colors.primary,
            modifier = Modifier.padding(bottom = 6.dp)
        )
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.title2,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier.padding(top = 6.dp)
        )
        Text(
            text = stringResource(R.string.about_version_label, "1.0.0"),
            style = MaterialTheme.typography.caption2,
            color = Color.White.copy(alpha = 0.7f),
            modifier = Modifier.padding(top = 2.dp)
        )
        Text(
            text = stringResource(R.string.about_description_es),
            style = MaterialTheme.typography.body2,
            color = Color.White,
            modifier = Modifier.padding(top = 8.dp)
        )
        Text(
            text = stringResource(R.string.about_tech_es),
            style = MaterialTheme.typography.caption1,
            color = Color.White.copy(alpha = 0.7f),
            modifier = Modifier.padding(top = 4.dp)
        )
        Text(
            text = stringResource(R.string.about_developer),
            style = MaterialTheme.typography.caption1,
            color = Color.White.copy(alpha = 0.7f),
            modifier = Modifier.padding(top = 6.dp)
        )
        Text(
            text = stringResource(R.string.about_contact),
            style = MaterialTheme.typography.caption1,
            color = Color.White.copy(alpha = 0.7f),
            modifier = Modifier.padding(top = 2.dp)
        )
        Button(onClick = onClose, modifier = Modifier.padding(top = 12.dp)) {
            Text(text = stringResource(R.string.action_close))
        }
    }
}
