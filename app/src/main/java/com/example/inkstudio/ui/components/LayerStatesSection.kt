package com.example.inkstudio.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inkstudio.data.LayerTree
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.ui.theme.Jakarta
import com.example.inkstudio.ui.theme.Mono
import com.example.inkstudio.viewmodel.StudioUiState
import com.example.inkstudio.viewmodel.StudioViewModel

@Composable
fun LayerStatesSection(
    state: StudioUiState,
    vm: StudioViewModel,
    searchQuery: String,
    activeFilter: LayerTree.LayerFilter,
    surface2Color: Color,
    inkColor: Color,
    mutedColor: Color,
    lineColor: Color
) {
    val queryTypes: Set<NodeType> = when (activeFilter) {
        LayerTree.LayerFilter.ALL -> emptySet()
        LayerTree.LayerFilter.TEXT -> setOf(NodeType.TEXT)
        LayerTree.LayerFilter.SHAPE -> setOf(
            NodeType.RECT, NodeType.ELLIPSE, NodeType.POLYGON,
            NodeType.STAR, NodeType.PATH, NodeType.BLOB, NodeType.LINE
        )
        LayerTree.LayerFilter.BLOCK -> setOf(NodeType.COMPONENT)
        LayerTree.LayerFilter.MEDIA -> setOf(NodeType.IMAGE)
    }
    // Named layer states and rule-based visibility query.
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "LAYER STATES (${state.layerStates.size})",
            fontFamily = Mono,
            fontSize = 9.5.sp,
            letterSpacing = 0.6.sp,
            color = mutedColor
        )
        Box(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(surface2Color)
                .border(1.dp, lineColor, RoundedCornerShape(999.dp))
                .clickable { vm.saveLayerState() }
                .padding(horizontal = 12.dp)
                .testTag("layer_state_save"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Save state",
                fontFamily = Jakarta,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = inkColor
            )
        }
    }
    state.layerStates.forEach { st ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(surface2Color)
                .border(1.dp, lineColor, RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = st.name,
                modifier = Modifier
                    .weight(1f)
                    .clickable { vm.applyLayerState(st.id) }
                    .padding(vertical = 12.dp)
                    .testTag("layer_state_row_${st.id}"),
                fontFamily = Jakarta,
                fontSize = 12.sp,
                color = inkColor
            )
            Text(
                text = "Delete",
                modifier = Modifier
                    .clickable { vm.deleteLayerState(st.id) }
                    .padding(vertical = 12.dp, horizontal = 4.dp),
                fontFamily = Jakarta,
                fontSize = 11.sp,
                color = mutedColor
            )
        }
    }
    val query = com.example.inkstudio.model.LayerQuery(
        nameContains = searchQuery.takeIf { it.isNotBlank() },
        types = queryTypes
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(surface2Color)
            .border(1.dp, lineColor, RoundedCornerShape(12.dp))
            .clickable { vm.applyLayerQuery(query) }
            .testTag("layer_query_apply"),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "Query: hide layers that do not match",
            fontFamily = Jakarta,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = inkColor
        )
    }
}
