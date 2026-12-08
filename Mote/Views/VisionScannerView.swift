import AVFoundation
import SwiftUI
import UIKit
import VisionKit

struct VisionScannerView: View {
    let onCode: @MainActor (String) async -> String?

    @Environment(\.dismiss) private var dismiss
    @Environment(\.scenePhase) private var scenePhase

    @State private var permission: CameraPermission = .checking
    @State private var isVerifying = false
    @State private var errorMessage: String?
    @State private var scanID = UUID()

    private enum CameraPermission {
        case checking
        case authorized
        case denied
        case unsupported
    }

    var body: some View {
        NavigationStack {
            ZStack {
                Color.black
                    .ignoresSafeArea()

                content

                if isVerifying {
                    verifyingOverlay
                } else if let errorMessage {
                    errorOverlay(errorMessage)
                }
            }
            .navigationTitle("bind.scan.title")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("common.close") {
                        dismiss()
                    }
                }
            }
            .toolbarColorScheme(.dark, for: .navigationBar)
            .toolbarBackground(.black.opacity(0.55), for: .navigationBar)
            .toolbarBackground(.visible, for: .navigationBar)
        }
        .task {
            await resolvePermission()
        }
        .onChange(of: scenePhase) { _, newPhase in
            guard newPhase == .active, permission == .denied else { return }
            Task { await resolvePermission() }
        }
    }

    @ViewBuilder
    private var content: some View {
        switch permission {
        case .checking:
            ProgressView()
                .tint(.white)
        case .authorized:
            scannerLayer
        case .denied:
            permissionView
        case .unsupported:
            unsupportedView
        }
    }

    private var scannerLayer: some View {
        ZStack {
            QRScannerView(
                isPaused: isVerifying || errorMessage != nil,
                onCode: handleCode,
                onFailure: { message in
                    guard errorMessage == nil else { return }
                    errorMessage = message
                }
            )
            .id(scanID)
            .ignoresSafeArea()

            ScannerReticle()
                .padding(.horizontal, 40)
                .padding(.vertical, 34)
                .allowsHitTesting(false)

            VStack {
                Spacer()
                Text("bind.scan.hint")
                    .font(.system(.subheadline, design: .rounded, weight: .medium))
                    .foregroundStyle(.white)
                    .padding(.horizontal, 16)
                    .padding(.vertical, 9)
                    .background(.black.opacity(0.45), in: Capsule())
                    .padding(.bottom, 26)
            }
            .allowsHitTesting(false)
        }
    }

    private var verifyingOverlay: some View {
        ZStack {
            Color.black.opacity(0.58)
                .ignoresSafeArea()
            VStack(spacing: 14) {
                ProgressView()
                    .controlSize(.large)
                    .tint(.white)
                Text("bind.scan.verifying")
                    .font(.system(.subheadline, design: .rounded, weight: .medium))
                    .foregroundStyle(.white)
            }
            .padding(24)
            .background(.ultraThinMaterial, in: RoundedRectangle(cornerRadius: 16, style: .continuous))
        }
        .transition(.opacity)
    }

    private func errorOverlay(_ message: String) -> some View {
        ZStack {
            Color.black.opacity(0.62)
                .ignoresSafeArea()
            VStack(spacing: 14) {
                Image(systemName: "exclamationmark.triangle.fill")
                    .font(.system(size: 28, weight: .semibold))
                    .foregroundStyle(Theme.warning)
                Text(message)
                    .font(.system(.subheadline, design: .rounded))
                    .multilineTextAlignment(.center)
                    .foregroundStyle(.white)
                    .fixedSize(horizontal: false, vertical: true)
                HStack(spacing: 10) {
                    Button("common.close") {
                        dismiss()
                    }
                    .buttonStyle(MoteSecondaryButtonStyle(fullWidth: true))
                    Button("bind.scan.retry") {
                        retry()
                    }
                    .buttonStyle(MotePrimaryButtonStyle(fullWidth: true))
                }
                .frame(maxWidth: 320)
            }
            .padding(24)
            .frame(maxWidth: 390)
            .background(.ultraThinMaterial, in: RoundedRectangle(cornerRadius: 18, style: .continuous))
        }
        .transition(.opacity)
    }

    private var permissionView: some View {
        VStack(spacing: 14) {
            Image(systemName: "camera.fill")
                .font(.system(size: 34, weight: .medium))
                .foregroundStyle(.white.opacity(0.9))
            Text("bind.scan.permissionTitle")
                .font(.system(.title3, design: .rounded, weight: .semibold))
                .foregroundStyle(.white)
            Text("bind.scan.permissionBody")
                .font(.subheadline)
                .multilineTextAlignment(.center)
                .foregroundStyle(.white.opacity(0.7))
                .frame(maxWidth: 360)
            Button("bind.scan.openSettings") {
                guard let url = URL(string: UIApplication.openSettingsURLString) else { return }
                UIApplication.shared.open(url)
            }
            .buttonStyle(MotePrimaryButtonStyle())
            .padding(.top, 4)
        }
        .padding(28)
    }

    private var unsupportedView: some View {
        VStack(spacing: 14) {
            Image(systemName: "camera.metering.unknown")
                .font(.system(size: 34, weight: .medium))
                .foregroundStyle(.white.opacity(0.9))
            Text("bind.scan.unsupportedTitle")
                .font(.system(.title3, design: .rounded, weight: .semibold))
                .foregroundStyle(.white)
            Text("bind.scan.unsupportedBody")
                .font(.subheadline)
                .multilineTextAlignment(.center)
                .foregroundStyle(.white.opacity(0.7))
                .frame(maxWidth: 380)
            Button("common.close") {
                dismiss()
            }
            .buttonStyle(MoteSecondaryButtonStyle())
            .padding(.top, 4)
        }
        .padding(28)
    }

    private func handleCode(_ code: String) {
        guard !isVerifying else { return }
        isVerifying = true
        errorMessage = nil

        Task {
            let error = await onCode(code)
            isVerifying = false
            if let error {
                errorMessage = error
            } else {
                dismiss()
            }
        }
    }

    private func retry() {
        errorMessage = nil
        isVerifying = false
        scanID = UUID()
    }

    private func resolvePermission() async {
        guard DataScannerViewController.isSupported else {
            permission = .unsupported
            return
        }

        switch AVCaptureDevice.authorizationStatus(for: .video) {
        case .authorized:
            permission = .authorized
        case .notDetermined:
            let granted = await AVCaptureDevice.requestAccess(for: .video)
            permission = granted ? .authorized : .denied
        case .denied, .restricted:
            permission = .denied
        @unknown default:
            permission = .denied
        }
    }
}

private struct ScannerReticle: View {
    var body: some View {
        GeometryReader { proxy in
            let side = min(proxy.size.width, proxy.size.height) * 0.72
            RoundedRectangle(cornerRadius: 24, style: .continuous)
                .stroke(.white.opacity(0.9), style: StrokeStyle(lineWidth: 3, dash: [34, 12]))
                .frame(width: side, height: side)
                .position(x: proxy.size.width / 2, y: proxy.size.height / 2)
        }
    }
}

private struct QRScannerView: UIViewControllerRepresentable {
    let isPaused: Bool
    let onCode: @MainActor (String) -> Void
    let onFailure: @MainActor (String) -> Void

    func makeCoordinator() -> Coordinator {
        Coordinator(onCode: onCode, onFailure: onFailure)
    }

    func makeUIViewController(context: Context) -> DataScannerViewController {
        let controller = DataScannerViewController(
            recognizedDataTypes: [.barcode(symbologies: [.qr])],
            qualityLevel: .balanced,
            recognizesMultipleItems: false,
            isHighFrameRateTrackingEnabled: false,
            isHighlightingEnabled: true
        )
        controller.delegate = context.coordinator
        context.coordinator.controller = controller
        return controller
    }

    func updateUIViewController(_ controller: DataScannerViewController, context: Context) {
        context.coordinator.onCode = onCode
        context.coordinator.onFailure = onFailure

        if isPaused {
            if controller.isScanning {
                controller.stopScanning()
            }
        } else if !controller.isScanning {
            context.coordinator.startScanning()
        }
    }

    static func dismantleUIViewController(_ controller: DataScannerViewController, coordinator: Coordinator) {
        controller.stopScanning()
    }

    @MainActor
    final class Coordinator: NSObject, DataScannerViewControllerDelegate {
        var onCode: @MainActor (String) -> Void
        var onFailure: @MainActor (String) -> Void
        weak var controller: DataScannerViewController?

        private var isHandling = false
        private var didReportStartFailure = false

        init(
            onCode: @escaping @MainActor (String) -> Void,
            onFailure: @escaping @MainActor (String) -> Void
        ) {
            self.onCode = onCode
            self.onFailure = onFailure
        }

        func startScanning() {
            guard let controller else { return }
            do {
                try controller.startScanning()
            } catch {
                guard !didReportStartFailure else { return }
                didReportStartFailure = true
                onFailure(String(localized: "bind.scan.cameraError"))
            }
        }

        func dataScanner(
            _ dataScanner: DataScannerViewController,
            didAdd addedItems: [RecognizedItem],
            allItems: [RecognizedItem]
        ) {
            guard !isHandling else { return }

            for item in addedItems {
                guard case let .barcode(barcode) = item,
                      let payload = barcode.payloadStringValue,
                      !payload.isEmpty else {
                    continue
                }
                isHandling = true
                dataScanner.stopScanning()
                onCode(payload)
                return
            }
        }
    }
}
