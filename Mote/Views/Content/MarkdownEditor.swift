import SwiftUI
import UIKit

/// The window-wide "tap outside to dismiss" recognizer must not treat the
/// floating keyboard toolbar as outside content. The toolbar publishes its
/// window-space frame here so the recognizer can ignore hits inside it.
@MainActor
enum KeyboardToolbarHitArea {
    static var frame: CGRect = .null
    static var menuFrame: CGRect = .null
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
    var focusEditor: (() -> Void)?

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

    func focus() {
        focusEditor?()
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
    @Binding var showMoreMenu: Bool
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
            Button {
                feedback += 1
                showMoreMenu.toggle()
                controller.focus()
            } label: {
                Image(systemName: "ellipsis")
                    .font(.system(size: 14, weight: .semibold))
                    .foregroundStyle(AppTheme.textPrimary)
                    .frame(maxWidth: .infinity, minHeight: 40)
                    .background(
                        showMoreMenu ? AppTheme.accent.opacity(0.12) : .clear,
                        in: Capsule()
                    )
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
        if showMoreMenu {
            withAnimation(.easeOut(duration: 0.1)) {
                showMoreMenu = false
            }
        }
        action()
        controller.focus()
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

/// Same window-space reporting for the custom `...` menu, which floats above
/// the toolbar and therefore sits outside the toolbar's protected frame.
private struct MenuFrameReader: UIViewRepresentable {
    func makeUIView(context: Context) -> FrameView {
        FrameView()
    }

    func updateUIView(_ uiView: FrameView, context: Context) {}

    final class FrameView: UIView {
        override func layoutSubviews() {
            super.layoutSubviews()
            guard let window else {
                KeyboardToolbarHitArea.menuFrame = .null
                return
            }
            KeyboardToolbarHitArea.menuFrame = convert(bounds, to: window)
        }

        override func didMoveToWindow() {
            super.didMoveToWindow()
            if window == nil {
                KeyboardToolbarHitArea.menuFrame = .null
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
    @State private var showMoreMenu = false
    @State private var generation = 0
    @State private var animationTask: Task<Void, Never>?

    var body: some View {
        GeometryReader { proxy in
            let width = max(proxy.size.width, 1)

            ZStack(alignment: .top) {
                glassLayer(width: width)
                    .scaleEffect(x: max(expansion, 0.001), y: 1, anchor: .center)

                MarkdownToolbar(
                    controller: controller,
                    onImageAction: onImageAction,
                    showMoreMenu: $showMoreMenu,
                    expansion: expansion
                )
                .padding(.horizontal, 8)
                .frame(width: width, height: 44)
                .mask(alignment: .center) {
                    Capsule()
                        .frame(width: max(0, width * expansion), height: 44)
                }
                .opacity(contentOpacity)

                if showMoreMenu {
                    MarkdownMoreMenu(controller: controller) {
                        withAnimation(.easeOut(duration: 0.12)) {
                            showMoreMenu = false
                        }
                    }
                    .frame(maxWidth: .infinity, alignment: .trailing)
                    .padding(.trailing, 2)
                    .offset(y: -184)
                    .transition(.opacity.combined(with: .scale(scale: 0.94, anchor: .bottomTrailing)))
                    .zIndex(2)
                }
            }
            .frame(width: width, height: 44, alignment: .top)
        }
        .frame(height: 44)
        .padding(.horizontal, 12)
        .padding(.bottom, 3)
        .background(KeyboardToolbarFrameReader().allowsHitTesting(false))
        .allowsHitTesting(expansion > 0.3)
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
            KeyboardToolbarHitArea.menuFrame = .null
        }
    }

    @ViewBuilder
    private func glassLayer(width: CGFloat) -> some View {
        if #available(iOS 26.0, *) {
            GlassEffectContainer(spacing: 10) {
                Color.clear
                    .frame(width: width, height: 44)
                    .glassEffect(
                        .regular
                            .tint(.white.opacity(colorScheme == .dark ? 0.1 : 0.16))
                            .interactive(),
                        in: Capsule()
                    )
                    .overlay {
                        glassEdge
                    }
            }
            .frame(width: width, height: 44)
            .shadow(color: .black.opacity(0.18), radius: 18, y: 6)
        } else {
            Capsule()
                .fill(.ultraThinMaterial)
                .frame(width: width, height: 44)
                .overlay {
                    glassEdge
                }
                .shadow(color: .black.opacity(0.14), radius: 16, y: 5)
        }
    }

    private var glassEdge: some View {
        Capsule()
            .strokeBorder(
                LinearGradient(
                    colors: [
                        .white.opacity(colorScheme == .dark ? 0.42 : 0.7),
                        .white.opacity(0.08),
                        .white.opacity(colorScheme == .dark ? 0.1 : 0.16)
                    ],
                    startPoint: .top,
                    endPoint: .bottom
                ),
                lineWidth: 1
            )
            .allowsHitTesting(false)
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
        }

        animationTask = Task { @MainActor in
            // Commit the collapsed state for one frame so the pill visibly
            // unfurls from the center instead of popping in at full width.
            try? await Task.sleep(for: .milliseconds(10))
            guard token == generation else { return }

            withAnimation(.spring(response: 0.38, dampingFraction: 0.78)) {
                expansion = 1
            }
            withAnimation(.easeOut(duration: 0.18).delay(0.08)) {
                contentOpacity = 1
            }
        }
    }

    private func close() {
        generation += 1
        let token = generation
        animationTask?.cancel()

        if showMoreMenu {
            withAnimation(.easeOut(duration: 0.1)) {
                showMoreMenu = false
            }
        }
        withAnimation(.spring(response: 0.28, dampingFraction: 0.9)) {
            expansion = 0
        }
        withAnimation(.easeOut(duration: 0.08)) {
            contentOpacity = 0
        }

        animationTask = Task { @MainActor in
            try? await Task.sleep(for: .milliseconds(260))
            guard token == generation else { return }
            onDismissed()
        }
    }
}

/// A custom menu kept inside the SwiftUI hierarchy. Using the system `Menu`
/// hands the interaction to a separate presentation controller, which resigns
/// the text editor and takes the keyboard down with it.
private struct MarkdownMoreMenu: View {
    @ObservedObject var controller: MarkdownEditorController
    let dismiss: () -> Void

    @State private var feedback = 0

    var body: some View {
        VStack(spacing: 1) {
            item("editor.toolbar.code", systemName: "chevron.left.forwardslash.chevron.right") {
                controller.wrap(
                    prefix: "`",
                    suffix: "`",
                    placeholder: String(localized: "editor.placeholder.code")
                )
            }
            item("editor.toolbar.codeBlock", systemName: "curlybraces") {
                controller.wrap(
                    prefix: "\n```\n",
                    suffix: "\n```\n",
                    placeholder: String(localized: "editor.placeholder.codeBlock")
                )
            }

            Rectangle()
                .fill(AppTheme.textSecondary.opacity(0.12))
                .frame(height: 1)
                .padding(.horizontal, 8)
                .padding(.vertical, 4)

            item("editor.toolbar.undo", systemName: "arrow.uturn.backward") {
                controller.undo()
            }
            item("editor.toolbar.redo", systemName: "arrow.uturn.forward") {
                controller.redo()
            }
        }
        .padding(6)
        .frame(width: 188)
        .background(.regularMaterial, in: RoundedRectangle(cornerRadius: 16, style: .continuous))
        .overlay {
            RoundedRectangle(cornerRadius: 16, style: .continuous)
                .stroke(Color.white.opacity(colorScheme == .dark ? 0.16 : 0.42), lineWidth: 1)
        }
        .shadow(color: .black.opacity(0.16), radius: 16, y: 8)
        .background(MenuFrameReader().allowsHitTesting(false))
        .sensoryFeedback(.impact(weight: .light), trigger: feedback)
        .onDisappear {
            KeyboardToolbarHitArea.menuFrame = .null
        }
    }

    @Environment(\.colorScheme) private var colorScheme

    private func item(
        _ title: LocalizedStringKey,
        systemName: String,
        action: @escaping () -> Void
    ) -> some View {
        Button {
            feedback += 1
            action()
            dismiss()
            controller.focus()
        } label: {
            HStack(spacing: 10) {
                Image(systemName: systemName)
                    .font(.system(size: 13, weight: .semibold))
                    .frame(width: 20)
                Text(title)
                    .font(.system(size: 14, weight: .medium))
                Spacer(minLength: 0)
            }
            .foregroundStyle(AppTheme.textPrimary)
            .padding(.horizontal, 10)
            .frame(height: 38)
            .contentShape(Rectangle())
        }
        .buttonStyle(MarkdownToolbarButtonStyle())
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
        controller.focusEditor = { focused = true }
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
        controller.focusEditor = { [weak textView] in
            textView?.becomeFirstResponder()
        }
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
