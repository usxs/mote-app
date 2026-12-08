import SwiftUI
import UIKit

@MainActor
final class MarkdownEditorController: ObservableObject {
    weak var textView: UITextView?
    var textBinding: Binding<String>?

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
    let onImageAction: () -> Void

    init(
        text: Binding<String>,
        controller: MarkdownEditorController,
        isEditable: Bool,
        onImageAction: @escaping () -> Void = {}
    ) {
        _text = text
        self.controller = controller
        self.isEditable = isEditable
        self.onImageAction = onImageAction
    }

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
        textView.inputAccessoryView = makeAccessoryView(coordinator: context.coordinator)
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

    @MainActor
    private func makeAccessoryView(coordinator: Coordinator) -> UIView {
        let container = UIView(frame: CGRect(x: 0, y: 0, width: UIScreen.main.bounds.width, height: 48))
        container.autoresizingMask = [.flexibleWidth]
        container.backgroundColor = AppTheme.backgroundUIColor

        let divider = UIView()
        divider.translatesAutoresizingMaskIntoConstraints = false
        divider.backgroundColor = AppTheme.dividerUIColor
        container.addSubview(divider)

        let scrollView = UIScrollView()
        scrollView.translatesAutoresizingMaskIntoConstraints = false
        scrollView.showsHorizontalScrollIndicator = false
        scrollView.alwaysBounceHorizontal = false
        container.addSubview(scrollView)

        let stack = UIStackView(arrangedSubviews: [
            accessoryButton(title: "H1", action: .heading1, coordinator: coordinator),
            accessoryButton(title: "H2", action: .heading2, coordinator: coordinator),
            accessoryButton(title: "B", action: .bold, coordinator: coordinator),
            accessoryButton(title: "I", action: .italic, coordinator: coordinator),
            accessoryButton(systemImage: "link", action: .link, coordinator: coordinator),
            accessoryButton(
                systemImage: "photo",
                accessibilityLabel: String(localized: "editor.toolbar.image"),
                action: .image,
                coordinator: coordinator
            ),
            accessoryButton(systemImage: "chevron.left.forwardslash.chevron.right", action: .inlineCode, coordinator: coordinator),
            accessoryButton(systemImage: "curlybraces", action: .codeBlock, coordinator: coordinator),
            accessoryButton(systemImage: "text.quote", action: .quote, coordinator: coordinator),
            accessoryButton(systemImage: "list.bullet", action: .bullet, coordinator: coordinator),
            accessoryButton(systemImage: "arrow.uturn.backward", action: .undo, coordinator: coordinator),
            accessoryButton(systemImage: "arrow.uturn.forward", action: .redo, coordinator: coordinator)
        ])
        stack.translatesAutoresizingMaskIntoConstraints = false
        stack.axis = .horizontal
        stack.alignment = .center
        stack.spacing = 18
        scrollView.addSubview(stack)

        NSLayoutConstraint.activate([
            divider.topAnchor.constraint(equalTo: container.topAnchor),
            divider.leadingAnchor.constraint(equalTo: container.leadingAnchor),
            divider.trailingAnchor.constraint(equalTo: container.trailingAnchor),
            divider.heightAnchor.constraint(equalToConstant: 0.5),

            scrollView.topAnchor.constraint(equalTo: container.topAnchor, constant: 0.5),
            scrollView.leadingAnchor.constraint(equalTo: container.leadingAnchor),
            scrollView.trailingAnchor.constraint(equalTo: container.trailingAnchor),
            scrollView.bottomAnchor.constraint(equalTo: container.bottomAnchor),

            stack.leadingAnchor.constraint(equalTo: scrollView.contentLayoutGuide.leadingAnchor, constant: 14),
            stack.trailingAnchor.constraint(equalTo: scrollView.contentLayoutGuide.trailingAnchor, constant: -14),
            stack.topAnchor.constraint(equalTo: scrollView.contentLayoutGuide.topAnchor),
            stack.bottomAnchor.constraint(equalTo: scrollView.contentLayoutGuide.bottomAnchor),
            stack.heightAnchor.constraint(equalTo: scrollView.frameLayoutGuide.heightAnchor)
        ])

        return container
    }

    @MainActor
    private func accessoryButton(
        title: String? = nil,
        systemImage: String? = nil,
        accessibilityLabel: String? = nil,
        action: MarkdownAccessoryAction,
        coordinator: Coordinator
    ) -> UIButton {
        let button = UIButton(type: .system)
        button.tag = action.rawValue
        button.addTarget(coordinator, action: #selector(Coordinator.accessoryTapped(_:)), for: .touchUpInside)
        button.tintColor = AppTheme.textPrimaryUIColor

        if let title {
            button.setTitle(title, for: .normal)
            button.setTitleColor(AppTheme.textPrimaryUIColor, for: .normal)
            button.titleLabel?.font = .systemFont(ofSize: 12, weight: .bold)
        } else if let systemImage {
            let configuration = UIImage.SymbolConfiguration(pointSize: 15, weight: .semibold)
            button.setImage(UIImage(systemName: systemImage, withConfiguration: configuration), for: .normal)
        }

        button.accessibilityLabel = accessibilityLabel ?? title ?? systemImage
        button.heightAnchor.constraint(equalToConstant: 36).isActive = true
        button.widthAnchor.constraint(greaterThanOrEqualToConstant: 28).isActive = true
        return button
    }

    final class Coordinator: NSObject, UITextViewDelegate {
        var parent: MarkdownTextEditor

        init(parent: MarkdownTextEditor) {
            self.parent = parent
        }

        @objc func accessoryTapped(_ sender: UIButton) {
            guard let action = MarkdownAccessoryAction(rawValue: sender.tag) else { return }
            switch action {
            case .heading1:
                parent.controller.prefixCurrentLine(with: "# ")
            case .heading2:
                parent.controller.prefixCurrentLine(with: "## ")
            case .bold:
                parent.controller.wrap(
                    prefix: "**",
                    suffix: "**",
                    placeholder: String(localized: "editor.placeholder.bold")
                )
            case .italic:
                parent.controller.wrap(
                    prefix: "*",
                    suffix: "*",
                    placeholder: String(localized: "editor.placeholder.italic")
                )
            case .link:
                parent.controller.wrap(
                    prefix: "[",
                    suffix: "]()",
                    placeholder: String(localized: "editor.link.text")
                )
            case .image:
                parent.onImageAction()
            case .inlineCode:
                parent.controller.wrap(
                    prefix: "`",
                    suffix: "`",
                    placeholder: String(localized: "editor.placeholder.code")
                )
            case .codeBlock:
                parent.controller.wrap(
                    prefix: "\n```\n",
                    suffix: "\n```\n",
                    placeholder: String(localized: "editor.placeholder.codeBlock")
                )
            case .quote:
                parent.controller.prefixCurrentLine(with: "> ")
            case .bullet:
                parent.controller.prefixCurrentLine(with: "- ")
            case .undo:
                parent.controller.undo()
            case .redo:
                parent.controller.redo()
            }
        }

        func textViewDidChange(_ textView: UITextView) {
            parent.text = textView.text
        }
    }
}

private enum MarkdownAccessoryAction: Int, CaseIterable {
    case heading1
    case heading2
    case bold
    case italic
    case link
    case image
    case inlineCode
    case codeBlock
    case quote
    case bullet
    case undo
    case redo
}
