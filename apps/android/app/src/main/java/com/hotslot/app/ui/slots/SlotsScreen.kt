package com.hotslot.app.ui.slots

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.hotslot.app.R
import com.hotslot.app.ui.theme.SlotsColor

/** Hito 1: esqueleto con los 5 slots fijos vacíos. Los datos reales llegan en el hito 2. */
@Composable
fun SlotsScreen() {
    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items((1..5).toList()) { n ->
            Box(
                Modifier.fillMaxWidth().height(72.dp)
                    .clip(RoundedCornerShape(16.dp)).background(SlotsColor.Arena).padding(16.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(stringResource(R.string.slot_number, n), style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}
