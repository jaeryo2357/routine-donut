package dev.routinedonut.designsystem.component

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.*
import dev.routinedonut.R
import dev.routinedonut.designsystem.theme.*

@Composable
fun PageHeader(title: String, close: () -> Unit, trailing: @Composable () -> Unit = {}) {
    Box(Modifier.fillMaxWidth().heightIn(min = 56.dp), contentAlignment = Alignment.Center) {
        IconButton(close, Modifier.align(Alignment.CenterStart)) {
            Icon(Icons.Default.Close, stringResource(R.string.close))
        }
        Text(title, fontWeight = semi, fontSize = 16.sp)
        Box(Modifier.align(Alignment.CenterEnd)) { trailing() }
    }
}

@Composable
fun PrimaryAction(text: String, enabled: Boolean, action: () -> Unit) {
    Button(
        action,
        Modifier.fillMaxWidth().padding(vertical = 10.dp).heightIn(min = 54.dp),
        enabled = enabled,
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White),
    ) {
        Text(text, fontFamily = appFont, fontWeight = semi, fontSize = 16.sp)
    }
}
