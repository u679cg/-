package com.example.kpappercutting.ui.features.culture

import com.example.kpappercutting.R
import com.example.kpappercutting.data.model.CultureEra
import com.example.kpappercutting.data.model.CulturePattern
import com.example.kpappercutting.data.model.CultureTechnique

data class CultureUiState(
    val bannerResId: Int = R.drawable.banner_1,
    val bannerUrl: String? = null,
    val eras: List<CultureEra> = emptyList(),
    val selectedEraIndex: Int = 2,
    val techniques: List<CultureTechnique> = emptyList(),
    val patterns: List<CulturePattern> = emptyList()
) {
    val selectedEra: CultureEra?
        get() = eras.getOrNull(selectedEraIndex) ?: eras.firstOrNull()
}
