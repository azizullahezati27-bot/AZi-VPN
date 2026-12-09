import SwiftUI

struct ContentView: View {
    private let plans: [(name: String, detail: String)] = [
        ("AZi Data", "Monthly plan with a defined data allowance"),
        ("AZi Unlimited", "Monthly plan, subject to published fair-use terms"),
        ("AZi Dedicated", "Priority gateway, when available")
    ]

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 24) {
                    VStack(alignment: .leading, spacing: 8) {
                        Text("AZi VPN")
                            .font(.largeTitle.bold())
                        Text("One account across your supported devices.")
                            .foregroundStyle(.secondary)
                    }

                    VStack(alignment: .leading, spacing: 10) {
                        Text("Connection")
                            .font(.headline)
                        HStack(spacing: 12) {
                            Image(systemName: "lock.shield")
                                .font(.title2)
                            VStack(alignment: .leading, spacing: 4) {
                                Text("Not configured")
                                    .font(.headline)
                                Text("Add an authorized VPN profile to enable a connection.")
                                    .font(.footnote)
                                    .foregroundStyle(.secondary)
                            }
                            Spacer()
                        }
                        .padding()
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .background(.thinMaterial, in: RoundedRectangle(cornerRadius: 16))
                        Button("Connect") { }
                            .buttonStyle(.borderedProminent)
                            .disabled(true)
                        Text("Connection is disabled until a real gateway profile and the Packet Tunnel implementation are configured.")
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }

                    VStack(alignment: .leading, spacing: 12) {
                        Text("Plans")
                            .font(.headline)
                        ForEach(plans, id: \.name) { plan in
                            VStack(alignment: .leading, spacing: 5) {
                                Text(plan.name).font(.headline)
                                Text(plan.detail)
                                    .font(.subheadline)
                                    .foregroundStyle(.secondary)
                            }
                            .frame(maxWidth: .infinity, alignment: .leading)
                            .padding()
                            .background(.thinMaterial, in: RoundedRectangle(cornerRadius: 14))
                        }
                        Text("Prices and availability will appear only after gateway capacity and billing are verified.")
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                }
                .padding()
            }
            .navigationTitle("Home")
            .navigationBarTitleDisplayMode(.inline)
        }
    }
}

#Preview {
    ContentView()
}
