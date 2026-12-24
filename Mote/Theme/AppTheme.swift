import SwiftUI
import UIKit

/// The fixed Mote palette: warm paper by day, warm charcoal by night.
/// Every colour is a dynamic UIColor so UIKit and SwiftUI resolve the same
/// value when the system appearance changes.
enum AppTheme {
    static let backgroundUIColor = dynamic(light: 0xFAF6F0, dark: 0x161513)
    static let surfaceUIColor = dynamic(light: 0xFFFFFF, dark: 0x22201D)
    static let accentUIColor = dynamic(light: 0x9B3520, dark: 0xEFA078)
    static let onAccentUIColor = dynamic(light: 0xFAF6F0, dark: 0x181614)
    static let textPrimaryUIColor = dynamic(light: 0x1F1D1B, dark: 0xF4EFE6)
    static let textSecondaryUIColor = dynamic(light: 0x7A746C, dark: 0x9C958B)
    static let dividerUIColor = dynamic(light: 0xEAE2D6, dark: 0x2E2B27)

    static let accentSoftUIColor = UIColor { traits in
        let isDark = traits.userInterfaceStyle == .dark
        let base = color(isDark ? 0xEFA078 : 0x9B3520)
        return base.withAlphaComponent(isDark ? 0.15 : 0.10)
    }

    /// A quiet fill for icon buttons and filter chips, derived from the
    /// paper/charcoal surfaces so it never introduces a new hue.
    static let raisedFillUIColor = dynamic(light: 0xF2ECE3, dark: 0x2B2824)

    static var background: Color { Color(uiColor: backgroundUIColor) }
    static var surface: Color { Color(uiColor: surfaceUIColor) }
    static var accent: Color { Color(uiColor: accentUIColor) }
    static var accentSoft: Color { Color(uiColor: accentSoftUIColor) }
    static var onAccent: Color { Color(uiColor: onAccentUIColor) }
    static var textPrimary: Color { Color(uiColor: textPrimaryUIColor) }
    static var textSecondary: Color { Color(uiColor: textSecondaryUIColor) }
    static var divider: Color { Color(uiColor: dividerUIColor) }
    static var raisedFill: Color { Color(uiColor: raisedFillUIColor) }


    static let displayFontName = "SmileySans-Oblique"

    /// Display headings use the bundled Smiley Sans at its single native weight.
    static func displayFont(size: CGFloat, relativeTo style: Font.TextStyle) -> Font {
        .custom(displayFontName, size: size, relativeTo: style)
    }

    private static func displayUIFont(size: CGFloat, relativeTo style: UIFont.TextStyle) -> UIFont? {
        guard let base = UIFont(name: displayFontName, size: size) else { return nil }
        return UIFontMetrics(forTextStyle: style).scaledFont(for: base)
    }

    /// Apply the same palette to UIKit-backed bars used by SwiftUI.
    static func applyGlobalAppearance() {
        let navigation = UINavigationBarAppearance()
        navigation.configureWithOpaqueBackground()
        navigation.backgroundColor = backgroundUIColor
        navigation.shadowColor = dividerUIColor
        navigation.titleTextAttributes = [.foregroundColor: textPrimaryUIColor]
        navigation.largeTitleTextAttributes = [.foregroundColor: textPrimaryUIColor]
        if let font = displayUIFont(size: 17, relativeTo: .headline) {
            navigation.titleTextAttributes[.font] = font
        }
        if let font = displayUIFont(size: 34, relativeTo: .largeTitle) {
            navigation.largeTitleTextAttributes[.font] = font
        }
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
        let background = dark ? "#161513" : "#FAF6F0"
        let surface = dark ? "#22201D" : "#FFFFFF"
        let accent = dark ? "#EFA078" : "#9B3520"
        let onAccent = dark ? "#181614" : "#FAF6F0"
        let textPrimary = dark ? "#F4EFE6" : "#1F1D1B"
        let textSecondary = dark ? "#9C958B" : "#7A746C"
        let divider = dark ? "#2E2B27" : "#EAE2D6"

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

    private static func color(_ hex: UInt32) -> UIColor {
        UIColor(
            red: CGFloat((hex >> 16) & 0xFF) / 255,
            green: CGFloat((hex >> 8) & 0xFF) / 255,
            blue: CGFloat(hex & 0xFF) / 255,
            alpha: 1
        )
    }
}
