package com.example.kpappercutting.ui.features.culture.jingdianwenyang

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.kpappercutting.R
import com.example.kpappercutting.data.model.CulturePattern
import com.example.kpappercutting.ui.NoRippleIconButton
import com.example.kpappercutting.ui.features.culture.CultureViewModel
import com.example.kpappercutting.ui.noRippleClickable
import com.example.kpappercutting.ui.theme.BackgroundCream

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PatternListScreen(
    viewModel: CultureViewModel = viewModel(),
    onBack: () -> Unit,
    onPatternClick: (CulturePattern) -> Unit
) {
    val patterns = viewModel.uiState.patterns

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "经典纹样",
                        color = Color(0xFF3D3D3D),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    NoRippleIconButton(onClick = onBack) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_back),
                            contentDescription = "返回",
                            tint = Color(0xFF777777)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = BackgroundCream),
                windowInsets = WindowInsets.statusBars
            )
        },
        containerColor = BackgroundCream
    ) { paddingValues ->
        if (patterns.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "暂无纹样",
                    color = Color(0xFF8A7A67),
                    fontSize = 16.sp
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .background(BackgroundCream),
                contentPadding = PaddingValues(horizontal = 28.dp, vertical = 26.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(30.dp)
            ) {
                items(patterns) { pattern ->
                    PatternGridItem(
                        pattern = pattern,
                        onClick = { onPatternClick(pattern) }
                    )
                }
            }
        }
    }
}

@Composable
private fun PatternGridItem(
    pattern: CulturePattern,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier.noRippleClickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            painter = painterResource(id = pattern.iconResId),
            contentDescription = pattern.title,
            modifier = Modifier.size(68.dp),
            contentScale = ContentScale.Fit
        )
        Text(
            text = pattern.title,
            color = Color(0xFF616161),
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 12.dp)
        )
    }
}
