import ActivityKit
import SwiftUI
import WidgetKit

struct ADOPetsLiveActivity: Widget {
    var body: some WidgetConfiguration {
        ActivityConfiguration(for: PetActivityAttributes.self) { context in
            HStack(spacing: 14) {
                Image(systemName: context.attributes.petSymbol)
                    .font(.system(size: 28))
                    .frame(width: 48, height: 48)
                    .background(.white.opacity(0.1), in: RoundedRectangle(cornerRadius: 14))
                VStack(alignment: .leading, spacing: 4) {
                    Text(context.attributes.petName).font(.headline)
                    Text(context.state.status).font(.subheadline).foregroundStyle(.white.opacity(0.75))
                }
                Spacer()
                Text(context.state.mood.uppercased()).font(.caption2.bold()).foregroundStyle(.purple)
            }
            .padding(16)
            .activityBackgroundTint(Color(red: 0.12, green: 0.08, blue: 0.22))
            .activitySystemActionForegroundColor(.white)
        } dynamicIsland: { context in
            DynamicIsland {
                DynamicIslandExpandedRegion(.leading) {
                    Image(systemName: context.attributes.petSymbol)
                }
                DynamicIslandExpandedRegion(.trailing) {
                    Text(context.state.mood).font(.caption.bold())
                }
                DynamicIslandExpandedRegion(.bottom) {
                    HStack {
                        Text(context.attributes.petName).font(.headline)
                        Spacer()
                        Label(context.state.status, systemImage: context.state.isMoving ? "pawprint.fill" : "moon.zzz.fill").font(.caption)
                    }
                }
            } compactLeading: {
                Image(systemName: context.attributes.petSymbol)
            } compactTrailing: {
                Image(systemName: context.state.isMoving ? "sparkles" : "moon.zzz.fill").foregroundStyle(.purple)
            } minimal: {
                Image(systemName: context.attributes.petSymbol)
            }
            .keylineTint(.purple)
        }
    }
}

@main
struct ADOPetsWidgetBundle: WidgetBundle {
    var body: some Widget {
        ADOPetsLiveActivity()
    }
}
