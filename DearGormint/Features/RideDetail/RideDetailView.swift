import MapKit
import SwiftUI

struct RideDetailView: View {
    let ride: RideSummary
    @ObservedObject var store: RideStore

    @Environment(\.dismiss) private var dismiss
    @State private var isConfirmingDeletion = false

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: DearGormintLayout.sectionSpacing) {
                reportCard
                stats
                rideMap
                breakdown
                eventList
                exportSection
                methodology
            }
            .padding(DearGormintLayout.screenInset)
        }
        .background(Color.receiptCanvas.ignoresSafeArea())
        .foregroundStyle(Color.receiptInk)
        .navigationTitle("ট্রিপের বিবরণ")
        .navigationBarTitleDisplayMode(.inline)
        .toolbar(.visible, for: .navigationBar)
        .toolbar {
            ToolbarItem(placement: .topBarTrailing) {
                Button("মুছুন", role: .destructive) {
                    isConfirmingDeletion = true
                }
            }
        }
        .confirmationDialog(
            "এই ট্রিপ ও তার কাঁচা CSV ফাইল মুছে ফেলবেন?",
            isPresented: $isConfirmingDeletion,
            titleVisibility: .visible
        ) {
            Button("ট্রিপ মুছুন", role: .destructive) {
                store.delete(ride)
                dismiss()
            }
            Button("বাতিল", role: .cancel) {}
        }
    }

    private var reportCard: some View {
        VStack(alignment: .leading, spacing: DearGormintLayout.itemSpacing) {
            Text("বাইক ঠিক আছে। জিজ্ঞেস করার জন্য ধন্যবাদ।")
                .font(.plex(.title2, .bold))
            ImpactCost(title: "গর্তের বিল", amount: ride.protestTotal)
            Text("ফোনে রেকর্ড করা ঝাঁকুনি থেকে হিসাব করা হয়েছে।")
                .font(.plex(.footnote))
                .foregroundStyle(.secondary)
            Text("রিপোর্ট আইডি DHK/\(ride.startedAt.formatted(.dateTime.year()))/\(ride.id.uuidString.prefix(6).uppercased())")
                .font(.plex(.caption))
                .foregroundStyle(.secondary)
        }
        .deargormintCard()
    }

    @ViewBuilder
    private var rideMap: some View {
        if !ride.route.isEmpty || ride.events.contains(where: { $0.coordinate != nil }) {
            VStack(alignment: .leading, spacing: 8) {
                routeMap
                Text("সঠিক রুট আপনার আইফোনেই থাকে, যতক্ষণ না আপনি এক্সপোর্ট করছেন।")
                    .font(.plex(.footnote))
                    .foregroundStyle(.secondary)
            }
        }
    }

    private var routeMap: some View {
        Map(initialPosition: .region(mapRegion)) {
            if ride.route.count >= 2 {
                MapPolyline(coordinates: ride.route.map(\.coordinate))
                    .stroke(Color.receiptInk, lineWidth: 4)
            }
            ForEach(ride.events) { event in
                if let coordinate = event.coordinate {
                    Marker(event.severity.title, systemImage: event.severity.systemImage, coordinate: coordinate)
                        .tint(event.severity.tint)
                }
            }
        }
        .mapStyle(.standard(elevation: .flat))
        .frame(height: 280)
        .clipShape(.rect(cornerRadius: DearGormintLayout.cardRadius))
    }

    private var stats: some View {
        MetricGroup {
            MetricTile(title: "দূরত্ব", value: DearGormintFormat.distance(ride.distanceMeters))
            MetricTile(title: "সময়কাল", value: DearGormintFormat.duration(ride.duration))
            MetricTile(title: "ঝাঁকুনি", value: "\(ride.events.count)")
        }
    }

    private var breakdown: some View {
        VStack(alignment: .leading, spacing: DearGormintLayout.itemSpacing) {
            Text("এই টাকা কীভাবে এলো")
                .font(.plex(.headline, .medium))
            invoiceLine(
                "সামান্য ঝাঁকুনি × \(ride.minorCount)",
                amount: ride.minorCount * ProtestRateCard.current.minorAmount
            )
            invoiceLine(
                "মাঝারি ঝাঁকুনি × \(ride.majorCount)",
                amount: ride.majorCount * ProtestRateCard.current.majorAmount
            )
            invoiceLine(
                "তীব্র ঝাঁকুনি × \(ride.catastrophicCount)",
                amount: ride.catastrophicCount * ProtestRateCard.current.catastrophicAmount
            )
            if ride.majorCount + ride.catastrophicCount > 0 {
                invoiceLine(
                    "খারাপ রাস্তার অতিরিক্ত চার্জ",
                    amount: ProtestRateCard.current.riderDiscomfortSurcharge
                )
            }
            Divider()
            invoiceLine("আনুমানিক মোট", amount: ride.protestTotal, isBold: true)
        }
        .deargormintCard()
    }

    @ViewBuilder
    private var eventList: some View {
        VStack(alignment: .leading, spacing: DearGormintLayout.itemSpacing) {
            Text("রেকর্ড করা ঝাঁকুনি")
                .font(.plex(.headline, .medium))
            if ride.events.isEmpty {
                Text("কোনো ঝাঁকুনি রেকর্ড হয়নি। কাল আবার একই রাস্তা?")
                    .font(.plex(.subheadline))
                    .foregroundStyle(.secondary)
            } else {
                ForEach(ride.events) { event in
                    ImpactRow(event: event)
                    if event.id != ride.events.last?.id {
                        Divider()
                    }
                }
            }
        }
        .deargormintCard()
    }

    private var exportSection: some View {
        VStack(alignment: .leading, spacing: DearGormintLayout.itemSpacing) {
            Text("শেয়ার ও এক্সপোর্ট")
                .font(.plex(.headline, .medium))
            ShareLink(item: protestShareText) {
                Label("ট্রিপের সারাংশ শেয়ার করুন", systemImage: "square.and.arrow.up")
                    .frame(maxWidth: .infinity, alignment: .leading)
            }
            .buttonStyle(.borderedProminent)
            .tint(Color.receiptInk)

            if let motionURL = store.fileURL(forRelativePath: ride.motionCSVRelativePath) {
                ShareLink(item: motionURL) {
                    Label("মোশন CSV শেয়ার করুন", systemImage: "waveform.path")
                        .frame(maxWidth: .infinity, alignment: .leading)
                }
                .buttonStyle(.bordered)
            }
            if let locationURL = store.fileURL(forRelativePath: ride.locationCSVRelativePath) {
                ShareLink(item: locationURL) {
                    Label("লোকেশন CSV শেয়ার করুন", systemImage: "location")
                        .frame(maxWidth: .infinity, alignment: .leading)
                }
                .buttonStyle(.bordered)
            }
        }
        .controlSize(.large)
        .deargormintCard()
    }

    private var methodology: some View {
        VStack(alignment: .leading, spacing: 8) {
            Label("ঝাঁকুনি কীভাবে মাপা হয়", systemImage: "waveform.path.ecg")
                .font(.plex(.subheadline, .medium))
            Text("ফোনের সেন্সর রাস্তার ঝাঁকুনি ধরে। গর্ত নিশ্চিত করতে চোখে দেখে যাচাই দরকার। ডিটেক্টর \(ride.detectorVersion) \(ride.motionSampleCount)টি মোশন স্যাম্পল ও \(ride.locationSampleCount)টি GPS স্যাম্পল রেকর্ড করেছে।")
                .font(.plex(.caption))
                .foregroundStyle(.secondary)
        }
    }

    private var protestShareText: String {
        """
        প্রিয় সরকার · ট্রিপের সারাংশ
        রিপোর্ট আইডি DHK/\(ride.startedAt.formatted(.dateTime.year()))/\(ride.id.uuidString.prefix(6).uppercased())

        \(DearGormintFormat.distance(ride.distanceMeters)) চড়া হয়েছে · \(ride.events.count)টি সেন্সরে ধরা পড়া ঝাঁকুনি
        আনুমানিক ক্ষতির হিসাব: \(DearGormintFormat.taka(ride.protestTotal))

        হিসাবটি প্রিয় সরকারের ঝাঁকুনির হার অনুযায়ী। ফোনের সেন্সর ঝাঁকুনি ধরে; গর্ত নিশ্চিত করতে চোখে দেখে যাচাই দরকার।
        """
    }

    private func invoiceLine(_ title: String, amount: Int, isBold: Bool = false) -> some View {
        HStack {
            Text(title)
            Spacer()
            Text(DearGormintFormat.taka(amount))
                .monospacedDigit()
        }
        .font(isBold ? .plex(.headline, .bold) : .plex(.subheadline))
    }

    private var mapRegion: MKCoordinateRegion {
        let coordinates = ride.route.map(\.coordinate) + ride.events.compactMap(\.coordinate)
        guard let first = coordinates.first else {
            return MKCoordinateRegion(
                center: CLLocationCoordinate2D(latitude: 23.8103, longitude: 90.4125),
                span: MKCoordinateSpan(latitudeDelta: 0.1, longitudeDelta: 0.1)
            )
        }

        let latitudes = coordinates.map(\.latitude)
        let longitudes = coordinates.map(\.longitude)
        let minimumLatitude = latitudes.min() ?? first.latitude
        let maximumLatitude = latitudes.max() ?? first.latitude
        let minimumLongitude = longitudes.min() ?? first.longitude
        let maximumLongitude = longitudes.max() ?? first.longitude

        return MKCoordinateRegion(
            center: CLLocationCoordinate2D(
                latitude: (minimumLatitude + maximumLatitude) / 2,
                longitude: (minimumLongitude + maximumLongitude) / 2
            ),
            span: MKCoordinateSpan(
                latitudeDelta: max(0.01, (maximumLatitude - minimumLatitude) * 1.35),
                longitudeDelta: max(0.01, (maximumLongitude - minimumLongitude) * 1.35)
            )
        )
    }

}
