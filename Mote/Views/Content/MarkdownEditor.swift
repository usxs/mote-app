import SwiftUI
import UIKit

@MainActor
final class MarkdownEditorController: ObservableObject {
    weak var textView: UITextView?
    var textBinding: Binding<String>?
    @Published private(set) var isFocused = false

    func focus() {
        textView?.becomeFirstResponder()
    }

    func setFocused(_ focused: Bool) {
        guard isFocused != focused else { return }
        isFocused = focused
    }

    func insert(_ text: String) {
        guard let textView else { return }
        let range = textView.selectedRange
        let nsText = textView.text as NSString
        let replacement = nsText.replacingCharacters(in: range, with: text)
        textView.text = replacement
        let caret = range.location + (text as NSString).length
        textView.selectedRange = NSRange(location: caret, length: 0)
        commitChange()
    }

    func wrap(prefix: String, suffix: String, placeholder: String) {
        guard let textView else { return }
        let range = textView.selectedRange
        let nsText = textView.text as NSString
        let selected = nsText.substring(with: range)
        let body = selected.isEmpty ? placeholder : selected
        let replacement = prefix + body + suffix
        textView.text = nsText.replacingCharacters(in: range, with: replacement)
        let bodyStart = range.location + (prefix as NSString).length
        textView.selectedRange = NSRange(location: bodyStart, length: (body as NSString).length)
        commitChange()
    }

    func prefixCurrentLine(with marker: String) {
        guard let textView else { return }
        let nsText = textView.text as NSString
        let cursor = min(textView.selectedRange.location, nsText.length)
        let lineRange = nsText.lineRange(for: NSRange(location: cursor, length: 0))
        let line = nsText.substring(with: lineRange)
        let hasPrefix = line.hasPrefix(marker)

        if hasPrefix {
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
        commitChange()
    }

    func insertImage(path: String) {
        wrap(prefix: "\n\n![", suffix: "](\(path))\n\n", placeholder: String(localized: "editor.image.alt"))
    }

    func undo() {
        textView?.undoManager?.undo()
        commitChange()
    }

    func redo() {
        textView?.undoManager?.redo()
        commitChange()
    }

    private func commitChange() {
        guard let textView else { return }
        textBinding?.wrappedValue = textView.text
        textView.becomeFirstResponder()
    }
}

struct MarkdownTextEditor: UIViewRepresentable {
    @Binding var text: String
    let controller: MarkdownEditorController
    let isEditable: Bool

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
        controller.textView = textView
        controller.textBinding = $text
        return textView
    }

    func updateUIView(_ uiView: UITextView, context: Context) {
        context.coordinator.parent = self
        controller.textView = uiView
        controller.textBinding = $text
        if uiView.text != text {
            uiView.text = text
        }
        uiView.isEditable = isEditable
    }

    func makeCoordinator() -> Coordinator {
        Coordinator(parent: self)
    }

    final class Coordinator: NSObject, UITextViewDelegate {
        var parent: MarkdownTextEditor

        init(parent: MarkdownTextEditor) {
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
