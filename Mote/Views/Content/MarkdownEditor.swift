import SwiftUI
import UIKit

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

    var body: some View {
        HStack(spacing: 4) {
            button("H1") { controller.prefixCurrentLine(with: "# ") }
            button("H2") { controller.prefixCurrentLine(with: "## ") }
            button("B") {
                controller.wrap(prefix: "**", suffix: "**", placeholder: String(localized: "editor.placeholder.bold"))
            }
            button("I") {
                controller.wrap(prefix: "*", suffix: "*", placeholder: String(localized: "editor.placeholder.italic"))
            }
            systemButton("link") {
                controller.wrap(prefix: "[", suffix: "]()", placeholder: String(localized: "editor.link.text"))
            }
            systemButton("photo") {
                onImageAction()
            }
            systemButton("text.quote") { controller.prefixCurrentLine(with: "> ") }
            systemButton("list.bullet") { controller.prefixCurrentLine(with: "- ") }
            Menu {
                Button {
                    controller.wrap(prefix: "`", suffix: "`", placeholder: String(localized: "editor.placeholder.code"))
                } label: {
                    Label("editor.toolbar.code", systemImage: "chevron.left.forwardslash.chevron.right")
                }
                Button {
                    controller.wrap(prefix: "\n```\n", suffix: "\n```\n", placeholder: String(localized: "editor.placeholder.codeBlock"))
                } label: {
                    Label("editor.toolbar.codeBlock", systemImage: "curlybraces")
                }
                Divider()
                Button {
                    controller.undo()
                } label: {
                    Label("editor.toolbar.undo", systemImage: "arrow.uturn.backward")
                }
                Button {
                    controller.redo()
                } label: {
                    Label("editor.toolbar.redo", systemImage: "arrow.uturn.forward")
                }
            } label: {
                Image(systemName: "ellipsis")
                    .font(.system(size: 14, weight: .semibold))
                    .foregroundStyle(AppTheme.textPrimary)
            }
            .accessibilityLabel(Text("editor.toolbar.more"))
        }
    }

    private func button(_ label: String, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Text(label)
                .font(.system(size: 12, weight: .bold, design: .rounded))
        }
        .foregroundStyle(AppTheme.textPrimary)
    }

    private func systemButton(_ systemName: String, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Image(systemName: systemName)
                .font(.system(size: 14, weight: .semibold))
        }
        .foregroundStyle(AppTheme.textPrimary)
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
            .toolbar {
                if focused {
                    ToolbarItemGroup(placement: .keyboard) {
                        MarkdownToolbar(controller: controller, onImageAction: onImageAction)
                    }
                }
            }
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

        let host = UIHostingController(rootView: AnyView(
            MarkdownToolbar(controller: controller, onImageAction: onImageAction)
                .padding(.horizontal, 12)
                .padding(.vertical, 6)
                .background(.ultraThinMaterial)
                .clipShape(RoundedRectangle(cornerRadius: 20, style: .continuous))
                .padding(.horizontal, 10)
                .padding(.vertical, 6)
        ))
        host.view.backgroundColor = .clear
        host.view.frame = CGRect(x: 0, y: 0, width: UIScreen.main.bounds.width, height: 56)
        host.view.autoresizingMask = [.flexibleWidth]
        textView.inputAccessoryView = host.view
        context.coordinator.accessoryHost = host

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
        var accessoryHost: UIHostingController<AnyView>?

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
