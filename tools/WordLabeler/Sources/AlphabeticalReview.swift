import SwiftUI
import UIKit
import UniformTypeIdentifiers

private enum KyrgyzAlphabet {
    static let ranks = Dictionary(uniqueKeysWithValues:
        "абвгдеёжзийклмнңоөпрстуүфхцчшщъыьэюя".unicodeScalars.enumerated().map {
            ($1, UInt32($0))
        }
    )

    static func key(_ word: String) -> [UInt32] {
        word.unicodeScalars.map { ranks[$0] ?? (256 + $0.value) }
    }

    static func sort(_ candidates: [Candidate]) -> [Candidate] {
        candidates.map { (candidate: $0, key: key($0.word)) }
            .sorted { $0.key.lexicographicallyPrecedes($1.key) }
            .map(\.candidate)
    }
}

private struct ReviewProgress: Codable {
    var anchor: String?
    var priorityAnchor: String?
    var deferred: Set<String> = []

    static let url = URL.documentsDirectory.appending(path: "alphabetical-review.json")

    static func load() throws -> Self {
        guard FileManager.default.fileExists(atPath: url.path) else { return Self() }
        return try JSONDecoder().decode(Self.self, from: Data(contentsOf: url))
    }

    func save() throws {
        try JSONEncoder().encode(self).write(to: Self.url, options: .atomic)
    }
}

private struct PackDecisions: Decodable {
    var keep: [String]?
    var delete: [String]?
    var `defer`: [String]?
}

private struct DeferredWordsExport: FileDocument {
    static let readableContentTypes: [UTType] = [.plainText]
    let text: String

    init(words: [String]) {
        text = words.joined(separator: "\n") + "\n"
    }

    init(configuration: ReadConfiguration) throws {
        guard let data = configuration.file.regularFileContents,
              let text = String(data: data, encoding: .utf8) else {
            throw CocoaError(.fileReadCorruptFile)
        }
        self.text = text
    }

    func fileWrapper(configuration: WriteConfiguration) throws -> FileWrapper {
        FileWrapper(regularFileWithContents: Data(text.utf8))
    }
}

struct AlphabeticalReview: View {
    let store: Store

    @AppStorage("alphabeticalPackSize") private var packSize = 100
    @AppStorage("alphabeticalPriorityOnly") private var priorityOnly = false
    @State private var allOrdered: [Candidate] = []
    @State private var priorityOrdered: [Candidate] = []
    @State private var fullPosition = 0
    @State private var priorityPosition = 0
    @State private var progress = ReviewProgress()
    @State private var ready = false
    @State private var loadFailed = false
    @State private var showDeferred = false
    @State private var deferredAnchor: String?
    @State private var showImport = false
    @State private var importQueueKeeps = false
    @State private var chooseFile = false
    @State private var exportDeferred = false
    @State private var deferredExport: DeferredWordsExport?
    @State private var json = ""
    @State private var error: String?
    @State private var importError: String?

    private var ordered: [Candidate] { priorityOnly ? priorityOrdered : allOrdered }
    private var position: Int { priorityOnly ? priorityPosition : fullPosition }
    private var reviewLimit: Int { max(1, packSize) }

    private func pendingIndices<Indices: Sequence>(in indices: Indices) -> [Int]
        where Indices.Element == Int {
        let candidates = ordered
        let decisions = store.decisions
        let deferred = progress.deferred
        return Array(indices.lazy.filter { index in
            let word = candidates[index].word
            return decisions[word] == nil && !deferred.contains(word)
        }.prefix(reviewLimit))
    }

    private func packStatus(for indices: [Int]) -> String {
        guard let first = indices.first, let last = indices.last else {
            return "No words left from this position"
        }
        return "\(first + 1)–\(last + 1) of \(ordered.count) · \(indices.count) pending"
    }

    /// Live totals: this queue's pending count plus the whole log's kept / deleted.
    private func queueProgress() -> String {
        let decisions = store.decisions
        var pending = 0
        for c in ordered where decisions[c.word] == nil && !progress.deferred.contains(c.word) { pending += 1 }
        return "Queue pending \(pending.formatted()) · all words kept \(store.keptTotal.formatted()) · deleted \(store.deletedTotal.formatted())"
    }

    private func unresolvedDeferred() -> [Candidate] {
        let deferred = progress.deferred
        guard !deferred.isEmpty else { return [] }
        let decisions = store.decisions
        return allOrdered.filter {
            deferred.contains($0.word) && decisions[$0.word] == nil
        }
    }

    var body: some View {
        Group {
            if ready {
                reviewBody
            } else if !loadFailed {
                ProgressView("Sorting words…")
            } else {
                ContentUnavailableView("Progress could not be loaded", systemImage: "exclamationmark.circle")
            }
        }
        .navigationTitle("Alphabetical Packs")
        .navigationBarTitleDisplayMode(.inline)
        .fileExporter(isPresented: $exportDeferred, document: deferredExport,
                      contentType: .plainText, defaultFilename: "deferred-words.txt") { result in
            if case .failure(let failure) = result {
                error = failure.localizedDescription
            }
        }
        .task {
            guard !ready else { return }
            let candidates = store.candidates
            let queues = await Task.detached(priority: .userInitiated) {
                let missing = candidates.filter { $0.known & DictSource.alphabeticalMask == 0 }
                // The TSV preserves the keyboard's frequency ordering within each initial letter.
                let groups = Dictionary(grouping: missing) { $0.word.first }
                let preferred = Set(groups.values.flatMap { group in
                    group.prefix((group.count + 4) / 5).map(\.word)
                })
                let alphabetical = KyrgyzAlphabet.sort(missing)
                return (full: alphabetical, priority: alphabetical.filter { preferred.contains($0.word) })
            }.value
            do {
                progress = try ReviewProgress.load()
                allOrdered = queues.full
                priorityOrdered = queues.priority
                fullPosition = startIndex(for: progress.anchor, in: allOrdered)
                if let anchor = progress.priorityAnchor {
                    priorityPosition = startIndex(for: anchor, in: priorityOrdered)
                } else {
                    priorityPosition = priorityOrdered.firstIndex {
                        store.decisions[$0.word] == nil && !progress.deferred.contains($0.word)
                    } ?? priorityOrdered.count
                }
                ready = true
            } catch {
                loadFailed = true
                self.error = error.localizedDescription
            }
        }
        .alert("Couldn’t save or load review progress", isPresented: Binding(
            get: { error != nil }, set: { if !$0 { error = nil } }
        )) {
            Button("OK", role: .cancel) {}
        } message: {
            Text(error ?? "")
        }
    }

    private func startIndex(for anchor: String?, in candidates: [Candidate]) -> Int {
        guard let anchor else { return 0 }
        let key = KyrgyzAlphabet.key(anchor)
        return candidates.firstIndex { !KyrgyzAlphabet.key($0.word).lexicographicallyPrecedes(key) }
            ?? candidates.count
    }

    private var reviewBody: some View {
        let indices = showDeferred ? [] : pendingIndices(in: position..<ordered.count)
        let deferred = showDeferred ? unresolvedDeferred() : []
        let deferredStart = deferredAnchor.map { anchor in
            let key = KyrgyzAlphabet.key(anchor)
            return deferred.firstIndex { !KyrgyzAlphabet.key($0.word).lexicographicallyPrecedes(key) }
                ?? deferred.count
        } ?? 0
        let rows = showDeferred ? Array(deferred.dropFirst(deferredStart).prefix(reviewLimit)) : indices.map { ordered[$0] }
        let nextPosition = indices.last.map { $0 + 1 } ?? ordered.count
        return VStack(spacing: 0) {
            VStack(spacing: 8) {
                Picker("Review list", selection: $showDeferred) {
                    Text("Current pack").tag(false)
                    Text("Deferred").tag(true)
                }
                .pickerStyle(.segmented)
                if showDeferred {
                    HStack {
                        Text("\(rows.count.formatted()) shown · \(deferred.count.formatted()) remaining")
                            .font(.caption)
                            .foregroundStyle(.secondary)
                        Spacer()
                        Button("Export Deferred", systemImage: "square.and.arrow.up") {
                            deferredExport = DeferredWordsExport(words: deferred.map(\.word))
                            exportDeferred = true
                        }
                        .disabled(deferred.isEmpty)
                    }
                    if !rows.isEmpty {
                        Text("\(deferredStart + 1)–\(deferredStart + rows.count) of \(deferred.count.formatted())")
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                } else {
                    Picker("Queue", selection: $priorityOnly) {
                        Text("All words").tag(false)
                        Text("Priority 20%").tag(true)
                    }
                    .pickerStyle(.segmented)
                    .help("Priority includes the highest-ranked keyboard words for each initial letter.")
                    HStack {
                        VStack(alignment: .leading, spacing: 2) {
                            Text(packStatus(for: indices))
                            Text(queueProgress())
                        }
                        .font(.caption)
                        .foregroundStyle(.secondary)
                        Spacer()
                        Picker("Pack size", selection: $packSize) {
                            ForEach([50, 100, 250, 500], id: \.self) { Text("\($0) words").tag($0) }
                        }
                        .pickerStyle(.menu)
                    }
                }
                HStack {
                    Button("Copy words", systemImage: "doc.on.doc") {
                        UIPasteboard.general.string = rows.map(\.word).joined(separator: "\n")
                    }
                    .disabled(rows.isEmpty)
                    Button("Paste decisions", systemImage: "clipboard") {
                        json = ""
                        importError = nil
                        importQueueKeeps = false
                        showImport = true
                    }
                    .disabled(rows.isEmpty)
                    Button("Import queue keeps", systemImage: "checkmark.circle") {
                        json = ""
                        importError = nil
                        importQueueKeeps = true
                        showImport = true
                    }
                    .disabled(allOrdered.isEmpty)
                }
                .font(.subheadline)
            }
            .padding(12)
            if rows.isEmpty {
                ContentUnavailableView(showDeferred ? (deferred.isEmpty ? "No deferred words" : "No words left from this position") : "No pending words in this pack",
                                       systemImage: "checkmark.circle")
            } else {
                List(rows) { candidate in
                    HStack {
                        Text(candidate.word)
                            .textSelection(.enabled)
                        Spacer()
                        if candidate.known & DictSource.yudakhin.bit != 0 {
                            Label(DictSource.yudakhin.title, systemImage: "book")
                                .font(.caption)
                                .foregroundStyle(.secondary)
                                .accessibilityLabel("Found in Yudakhin")
                        }
                        Menu("Decision", systemImage: "ellipsis.circle") {
                            Button("Keep", systemImage: "checkmark") {
                                apply(keep: [candidate.word], delete: [], later: [])
                            }
                            Button("Delete", systemImage: "trash", role: .destructive) {
                                apply(keep: [], delete: [candidate.word], later: [])
                            }
                            if !showDeferred {
                                Button("Defer", systemImage: "bookmark") {
                                    apply(keep: [], delete: [], later: [candidate.word])
                                }
                            }
                        }
                        .labelStyle(.iconOnly)
                        .accessibilityLabel("Decision for \(candidate.word)")
                    }
                }
                .listStyle(.plain)
                .id(showDeferred ? "deferred-\(deferredAnchor ?? "start")" : "\(priorityOnly)-\(position)")
            }
            if showDeferred {
                HStack {
                    Button("Previous \(reviewLimit)") {
                        let start = max(0, deferredStart - reviewLimit)
                        deferredAnchor = start == 0 ? nil : deferred[start].word
                    }
                    .disabled(deferredStart == 0)
                    Spacer()
                    Button("Next \(reviewLimit)") {
                        deferredAnchor = deferred[deferredStart + rows.count].word
                    }
                    .disabled(rows.isEmpty || deferredStart + rows.count >= deferred.count)
                    .buttonStyle(.borderedProminent)
                }
                .padding(12)
            } else {
                HStack {
                    Button("Previous") {
                        move(to: pendingIndices(in: (0..<position).reversed()).last ?? 0)
                    }
                    .disabled(position == 0)
                    Spacer()
                    Button(nextPosition < ordered.count ? "Defer \(rows.count) & Next" : "Defer \(rows.count)") {
                        move(to: nextPosition < ordered.count ? nextPosition : position, deferring: rows.map(\.word))
                    }
                    .disabled(rows.isEmpty)
                    .buttonStyle(.borderedProminent)
                }
                .padding(12)
            }
        }
        .sheet(isPresented: $showImport) {
            NavigationStack {
                VStack(alignment: .leading, spacing: 10) {
                    Text(importQueueKeeps
                         ? "Import verified forms across the full review queue. The current pack refills with pending words."
                         : "Paste JSON with keep, delete, and defer lists. Include only words in the current list.")
                        .font(.subheadline)
                    Text(importQueueKeeps ? #"{"keep":[]}"# : #"{"keep":[],"delete":[],"defer":[]}"#)
                        .font(.footnote.monospaced())
                        .textSelection(.enabled)
                    HStack {
                        Button("Open JSON File", systemImage: "folder") { chooseFile = true }
                        Button("Fetch Latest", systemImage: "arrow.down.doc") { fetchLatest() }
                        PasteButton(payloadType: String.self) { strings in
                            if let text = strings.first { json = text; importError = nil }
                        }
                    }
                    TextEditor(text: $json)
                        .font(.body.monospaced())
                        .textInputAutocapitalization(.never)
                        .autocorrectionDisabled()
                        .border(.secondary.opacity(0.35))
                        .accessibilityLabel("Decision JSON")
                    if let importError {
                        Text(importError).foregroundStyle(.red)
                    }
                    Button("Apply Decisions") { importDecisions(for: rows) }
                        .buttonStyle(.borderedProminent)
                }
                .padding()
                .fileImporter(isPresented: $chooseFile, allowedContentTypes: [.json]) { result in
                    do {
                        let url = try result.get()
                        let hasAccess = url.startAccessingSecurityScopedResource()
                        defer { if hasAccess { url.stopAccessingSecurityScopedResource() } }
                        json = try String(contentsOf: url, encoding: .utf8)
                        importError = nil
                    } catch {
                        importError = error.localizedDescription
                    }
                }
                .navigationTitle(importQueueKeeps ? "Import Queue Keeps" : "Paste Decisions")
                .toolbar {
                    ToolbarItem(placement: .cancellationAction) {
                        Button("Cancel") { showImport = false }
                    }
                }
            }
        }
    }

    private func move(to index: Int, deferring words: [String] = []) {
        var updated = progress
        if priorityOnly {
            updated.priorityAnchor = ordered[index].word
        } else {
            updated.anchor = ordered[index].word
        }
        updated.deferred.formUnion(words)
        do {
            try updated.save()
            progress = updated
            if priorityOnly {
                priorityPosition = index
            } else {
                fullPosition = index
            }
        } catch {
            self.error = error.localizedDescription
        }
    }

    private func apply(keep: [String], delete: [String], later: [String]) {
        do {
            try store.commit([(.keep, keep), (.delete, delete)])
            var updated = progress
            updated.deferred.subtract(keep)
            updated.deferred.subtract(delete)
            updated.deferred.formUnion(later)
            if updated.deferred != progress.deferred {
                try updated.save()
                progress = updated
            }
        } catch {
            self.error = error.localizedDescription
        }
    }

    /// Dev helper: asks tools/WordLabeler/bridge_server.py (run with a folder) for its newest decisions file.
    private func fetchLatest() {
        Task {
            do {
                let (data, resp) = try await URLSession.shared.data(from: URL(string: "http://127.0.0.1:8765/latest")!)
                guard (resp as? HTTPURLResponse)?.statusCode == 200, let text = String(data: data, encoding: .utf8) else {
                    importError = "No file from the helper. Run bridge_server.py with a folder."
                    return
                }
                json = text
                importError = nil
            } catch {
                importError = "Helper not reachable: \(error.localizedDescription)"
            }
        }
    }

    private func importDecisions(for rows: [Candidate]) {
        let data = Data(json.utf8)
        guard let fields = (try? JSONSerialization.jsonObject(with: data)) as? [String: Any],
              let batch = try? JSONDecoder().decode(PackDecisions.self, from: data) else {
            importError = "Enter a JSON object containing word lists."
            return
        }
        let validFields = importQueueKeeps ? ["keep"] : ["keep", "delete", "defer"]
        if let unknown = fields.keys.sorted().first(where: { !validFields.contains($0) }) {
            importError = "Unknown decision list: \(unknown)"
            return
        }
        let keep = batch.keep ?? [], delete = batch.delete ?? [], later = batch.defer ?? []
        let all = keep + delete + later
        guard !all.isEmpty else { importError = "Include at least one word."; return }
        guard Set(all).count == all.count else { importError = "List each word only once."; return }
        let allowed: Set<String>
        if importQueueKeeps {
            allowed = Set(allOrdered.map(\.word))
        } else {
            allowed = Set(rows.lazy.map(\.word).filter { store.decisions[$0] == nil })
        }
        if let invalid = all.first(where: { !allowed.contains($0) }) {
            importError = "This word is outside the current list: \(invalid)"
            return
        }
        showImport = false
        apply(keep: keep.filter { store.decisions[$0] == nil }, delete: delete, later: later)
    }
}
