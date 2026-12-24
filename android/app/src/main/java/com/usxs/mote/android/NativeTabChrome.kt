package com.usxs.mote.android

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.liquidglass.LiquidGlassTabBar
import com.example.liquidglass.LiquidGlassView
import com.usxs.mote.android.ui.MoteChrome
import kotlinx.coroutines.launch

/**
 * 原生液态玻璃底栏。Compose 负责页面内容，这一层只负责底栏，
 * 这样 LiquidGlassView 能拿到真实的屏幕背景做折射，而不是 Compose 里的空快照。
 */
class NativeTabChrome(context: Context) : FrameLayout(context) {

    private val bar = LiquidGlassTabBar(context)
    private val droplet = bar.getChildAt(1) as? LiquidGlassView
    private val barFill = View(context).apply {
        isClickable = false
        isFocusable = false
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
    }
    // 对齐 iOS TabView 系统角标：16pt 高、红底白字、无阴影、胶囊/圆形自适应。
    private val badge = TextView(context).apply {
        gravity = Gravity.CENTER
        setTextColor(Color.WHITE)
        textSize = 10f
        setTypeface(typeface, android.graphics.Typeface.BOLD)
        includeFontPadding = false
        minWidth = dp(16)
        minimumWidth = dp(16)
        minHeight = dp(16)
        minimumHeight = dp(16)
        setPadding(dp(4), 0, dp(4), 0)
        background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(8).toFloat()
            setColor(0xFFFF3B30.toInt())
        }
        visibility = View.GONE
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
    }
    private var dark = false
    private var reviewCount = 0
    private var tabBarVisible = true

    init {
        clipChildren = false
        clipToPadding = false
        setBackgroundColor(Color.TRANSPARENT)

        val barWidth = minOf(
            resources.displayMetrics.widthPixels - dp(16),
            dp(560),
        )
        val barParams = LayoutParams(
            barWidth,
            dp(64),
            Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL,
        ).apply {
            bottomMargin = dp(8)
        }
        bar.layoutParams = barParams
        bar.cornerRadius = dp(28).toFloat()
        bar.enableDynamicBackground = true
        bar.enableShadow = false
        bar.enableEdgeHighlight = true
        bar.edgeHighlightOpacity = 45f
        bar.edgeHighlightBorderWidth = dp(1).toFloat()
        bar.enableBackdropBlur = true
        // 库的 blurAmount 是 0–0.25 级的系数（内部再乘 32），不是 px；
        // saturation 是百分比（140 = 1.4×）。之前误传 10f / 1.08f 导致
        // 背景被 300+px 模糊并几乎去色，整条玻璃退化成一块灰板。
        bar.blurAmount = 0.45f
        bar.saturation = 125f
        bar.enableAdaptiveTint = false
        bar.enablePressEffect = false
        // 底栏是 64dp 的小控件，按默认 48/160px 的透镜几何会整条都是折射带，
        // 文字和卡片被放大成扭曲色块。收到 iOS 小胶囊的尺度。
        bar.bevelWidth = dp(10).toFloat()
        bar.refractionHeight = dp(6).toFloat()
        bar.dispersionStrength = 0.02f
        bar.elasticity = 0.22f
        bar.useHardwareBlurWhenPossible = true
        bar.setTabs(
            listOf(
                LiquidGlassTabBar.TabItem("仪表盘", icon(R.drawable.ic_tab_dashboard)),
                LiquidGlassTabBar.TabItem("内容", icon(R.drawable.ic_tab_content)),
                LiquidGlassTabBar.TabItem("瞬间", icon(R.drawable.ic_tab_moment)),
                LiquidGlassTabBar.TabItem("审核", icon(R.drawable.ic_tab_review)),
                LiquidGlassTabBar.TabItem("更多", icon(R.drawable.ic_tab_more)),
            )
        )
        // 模拟器/无 GPU 的容器上透镜会退化成透明；真机保留库的原生玻璃，
        // 只在模拟器里加磨砂底层兜底，避免把真机的折射和边缘高光一起盖掉。
        if (isEmulator()) {
            bar.addView(barFill, 0, FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT,
            ))
        }
        bar.selectedIndex = MoteChrome.selectedTab.value
        bar.onTabSelected = { index ->
            MoteChrome.selectTab(index)
            styleTabs(!dark)
        }
        bar.glassAppearanceListener = { overLight ->
            if (dark != !overLight) {
                // 让玻璃在深浅背景上都能保持可读性，不改变页面主题。
                bar.selectedTintColor = if (overLight) LIGHT_ACCENT else DARK_ACCENT
            }
            Unit
        }
        addView(bar)
        addView(
            badge,
            LayoutParams(
                LayoutParams.WRAP_CONTENT,
                dp(16),
                Gravity.TOP or Gravity.START,
            ),
        )
        bar.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> positionBadge() }

        droplet?.apply {
            // 选中胶囊只做一块轻磨砂底，不折射标签文字/图标，
            // 否则 26dp 图标会被透镜放大成色块。
            enableBackdropBlur = false
            enableShadow = false
            enablePressEffect = false
            enableEdgeHighlight = true
            edgeHighlightOpacity = 55f
            refractionHeight = 0f
            dispersionStrength = 0f
            bevelWidth = dp(8).toFloat()
            cornerRadius = dp(22).toFloat()
            glassTint = 0x40FFFFFF
            overLight = false
        }

        ViewCompat.setOnApplyWindowInsetsListener(this) { view, insets ->
            val bottom = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom
            view.setPadding(dp(12), 0, dp(12), dp(8) + bottom)
            insets
        }

        applyPalette(false)

        val activity = context as? androidx.activity.ComponentActivity
        activity?.lifecycleScope?.launch {
            activity.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    MoteChrome.selectedTab.collect { index ->
                        if (bar.selectedIndex != index) bar.selectedIndex = index
                    }
                }
                launch {
                    MoteChrome.tabBarVisible.collect { visible ->
                        tabBarVisible = visible
                        if (visible) {
                            bar.visibility = View.VISIBLE
                            bar.animate()
                                .alpha(1f)
                                .translationY(0f)
                                .setDuration(180)
                                .start()
                        } else {
                            // 透明但仍在的 bar 会拦截底部点击（编辑器键盘、详情页回复框）。
                            bar.visibility = View.GONE
                            bar.alpha = 0f
                            bar.translationY = dp(24).toFloat()
                        }
                        updateBadgeVisibility()
                        isClickable = !visible
                    }
                }
            }
        }
    }

    fun setReviewBadge(count: Int) {
        reviewCount = count.coerceAtLeast(0)
        badge.text = if (reviewCount > 99) "99+" else reviewCount.toString()
        updateBadgeVisibility()
        post { positionBadge() }
    }

    private fun updateBadgeVisibility() {
        badge.visibility = if (tabBarVisible && reviewCount > 0) View.VISIBLE else View.GONE
    }

    private fun positionBadge() {
        if (badge.visibility != View.VISIBLE || bar.width <= 0) return
        val row = (0 until bar.childCount)
            .map { bar.getChildAt(it) }
            .filterIsInstance<LinearLayout>()
            .firstOrNull { it.childCount == 5 }
            ?: return
        val reviewTab = row.getChildAt(3) as? LinearLayout ?: return
        val icon = reviewTab.getChildAt(0) ?: return
        val barLoc = IntArray(2).also { bar.getLocationInWindow(it) }
        val ownLoc = IntArray(2).also { getLocationInWindow(it) }
        val iconLoc = IntArray(2).also { icon.getLocationInWindow(it) }
        val badgeWidth = badge.width.takeIf { it > 0 } ?: dp(16)
        val x = (barLoc[0] - ownLoc[0]) + (iconLoc[0] - barLoc[0]) +
            icon.width / 2 + dp(6) - badgeWidth / 2
        val y = (barLoc[1] - ownLoc[1]) + (iconLoc[1] - barLoc[1]) -
            dp(5)
        badge.x = x.toFloat()
        badge.y = y.toFloat()
    }

    fun attachBackdrop(source: View) {
        bar.backdropSource = source
        bar.refreshAccessibilityState()
    }

    fun applyPalette(isDark: Boolean) {
        dark = isDark
        bar.selectedTintColor = if (isDark) DARK_ACCENT else LIGHT_ACCENT
        // 浅色下 baseTint 已是 14% 白；再补一层轻白即可，不能沿用 20% 黑
        // 的 overLight 染色，否则暖白背景会被压成灰色玻璃。
        bar.glassTint = if (isDark) 0x1A100E0C else 0x1AFFFFFF
        droplet?.glassTint = if (isDark) 0x26FFFFFF else 0x40FFFFFF
        // 模拟器/部分 GPU 上透镜背景模糊会退化成纯透明，文字会从底栏透出来；
        // 用一层高不透明磨砂底保证可读性，玻璃边缘和选中胶囊仍由库渲染。
        barFill.background = GradientDrawable().apply {
            cornerRadius = dp(28).toFloat()
            setColor(if (isDark) 0xD9100E0C.toInt() else 0xD9F7F2EA.toInt())
            setStroke(dp(1), if (isDark) 0x33FFFFFF else 0x66FFFFFF)
        }
        bar.overLight = false
        styleTabs(!isDark)
        bar.refreshAccessibilityState()
    }

    /**
     * LiquidGlassTabBar 的 overLight 只控制玻璃本体，且会带来 20% 黑染色；
     * 这里保持玻璃本体为透白，仅把前景文字/图标切成深色，得到 iOS 浅色玻璃观感。
     */
    private fun styleTabs(overLight: Boolean) {
        val row = (0 until bar.childCount)
            .map { bar.getChildAt(it) }
            .filterIsInstance<LinearLayout>()
            .firstOrNull { it.childCount == 5 }
            ?: return
        val normal = if (overLight) 0xA6000000.toInt() else 0xB8FFFFFF.toInt()
        val selected = bar.selectedIndex
        for (index in 0 until row.childCount) {
            val tab = row.getChildAt(index) as? LinearLayout ?: continue
            val color = if (index == selected) {
                if (overLight) LIGHT_ACCENT else DARK_ACCENT
            } else {
                normal
            }
            for (i in 0 until tab.childCount) {
                when (val child = tab.getChildAt(i)) {
                    is ImageView -> child.imageTintList = ColorStateList.valueOf(color)
                    is TextView -> child.setTextColor(color)
                }
            }
        }
    }

    private fun icon(res: Int) = ContextCompat.getDrawable(context, res)

    private fun isEmulator(): Boolean =
        Build.FINGERPRINT.startsWith("generic") ||
            Build.FINGERPRINT.contains("emulator") ||
            Build.MODEL.contains("google_sdk") ||
            Build.MODEL.contains("Emulator") ||
            Build.MODEL.contains("Android SDK built for") ||
            Build.HARDWARE.contains("goldfish") ||
            Build.HARDWARE.contains("ranchu")

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private companion object {
        const val LIGHT_ACCENT = 0xFF9B3520.toInt()
        const val DARK_ACCENT = 0xFFF0A47D.toInt()
    }
}
