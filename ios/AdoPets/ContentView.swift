import SwiftUI
import UIKit

private enum PetKind: String, CaseIterable, Identifiable {
    case cat = "Gato"
    case dog = "Perro"
    case dragon = "Dragón"

    var id: String { rawValue }
    var symbol: String {
        switch self {
        case .cat: return "cat.fill"
        case .dog: return "dog.fill"
        case .dragon: return "flame.fill"
        }
    }
    var subtitle: String {
        switch self {
        case .cat: return "Curioso y juguetón"
        case .dog: return "Leal y lleno de energía"
        case .dragon: return "Pequeño guardián volador"
        }
    }
    var tint: Color {
        switch self {
        case .cat: return Color(red: 0.72, green: 0.48, blue: 1.0)
        case .dog: return Color(red: 0.35, green: 0.72, blue: 1.0)
        case .dragon: return Color(red: 1.0, green: 0.48, blue: 0.68)
        }
    }
    var artworkURL: URL? {
        let base = "https://raw.githubusercontent.com/SergioOficial/Pixel-Studios/main/app/src/main/assets/pets/"
        let file: String
        switch self {
        case .cat: file = "cat/gato-parado-mirando-alfrente-1.png"
        case .dog: file = "dog/perro1-frontal-sentado.png"
        case .dragon: file = "dragon/dragon-frontal-animaciones.png"
        }
        return URL(string: base + file)
    }
}

private enum PetMood: String, CaseIterable, Identifiable {
    case explore = "Explorar"
    case rest = "Descansar"
    case play = "Jugar"
    var id: String { rawValue }
    var symbol: String {
        switch self {
        case .explore: return "figure.walk"
        case .rest: return "moon.zzz.fill"
        case .play: return "sparkles"
        }
    }
}

struct ContentView: View {
    @State private var selectedPet: PetKind = .cat
    @State private var mood: PetMood = .explore
    @State private var isMoving = true
    @State private var notificationsEnabled = true
    @State private var showAbout = false
    @StateObject private var liveActivity = PetLiveActivityController()

    var body: some View {
        ZStack {
            LinearGradient(colors: [Color(red: 0.07, green: 0.04, blue: 0.15), Color(red: 0.13, green: 0.08, blue: 0.25), .black], startPoint: .topLeading, endPoint: .bottomTrailing)
                .ignoresSafeArea()

            ScrollView(showsIndicators: false) {
                VStack(alignment: .leading, spacing: 22) {
                    header
                    petStage
                    petPicker
                    moodPicker
                    liveActivityControls
                    settings
                    footer
                }
                .padding(.horizontal, 20)
                .padding(.top, 14)
                .padding(.bottom, 32)
            }
        }
        .tint(selectedPet.tint)
        .sheet(isPresented: $showAbout) {
            aboutSheet
                .presentationDetents([.medium])
                .presentationDragIndicator(.visible)
        }
    }

    private var header: some View {
        HStack(alignment: .center) {
            VStack(alignment: .leading, spacing: 4) {
                Text("ADO PETS").font(.system(size: 13, weight: .black, design: .rounded)).tracking(3).foregroundStyle(selectedPet.tint)
                Text("Tu pequeño compañero").font(.system(size: 27, weight: .bold, design: .rounded))
                Text("Una nueva forma de convivir con tus mascotas").font(.footnote).foregroundStyle(.white.opacity(0.62))
            }
            Spacer()
            Button { showAbout = true } label: {
                Image(systemName: "info.circle").font(.title2).padding(12).background(.white.opacity(0.08), in: Circle())
            }
            .accessibilityLabel("Acerca de ADO Pets")
        }
    }

    private var petStage: some View {
        VStack(spacing: 12) {
            ZStack {
                Circle().fill(selectedPet.tint.opacity(0.16)).frame(width: 205, height: 205).blur(radius: 8)
                Circle().stroke(selectedPet.tint.opacity(0.25), lineWidth: 1).frame(width: 220, height: 220)
                Circle().stroke(.white.opacity(0.08), style: StrokeStyle(lineWidth: 1, dash: [5, 8])).frame(width: 250, height: 250)
                PetArtwork(pet: selectedPet)
                    .frame(width: 176, height: 176)
                    .offset(y: isMoving && mood != .rest ? -7 : 4)
                    .rotationEffect(.degrees(isMoving && mood == .play ? 5 : 0))
                    .animation(isMoving ? .easeInOut(duration: mood == .rest ? 2.8 : 1.1).repeatForever(autoreverses: true) : .default, value: isMoving)
                    .animation(.easeInOut(duration: 0.35), value: selectedPet)
            }
            .frame(maxWidth: .infinity)
            Text(selectedPet.rawValue).font(.title2.bold())
            Text(selectedPet.subtitle).font(.subheadline).foregroundStyle(.white.opacity(0.62))
            HStack(spacing: 8) {
                Circle().fill(isMoving ? Color.green : Color.orange).frame(width: 7, height: 7)
                Text(isMoving ? "Mascota activa" : "En pausa").font(.caption.weight(.medium)).foregroundStyle(.white.opacity(0.75))
            }
            .padding(.horizontal, 12).padding(.vertical, 7)
            .background(.white.opacity(0.07), in: Capsule())
        }
        .padding(.vertical, 20)
        .frame(maxWidth: .infinity)
        .background(.white.opacity(0.045), in: RoundedRectangle(cornerRadius: 28))
        .overlay(RoundedRectangle(cornerRadius: 28).stroke(.white.opacity(0.08), lineWidth: 1))
    }

    private var petPicker: some View {
        VStack(alignment: .leading, spacing: 12) {
            sectionTitle("ELIGE TU MASCOTA")
            HStack(spacing: 10) {
                ForEach(PetKind.allCases) { pet in
                    Button { selectedPet = pet } label: {
                        VStack(spacing: 9) {
                            Image(systemName: pet.symbol).font(.system(size: 25, weight: .semibold))
                            Text(pet.rawValue).font(.caption.bold())
                        }
                        .foregroundStyle(selectedPet == pet ? pet.tint : .white.opacity(0.65))
                        .frame(maxWidth: .infinity).padding(.vertical, 16)
                        .background(selectedPet == pet ? pet.tint.opacity(0.16) : .white.opacity(0.05), in: RoundedRectangle(cornerRadius: 18))
                        .overlay(RoundedRectangle(cornerRadius: 18).stroke(selectedPet == pet ? pet.tint.opacity(0.65) : .clear, lineWidth: 1.2))
                    }
                    .buttonStyle(.plain)
                }
            }
        }
    }

    private var moodPicker: some View {
        VStack(alignment: .leading, spacing: 12) {
            sectionTitle("¿QUÉ QUIERE HACER?")
            HStack(spacing: 8) {
                ForEach(PetMood.allCases) { option in
                    Button {
                        mood = option
                        isMoving = option != .rest
                    } label: {
                        Label(option.rawValue, systemImage: option.symbol)
                            .font(.caption.bold())
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, 13)
                            .foregroundStyle(mood == option ? selectedPet.tint : .white.opacity(0.7))
                            .background(mood == option ? selectedPet.tint.opacity(0.15) : .white.opacity(0.05), in: Capsule())
                    }
                    .buttonStyle(.plain)
                }
            }
            Button {
                isMoving.toggle()
            } label: {
                Label(isMoving ? "Pausar movimiento" : "Reanudar movimiento", systemImage: isMoving ? "pause.fill" : "play.fill")
                    .font(.subheadline.bold()).frame(maxWidth: .infinity).padding(.vertical, 15)
                    .background(selectedPet.tint, in: RoundedRectangle(cornerRadius: 16))
                    .foregroundStyle(.black)
            }
            .buttonStyle(.plain)
        }
    }


    private var liveActivityControls: some View {
        VStack(alignment: .leading, spacing: 10) {
            sectionTitle("MASCOTA EN OTRAS PANTALLAS")
            Button {
                Task {
                    if #available(iOS 16.1, *) {
                        await liveActivity.start(petName: selectedPet.rawValue, symbol: selectedPet.symbol, mood: mood.rawValue, isMoving: isMoving)
                    }
                }
            } label: {
                Label(liveActivity.isRunning ? "Actualizar mascota en vivo" : "Mostrar mascota en Dynamic Island", systemImage: "dot.circle.and.hand.point.up.left.fill")
                    .font(.subheadline.bold()).frame(maxWidth: .infinity).padding(.vertical, 15)
                    .background(selectedPet.tint.opacity(0.22), in: RoundedRectangle(cornerRadius: 16))
            }.buttonStyle(.plain)
            if liveActivity.isRunning {
                Button("Ocultar mascota en vivo") {
                    Task { if #available(iOS 16.1, *) { await liveActivity.stop() } }
                }.font(.caption).foregroundStyle(.secondary)
            }
            if let message = liveActivity.message { Text(message).font(.caption).foregroundStyle(.secondary) }
            Text("Visible en pantalla bloqueada y Dynamic Island en modelos compatibles.")
                .font(.caption2).foregroundStyle(.white.opacity(0.5))
        }
    }

    private var settings: some View {
        VStack(alignment: .leading, spacing: 12) {
            sectionTitle("PREFERENCIAS")
            Toggle(isOn: $notificationsEnabled) {
                Label("Avisos de la aplicación", systemImage: "bell.badge")
                    .font(.subheadline.weight(.medium))
            }
            .tint(selectedPet.tint)
            .padding(15)
            .background(.white.opacity(0.05), in: RoundedRectangle(cornerRadius: 16))
            Text("Esta versión iOS es independiente. No modifica ni reemplaza la app Android.")
                .font(.caption).foregroundStyle(.white.opacity(0.55))
        }
    }

    private var footer: some View {
        HStack {
            Text("ADO Pets para iOS")
            Spacer()
            Text("Vista previa · 0.1.0")
        }
        .font(.caption2).foregroundStyle(.white.opacity(0.4))
        .padding(.top, 4)
    }

    private func sectionTitle(_ title: String) -> some View {
        Text(title).font(.caption2.weight(.black)).tracking(1.8).foregroundStyle(.white.opacity(0.55))
    }

    private var aboutSheet: some View {
        VStack(alignment: .leading, spacing: 14) {
            Text("ADO Pets para iOS").font(.title.bold())
            Text("Una adaptación nativa para iPhone, inspirada en ADO Pets para Android. Esta primera base incluye selección de mascotas, estados y animación dentro de la aplicación.")
                .foregroundStyle(.secondary)
            Text("Las funciones de mascota flotante sobre otras aplicaciones y accesibilidad global de Android no existen de la misma forma en iOS; esta versión usa una experiencia dentro de la app.")
                .font(.footnote).foregroundStyle(.secondary)
            Spacer()
            Text("SergioOficial · Pixel-Studios").font(.caption).foregroundStyle(.secondary)
        }
        .padding(24)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(Color(uiColor: .systemBackground))
    }
}

private struct PetArtwork: View {
    let pet: PetKind

    var body: some View {
        AsyncImage(url: pet.artworkURL) { phase in
            switch phase {
            case .success(let image):
                image.resizable().scaledToFit().shadow(color: pet.tint.opacity(0.35), radius: 18, y: 8)
            case .empty, .failure:
                Image(systemName: pet.symbol).resizable().scaledToFit().padding(36)
                    .foregroundStyle(pet.tint.gradient)
            @unknown default:
                Image(systemName: pet.symbol).resizable().scaledToFit().padding(36).foregroundStyle(pet.tint)
            }
        }
        .accessibilityLabel("Ilustración de \\(pet.rawValue)")
    }
}
