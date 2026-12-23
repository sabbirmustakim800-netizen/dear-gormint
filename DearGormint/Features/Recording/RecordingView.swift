import SwiftUI

struct RecordingView: View {
    @ObservedObject var session: RideSessionController
    @State private var isShowingStopConfirmation = false

    var body: some View {
        ZStack {
            Color.receiptCanvas.ignoresSafeArea()
            ScrollView {
                VStack(alignment: .leading, spacing: DearGormintLayout.sectionSpacing) {
                    recordingHeader
                    total
                    primaryMetrics
                    sensorHealth
                    recentImpacts
                }
                .padding(DearGormintLayout.screenInset)
            }
            .safeAreaInset(edge: .bottom, spacing: 0) {
                VStack(spacing: 8) {
                    stopButton
                    Text("ফোন ব্যবহার করুন শুধু থেমে থাকা অবস্থায়।")
                        .font(.plex(.footnote))
                        .foregroundStyle(.secondary)
                }
                .padding(DearGormintLayout.screenInset)
                .background(Color.receiptPaper)
            }

            if session.state == .stopping {
                Color.black.opacity(0.7).ignoresSafeArea()
                ProgressView("ট্রিপ সেভ হচ্ছে…")
                    .tint(.receiptInk)
                    .foregroundStyle(Color.receiptInk)
                    .padding(24)
                    .background(Color.receiptPaper, in: .rect(cornerRadius: DearGormintLayout.cardRadius))
                    .accessibilityAddTraits(.isModal)
            }
        }
        .foregroundStyle(Color.receiptInk)
        .statusBarHidden()
        .confirmationDialog(
            "ট্রিপ থামিয়ে সেভ করবেন?",
            isPresented: $isShowingStopConfirmation,
            titleVisibility: .visible
        ) {
            Button("রাইড থামান", role: .destructive) {
                session.stopRide()
            }
            Button("রেকর্ড চালু রাখুন", role: .cancel) {}
        }
    }

    private var recordingHeader: some View {
        HStack {
            HStack(spacing: 8) {
                Circle()
                    .fill(.red)
                    .frame(width: 10, height: 10)
                    .accessibilityHidden(true)
                Text(session.isCalibrating ? "ক্যালিব্রেট হচ্ছে" : "রেকর্ড হচ্ছে")
                    .font(.plex(.caption, .bold))
                    .tracking(1.2)
            }
            Spacer()
            Text(DearGormintFormat.duration(session.elapsedTime))
                .font(.plex(.headline, .medium)).monospacedDigit()
        }
    }

    private var total: some View {
        VStack(alignment: .leading, spacing: DearGormintLayout.itemSpacing) {
            ImpactCost(title: "গর্তের বিল", amount: session.protestTotal)
            Text("আমার কোমরও হিসাব রাখছে।")
                .font(.plex(.footnote))
                .foregroundStyle(.secondary)
        }
        .deargormintCard()
    }

    private var primaryMetrics: some View {
        MetricGroup {
            MetricTile(title: "দূরত্ব", value: DearGormintFormat.distance(session.distanceMeters))
            MetricTile(title: "ঝাঁকুনি", value: "\(session.events.count)")
        }
    }

    private var sensorHealth: some View {
        VStack(alignment: .leading, spacing: DearGormintLayout.itemSpacing) {
            HStack {
                Label("সেন্সরের অবস্থা", systemImage: "waveform.path.ecg")
                    .font(.plex(.subheadline, .medium))
                Spacer()
                Text("\(Int(session.estimatedSampleRate.rounded())) Hz")
                    .font(.plex(.subheadline)).monospacedDigit()
                    .foregroundStyle(sampleRateColor)
            }

            ProgressView(value: min(abs(session.latestVerticalAcceleration) / 15, 1))
                .tint(.receiptInk)

            HStack {
                Text(session.locationStatusText)
                Spacer()
                if let accuracy = session.locationAccuracy {
                    Text("±\(Int(accuracy.rounded())) মি")
                }
            }
            .font(.plex(.caption))
            .foregroundStyle(.secondary)

            if session.isCalibrating {
                Text("৩ সেকেন্ড স্থির থাকুন। দাঁড়িয়ে থাকলেও চলবে।")
                    .font(.plex(.caption))
                    .foregroundStyle(Color.receiptInk)
            }
        }
        .deargormintCard()
    }

    @ViewBuilder
    private var recentImpacts: some View {
        if !session.events.isEmpty {
            VStack(alignment: .leading, spacing: DearGormintLayout.itemSpacing) {
                Text("সাম্প্রতিক ঝাঁকুনি")
                    .font(.plex(.headline, .medium))
                ForEach(session.events.suffix(3).reversed()) { event in
                    ImpactRow(event: event)
                        .deargormintCard()
                }
            }
        }
    }

    private var stopButton: some View {
        Button {
            isShowingStopConfirmation = true
        } label: {
            Label("রাইড থামান", systemImage: "stop.fill")
                .font(.plex(.headline, .medium))
                .frame(maxWidth: .infinity)
                .frame(minHeight: 44)
        }
        .buttonStyle(.borderedProminent)
        .tint(.receiptInk)
        .foregroundStyle(.white)
        .disabled(session.state != .recording)
    }

    private var sampleRateColor: Color {
        switch session.estimatedSampleRate {
        case 90...110: .receiptInk
        case 70..<90, 110...130: .receiptMuted
        default: .red
        }
    }
}
