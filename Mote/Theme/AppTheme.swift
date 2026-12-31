import SwiftUI
import UIKit

/// Apple SwiftUI semantic palette. Surfaces and labels follow the system
/// grouped-background hierarchy; the tint stays Mote vermilion.
enum AppTheme {
    static let backgroundUIColor = dynamic(light: 0xF2F2F7, dark: 0x000000)
    static let surfaceUIColor = dynamic(light: 0xFFFFFF, dark: 0x1C1C1E)
    static let accentUIColor = dynamic(light: 0xB0472B, dark: 0xFF9F7A)
    static let onAccentUIColor = dynamic(light: 0xFFFFFF, dark: 0x1C1C1E)
    static let textPrimaryUIColor = dynamic(light: 0x000000, dark: 0xFFFFFF)
    static let textSecondaryUIColor = dynamicAlpha(
        light: 0x3C3C43, lightAlpha: 0.60,
        dark: 0xEBEBF5, darkAlpha: 0.60
    )
    static let dividerUIColor = dynamic(light: 0xC6C6C8, dark: 0x38383A)
    static let warningUIColor = dynamic(light: 0xFF9500, dark: 0xFF9F0A)
    static let successUIColor = dynamic(light: 0x34C759, dark: 0x30D158)

    static let accentSoftUIColor = UIColor { traits in
        let isDark = traits.userInterfaceStyle == .dark
        let base = color(isDark ? 0xFF9F7A : 0xB0472B)
        return base.withAlphaComponent(isDark ? 0.15 : 0.10)
    }

    /// Standard `tertiarySystemFill`, used for grouped controls and chips.
    static let raisedFillUIColor = UIColor { traits in
        let isDark = traits.userInterfaceStyle == .dark
        let base = color(isDark ? 0xFFFFFF : 0x767680)
        return base.withAlphaComponent(isDark ? 0.12 : 0.12)
    }

    static var background: Color { Color(uiColor: backgroundUIColor) }
    static var surface: Color { Color(uiColor: surfaceUIColor) }
    static var accent: Color { Color(uiColor: accentUIColor) }
    static var accentSoft: Color { Color(uiColor: accentSoftUIColor) }
    static var onAccent: Color { Color(uiColor: onAccentUIColor) }
    static var textPrimary: Color { Color(uiColor: textPrimaryUIColor) }
    static var textSecondary: Color { Color(uiColor: textSecondaryUIColor) }
    static var divider: Color { Color(uiColor: dividerUIColor) }
    static var raisedFill: Color { Color(uiColor: raisedFillUIColor) }
    static var warning: Color { Color(uiColor: warningUIColor) }
    static var success: Color { Color(uiColor: successUIColor) }


    static let displayFontName = "SmileySans-Oblique"

    /// Display headings use the bundled Smiley Sans at its single native weight.
    static func displayFont(size: CGFloat, relativeTo style: Font.TextStyle) -> Font {
        .custom(displayFontName, size: size, relativeTo: style)
    }

    /// Apply the same palette to UIKit-backed bars used by SwiftUI.
    static func applyGlobalAppearance() {
        let navigation = UINavigationBarAppearance()
        navigation.configureWithOpaqueBackground()
        navigation.backgroundColor = backgroundUIColor
        navigation.shadowColor = dividerUIColor
        navigation.titleTextAttributes = [.foregroundColor: textPrimaryUIColor]
        navigation.largeTitleTextAttributes = [.foregroundColor: textPrimaryUIColor]
        UINavigationBar.appearance().standardAppearance = navigation
        UINavigationBar.appearance().compactAppearance = navigation
        UINavigationBar.appearance().scrollEdgeAppearance = navigation

        let tabBar = UITabBarAppearance()
        tabBar.configureWithOpaqueBackground()
        tabBar.backgroundColor = backgroundUIColor
        tabBar.shadowColor = dividerUIColor
        UITabBar.appearance().standardAppearance = tabBar
        UITabBar.appearance().scrollEdgeAppearance = tabBar
        UITabBar.appearance().unselectedItemTintColor = textSecondaryUIColor
    }

    private static let previewFontFace: String = {
        guard let url = Bundle.main.url(forResource: "SmileySans-Oblique", withExtension: "ttf"),
              let data = try? Data(contentsOf: url) else { return "" }
        return """
        @font-face {
          font-family: "Smiley Sans";
          src: url(data:font/ttf;base64,\(data.base64EncodedString())) format("truetype");
          font-weight: 400;
          font-style: normal;
          font-display: swap;
        }
        """
    }()

    /// CSS injected into the Markdown preview WKWebView. Keeping it here makes
    /// the preview inherit the exact same palette and dark-mode values.
    static func webPreviewCSS(dark: Bool) -> String {
        let background = dark ? "#000000" : "#F2F2F7"
        let surface = dark ? "#1C1C1E" : "#FFFFFF"
        let accent = dark ? "#FF9F7A" : "#B0472B"
        let onAccent = dark ? "#1C1C1E" : "#FFFFFF"
        let textPrimary = dark ? "#FFFFFF" : "#000000"
        let textSecondary = dark ? "rgba(235,235,245,0.6)" : "rgba(60,60,67,0.6)"
        let divider = dark ? "#38383A" : "#C6C6C8"

        return """
        \(previewFontFace)
        :root {
          color-scheme: \(dark ? "dark" : "light");
          font-synthesis-weight: none;
          --background: \(background);
          --surface: \(surface);
          --accent: \(accent);
          --on-accent: \(onAccent);
          --text-primary: \(textPrimary);
          --text-secondary: \(textSecondary);
          --divider: \(divider);
        }
        html, body {
          margin: 0;
          padding: 0;
          background: var(--background);
          color: var(--text-primary);
          font: -apple-system-body;
          line-height: 1.75;
          overflow-wrap: anywhere;
        }
        body { padding: 20px 18px 40px; }
        a { color: var(--accent); }
        h1, h2, h3, h4, h5, h6 {
          color: var(--text-primary);
          font-family: "Smiley Sans", -apple-system, sans-serif;
          font-style: normal;
          font-weight: 400;
          line-height: 1.3;
          margin: 1.4em 0 0.55em;
        }
        p, ul, ol, blockquote, pre, table { margin: 0 0 1em; }
        blockquote {
          margin-left: 0;
          padding: 0.25em 0 0.25em 1em;
          border-left: 3px solid var(--accent);
          color: var(--text-secondary);
        }
        code, pre {
          font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
          background: var(--surface);
        }
        code { padding: 0.15em 0.35em; border-radius: 5px; }
        pre {
          padding: 14px;
          border-radius: 12px;
          overflow-x: auto;
          border: 1px solid var(--divider);
        }
        pre code { padding: 0; background: transparent; }
        img, video {
          max-width: 100%;
          height: auto;
          border-radius: 12px;
        }
        hr { border: 0; border-top: 1px solid var(--divider); margin: 1.5em 0; }
        table { width: 100%; border-collapse: collapse; }
        th, td { border: 1px solid var(--divider); padding: 0.5em 0.65em; text-align: left; }
        th { background: var(--surface); }
        ::selection { background: var(--accent); color: var(--on-accent); }
        """
    }

    private static func dynamic(light: UInt32, dark: UInt32) -> UIColor {
        UIColor { traits in
            color(traits.userInterfaceStyle == .dark ? dark : light)
        }
    }

    private static func dynamicAlpha(
        light: UInt32, lightAlpha: CGFloat,
        dark: UInt32, darkAlpha: CGFloat
    ) -> UIColor {
        UIColor { traits in
            let isDark = traits.userInterfaceStyle == .dark
            return color(isDark ? dark : light)
                .withAlphaComponent(isDark ? darkAlpha : lightAlpha)
        }
    }

    private static func color(_ hex: UInt32) -> UIColor {
        UIColor(
            red: CGFloat((hex >> 16) & 0xFF) / 255,
            green: CGFloat((hex >> 8) & 0xFF) / 255,
            blue: CGFloat(hex & 0xFF) / 255,
            alpha: 1
        )
    }
}
