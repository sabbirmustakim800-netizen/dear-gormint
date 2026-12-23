import SwiftUI

struct HistoryView: View {
    @ObservedObject var store: RideStore

    var body: some View {
        NavigationStack {
            List {
                header
                    .padding(.bottom, DearGormintLayout.sectionSpacing)
                    .listRowInsets(EdgeInsets())
                    .listRowSeparator(.hidden)
                    .listRowBackground(Color.clear)

                receipt
                    .padding(.bottom, DearGormintLayout.sectionSpacing)
                    .listRowInsets(EdgeInsets())
                    .listRowSeparator(.hidden)
                    .listRowBackground(Color.clear)

                if !store.rides.isEmpty {
                    Section {
                        ForEach(store.rides) { ride in
                            NavigationLink {
                                RideDetailView(ride: ride, store: store)
                            } label: {
                                RideRow(ride: ride)
                                    .frame(minHeight: 44)
                                    .padding(.vertical, 4)
                            }
                        }
                        .onDelete { offsets in
                            let ridesToDelete = offsets.map { store.rides[$0] }
                            for ride in ridesToDelete {
                                store.delete(ride)
                            }
                        }
                        .listRowInsets(EdgeInsets(
                            top: 4, leading: DearGormintLayout.screenInset,
                            bottom: 4, trailing: DearGormintLayout.screenInset
                        ))
                        .listRowBackground(Color.receiptPaper)
                    } header: {
                        Text("সেভ করা ট্রিপ")
                            .font(.plex(.headline, .medium))
                            .accessibilityAddTraits(.isHeader)
                            .padding(.bottom, 8)
                            .listRowInsets(EdgeInsets())
                    }
                }
            }
            .listStyle(.plain)
            .environment(\.defaultMinListRowHeight, 0)
            .contentMargins(DearGormintLayout.screenInset, for: .scrollContent)
            .scrollContentBackground(.hidden)
            .background(Color.receiptCanvas.ignoresSafeArea())
            .foregroundStyle(Color.receiptInk)
            .toolbar(.hidden, for: .navigationBar)
        }
    }

    private var header: some View {
        VStack(alignment: .leading, spacing: 20) {
            VStack(alignment: .leading, spacing: 2) {
                Text("প্রিয় সরকার")
                    .font(.plex(.headline, .bold))
                Text("বাংলাদেশ")
                    .font(.plex(.caption))
                    .foregroundStyle(Color.receiptMuted)
            }
            Text("ইতিহাস")
                .font(.plex(.largeTitle, .medium))
                .accessibilityAddTraits(.isHeader)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }

    private var receipt: some View {
        VStack(alignment: .leading, spacing: DearGormintLayout.itemSpacing) {
            ImpactCost(title: "সর্বকালের গর্তের বিল", amount: store.totalClaimed)
            Text("\(store.rides.count) ট্রিপ · \(store.totalEvents) ঝাঁকুনি")
                .font(.plex(.caption))

            if store.rides.isEmpty {
                Divider()
                VStack(alignment: .leading, spacing: 4) {
                    Text("কোনো সেভ করা ট্রিপ নেই")
                        .font(.plex(.subheadline, .medium))
                    Text("হয়তো রাস্তা ঠিক আছে। আমরা যাচাই করিনি।")
                        .font(.plex(.caption))
                        .foregroundStyle(Color.receiptMuted)
                }
            }
        }
        .deargormintCard()
    }
}
