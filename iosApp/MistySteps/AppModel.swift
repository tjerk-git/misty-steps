import Foundation
import Shared

/// A full-screen page shown on top of the map.
enum Route: String {
    case onboarding, picker, stats, about, you
}

/// Which page is open, and the first-run flow (onboarding, then the question about counting opens, then the province
/// picker). The stage rules are the shared `FirstRun` ones; the saved flags use the same names as the Android app.
final class AppModel: ObservableObject {
    @Published var route: Route?

    private let defaults = UserDefaults.standard

    /// The Santa Rat card (see the shared `RatAnnouncement`): due once the first-run flow has been decided and no page is open.
    @Published private var started = false
    @Published private var ratSeen: Bool

    init() {
        ratSeen = UserDefaults.standard.bool(forKey: RatAnnouncement.shared.SEEN_KEY)
    }

    var ratCardDue: Bool {
        RatAnnouncement.shared.due(stage: started && route == nil ? .done : .onboarding, seen: ratSeen)
    }

    /// The card was answered: "Try the rat" ([tryIt]) also makes it your character. Answers once, however fast the taps come.
    func finishRatCard(tryIt: Bool) {
        if ratSeen { return }
        if tryIt, let rat = Characters.shared.all.first(where: { $0.id == RatAnnouncement.shared.CHARACTER_ID }) {
            Characters.shared.select(c: rat)
        }
        defaults.set(true, forKey: RatAnnouncement.shared.SEEN_KEY)
        ratSeen = true
    }
    private let pickerSeen = "picker_seen"

    /// True once the picker exists on this platform; until then its stage counts as seen.
    var pickerAvailable = false

    /// The first step still due, or nil when the first-run flow is finished. The onboarding is shown again whenever the version
    /// the app ships (FirstRun.ONBOARDING_VERSION) is newer than the one this phone has seen, existing users and testers included.
    private func dueStage() -> Route? {
        let stage = FirstRun.shared.stage(
            onboardingSeen: Int32(defaults.integer(forKey: FirstRun.shared.ONBOARDING_VERSION_KEY)),
            pickerSeen: defaults.bool(forKey: pickerSeen))
        switch stage {
        case .onboarding: return .onboarding
        case .picker: return pickerAvailable ? .picker : nil // no picker on this platform yet: nothing more to ask
        default: return nil
        }
    }

    /// At launch: show the first step that is due. A launch argument `-route <page>` opens that page instead (for testing).
    func start() {
        started = true
        // Test hook: -ratcard 1 shows the Santa Rat card whatever the saved flag says.
        if defaults.integer(forKey: "ratcard") > 0 { route = nil; ratSeen = false; return }
        if let forced = defaults.string(forKey: "route"), let r = Route(rawValue: forced) { route = r; return }
        route = dueStage()
    }

    /// A first-run page was finished: remember it and show the next step, if any.
    func finishOnboarding() {
        defaults.set(Int(FirstRun.shared.ONBOARDING_VERSION), forKey: FirstRun.shared.ONBOARDING_VERSION_KEY)
        route = dueStage()
    }

    func finishPicker() {
        defaults.set(true, forKey: pickerSeen)
        defaults.set(Int(FirstRun.shared.ONBOARDING_VERSION), forKey: FirstRun.shared.ONBOARDING_VERSION_KEY)
        route = dueStage()
    }

    func close() { route = nil }
}
