import SwiftUI
import Security

// MARK: - Providers

enum AIProvider: String, CaseIterable, Identifiable {
    case gemini, deepseek, paste
    var id: String { rawValue }
    var title: String { self == .gemini ? "Gemini" : self == .deepseek ? "DeepSeek" : "Copy & paste" }
    var keyService: String { "com.shoktuk.wordlabeler." + rawValue }
    var company: String { self == .gemini ? "Google" : "DeepSeek" }
    var keyHint: String { self == .gemini ? "Get one in Google AI Studio." : "Get one on platform.deepseek.com." }
    var defaultModel: String { self == .gemini ? "gemini-flash-latest" : "deepseek-flash" }
}

// MARK: - API keys in the Keychain (never in source, never in the decisions file)

enum KeyStore {
    static func load(_ p: AIProvider) -> String {
        let q: [String: Any] = [kSecClass as String: kSecClassGenericPassword, kSecAttrService as String: p.keyService,
                                kSecReturnData as String: true, kSecMatchLimit as String: kSecMatchLimitOne]
        var out: AnyObject?
        guard SecItemCopyMatching(q as CFDictionary, &out) == errSecSuccess, let d = out as? Data else { return "" }
        return String(decoding: d, as: UTF8.self)
    }

    static func save(_ key: String, for p: AIProvider) {
        let base: [String: Any] = [kSecClass as String: kSecClassGenericPassword, kSecAttrService as String: p.keyService]
        SecItemDelete(base as CFDictionary)
        guard !key.isEmpty else { return }
        var add = base
        add[kSecValueData as String] = Data(key.utf8)
        SecItemAdd(add as CFDictionary, nil)
    }
}

// MARK: - Verdicts and prompt

struct AIVerdict: Decodable, Identifiable {
    let word: String
    let exists: Bool
    let spelledCorrectly: Bool
    let suggestion: String
    let reason: String
    let kind: String   // word | abbreviation | proper_name | foreign | garbage
    var id: String { word }
    var looksGood: Bool { exists && spelledCorrectly }
    var isAbbreviation: Bool { kind == "abbreviation" }
    enum CodingKeys: String, CodingKey { case word, exists, suggestion, reason, kind; case spelledCorrectly = "spelled_correctly" }

    init(from d: Decoder) throws {
        let c = try d.container(keyedBy: CodingKeys.self)
        word = try c.decode(String.self, forKey: .word)
        exists = try c.decode(Bool.self, forKey: .exists)
        spelledCorrectly = try c.decodeIfPresent(Bool.self, forKey: .spelledCorrectly) ?? exists   // chat AIs sometimes drop optional fields
        suggestion = try c.decodeIfPresent(String.self, forKey: .suggestion) ?? ""
        reason = try c.decodeIfPresent(String.self, forKey: .reason) ?? ""
        kind = (try c.decodeIfPresent(String.self, forKey: .kind) ?? "word").lowercased()
    }
}

enum AIError: LocalizedError {
    case noKey(String), http(String, Int, String), badResponse(String), blank(String)
    var errorDescription: String? {
        switch self {
        case .noKey(let n): "Add a \(n) API key first."
        case .http(let n, let c, let m): "\(n) returned HTTP \(c). \(m)"
        case .badResponse(let n): "\(n) answered in an unexpected format."
        case .blank(let n): "\(n) returned an empty answer (it does that when its output isn't valid JSON). Try again."
        }
    }
}

enum AIPrompt {
    /// How the model should shape its reply. Chat windows get an explicit instruction; JSON-mode APIs need an object.
    enum Shape { case schemaEnforced, jsonArray, jsonObject }

    static func make(words: [String], shape: Shape) throws -> String {
        let list = String(data: try JSONEncoder().encode(words), encoding: .utf8) ?? "[]"
        let example = #"{"word":"...","exists":true,"spelled_correctly":true,"suggestion":"","kind":"word","reason":"..."}"#
        let format: String
        switch shape {
        case .schemaEnforced: format = ""
        case .jsonArray: format = "\nReply with ONLY a JSON array, no markdown fences and no commentary, shaped like:\n[\(example)]\n"
        case .jsonObject: format = "\nReply with ONLY a JSON object with one key \"results\" holding the array, shaped like:\n{\"results\":[\(example)]}\n"
        }
        return """
        You are an expert in the Kyrgyz language (modern standard Kyrgyz, Cyrillic orthography).
        Below is a JSON array of lowercase words taken from a keyboard suggestion list. The list is noisy: it contains \
        real Kyrgyz words and inflected forms, but also Russian words, garbled strings, typos and fragments.
        For EACH word answer:
        - exists: true if it is a real word or a valid inflected/derived form in Kyrgyz (established loanwords and \
        common proper names count). false for Russian-only words, random letter strings and fragments.
        - spelled_correctly: true if it follows the modern Kyrgyz spelling (including vowel harmony and the letters ң ө ү). \
        false if it is a misspelling of a real word.
        - suggestion: the correct spelling if spelled_correctly is false, otherwise an empty string.
        - kind: one of "word" (ordinary Kyrgyz word or inflected form), "abbreviation" (an acronym or abbreviation, \
        with or without Kyrgyz suffixes), "proper_name" (a person, place or organisation name), "foreign" (a word that \
        is Russian or from another language and not an established Kyrgyz loanword), "garbage" (random letters or a fragment).
        - reason: at most 12 words, in English. Delete unpupular nieche poeple names, geopraphy names that are unlikely to be typed often
        Return exactly one object per input word, in the same order, using the word exactly as given.
        \(format)
        Words: \(list)
        """
    }

    /// Accepts any reply that contains the array: tolerates ```json fences, a wrapping {"results": …} object and text around it.
    static func parse(_ text: String, provider: String) throws -> [AIVerdict] {
        guard let lo = text.firstIndex(of: "["), let hi = text.lastIndex(of: "]"), lo < hi else { throw AIError.badResponse(provider) }
        return try JSONDecoder().decode([AIVerdict].self, from: Data(text[lo...hi].utf8))
    }
}

// MARK: - Gemini

enum Gemini {
    /// One request for the whole batch; the response schema forces valid JSON.
    static func review(words: [String], model: String, key: String) async throws -> [AIVerdict] {
        guard !key.isEmpty else { throw AIError.noKey("Gemini") }
        let prompt = try AIPrompt.make(words: words, shape: .schemaEnforced)
        let schema: [String: Any] = [
            "type": "ARRAY",
            "items": [
                "type": "OBJECT",
                "properties": ["word": ["type": "STRING"], "exists": ["type": "BOOLEAN"], "spelled_correctly": ["type": "BOOLEAN"],
                               "suggestion": ["type": "STRING"], "reason": ["type": "STRING"],
                               "kind": ["type": "STRING", "enum": ["word", "abbreviation", "proper_name", "foreign", "garbage"]]],
                "required": ["word", "exists", "spelled_correctly", "suggestion", "reason", "kind"],
            ],
        ]
        let body: [String: Any] = [
            "contents": [["parts": [["text": prompt]]]],
            "generationConfig": ["responseMimeType": "application/json", "responseSchema": schema, "temperature": 0],
        ]
        var req = URLRequest(url: URL(string: "https://generativelanguage.googleapis.com/v1beta/models/\(model):generateContent")!)
        req.httpMethod = "POST"
        req.setValue("application/json", forHTTPHeaderField: "Content-Type")
        req.setValue(key, forHTTPHeaderField: "x-goog-api-key")   // header, so the key never appears in a URL
        req.httpBody = try JSONSerialization.data(withJSONObject: body)
        req.timeoutInterval = 90

        let (data, resp) = try await URLSession.shared.data(for: req)
        try check(resp, data, name: "Gemini")
        guard let root = try JSONSerialization.jsonObject(with: data) as? [String: Any],
              let parts = ((root["candidates"] as? [[String: Any]])?.first?["content"] as? [String: Any])?["parts"] as? [[String: Any]],
              let text = parts.compactMap({ $0["text"] as? String }).first,
              let verdicts = try? JSONDecoder().decode([AIVerdict].self, from: Data(text.utf8)) else { throw AIError.badResponse("Gemini") }
        return verdicts
    }
}

// MARK: - DeepSeek (OpenAI-compatible chat completions)

enum DeepSeek {
    static func review(words: [String], model: String, key: String) async throws -> [AIVerdict] {
        guard !key.isEmpty else { throw AIError.noKey("DeepSeek") }
        let prompt = try AIPrompt.make(words: words, shape: .jsonObject)
        let body: [String: Any] = [
            "model": model,
            "messages": [["role": "system", "content": "You are a Kyrgyz language expert. You answer with json only."],
                         ["role": "user", "content": prompt]],
            "response_format": ["type": "json_object"],   // the prompt also contains the word "json", which JSON mode requires
            "max_tokens": 16000,                          // generous: a truncated JSON reply would come back blank
            "stream": false,
        ]
        var req = URLRequest(url: URL(string: "https://api.deepseek.com/chat/completions")!)
        req.httpMethod = "POST"
        req.setValue("application/json", forHTTPHeaderField: "Content-Type")
        req.setValue("Bearer \(key)", forHTTPHeaderField: "Authorization")
        req.httpBody = try JSONSerialization.data(withJSONObject: body)
        req.timeoutInterval = 180   // thinking models can be slow

        let (data, resp) = try await URLSession.shared.data(for: req)
        try check(resp, data, name: "DeepSeek")
        guard let root = try JSONSerialization.jsonObject(with: data) as? [String: Any],
              let msg = (root["choices"] as? [[String: Any]])?.first?["message"] as? [String: Any],
              let text = msg["content"] as? String else { throw AIError.badResponse("DeepSeek") }
        if text.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty { throw AIError.blank("DeepSeek") }
        return try AIPrompt.parse(text, provider: "DeepSeek")
    }
}

/// Shared HTTP error handling: both APIs put a readable message under error.message.
private func check(_ resp: URLResponse, _ data: Data, name: String) throws {
    guard let h = resp as? HTTPURLResponse, h.statusCode != 200 else { return }
    let msg = ((try? JSONSerialization.jsonObject(with: data)) as? [String: Any])
        .flatMap { $0["error"] as? [String: Any] }.flatMap { $0["message"] as? String } ?? ""
    throw AIError.http(name, h.statusCode, msg)
}

// MARK: - Review sheet

enum Choice: String, CaseIterable, Identifiable {
    case keep = "Keep", delete = "Delete", skip = "Skip"
    var id: String { rawValue }
}

struct AIReviewSheet: View {
    let pool: [Candidate]                       // the words currently shown
    let onApply: ([String], [String]) -> Void   // (keep, delete)
    @Environment(\.dismiss) private var dismiss
    @AppStorage("aiProvider") private var provider: AIProvider = .gemini
    @AppStorage("geminiModel") private var geminiModel = AIProvider.gemini.defaultModel
    @AppStorage("deepseekModel") private var deepseekModel = AIProvider.deepseek.defaultModel
    @State private var key = ""
    @State private var editingKey = false
    @State private var verdicts: [AIVerdict] = []
    @State private var choice: [String: Choice] = [:]
    @State private var loading = false
    @State private var error: String?
    @State private var asked: [String] = []
    @State private var answerText = ""
    @State private var copied = false
    @AppStorage("abbrevWrong") private var abbrevWrong = true   // policy: abbreviations (even valid ones) are not wanted as suggestions

    private let batch = 50
    private var viaPaste: Bool { provider == .paste }
    private var model: Binding<String> { provider == .deepseek ? $deepseekModel : $geminiModel }

    var body: some View {
        Group {
            if editingKey && !viaPaste { keyForm }
            else if loading { ProgressView("Asking \(provider.title) about \(asked.count) words…").frame(maxWidth: .infinity, maxHeight: .infinity) }
            else if let error, !viaPaste { errorView(error) }
            else if verdicts.isEmpty { start }
            else { results }
        }
        .navigationTitle("AI check")
        .navigationBarTitleDisplayModeInline()
        .toolbar {
            ToolbarItem(placement: .topBarTrailing) {
                if !viaPaste { Button { editingKey = true } label: { Image(systemName: "key") } }
            }
        }
        .onAppear { key = KeyStore.load(provider) }
        .onChange(of: abbrevWrong) { _, _ in for v in verdicts where v.isAbbreviation && v.looksGood { choice[v.word] = proposed(v) } }
        .onChange(of: provider) { _, p in key = KeyStore.load(p); error = nil; editingKey = false }
    }

    // First screen: pick how to ask, and what will be sent.
    private var start: some View {
        ScrollView {
            VStack(spacing: 14) {
                Image(systemName: "sparkles").font(.largeTitle).foregroundStyle(.tint)
                Picker("Method", selection: $provider) {
                    ForEach(AIProvider.allCases) { Text($0.title).tag($0) }
                }
                .pickerStyle(.segmented)
                Text("Picks \(min(batch, pool.count)) random words from the current list and checks whether each exists in Kyrgyz and is spelled correctly. You review every answer before anything changes.")
                    .multilineTextAlignment(.center)
                if viaPaste { pasteFlow } else { apiFlow }
            }
            .padding(24).frame(maxWidth: 520).frame(maxWidth: .infinity)
        }
    }

    private var apiFlow: some View {
        VStack(spacing: 12) {
            Text("Only the words are sent to \(provider.company). Model: \(model.wrappedValue)").font(.footnote).foregroundStyle(.secondary)
            Button("Check \(min(batch, pool.count)) random words") { run() }
                .buttonStyle(.borderedProminent).disabled(pool.isEmpty)
        }
    }

    /// Works with DeepSeek, ChatGPT, Claude or any chat window: copy the prompt out, paste the JSON answer back in.
    private var pasteFlow: some View {
        VStack(alignment: .leading, spacing: 12) {
            Label("1. Pick words and copy the prompt", systemImage: "doc.on.doc").font(.headline)
            Button(copied ? "Copied ✓  (new sample picked)" : "Copy prompt with \(min(batch, pool.count)) random words") { copyPrompt() }
                .buttonStyle(.borderedProminent).disabled(pool.isEmpty)
            Label("2. Paste it into DeepSeek (or any AI) and copy its JSON reply", systemImage: "arrow.left.arrow.right").font(.headline)
            Label("3. Paste the reply here", systemImage: "doc.on.clipboard").font(.headline)
            TextEditor(text: $answerText)
                .font(.system(.footnote, design: .monospaced)).frame(height: 150)
                .scrollContentBackground(.hidden).padding(8)
                .background(.quaternary, in: .rect(cornerRadius: 10))
                .overlay(alignment: .topLeading) {
                    if answerText.isEmpty { Text("Paste the JSON answer…").foregroundStyle(.secondary).padding(14).allowsHitTesting(false) }
                }
            HStack {
                PasteButton(payloadType: String.self) { strings in if let t = strings.first { answerText = t } }   // system paste button: no permission prompt
                Spacer()
                Button("Review answer") { reviewPasted() }.buttonStyle(.borderedProminent)
                    .disabled(answerText.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty || asked.isEmpty)
            }
            if let error { Text(error).font(.footnote).foregroundStyle(.red) }
        }
    }

    private var keyForm: some View {
        Form {
            Section {
                SecureField("\(provider.title) API key", text: $key).textInputAutocapitalization(.never).autocorrectionDisabled()
                TextField("Model", text: model).textInputAutocapitalization(.never).autocorrectionDisabled()
            } header: { Text(provider.title) } footer: {
                Text("The key is stored in this device's Keychain. \(provider.keyHint)")
            }
            Button("Save") { KeyStore.save(key.trimmingCharacters(in: .whitespacesAndNewlines), for: provider); key = KeyStore.load(provider); editingKey = key.isEmpty }
                .disabled(key.isEmpty)
            if !key.isEmpty { Button("Remove key", role: .destructive) { KeyStore.save("", for: provider); key = "" } }
            Button("Back") { editingKey = false }
        }
    }

    private func errorView(_ msg: String) -> some View {
        VStack(spacing: 12) {
            Image(systemName: "exclamationmark.triangle").font(.largeTitle).foregroundStyle(.orange)
            Text(msg).multilineTextAlignment(.center)
            HStack { Button("Try again") { run() }.buttonStyle(.borderedProminent); Button("Change key / model") { editingKey = true } }
        }
        .padding(24).frame(maxWidth: .infinity, maxHeight: .infinity)
    }

    private var results: some View {
        VStack(spacing: 0) {
            List(verdicts) { v in
                let c = choice[v.word] ?? .skip
                HStack(spacing: 8) {
                    VStack(alignment: .leading, spacing: 1) {
                        HStack(spacing: 5) {
                            Text(v.word).font(.headline).lineLimit(1).minimumScaleFactor(0.6)
                            if v.kind != "word" { kindBadge(v.kind) }
                            miniBadge(v.exists ? "word" : "no word", ok: v.exists)
                            miniBadge(v.spelledCorrectly ? "spelling" : "typo", ok: v.spelledCorrectly)
                            if !v.suggestion.isEmpty { Text("→ \(v.suggestion)").font(.caption.bold()).foregroundStyle(.orange).lineLimit(1) }
                        }
                        if !v.reason.isEmpty { Text(v.reason).font(.caption2).foregroundStyle(.secondary).lineLimit(1) }
                    }
                    .contentShape(Rectangle())
                    .onTapGesture { choice[v.word] = c == .keep ? .delete : .keep }   // tap the word to flip Keep/Delete
                    Spacer(minLength: 4)
                    Picker("Decision", selection: Binding(get: { c }, set: { choice[v.word] = $0 })) {
                        Image(systemName: "checkmark").tag(Choice.keep)
                        Image(systemName: "trash").tag(Choice.delete)
                        Image(systemName: "minus").tag(Choice.skip)
                    }
                    .pickerStyle(.segmented).frame(width: 118).labelsHidden()
                }
                .padding(.vertical, 1)
                .listRowInsets(EdgeInsets(top: 3, leading: 12, bottom: 3, trailing: 12))
                .listRowBackground((c == .keep ? Color.green : c == .delete ? Color.red : Color.clear).opacity(0.12))
            }
            .listStyle(.plain)
            Divider()
            HStack {
                Menu {
                    Toggle("Abbreviations count as wrong", isOn: $abbrevWrong)
                    Button("Everything as proposed") { choice = Dictionary(uniqueKeysWithValues: verdicts.map { ($0.word, proposed($0)) }) }
                    Button("Skip all") { choice = Dictionary(uniqueKeysWithValues: verdicts.map { ($0.word, Choice.skip) }) }
                } label: { Image(systemName: "wand.and.stars") }
                Button("Another 50") { if viaPaste { verdicts = []; choice = [:]; asked = []; copied = false; answerText = "" } else { run() } }
                Spacer()
                Text("\(count(.keep)) keep · \(count(.delete)) delete").font(.footnote).foregroundStyle(.secondary)
                Button("Apply") { apply() }.buttonStyle(.borderedProminent).disabled(count(.keep) + count(.delete) == 0)
            }
            .padding(12).background(.bar)
        }
    }

    private func kindBadge(_ k: String) -> some View {
        Text(k.replacingOccurrences(of: "_", with: " ")).font(.system(size: 10, weight: .bold)).padding(.horizontal, 5).padding(.vertical, 1)
            .background(Color.purple.opacity(0.25), in: .capsule).foregroundStyle(.purple).lineLimit(1)
    }

    private func miniBadge(_ t: String, ok: Bool) -> some View {
        Text(t).font(.system(size: 10, weight: .bold)).padding(.horizontal, 5).padding(.vertical, 1)
            .background((ok ? Color.green : Color.red).opacity(0.22), in: .capsule).foregroundStyle(ok ? .green : .red).lineLimit(1)
    }

    private func badge(_ t: String, ok: Bool) -> some View {
        Text(t).font(.caption2.bold()).padding(.horizontal, 7).padding(.vertical, 2)
            .background((ok ? Color.green : Color.red).opacity(0.2), in: .capsule).foregroundStyle(ok ? .green : .red)
    }

    private func count(_ c: Choice) -> Int { verdicts.filter { choice[$0.word] == c }.count }

    private func copyPrompt() {
        let sample = Array(pool.shuffled().prefix(batch).map(\.word))
        guard !sample.isEmpty, let text = try? AIPrompt.make(words: sample, shape: .jsonArray) else { return }
        UIPasteboard.general.string = text
        asked = sample; copied = true; error = nil; answerText = ""
    }

    private func reviewPasted() {
        do {
            load(try AIPrompt.parse(answerText, provider: "The AI"))
            error = verdicts.isEmpty ? "None of the words in the answer match the ones in the prompt. Did you paste the right reply?" : nil
        } catch { self.error = "Couldn't read that as the JSON array. Make sure you copied the whole reply." }
    }

    /// Keeps only answers for words we asked about. The AI only proposes: its verdict pre-selects a choice, the user confirms or flips it.
    private func load(_ out: [AIVerdict]) {
        let known = Set(asked)
        // Green (keep) on top, red (delete) at the bottom, alphabetical inside each group. Sorted once here, so rows don't jump when a choice is flipped.
        verdicts = out.filter { known.contains($0.word) }.sorted {
            let (a, b) = (proposed($0) == .keep, proposed($1) == .keep)
            return a != b ? a : $0.word.localizedCaseInsensitiveCompare($1.word) == .orderedAscending
        }
        choice = Dictionary(verdicts.map { ($0.word, proposed($0)) }, uniquingKeysWith: { a, _ in a })
    }

    /// The pre-selected decision: the AI's verdict, adjusted by the abbreviation policy.
    private func proposed(_ v: AIVerdict) -> Choice { v.looksGood && !(abbrevWrong && v.isAbbreviation) ? .keep : .delete }

    private func run() {
        let sample = Array(pool.shuffled().prefix(batch).map(\.word))
        guard !sample.isEmpty else { return }
        guard !key.isEmpty else { editingKey = true; return }
        asked = sample; error = nil; loading = true; verdicts = []; choice = [:]
        let p = provider, m = model.wrappedValue.trimmingCharacters(in: .whitespaces), k = key
        Task {
            do {
                let out = p == .deepseek ? try await DeepSeek.review(words: sample, model: m, key: k)
                                          : try await Gemini.review(words: sample, model: m, key: k)
                load(out)
                if verdicts.isEmpty { error = "\(p.title) returned no usable answers." }
            } catch { self.error = error.localizedDescription }
            loading = false
        }
    }

    private func apply() {
        let keep = verdicts.filter { choice[$0.word] == .keep }.map(\.word)
        let del = verdicts.filter { choice[$0.word] == .delete }.map(\.word)
        onApply(keep, del)
        dismiss()
    }
}
