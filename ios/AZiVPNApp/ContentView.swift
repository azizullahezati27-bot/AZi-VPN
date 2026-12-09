import SwiftUI

struct ContentView: View {
    @State private var email = ""
    @State private var code = ""
    @State private var session: AZiAuthSession?
    @State private var status = "Sign in with your email to access your AZi account."
    @State private var isBusy = false
    @State private var codeSent = false

    private let store = AZiKeychainSessionStore()
    private let plans: [(name: String, detail: String)] = [
        ("AZi Data", "Monthly plan with a defined data allowance"),
        ("AZi Unlimited", "Monthly plan, subject to published fair-use terms"),
        ("AZi Dedicated", "Priority gateway, when available")
    ]

    private var authClient: AZiSupabaseAuthClient? {
        guard
            let rawURL = Bundle.main.object(forInfoDictionaryKey: "AZI_SUPABASE_URL") as? String,
            let url = URL(string: rawURL),
            let key = Bundle.main.object(forInfoDictionaryKey: "AZI_SUPABASE_PUBLISHABLE_KEY") as? String,
            !key.isEmpty
        else { return nil }
        return AZiSupabaseAuthClient(projectURL: url, publishableKey: key)
    }

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 22) {
                    VStack(alignment: .leading, spacing: 7) {
                        Text("AZi VPN").font(.largeTitle.bold())
                        Text("One account across your supported devices.")
                            .foregroundStyle(.secondary)
                    }

                    authSection

                    VStack(alignment: .leading, spacing: 10) {
                        Text("Connection").font(.headline)
                        HStack(spacing: 12) {
                            Image(systemName: "lock.shield").font(.title2)
                            VStack(alignment: .leading, spacing: 4) {
                                Text("Not configured").font(.headline)
                                Text("A verified VPN gateway profile is required.")
                                    .font(.footnote).foregroundStyle(.secondary)
                            }
                            Spacer()
                        }
                        .padding()
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .background(.thinMaterial, in: RoundedRectangle(cornerRadius: 16))
                        Button("Connect") { }
                            .buttonStyle(.borderedProminent)
                            .disabled(true)
                        Text("VPN connection remains disabled until a real gateway and Packet Tunnel engine are configured.")
                            .font(.caption).foregroundStyle(.secondary)
                    }

                    VStack(alignment: .leading, spacing: 12) {
                        Text("Plans").font(.headline)
                        ForEach(plans, id: \.name) { plan in
                            VStack(alignment: .leading, spacing: 5) {
                                Text(plan.name).font(.headline)
                                Text(plan.detail).font(.subheadline).foregroundStyle(.secondary)
                            }
                            .frame(maxWidth: .infinity, alignment: .leading)
                            .padding()
                            .background(.thinMaterial, in: RoundedRectangle(cornerRadius: 14))
                        }
                        Text("Prices and availability will appear only after gateway capacity and billing are verified.")
                            .font(.caption).foregroundStyle(.secondary)
                    }
                }
                .padding()
            }
            .navigationTitle("Home")
            .navigationBarTitleDisplayMode(.inline)
            .task { await restoreSession() }
        }
    }

    private var authSection: some View {
        VStack(alignment: .leading, spacing: 12) {
            Text(session == nil ? "Email sign-in" : "Account")
                .font(.headline)

            if let session {
                Label(session.email, systemImage: "person.crop.circle")
                    .font(.subheadline)
                Text("Your session is stored securely on this device.")
                    .font(.caption).foregroundStyle(.secondary)
                Button("Sign out", role: .destructive) {
                    signOut()
                }
                .disabled(isBusy)
            } else {
                TextField("Email address", text: $email)
                    .textContentType(.emailAddress)
                    .keyboardType(.emailAddress)
                    .textInputAutocapitalization(.never)
                    .autocorrectionDisabled()
                    .textFieldStyle(.roundedBorder)

                if codeSent {
                    TextField("6-digit email code", text: $code)
                        .keyboardType(.numberPad)
                        .textContentType(.oneTimeCode)
                        .textFieldStyle(.roundedBorder)
                    Button("Verify code") {
                        Task { await verifyCode() }
                    }
                    .buttonStyle(.borderedProminent)
                    .disabled(isBusy || code.isEmpty)
                    Button("Use a different email") {
                        codeSent = false
                        code = ""
                    }
                    .font(.footnote)
                } else {
                    Button("Send sign-in code") {
                        Task { await sendCode() }
                    }
                    .buttonStyle(.borderedProminent)
                    .disabled(isBusy || email.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty)
                }
            }

            if isBusy { ProgressView() }
            Text(status)
                .font(.caption)
                .foregroundStyle(.secondary)
                .fixedSize(horizontal: false, vertical: true)
        }
        .padding()
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(.thinMaterial, in: RoundedRectangle(cornerRadius: 16))
    }

    @MainActor
    private func sendCode() async {
        guard let authClient else {
            status = "Authentication is not configured. Add AZI_SUPABASE_URL and AZI_SUPABASE_PUBLISHABLE_KEY to the app Info.plist build settings."
            return
        }
        isBusy = true
        defer { isBusy = false }
        do {
            try await authClient.sendEmailCode(to: email)
            codeSent = true
            status = "A sign-in code was requested. Check your email."
        } catch {
            status = "Could not send the code. Check the email and Supabase Auth configuration, then try again."
        }
    }

    @MainActor
    private func verifyCode() async {
        guard let authClient else {
            status = "Authentication is not configured for this build."
            return
        }
        isBusy = true
        defer { isBusy = false }
        do {
            let newSession = try await authClient.verifyEmailCode(email: email, code: code)
            try store.save(newSession)
            session = newSession
            code = ""
            status = "Signed in. Your session is saved securely in Keychain."
        } catch {
            status = "Verification failed. Check the code and try again."
        }
    }

    @MainActor
    private func restoreSession() async {
        guard session == nil else { return }
        do {
            guard let saved = try store.load() else { return }
            guard let authClient else {
                status = "A saved session exists, but Supabase is not configured in this build."
                return
            }
            isBusy = true
            defer { isBusy = false }
            let refreshed = try await authClient.refresh(saved)
            try store.save(refreshed)
            session = refreshed
            email = refreshed.email
            status = "Your saved session was securely restored."
        } catch {
            status = "Could not restore the saved session. Check your connection; sign in again if it has expired."
        }
    }

    private func signOut() {
        do {
            try store.clear()
            session = nil
            email = ""
            code = ""
            codeSent = false
            status = "Signed out. The saved session was cleared from this device."
        } catch {
            status = "Could not clear the saved session from Keychain."
        }
    }
}

#Preview {
    ContentView()
}
