package com.usxs.mote.android.ui

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Navigation shared by the Compose content and the native liquid-glass tab
 * bar that lives in MainActivity's FrameLayout.
 */
object MoteChrome {
    private val _selectedTab = MutableStateFlow(0)
    val selectedTab: StateFlow<Int> = _selectedTab.asStateFlow()

    private val _detail = MutableStateFlow<String?>(null)
    val detail: StateFlow<String?> = _detail.asStateFlow()

    private val _tabBarVisible = MutableStateFlow(true)
    val tabBarVisible: StateFlow<Boolean> = _tabBarVisible.asStateFlow()

    fun selectTab(index: Int) {
        _selectedTab.value = index.coerceIn(0, 4)
        _detail.value = null
    }

    fun openDetail(id: String) {
        _detail.value = id
    }

    fun closeDetail() {
        _detail.value = null
    }

    fun reset() {
        _detail.value = null
        _tabBarVisible.value = false
    }

    fun setTabBarVisible(visible: Boolean) {
        _tabBarVisible.value = visible
    }
}
