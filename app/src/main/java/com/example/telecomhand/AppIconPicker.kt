package com.example.telecomhand

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * Couleur de l'icône sur l'écran d'accueil. Chaque teinte est un `activity-alias` du manifeste
 * (`.Icon<Id>`) ; un seul est actif à la fois. Les teintes reprennent la palette Handle.
 */
object AppIcon {
    data class Variant(val id: String, val label: String, val color: Color)

    val variants = listOf(
        Variant("Default", "Cyan", Color(0xFF22D3EE)),
        Variant("Violet", "Violet", Color(0xFF7C4DFF)),
        Variant("Ink", "Encre", Color(0xFF121620)),
        Variant("Amber", "Ambre", Color(0xFFF5B23D)),
        Variant("Emerald", "Émeraude", Color(0xFF0B8A5F)),
        Variant("Coral", "Corail", Color(0xFFD23A26)),
        Variant("Raspberry", "Framboise", Color(0xFFD6246E)),
        Variant("Cobalt", "Cobalt", Color(0xFF3355FF)),
    )

    private fun component(ctx: Context, id: String) = ComponentName(ctx.packageName, "com.example.telecomhand.Icon$id")

    fun current(ctx: Context): String = variants.firstOrNull { v ->
        val state = ctx.packageManager.getComponentEnabledSetting(component(ctx, v.id))
        if (v.id == "Default") state != PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        else state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED
    }?.id ?: "Default"

    fun select(ctx: Context, id: String) {
        val pm = ctx.packageManager
        // Active d'abord la nouvelle icône pour qu'il y en ait toujours une sur l'écran d'accueil.
        pm.setComponentEnabledSetting(component(ctx, id), PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP)
        variants.filter { it.id != id }.forEach {
            pm.setComponentEnabledSetting(component(ctx, it.id), PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppIconPicker() {
    val ctx = LocalContext.current
    var selected by remember { mutableStateOf(AppIcon.current(ctx)) }
    Surface(
        shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(14.dp)) {
            Text("Couleur de l'icône", fontWeight = FontWeight.SemiBold)
            Text(
                "Sur l'écran d'accueil. Le lanceur peut mettre quelques secondes à l'actualiser.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                Modifier.padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AppIcon.variants.forEach { v ->
                    val isOn = v.id == selected
                    Box(
                        Modifier.size(44.dp)
                            .background(v.color, RoundedCornerShape(12.dp))
                            .then(
                                if (isOn) Modifier.border(BorderStroke(3.dp, MaterialTheme.colorScheme.onSurface), RoundedCornerShape(12.dp))
                                else Modifier.border(BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), RoundedCornerShape(12.dp)),
                            )
                            .clickable(role = Role.RadioButton) {
                                if (!isOn) { AppIcon.select(ctx, v.id); selected = v.id }
                            }
                            .semantics { contentDescription = "Icône ${v.label}"; this.selected = isOn },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isOn) Icon(Icons.Rounded.Check, null, tint = if (v.id == "Amber" || v.id == "Default") Color(0xFF0B0E14) else Color.White)
                    }
                }
            }
        }
    }
}
