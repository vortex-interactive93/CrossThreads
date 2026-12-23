package com.crossthreads.bible.ui.common

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun rememberScriptoriumScrollConnection(
    sheetState: SheetState? = null,
    coroutineScope: CoroutineScope? = null
): NestedScrollConnection {
    return remember(sheetState, coroutineScope) {
        object : NestedScrollConnection {
            private var isExpanding = false

            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (sheetState != null && coroutineScope != null && available.y < 0f) {
                    if (sheetState.currentValue == SheetValue.PartiallyExpanded && !isExpanding) {
                        isExpanding = true
                        coroutineScope.launch {
                            try {
                                sheetState.expand()
                            } finally {
                                isExpanding = false
                            }
                        }
                        return Offset(0f, available.y)
                    }
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                return available
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Modifier.scriptoriumScrollStabilizer(
    sheetState: SheetState? = null,
    coroutineScope: CoroutineScope? = null
): Modifier {
    val connection = rememberScriptoriumScrollConnection(sheetState, coroutineScope)
    return this.nestedScroll(connection)
}
