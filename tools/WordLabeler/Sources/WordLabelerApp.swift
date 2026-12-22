import SwiftUI
import UniformTypeIdentifiers

let zoomRange: ClosedRange<Double> = 0.5...10
let zoomStep = 1.2   // each Cmd+ / Cmd- multiplies or divides by this

func clampZoom(_ z: Double) -> Double { min(max(z, zoomRange.lowerBound), zoomRange.upperBound) }

/// Browser-style zoom: lays the content out in a frame 1/zoom as large and scales it up, so every control grows together.
struct ZoomHost<Content: View>: View {
    @AppStorage("zoom") private var zoom = 1.0
    @ViewBuilder let content: Content

    var body: some View {
        GeometryReader { g in
            let s = CGFloat(clampZoom(zoom))
            content
                .frame(width: g.size.width / s, height: g.size.height / s)
                .scaleEffect(s, anchor: .topLeading)
                .frame(width: g.size.width, height: g.size.height, alignment: .topLeading)
                .clipped()
        }
        .ignoresSafeArea()
    }
}

@main
struct WordLabelerApp: App {
    @AppStorage("zoom") private var zoom = 1.0

    var body: some Scene {
        WindowGroup { ZoomHost { SimpleReview() } }
            .commands {
                CommandGroup(after: .toolbar) {
                    Button("Zoom In") { zoom = clampZoom(zoom * zoomStep) }.keyboardShortcut("+", modifiers: .command)
                    Button("Zoom Out") { zoom = clampZoom(zoom / zoomStep) }.keyboardShortcut("-", modifiers: .command)
                    Button("Actual Size") { zoom = 1 }.keyboardShortcut("0", modifiers: .command)
                }
            }
    }
}


/// A plain-text word list for export (one word per line).
struct WordListDocument: FileDocument {
    static let readableContentTypes: [UTType] = [.plainText]
    var text: String
    init(words: [String] = []) { text = words.joined(separator: "\n") + (words.isEmpty ? "" : "\n") }
    init(configuration: ReadConfiguration) throws {
        text = String(data: configuration.file.regularFileContents ?? Data(), encoding: .utf8) ?? ""
    }
    func fileWrapper(configuration: WriteConfiguration) throws -> FileWrapper {
        FileWrapper(regularFileWithContents: Data(text.utf8))
    }
}

/// The whole app in one simple screen: three numbers and the list of words still to review.
struct SimpleReview: View {
    @State private var store = Store()
    @State private var ordered: [String] = []
    @State private var sorted = false
    private let pageSize = 300
    @State private var knownByWord: [String: UInt8] = [:]
    @State private var tab = 0               // 0 to review, 1 deleted, 2 kept
    @State private var filter = 1            // 0 all, 1 no dictionary hit (loop queue), 2 Apertium only (names, ambiguous)
    @State private var prefix = ""
    @State private var recent: [(word: String, was: Action?)] = []          // words decided in this session, newest last (for Undo)
    @State private var exporting = false
    @State private var exportDoc = WordListDocument()
    @State private var exportName = "kept-words.txt"

    private func decide(_ word: String, _ action: Action) {
        recent.append((word, store.decisions[word]))
        store.apply([word], action)
    }

    private func export(_ action: Action, name: String) {
        let words = store.decisions.filter { $0.value == action }.keys.sorted()
        exportDoc = WordListDocument(words: words)
        exportName = name
        exporting = true
    }

    private static let ranks: [Unicode.Scalar: UInt32] = Dictionary(uniqueKeysWithValues:
        "абвгдеёжзийклмнңоөпрстуүфхцчшщъыьэюя".unicodeScalars.enumerated().map { ($1, UInt32($0)) })

    private var toReview: Int { max(0, store.candidates.count - store.keptTotal - store.deletedTotal) }

    private func pendingWords() -> [String] {
        var out: [String] = []
        out.reserveCapacity(pageSize)
        let needle = prefix.lowercased()
        let mask = DictSource.alphabeticalMask
        let wanted: Action? = tab == 1 ? .delete : tab == 2 ? .keep : nil
        for word in ordered where store.decisions[word] == wanted {
            if !needle.isEmpty && !word.hasPrefix(needle) { continue }
            if tab == 0 && filter != 0 {
                let hit = (knownByWord[word] ?? 0) & mask != 0
                if (filter == 1) == hit { continue }
            }
            out.append(word)
            if out.count == pageSize { break }
        }
        return out
    }

    private func stat(_ title: String, _ value: Int, _ color: Color, tag: Int) -> some View {
        Button { tab = tag } label: {
            VStack(spacing: 2) {
                Text(value.formatted())
                    .font(.system(size: 34, weight: .bold)).monospacedDigit()
                    .foregroundStyle(color)
                Text(title).font(.callout).foregroundStyle(.secondary)
            }
            .frame(maxWidth: .infinity)
            .padding(.vertical, 6)
            .background(tab == tag ? Color.secondary.opacity(0.18) : Color.clear, in: RoundedRectangle(cornerRadius: 12))
        }
        .buttonStyle(.plain)
    }

    private var emptyTitle: String {
        tab == 0 ? "Nothing left to review" : tab == 1 ? "No deleted words here" : "No kept words here"
    }

    var body: some View {
        VStack(spacing: 0) {
            HStack {
                stat("To review", toReview, .primary, tag: 0)
                stat("Deleted", store.deletedTotal, .red, tag: 1)
                stat("Kept", store.keptTotal, .green, tag: 2)
            }
            .padding(.horizontal, 12).padding(.vertical, 10)
            HStack {
                Button("Undo", systemImage: "arrow.uturn.backward") {
                    if let last = recent.popLast() { store.apply([last.word], last.was ?? .clear) }
                }
                .disabled(recent.isEmpty)
                Spacer()
                ShareLink(item: store.fileURL) { Label("Share decisions log", systemImage: "square.and.arrow.up.on.square") }
                Menu("Export lists", systemImage: "square.and.arrow.up") {
                    Button("Kept words (\(store.keptTotal.formatted()))") { export(.keep, name: "kept-words.txt") }
                    Button("Deleted words (\(store.deletedTotal.formatted()))") { export(.delete, name: "deleted-words.txt") }
                }
            }
            .padding(.horizontal, 16).padding(.bottom, 8)
            HStack(spacing: 12) {
                if tab == 0 {
                    Picker("Show", selection: $filter) {
                        Text("All").tag(0)
                        Text("No dictionary hit").tag(1)
                        Text("Apertium only").tag(2)
                    }
                    .pickerStyle(.segmented)
                } else {
                    Spacer()
                }
                TextField("Starts with…", text: $prefix)
                    .textFieldStyle(.roundedBorder).frame(maxWidth: 180)
                    .autocorrectionDisabled()
            }
            .padding(.horizontal, 16).padding(.bottom, 8)
            Divider()
            if store.isLoading || !sorted {
                ProgressView("Preparing words…").frame(maxWidth: .infinity, maxHeight: .infinity)
            } else {
                let rows = pendingWords()
                if rows.isEmpty {
                    ContentUnavailableView(emptyTitle, systemImage: "checkmark.circle")
                } else {
                    List(rows, id: \.self) { word in
                        HStack(spacing: 12) {
                            Text(word).font(.title3).textSelection(.enabled)
                            Spacer()
                            if tab != 2 {
                                Button { decide(word, .keep) } label: { Image(systemName: "checkmark") }
                                    .buttonStyle(.bordered).tint(.green)
                                    .accessibilityLabel("Keep \(word)")
                            }
                            if tab != 1 {
                                Button { decide(word, .delete) } label: { Image(systemName: "trash") }
                                    .buttonStyle(.bordered).tint(.red)
                                    .accessibilityLabel("Delete \(word)")
                            }
                            if tab != 0 {
                                Button { decide(word, .clear) } label: { Image(systemName: "arrow.uturn.backward") }
                                    .buttonStyle(.bordered)
                                    .accessibilityLabel("Back to review \(word)")
                            }
                        }
                        .swipeActions(edge: .leading) {
                            if tab != 2 { Button("Keep") { decide(word, .keep) }.tint(.green) }
                        }
                        .swipeActions(edge: .trailing) {
                            if tab != 1 { Button("Delete", role: .destructive) { decide(word, .delete) } }
                        }
                    }
                    .listStyle(.plain)
                }
            }
        }
        .fileExporter(isPresented: $exporting, document: exportDoc, contentType: .plainText,
                      defaultFilename: exportName) { _ in }
        .task(id: store.isLoading) {
            guard !store.isLoading, !sorted else { return }
            let words = store.candidates.map(\.word)
            let ranks = Self.ranks
            let result = await Task.detached(priority: .userInitiated) {
                words.map { (word: $0, key: $0.unicodeScalars.map { ranks[$0] ?? (256 + $0.value) }) }
                    .sorted { $0.key.lexicographicallyPrecedes($1.key) }
                    .map(\.word)
            }.value
            knownByWord = Dictionary(store.candidates.map { ($0.word, $0.known) }, uniquingKeysWith: { a, _ in a })
            ordered = result
            sorted = true
        }
    }
}
