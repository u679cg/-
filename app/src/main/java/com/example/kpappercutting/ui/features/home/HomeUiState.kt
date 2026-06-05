// 该文件用于定义首页的 UI 状态，集中管理页面渲染所需的数据快照。
package com.example.kpappercutting.ui.features.home

import com.example.kpappercutting.data.model.OfficialInfoCategories
import com.example.kpappercutting.data.model.OfficialInfoItem

data class HomeUiState(
    val isLoading: Boolean = false,
    val quickActions: List<String> = emptyList(),
    val bannerUrls: List<String> = emptyList(),
    val isLoadingOfficialInfo: Boolean = false,
    val officialInfoItems: List<OfficialInfoItem> = emptyList(),
    val selectedOfficialInfoCategory: String = OfficialInfoCategories.first().key,
    val officialInfoError: String? = null
){
    val selectedOfficialInfo: OfficialInfoItem?
        get() = officialInfoItems.firstOrNull { it.category == selectedOfficialInfoCategory }
}
