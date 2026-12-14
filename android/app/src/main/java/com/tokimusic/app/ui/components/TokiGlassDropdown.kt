package com.tokimusic.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.tokimusic.app.ui.theme.LocalTokiSheetGlass
import com.tokimusic.app.ui.theme.tokiSheetButtonGlass
import dev.chrisbanes.haze.HazeState

/** The system menu handles anchor placement, overflow, focus, and back dismissal.
 * Inside it, the menu uses the floating sheets' rounded, real-source frost. */
@Composable
internal fun <T> TokiGlassDropdown(
    expanded: Boolean,
    onDismiss: () -> Unit,
    options: List<T>,
    selected: T,
    optionLabel: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    hazeState: HazeState? = null,
) {
    val sheet = LocalTokiSheetGlass.current
    val scheme = MaterialTheme.colorScheme
    val frostSource = hazeState ?: sheet?.hazeState
    val radius = RoundedCornerShape(34.dp)
    val accent = sheet?.accentColor ?: scheme.primaryContainer
    val accentInk = sheet?.accentOnColor ?: scheme.onPrimaryContainer
    val bodyInk = sheet?.contentColor ?: scheme.onSurface
    val frost = if (frostSource != null) {
        Modifier.tokiSheetButtonGlass(frostSource, sheet?.veilColor ?: scheme.surfaceContainerHigh, radius)
    } else {
        Modifier.clip(radius).background(scheme.surfaceContainerHigh)
    }

    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        offset = DpOffset(0.dp, 2.dp),
        shape = radius,
        containerColor = Color.Transparent,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Column(
            Modifier.width(190.dp).then(frost).selectableGroup().padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            for (option in options) {
                val isSelected = option == selected
                Box(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (isSelected) accent else Color.Transparent)
                        .selectable(selected = isSelected, role = Role.RadioButton) {
                            onDismiss()
                            onSelect(option)
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    TokiText(
                        optionLabel(option),
                        style = MaterialTheme.typography.labelLarge,
                        textAlign = TextAlign.Center,
                        color = if (isSelected) accentInk else bodyInk,
                    )
                }
            }
        }
    }
}
