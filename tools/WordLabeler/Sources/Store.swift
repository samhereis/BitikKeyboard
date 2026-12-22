import Foundation
import Observation
import CryptoKit

let flagNames = ["ru_letter", "ru_ending", "no_vowel", "hard_sign", "cluster", "latin_digit", "too_short", "odd_case",
                 "repeat3", "dash", "punct", "mixed_harmony", "capitalized", "error"]
private let flagBit: [String: UInt16] = Dictionary(uniqueKeysWithValues: flagNames.enumerated().map { ($1, UInt16(1) << UInt16($0)) })
private func bits(_ names: [String]) -> UInt16 { names.reduce(0) { $0 | (flagBit[$1] ?? 0) } }

enum Mode: Int, CaseIterable, Identifiable {
    case looksFine, suspicious, russian, dash, mixedHarmony
    var id: Int { rawValue }
    var bit: UInt8 { 1 << UInt8(rawValue) }
    var title: String {
        switch self {
        case .looksFine: return "Looks fine"
        case .suspicious: return "Suspicious"
        case .russian: return "Russian"
        case .dash: return "Dash"
        case .mixedHarmony: return "Mixed"
        }
    }
    /// Flags that put a word into the mode (looksFine has none: it is the leftover).
    var flagMask: UInt16 {
        switch self {
        case .looksFine: return 0
        case .suspicious: return bits(["no_vowel", "hard_sign", "cluster", "latin_digit", "too_short", "odd_case", "repeat3", "punct"])
        case .russian: return bits(["ru_letter", "ru_ending"])
        case .dash: return bits(["dash"])
        case .mixedHarmony: return bits(["mixed_harmony"])
        }
    }
    static func bitsFor(flags: UInt16) -> UInt8 {
        var m: UInt8 = 0
        for mode in Mode.allCases where mode != .looksFine && flags & mode.flagMask != 0 { m |= mode.bit }
        return m == 0 ? Mode.looksFine.bit : m
    }
}

func maskFor(flags: Set<String>) -> UInt16? { flags.isEmpty ? nil : flags.reduce(0) { $0 | (flagBit[$1] ?? 0) } }
func maskFor(flag: String) -> UInt16? { flag == "all" ? nil : flagBit[flag] }

/// Sources available in the dictionary filter. Raw values also serve as persisted bit positions.
enum DictSource: Int, CaseIterable, Identifiable {
    case wiktionary, apertium, yudakhin

    static let alphabeticalMask = wiktionary.bit | apertium.bit

    var id: Int { rawValue }
    var bit: UInt8 { 1 << UInt8(rawValue) }
    var title: String {
        switch self {
        case .wiktionary: "Wiktionary"
        case .apertium: "Apertium"
        case .yudakhin: "Юдахин"
        }
    }
    var key: String {
        switch self {
        case .wiktionary: "wikt"
        case .apertium: "apertium"
        case .yudakhin: "yudakhin"
        }
    }
}

struct Candidate: Identifiable, Hashable {
    let word: String
    let flags: String
    let bitik: String
    let latin: String
    let mask: UInt16
    let modes: UInt8
    let rate: Int16   // suspicion 0-100
    let known: UInt8  // bit per DictSource that recognizes the word
    var id: String { word }
}

enum Action: String, Codable { case delete, keep, clear }

private struct Line: Codable { let word: String; let action: Action; let ts: Double }

private struct DecisionCheckpoint: Decodable {
    let byteCount: Int
    let sha256: String

    func remainingLog(in data: Data) -> Data? {
        guard byteCount > 0, data.count >= byteCount else { return nil }
        let prefix = data.prefix(byteCount)
        let checksum = SHA256.hash(data: prefix).map { String(format: "%02x", $0) }.joined()
        guard checksum == sha256 else { return nil }
        return Data(data.dropFirst(byteCount))
    }
}

/// The bundled words_all.tsv holds the review candidates. Decisions after the bundled
/// checkpoint are appended to Documents/decisions.jsonl (latest line per word wins).
@MainActor @Observable
final class Store {
    var candidates: [Candidate] = []
    var decisions: [String: Action] = [:]   // only .delete / .keep
    var decisionTime: [String: Double] = [:]   // when the latest decision was made
    var isLoading = true
    var modeCounts: [Mode: Int] = [:]
    var version = 0
    var keptTotal = 0       // live totals over the whole decision log
    var deletedTotal = 0
    let fileURL = URL.documentsDirectory.appending(path: "decisions.jsonl")

    init() {
        loadDecisions()
        Task { await loadWords() }
        Task { await runBridge() }
    }

    /// Dev bridge: polls a local helper (tools/WordLabeler/bridge_server.py) for decision batches to apply,
    /// and reports the result plus the full decisions.jsonl back. Silent when no helper is running.
    private func runBridge() async {
        let base = "http://127.0.0.1:8765"
        // Keep timers and networking un-throttled (App Nap) while the window is in the background.
        let activity = ProcessInfo.processInfo.beginActivity(options: [.userInitiatedAllowingIdleSystemSleep, .latencyCritical], reason: "WordLabeler dev bridge")
        _ = activity
        struct Job: Decodable { let id: String; let keep: [String]?; let delete: [String]?; let override_keep: [String]?; let clear: [String]? }
        while true {
            try? await Task.sleep(for: .seconds(1))
            guard let url = URL(string: base + "/pending"),
                  let (data, resp) = try? await URLSession.shared.data(from: url),
                  (resp as? HTTPURLResponse)?.statusCode == 200,
                  let job = try? JSONDecoder().decode(Job.self, from: data) else { continue }
            let keep = (job.keep ?? []).filter { decisions[$0] == nil }
            let delete = (job.delete ?? []).filter { decisions[$0] == nil }
            let requested = (job.keep ?? []).count + (job.delete ?? []).count
            var err = ""
            let overrideKeep = (job.override_keep ?? []).filter { decisions[$0] != nil && decisions[$0] != .keep }
            let clearWords = (job.clear ?? []).filter { decisions[$0] != nil }
            // Commit in small chunks so the screen updates while a large batch is applied.
            do {
                for (action, words) in [(Action.keep, keep), (.delete, delete), (.keep, overrideKeep), (.clear, clearWords)] {
                    for start in stride(from: 0, to: words.count, by: 1500) {
                        try commit([(action, Array(words[start..<min(start + 1500, words.count)]))])
                        try? await Task.sleep(for: .milliseconds(40))
                    }
                }
            } catch { err = error.localizedDescription }
            let log = (try? String(contentsOf: fileURL, encoding: .utf8)) ?? ""
            let report: [String: Any] = [
                "id": job.id, "requested": requested, "applied_keep": keep.count, "applied_delete": delete.count, "applied_override_keep": overrideKeep.count, "applied_clear": clearWords.count,
                "error": err, "kept_total": decisions.values.filter { $0 == .keep }.count,
                "deleted_total": decisions.values.filter { $0 == .delete }.count, "log": log,
            ]
            guard let body = try? JSONSerialization.data(withJSONObject: report),
                  let post = URL(string: base + "/result") else { continue }
            var req = URLRequest(url: post)
            req.httpMethod = "POST"
            req.httpBody = body
            _ = try? await URLSession.shared.data(for: req)
        }
    }

    private func loadWords() async {
        let list = await Task.detached(priority: .userInitiated) { Store.parse() }.value
        var counts: [Mode: Int] = [:]
        for c in list { for m in Mode.allCases where c.modes & m.bit != 0 { counts[m, default: 0] += 1 } }
        modeCounts = counts
        candidates = list
        isLoading = false
        version += 1
    }

    nonisolated static func parse() -> [Candidate] {
        guard let url = Bundle.main.url(forResource: "words_all", withExtension: "tsv"),
              let data = try? Data(contentsOf: url, options: .mappedIfSafe) else { return [] }
        let yudakhin: Set<String>
        if let url = Bundle.main.url(forResource: "yudakhin_headwords", withExtension: "txt"),
           let headwords = try? String(contentsOf: url, encoding: .utf8) {
            yudakhin = Set(headwords.split(whereSeparator: \.isNewline)
                .filter { !$0.hasPrefix("#") }
                .map(String.init))
        } else {
            yudakhin = []
        }
        // Few distinct flag / known strings exist, so decode each once and reuse it.
        struct FlagInfo { let text: String; let mask: UInt16 }
        var flagCache: [Int: FlagInfo] = [:]
        var knownCache: [Int: UInt8] = [:]
        var out: [Candidate] = []
        out.reserveCapacity(600_000)
        data.withUnsafeBytes { (raw: UnsafeRawBufferPointer) in
            let b = raw.bindMemory(to: UInt8.self)
            let n = b.count
            func str(_ s: Int, _ e: Int) -> String { String(decoding: UnsafeBufferPointer(rebasing: b[s..<e]), as: UTF8.self) }
            func hash(_ s: Int, _ e: Int) -> Int {
                var h = Hasher(); for i in s..<e { h.combine(b[i]) }; return h.finalize()
            }
            var pos = 0
            var header = true
            while pos < n {
                var end = pos
                while end < n && b[end] != 0x0A { end += 1 }
                defer { pos = end + 1 }
                if header { header = false; continue }
                // columns: word, flags, bitik, latin, rate, known
                var tabs = [Int](repeating: end, count: 5)
                var t = 0, i = pos
                while i < end && t < 5 { if b[i] == 0x09 { tabs[t] = i; t += 1 }; i += 1 }
                guard t == 5 else { continue }
                let word = str(pos, tabs[0])
                let fh = hash(tabs[0] + 1, tabs[1])
                let fi: FlagInfo
                if let c = flagCache[fh] { fi = c } else {
                    let text = str(tabs[0] + 1, tabs[1])
                    var mask: UInt16 = 0
                    for f in text.split(separator: ",") { mask |= flagBit[String(f)] ?? 0 }
                    fi = FlagInfo(text: text, mask: mask)
                    flagCache[fh] = fi
                }
                var rate = 0
                for j in (tabs[3] + 1)..<tabs[4] { if b[j] >= 0x30 && b[j] <= 0x39 { rate = rate * 10 + Int(b[j] - 0x30) } }
                let kh = hash(tabs[4] + 1, end)
                var known: UInt8
                if let c = knownCache[kh] { known = c } else {
                    known = 0
                    for k in str(tabs[4] + 1, end).split(separator: ",") { if let d = DictSource.allCases.first(where: { $0.key == k }) { known |= d.bit } }
                    knownCache[kh] = known
                }
                if yudakhin.contains(word) { known |= DictSource.yudakhin.bit }
                out.append(Candidate(word: word, flags: fi.text, bitik: str(tabs[1] + 1, tabs[2]), latin: str(tabs[2] + 1, tabs[3]),
                                     mask: fi.mask, modes: Mode.bitsFor(flags: fi.mask), rate: Int16(rate), known: known))
            }
        }
        return out
    }

    private func loadDecisions() {
        if !FileManager.default.fileExists(atPath: fileURL.path) {
            FileManager.default.createFile(atPath: fileURL.path, contents: nil)
            return
        }
        guard var data = try? Data(contentsOf: fileURL) else { return }
        if let url = Bundle.main.url(forResource: "decision_checkpoint", withExtension: "json"),
           let checkpointData = try? Data(contentsOf: url),
           let checkpoint = try? JSONDecoder().decode(DecisionCheckpoint.self, from: checkpointData),
           let remaining = checkpoint.remainingLog(in: data) {
            do {
                try remaining.write(to: fileURL, options: .atomic)
                data = remaining
            } catch {
                NSLog("Could not reset WordLabeler decisions: %@", error.localizedDescription)
            }
        }
        guard let text = String(data: data, encoding: .utf8) else { return }
        let dec = JSONDecoder()
        for line in text.split(separator: "\n") {
            guard let l = try? dec.decode(Line.self, from: Data(line.utf8)) else { continue }
            if l.action == .clear { decisions[l.word] = nil; decisionTime[l.word] = nil } else { decisions[l.word] = l.action; decisionTime[l.word] = l.ts }
        }
        keptTotal = decisions.values.filter { $0 == .keep }.count
        deletedTotal = decisions.values.filter { $0 == .delete }.count
    }

    func apply(_ words: [String], _ action: Action) {
        try? commit([(action, words)])
    }

    func commit(_ changes: [(Action, [String])]) throws {
        let enc = JSONEncoder()
        enc.outputFormatting = [.withoutEscapingSlashes]
        let ts = Date().timeIntervalSince1970
        var lines: [Line] = []
        var out = Data()
        for (action, words) in changes {
            for word in words {
                let line = Line(word: word, action: action, ts: ts + Double(lines.count) * 1e-6)
                out.append(try enc.encode(line))
                out.append(0x0A)
                lines.append(line)
            }
        }
        guard !lines.isEmpty else { return }
        let handle = try FileHandle(forWritingTo: fileURL)
        defer { try? handle.close() }
        let offset = try handle.seekToEnd()
        do {
            try handle.write(contentsOf: out)
        } catch {
            try? handle.truncate(atOffset: offset)
            throw error
        }
        for line in lines {
            switch decisions[line.word] { case .keep: keptTotal -= 1; case .delete: deletedTotal -= 1; default: break }
            decisions[line.word] = line.action == .clear ? nil : line.action
            decisionTime[line.word] = line.action == .clear ? nil : line.ts
            switch line.action { case .keep: keptTotal += 1; case .delete: deletedTotal += 1; case .clear: break }
        }
        version += 1
    }
}
