import ActivityKit
import Foundation

@available(iOS 16.1, *)
@MainActor
final class PetLiveActivityController: ObservableObject {
    @Published private(set) var isRunning = false
    @Published private(set) var message: String?
    private var activity: Activity<PetActivityAttributes>?

    init() {
        activity = Activity<PetActivityAttributes>.activities.first
        isRunning = activity != nil
    }

    func start(petName: String, symbol: String, mood: String, isMoving: Bool) async {
        guard ActivityAuthorizationInfo().areActivitiesEnabled else {
            message = "Activa las Actividades en vivo en Ajustes."
            return
        }
        if let current = Activity<PetActivityAttributes>.activities.first {
            activity = current
            await update(petName: petName, symbol: symbol, mood: mood, isMoving: isMoving)
            return
        }
        let attributes = PetActivityAttributes(petName: petName, petSymbol: symbol)
        let state = PetActivityAttributes.ContentState(mood: mood, status: statusText(mood: mood, isMoving: isMoving), isMoving: isMoving, updatedAt: Date())
        do {
            activity = try Activity.request(attributes: attributes, content: ActivityContent(state: state, staleDate: nil), pushType: nil)
            isRunning = true
            message = "Mascota visible en Actividades en vivo."
        } catch {
            message = "No se pudo iniciar: \(error.localizedDescription)"
        }
    }

    func update(petName: String, symbol: String, mood: String, isMoving: Bool) async {
        guard let current = activity ?? Activity<PetActivityAttributes>.activities.first else { return }
        if current.attributes.petName != petName || current.attributes.petSymbol != symbol {
            await current.end(nil, dismissalPolicy: .immediate)
            activity = nil
            isRunning = false
            await start(petName: petName, symbol: symbol, mood: mood, isMoving: isMoving)
            return
        }
        let state = PetActivityAttributes.ContentState(mood: mood, status: statusText(mood: mood, isMoving: isMoving), isMoving: isMoving, updatedAt: Date())
        await current.update(ActivityContent(state: state, staleDate: nil))
        isRunning = true
    }

    func stop() async {
        guard let current = activity ?? Activity<PetActivityAttributes>.activities.first else { return }
        await current.end(nil, dismissalPolicy: .immediate)
        activity = nil
        isRunning = false
        message = "Actividad en vivo finalizada."
    }

    private func statusText(mood: String, isMoving: Bool) -> String {
        if mood == "Descansar" { return "Está descansando" }
        if mood == "Jugar" { return "Quiere jugar" }
        return isMoving ? "Está explorando" : "Está quieto"
    }
}
