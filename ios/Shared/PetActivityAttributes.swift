import ActivityKit
import Foundation

struct PetActivityAttributes: ActivityAttributes {
    struct ContentState: Codable, Hashable {
        var mood: String
        var status: String
        var isMoving: Bool
        var updatedAt: Date
    }
    var petName: String
    var petSymbol: String
}
