import SwiftUI
import UIKit

/// The window-wide "tap outside to dismiss" recognizer must not treat the
/// floating keyboard toolbar as outside content. The toolbar publishes its
/// window-space frame here so the recognizer can ignore hits inside it.
@MainActor
enum KeyboardToolbarHitArea {
    static var frame: CGRect = .null
}

@MainActor
final class MarkdownEditorController: ObservableObject {
    @Published private(set) var isFocused = false

    var insertText: ((String) -> Void)?
    var wrapText: ((String, String, String) -> Void)?
    var prefixLine: ((String) -> Void)?
    var undoAction: (() -> Void)?
    var redoAction: (() -> Void)?
    var insertImageAction: ((String) -> Void)?

    func setFocused(_ focused: Bool) {
        guard isFocused != focused else { return }
        isFocused = focused
    }

    func insert(_ text: String) {
        insertText?(text)
    }

    func wrap(prefix: String, suffix: String, placeholder: String) {
        wrapText?(prefix, suffix, placeholder)
    }

    func prefixCurrentLine(with marker: String) {
        prefixLine?(marker)
    }

    func insertImage(path: String) {
        insertImageAction?(path)
    }

    func undo() {
        undoAction?()
    }

    func redo() {
        redoAction?()
    }
}

struct MarkdownTextEditor: View {
    @Binding var text: String
    let controller: MarkdownEditorController
    let isEditable: Bool
    let onImageAction: () -> Void

    var body: some View {
        if #available(iOS 18.0, *) {
            ModernMarkdownTextEditor(
                text: $text,
                controller: controller,
                isEditable: isEditable,
                onImageAction: onImageAction
            )
        } else {
            LegacyMarkdownTextEditor(
                text: $text,
                controller: controller,
                isEditable: isEditable,
                onImageAction: onImageAction
            )
        }
    }
}

private struct MarkdownToolbar: View {
    @ObservedObject var controller: MarkdownEditorController
    let onImageAction: () -> Void
    var expansion: CGFloat = 1

    @State private var feedback = 0

    var body: some View {
        HStack(spacing: 2) {
            button("H1") { controller.prefixCurrentLine(with: "# ") }
                .offset(x: centerShift(0))
            button("H2") { controller.prefixCurrentLine(with: "## ") }
                .offset(x: centerShift(1))
            button("B") {
                controller.wrap(prefix: "**", suffix: "**", placeholder: String(localized: "editor.placeholder.bold"))
            }
            .offset(x: centerShift(2))
            button("I") {
                controller.wrap(prefix: "*", suffix: "*", placeholder: String(localized: "editor.placeholder.italic"))
            }
            .offset(x: centerShift(3))
            systemButton("link") {
                controller.wrap(prefix: "[", suffix: "]()", placeholder: String(localized: "editor.link.text"))
            }
            .offset(x: centerShift(4))
            systemButton("photo") {
                onImageAction()
            }
            .offset(x: centerShift(5))
            systemButton("text.quote") { controller.prefixCurrentLine(with: "> ") }
                .offset(x: centerShift(6))
            systemButton("list.bullet") { controller.prefixCurrentLine(with: "- ") }
                .offset(x: centerShift(7))
            Menu {
                Button {
                    perform {
                        controller.wrap(prefix: "`", suffix: "`", placeholder: String(localized: "editor.placeholder.code"))
                    }
                } label: {
                    Label("editor.toolbar.code", systemImage: "chevron.left.forwardslash.chevron.right")
                }
                Button {
                    perform {
                        controller.wrap(prefix: "\n```\n", suffix: "\n```\n", placeholder: String(localized: "editor.placeholder.codeBlock"))
                    }
                } label: {
                    Label("editor.toolbar.codeBlock", systemImage: "curlybraces")
                }
                Divider()
                Button {
                    perform { controller.undo() }
                } label: {
                    Label("editor.toolbar.undo", systemImage: "arrow.uturn.backward")
                }
                Button {
                    perform { controller.redo() }
                } label: {
                    Label("editor.toolbar.redo", systemImage: "arrow.uturn.forward")
                }
            } label: {
                Image(systemName: "ellipsis")
                    .font(.system(size: 14, weight: .semibold))
                    .foregroundStyle(AppTheme.textPrimary)
                    .frame(maxWidth: .infinity, minHeight: 40)
                    .contentShape(Rectangle())
            }
            .accessibilityLabel(Text("editor.toolbar.more"))
            .offset(x: centerShift(8))
        }
        .buttonStyle(MarkdownToolbarButtonStyle())
        .sensoryFeedback(.impact(weight: .light), trigger: feedback)
    }

    private func button(_ label: String, action: @escaping () -> Void) -> some View {
        Button {
            perform(action)
        } label: {
            Text(label)
                .font(.system(size: 12, weight: .bold, design: .rounded))
                .frame(maxWidth: .infinity, minHeight: 40)
                .contentShape(Rectangle())
        }
        .foregroundStyle(AppTheme.textPrimary)
    }

    private func systemButton(_ systemName: String, action: @escaping () -> Void) -> some View {
        Button {
            perform(action)
        } label: {
            Image(systemName: systemName)
                .font(.system(size: 14, weight: .semibold))
                .frame(maxWidth: .infinity, minHeight: 40)
                .contentShape(Rectangle())
        }
        .foregroundStyle(AppTheme.textPrimary)
    }

    private func perform(_ action: @escaping () -> Void) {
        feedback += 1
        action()
    }

    private func centerShift(_ index: Int) -> CGFloat {
        (1 - min(max(expansion, 0), 1)) * CGFloat(4 - index) * 4.0
    }
}

private struct MarkdownToolbarButtonStyle: ButtonStyle {
    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .scaleEffect(configuration.isPressed ? 0.92 : 1)
            .animation(.spring(response: 0.22, dampingFraction: 0.68), value: configuration.isPressed)
    }
}

/// The capsule body plus a sharp, water-drop pendant that points at the keyboard.
/// `expansion` drives the horizontal liquid spread without scaling the button layer.
private struct LiquidToolbarShape: Shape {
    var expansion: CGFloat
    var bodyHeight: CGFloat = 44
    var pointerHeight: CGFloat = 12
    var collapsedWidth: CGFloat = 28

    var animatableData: CGFloat {
        get { expansion }
        set { expansion = newValue }
    }

    func path(in rect: CGRect) -> Path {
        let progress = min(max(expansion, 0), 1)
        let fullWidth = max(rect.width, collapsedWidth)
        let width = collapsedWidth + (fullWidth - collapsedWidth) * progress
        let left = rect.midX - width / 2
        let right = rect.midX + width / 2
        let top = rect.minY
        let bottom = rect.minY + bodyHeight
        let topRadius = min(bodyHeight / 2, width / 2)
        let bottomRadius = min(14, max(6, width * 0.18))
        let flatHalf = max(0, width / 2 - bottomRadius)
        let rootHalf = min(12, flatHalf)
        let tipBottom = bottom + pointerHeight
        let centerX = rect.midX

        var path = Path()
        path.move(to: CGPoint(x: left + topRadius, y: top))
        path.addLine(to: CGPoint(x: right - topRadius, y: top))
        path.addArc(
            center: CGPoint(x: right - topRadius, y: top + topRadius),
            radius: topRadius,
            startAngle: .degrees(-90),
            endAngle: .degrees(0),
            clockwise: false
        )
        path.addLine(to: CGPoint(x: right, y: bottom - bottomRadius))
        path.addArc(
            center: CGPoint(x: right - bottomRadius, y: bottom - bottomRadius),
            radius: bottomRadius,
            startAngle: .degrees(0),
            endAngle: .degrees(90),
            clockwise: false
        )
        path.addLine(to: CGPoint(x: centerX + rootHalf, y: bottom))

        // A long, smooth taper into a single sharp point. Unlike a rounded
        // pendant, the control points stay outside the neck so the silhouette
        // reads as a water drop instead of a bubble with a nub.
        path.addCurve(
            to: CGPoint(x: centerX, y: tipBottom),
            control1: CGPoint(x: centerX + rootHalf - 2.0, y: bottom + pointerHeight * 0.18),
            control2: CGPoint(x: centerX + 3.2, y: bottom + pointerHeight * 0.68)
        )
        path.addCurve(
            to: CGPoint(x: centerX - rootHalf, y: bottom),
            control1: CGPoint(x: centerX - 3.2, y: bottom + pointerHeight * 0.68),
            control2: CGPoint(x: centerX - rootHalf + 2.0, y: bottom + pointerHeight * 0.18)
        )

        path.addLine(to: CGPoint(x: left + bottomRadius, y: bottom))
        path.addArc(
            center: CGPoint(x: left + bottomRadius, y: bottom - bottomRadius),
            radius: bottomRadius,
            startAngle: .degrees(90),
            endAngle: .degrees(180),
            clockwise: false
        )
        path.addLine(to: CGPoint(x: left, y: top + topRadius))
        path.addArc(
            center: CGPoint(x: left + topRadius, y: top + topRadius),
            radius: topRadius,
            startAngle: .degrees(180),
            endAngle: .degrees(270),
            clockwise: false
        )
        path.closeSubpath()
        return path
    }
}

/// Reports the toolbar's frame in window coordinates without participating in
/// hit testing or layout. Kept in a UIView so `.global` coordinate differences
/// between the SwiftUI scene and the window cannot move the defensive region.
private struct KeyboardToolbarFrameReader: UIViewRepresentable {
    func makeUIView(context: Context) -> FrameView {
        FrameView()
    }

    func updateUIView(_ uiView: FrameView, context: Context) {}

    final class FrameView: UIView {
        override func layoutSubviews() {
            super.layoutSubviews()
            guard let window else {
                KeyboardToolbarHitArea.frame = .null
                return
            }
            KeyboardToolbarHitArea.frame = convert(bounds, to: window)
        }

        override func didMoveToWindow() {
            super.didMoveToWindow()
            if window == nil {
                KeyboardToolbarHitArea.frame = .null
            } else {
                setNeedsLayout()
            }
        }
    }
}

/// Floating keyboard accessory used by the post editor. It is mounted with
/// `safeAreaInset` because the system keyboard toolbar clips custom shapes and
/// owns the width animation that the liquid transition needs.
struct MarkdownKeyboardToolbar: View {
    @ObservedObject var controller: MarkdownEditorController
    let isActive: Bool
    let onImageAction: () -> Void
    let onDismissed: () -> Void

    @Environment(\.colorScheme) private var colorScheme
    @State private var expansion: CGFloat = 0
    @State private var contentOpacity: Double = 0
    @State private var shapeOpacity: Double = 0
    @State private var sinkOffset: CGFloat = 12
    @State private var generation = 0
    @State private var animationTask: Task<Void, Never>?

    private var shape: LiquidToolbarShape {
        LiquidToolbarShape(expansion: expansion)
    }

    var body: some View {
        GeometryReader { proxy in
            let width = max(proxy.size.width, 1)

            ZStack(alignment: .top) {
                glassLayer(width: width)

                MarkdownToolbar(controller: controller, onImageAction: onImageAction, expansion: expansion)
                    .padding(.horizontal, 8)
                    .frame(width: width, height: 44, alignment: .top)
                    .frame(width: width, height: 56, alignment: .top)
                    .clipShape(shape)
                    .opacity(contentOpacity)
                    .offset(y: (1 - expansion) * 2)
            }
            .frame(width: width, height: 56)
        }
        .frame(height: 56)
        .offset(y: sinkOffset)
        .opacity(shapeOpacity)
        .padding(.horizontal, 12)
        .padding(.bottom, 3)
        .background(KeyboardToolbarFrameReader().allowsHitTesting(false))
        .allowsHitTesting(shapeOpacity > 0.5 && expansion > 0.3)
        .onAppear {
            if isActive {
                open()
            }
        }
        .onChange(of: isActive) { _, active in
            if active {
                open()
            } else {
                close()
            }
        }
        .onDisappear {
            generation += 1
            animationTask?.cancel()
        }
    }

    @ViewBuilder
    private func glassLayer(width: CGFloat) -> some View {
        if #available(iOS 26.0, *) {
            GlassEffectContainer(spacing: 12) {
                Color.clear
                    .frame(width: width, height: 56)
                    .glassEffect(.regular.interactive(), in: shape)
            }
            .frame(width: width, height: 56)
        } else {
            shape
                .fill(.ultraThinMaterial)
                .frame(width: width, height: 56)
                .overlay {
                    shape.stroke(
                        LinearGradient(
                            colors: [
                                .white.opacity(colorScheme == .dark ? 0.22 : 0.55),
                                .white.opacity(0.02)
                            ],
                            startPoint: .top,
                            endPoint: .bottom
                        ),
                        lineWidth: 1
                    )
                }
                .shadow(color: .black.opacity(0.12), radius: 14, y: 5)
        }
    }

    private func open() {
        generation += 1
        let token = generation
        animationTask?.cancel()

        var transaction = Transaction()
        transaction.disablesAnimations = true
        withTransaction(transaction) {
            expansion = 0
            contentOpacity = 0
            shapeOpacity = 0
            sinkOffset = 10
        }

        animationTask = Task { @MainActor in
            try? await Task.sleep(for: .milliseconds(16))
            guard token == generation else { return }

            withAnimation(.spring(response: 0.3, dampingFraction: 0.86)) {
                shapeOpacity = 1
                sinkOffset = 0
            }

            // Let the droplet finish rising before the horizontal spread
            // starts, otherwise both springs fight and the shape wobbles.
            try? await Task.sleep(for: .milliseconds(140))
            guard token == generation else { return }

            withAnimation(.spring(response: 0.42, dampingFraction: 0.82)) {
                expansion = 1
            }
            withAnimation(.easeOut(duration: 0.18).delay(0.16)) {
                contentOpacity = 1
            }
        }
    }

    private func close() {
        generation += 1
        let token = generation
        animationTask?.cancel()

        withAnimation(.spring(response: 0.26, dampingFraction: 0.9)) {
            expansion = 0
        }
        withAnimation(.easeOut(duration: 0.08)) {
            contentOpacity = 0
        }

        animationTask = Task { @MainActor in
            try? await Task.sleep(for: .milliseconds(230))
            guard token == generation else { return }

            withAnimation(.easeIn(duration: 0.13)) {
                sinkOffset = 14
                shapeOpacity = 0
            }

            try? await Task.sleep(for: .milliseconds(140))
            guard token == generation else { return }
            onDismissed()
        }
    }
}

@available(iOS 18.0, *)
private struct ModernMarkdownTextEditor: View {
    @Binding var text: String
    let controller: MarkdownEditorController
    let isEditable: Bool
    let onImageAction: () -> Void

    @State private var selection: TextSelection?
    @FocusState private var focused: Bool

    var body: some View {
        TextEditor(text: $text, selection: $selection)
            .scrollContentBackground(.hidden)
            .background(Color.clear)
            .font(.system(size: 16, design: .monospaced))
            .foregroundStyle(AppTheme.textPrimary)
            .tint(AppTheme.accent)
            .padding(.horizontal, 4)
            .padding(.vertical, 6)
            .frame(minHeight: 380, alignment: .topLeading)
            .focused($focused)
            .disabled(!isEditable)
            .onAppear {
                configureController()
            }
            .onChange(of: focused) { _, newValue in
                controller.setFocused(newValue)
            }
    }

    private func configureController() {
        let textBinding = $text
        let selectionBinding = $selection
        controller.insertText = { replacement in
            Self.insert(replacement, into: textBinding, selection: selectionBinding)
        }
        controller.wrapText = { prefix, suffix, placeholder in
            Self.wrap(prefix: prefix, suffix: suffix, placeholder: placeholder, in: textBinding, selection: selectionBinding)
        }
        controller.prefixLine = { marker in
            Self.prefixLine(with: marker, in: textBinding, selection: selectionBinding)
        }
        controller.insertImageAction = { path in
            Self.insertImage(path: path, into: textBinding, selection: selectionBinding)
        }
        controller.undoAction = {
            UIApplication.shared.sendAction(Selector(("undo:")), to: nil, from: nil, for: nil)
        }
        controller.redoAction = {
            UIApplication.shared.sendAction(Selector(("redo:")), to: nil, from: nil, for: nil)
        }
    }

    private static func range(in text: String, selection: TextSelection?) -> Range<String.Index> {
        guard let selection else { return text.endIndex..<text.endIndex }
        switch selection.indices {
        case .selection(let range):
            return range
        case .multiSelection(let set):
            return set.ranges.first ?? (text.endIndex..<text.endIndex)
        @unknown default:
            return text.endIndex..<text.endIndex
        }
    }

    private static func commit(
        _ newText: String,
        selecting offsets: Range<Int>,
        text: Binding<String>,
        selection: Binding<TextSelection?>
    ) {
        text.wrappedValue = newText
        let current = text.wrappedValue
        let lower = min(max(0, offsets.lowerBound), current.count)
        let upper = min(max(lower, offsets.upperBound), current.count)
        let start = current.index(current.startIndex, offsetBy: lower)
        let end = current.index(current.startIndex, offsetBy: upper)
        selection.wrappedValue = TextSelection(range: start..<end)
    }

    private static func insert(
        _ replacement: String,
        into text: Binding<String>,
        selection: Binding<TextSelection?>
    ) {
        let current = text.wrappedValue
        let range = range(in: current, selection: selection.wrappedValue)
        let start = current.distance(from: current.startIndex, to: range.lowerBound)
        let newText = current.replacingCharacters(in: range, with: replacement)
        commit(newText, selecting: start..<(start + replacement.count), text: text, selection: selection)
    }

    private static func wrap(
        prefix: String,
        suffix: String,
        placeholder: String,
        in text: Binding<String>,
        selection: Binding<TextSelection?>
    ) {
        let current = text.wrappedValue
        let range = range(in: current, selection: selection.wrappedValue)
        let selected = String(current[range])
        let body = selected.isEmpty ? placeholder : selected
        let start = current.distance(from: current.startIndex, to: range.lowerBound)
        let newText = current.replacingCharacters(in: range, with: prefix + body + suffix)
        let bodyStart = start + prefix.count
        commit(newText, selecting: bodyStart..<(bodyStart + body.count), text: text, selection: selection)
    }

    private static func prefixLine(
        with marker: String,
        in text: Binding<String>,
        selection: Binding<TextSelection?>
    ) {
        let current = text.wrappedValue
        let range = range(in: current, selection: selection.wrappedValue)
        let lineRange = current.lineRange(for: range)
        let line = String(current[lineRange])
        let caret = current.distance(from: current.startIndex, to: range.lowerBound)

        if line.hasPrefix(marker) {
            let markerEnd = current.index(lineRange.lowerBound, offsetBy: marker.count)
            let newText = current.replacingCharacters(in: lineRange.lowerBound..<markerEnd, with: "")
            let newCaret = max(0, caret - marker.count)
            commit(newText, selecting: newCaret..<newCaret, text: text, selection: selection)
        } else {
            let newText = current.replacingCharacters(in: lineRange.lowerBound..<lineRange.lowerBound, with: marker)
            let newCaret = caret + marker.count
            commit(newText, selecting: newCaret..<newCaret, text: text, selection: selection)
        }
    }

    private static func insertImage(
        path: String,
        into text: Binding<String>,
        selection: Binding<TextSelection?>
    ) {
        wrap(
            prefix: "\n\n![",
            suffix: "](\(path))\n\n",
            placeholder: String(localized: "editor.image.alt"),
            in: text,
            selection: selection
        )
    }
}

private struct LegacyMarkdownTextEditor: UIViewRepresentable {
    @Binding var text: String
    let controller: MarkdownEditorController
    let isEditable: Bool
    let onImageAction: () -> Void

    func makeUIView(context: Context) -> UITextView {
        let textView = UITextView()
        textView.delegate = context.coordinator
        textView.backgroundColor = .clear
        textView.textColor = AppTheme.textPrimaryUIColor
        textView.tintColor = AppTheme.accentUIColor
        textView.font = .monospacedSystemFont(ofSize: 16, weight: .regular)
        textView.textContainerInset = UIEdgeInsets(top: 12, left: 2, bottom: 20, right: 2)
        textView.keyboardDismissMode = .interactive
        textView.autocorrectionType = .no
        textView.autocapitalizationType = .none
        textView.smartQuotesType = .no
        textView.smartDashesType = .no
        textView.isEditable = isEditable
        textView.text = text

        configureController(for: textView)
        context.coordinator.textView = textView

        return textView
    }

    func updateUIView(_ uiView: UITextView, context: Context) {
        context.coordinator.parent = self
        if uiView.text != text {
            uiView.text = text
        }
        uiView.isEditable = isEditable
        configureController(for: uiView)
    }

    func makeCoordinator() -> Coordinator {
        Coordinator(parent: self)
    }

    private func configureController(for textView: UITextView) {
        controller.insertText = { [weak textView] replacement in
            guard let textView else { return }
            let range = textView.selectedRange
            let nsText = textView.text as NSString
            textView.text = nsText.replacingCharacters(in: range, with: replacement)
            let caret = range.location + (replacement as NSString).length
            textView.selectedRange = NSRange(location: caret, length: 0)
            textView.becomeFirstResponder()
        }
        controller.wrapText = { [weak textView] prefix, suffix, placeholder in
            guard let textView else { return }
            let range = textView.selectedRange
            let nsText = textView.text as NSString
            let selected = nsText.substring(with: range)
            let body = selected.isEmpty ? placeholder : selected
            let replacement = prefix + body + suffix
            textView.text = nsText.replacingCharacters(in: range, with: replacement)
            let bodyStart = range.location + (prefix as NSString).length
            textView.selectedRange = NSRange(location: bodyStart, length: (body as NSString).length)
            textView.becomeFirstResponder()
        }
        controller.prefixLine = { [weak textView] marker in
            guard let textView else { return }
            let nsText = textView.text as NSString
            let cursor = min(textView.selectedRange.location, nsText.length)
            let lineRange = nsText.lineRange(for: NSRange(location: cursor, length: 0))
            let line = nsText.substring(with: lineRange)

            if line.hasPrefix(marker) {
                let removal = NSRange(location: lineRange.location, length: (marker as NSString).length)
                textView.text = nsText.replacingCharacters(in: removal, with: "")
                textView.selectedRange = NSRange(
                    location: max(lineRange.location, cursor - (marker as NSString).length),
                    length: 0
                )
            } else {
                textView.text = nsText.replacingCharacters(in: NSRange(location: lineRange.location, length: 0), with: marker)
                textView.selectedRange = NSRange(location: cursor + (marker as NSString).length, length: 0)
            }
            textView.becomeFirstResponder()
        }
        controller.insertImageAction = { [weak textView] path in
            guard let textView else { return }
            let range = textView.selectedRange
            let nsText = textView.text as NSString
            let selected = nsText.substring(with: range)
            let alt = selected.isEmpty ? String(localized: "editor.image.alt") : selected
            let replacement = "\n\n![\(alt)](\(path))\n\n"
            textView.text = nsText.replacingCharacters(in: range, with: replacement)
            textView.selectedRange = NSRange(location: range.location + (replacement as NSString).length, length: 0)
            textView.becomeFirstResponder()
        }
        controller.undoAction = { [weak textView] in
            textView?.undoManager?.undo()
        }
        controller.redoAction = { [weak textView] in
            textView?.undoManager?.redo()
        }
    }

    final class Coordinator: NSObject, UITextViewDelegate {
        var parent: LegacyMarkdownTextEditor
        weak var textView: UITextView?

        init(parent: LegacyMarkdownTextEditor) {
            self.parent = parent
        }

        func textViewDidBeginEditing(_ textView: UITextView) {
            parent.controller.setFocused(true)
        }

        func textViewDidEndEditing(_ textView: UITextView) {
            parent.controller.setFocused(false)
        }

        func textViewDidChange(_ textView: UITextView) {
            parent.text = textView.text
        }
    }
}
