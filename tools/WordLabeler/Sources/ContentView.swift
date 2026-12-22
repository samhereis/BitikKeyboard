import SwiftUI
import GameController

enum StatusFilter: String, CaseIterable, Identifiable {
    case pending = "To review", deleted = "Deleted", kept = "Kept", all = "All"
    var id: String { rawValue }
}

enum SearchMode: String, CaseIterable, Identifiable {
    case contains = "Contains", starts = "Starts with", ends = "Ends with"
    var id: String { rawValue }
    var glyph: String { self == .contains ? "…ab…" : self == .starts ? "ab…" : "…ab" }
}

enum SortMode: String, CaseIterable, Identifiable {
    case suspicion = "Most suspicious", newest = "Newest decision", oldest = "Oldest decision", az = "A → Z", za = "Z → A", longest = "Longest"
    var id: String { rawValue }
}

enum DictFilter: String, CaseIterable, Identifiable {
    case any = "Any", found = "Found", missing = "Not found"
    var id: String { rawValue }
}

let flagOptions = ["all"] + flagNames

struct ScrollGeo: Equatable {
    var offsetY = 0.0, contentH = 0.0, viewW = 0.0, viewH = 0.0, insetTop = 0.0, insetBottom = 0.0
    var visTop = 0.0, visBottom = 0.0   // visible band in content coordinates, inside the bars
}

struct CardHeightKey: PreferenceKey {
    static let defaultValue: CGFloat = 0
    static func reduce(value: inout CGFloat, nextValue: () -> CGFloat) { value = max(value, nextValue()) }
}

struct ContentView: View {
    @State private var store = Store()
    @AppStorage("zoom") private var zoom = 1.0
    @State private var showZoom = false
    @State private var flags = Set<String>()
    @AppStorage("dictSources") private var dictSourcesRaw = Int(DictSource.alphabeticalMask)
    @State private var dictFilter: DictFilter = .missing
    @State private var sortMode: SortMode = .suspicion
    @State private var showAI = false
    @State private var showPacks = false
    @AppStorage("showFilters") private var showFilters = UIDevice.current.userInterfaceIdiom != .phone
    @AppStorage("searchMode") private var searchMode: SearchMode = .contains
    @State private var flagCounts: [(name: String, count: Int)] = []
    @State private var enabled: Set<Mode> = [.suspicious]
    @State private var search = ""
    @State private var gen = 0
    @State private var confirm: Action?
    @State private var confirmSelectAll = false
    @State private var status: StatusFilter = .pending
    @State private var selected = Set<String>()
    @State private var shown: [Candidate] = []

    // Box selection
    @State private var boxMode = ProcessInfo.processInfo.isiOSAppOnMac
    @State private var geo = ScrollGeo()
    @State private var scrollPos = ScrollPosition()
    @State private var cardH: CGFloat = 96
    @State private var dragStart: CGPoint?       // content coordinates
    @State private var dragNow: CGPoint = .zero  // content coordinates at the last drag event
    @State private var dragAnchor: CGFloat = 0   // scroll offset at that event
    @State private var baseSel = Set<String>()
    @State private var autoTask: Task<Void, Never>?

    private let gap: CGFloat = 8
    private var cols: Int { max(1, Int((max(geo.viewW, 300) - gap) / (150 + gap))) }
    private var cellW: CGFloat { (max(geo.viewW, 300) - 2 * gap - gap * CGFloat(cols - 1)) / CGFloat(cols) }

    var body: some View {
        NavigationStack {
            ScrollView {
                LazyVGrid(columns: Array(repeating: GridItem(.flexible(), spacing: gap), count: cols), spacing: gap) {
                    ForEach(shown) { c in
                        Card(c: c, decision: store.decisions[c.word], isSelected: selected.contains(c.word))
                            .onTapGesture {
                                if selected.contains(c.word) { selected.remove(c.word) } else { selected.insert(c.word) }
                            }
                    }
                }
                .padding(gap)
                .onPreferenceChange(CardHeightKey.self) { if $0 > 0 { cardH = $0 } }
                .coordinateSpace(name: "content")
                .highPriorityGesture(boxGesture, including: boxMode ? .all : .none)
                .overlay(alignment: .topLeading) { marquee }
            }
            .scrollPosition($scrollPos)
            .scrollDisabled(boxMode && !ProcessInfo.processInfo.isiOSAppOnMac && dragStart == nil)
            .onScrollGeometryChange(for: ScrollGeo.self) { g in
                ScrollGeo(offsetY: g.contentOffset.y, contentH: g.contentSize.height, viewW: g.containerSize.width,
                          viewH: g.containerSize.height, insetTop: g.contentInsets.top, insetBottom: g.contentInsets.bottom,
                          visTop: g.visibleRect.minY + g.contentInsets.top, visBottom: g.visibleRect.maxY - g.contentInsets.bottom)
            } action: { _, new in geo = new }
            .navigationDestination(isPresented: $showAI) {   // a pushed page with a back button, not a popup
                AIReviewSheet(pool: shown) { keep, del in
                    store.apply(keep, .keep); store.apply(del, .delete)
                    selected = []; refresh()
                }
            }
            .navigationDestination(isPresented: $showPacks) {
                AlphabeticalReview(store: store)
            }
            .navigationTitle("Words")
            .navigationBarTitleDisplayModeInline()
            .toolbar {
                ToolbarItem(placement: .topBarLeading) {
                    Toggle(isOn: $boxMode) { Image(systemName: "rectangle.dashed") }.toggleStyle(.button)
                }
                ToolbarItem(placement: .topBarLeading) {
                    Button { showZoom = true } label: { Image(systemName: "textformat.size") }
                        .popover(isPresented: $showZoom) { zoomPanel.presentationCompactAdaptation(.popover) }
                }
                ToolbarItem(placement: .topBarTrailing) {
                    Button { withAnimation(.snappy) { showFilters.toggle() } } label: {
                        Image(systemName: showFilters ? "line.3.horizontal.decrease.circle.fill" : "line.3.horizontal.decrease.circle")
                            .overlay(alignment: .topTrailing) {
                                if !showFilters && activeFilterCount > 0 {
                                    Text("\(activeFilterCount)").font(.system(size: 10, weight: .bold)).foregroundStyle(.white)
                                        .padding(.horizontal, 4).background(Color.orange, in: .capsule).offset(x: 8, y: -6)
                                }
                            }
                    }
                }
                ToolbarItem(placement: .topBarTrailing) { ShareLink(item: store.fileURL) }
                ToolbarItem(placement: .topBarTrailing) {
                    Button("Alphabetical Packs", systemImage: "text.line.first.and.arrowtriangle.forward") {
                        showPacks = true
                    }
                    .disabled(store.isLoading || store.candidates.isEmpty)
                }
            }
            .overlay { if store.isLoading { ProgressView("Loading 600k words…").padding().background(.regularMaterial, in: .rect(cornerRadius: 12)) } }
            .safeAreaInset(edge: .top, spacing: 0) {
                VStack(spacing: 4) {
                    if showFilters {
                        groupLabel("Mode"); modeChips
                        if !flagCounts.isEmpty { Divider(); groupLabel("Problems found in the words"); flagChips }
                        Divider(); groupLabel("Dictionary"); dictChips
                        Divider()
                    }
                    searchBar
                    Text(summary).font(.caption).foregroundStyle(.secondary)
                }
                .padding(.horizontal, 12).padding(.vertical, 6).frame(maxWidth: .infinity).background(.bar)
            }
            .safeAreaInset(edge: .bottom, spacing: 0) {
                VStack(spacing: 8) {
                    FlowLayout(spacing: 4) {
                        ForEach(StatusFilter.allCases) { st in chip(st.rawValue, on: status == st) { status = st } }
                    }
                    .frame(maxWidth: .infinity)
                    ViewThatFits(in: .horizontal) {
                        HStack { leftButtons; Spacer(); rightButtons }
                        FlowLayout(spacing: 8) { leftButtons; rightButtons }.frame(maxWidth: .infinity)
                    }
                    .font(.subheadline)
                }
                .padding(.horizontal, 12).padding(.vertical, 8).background(.bar)
            }
        }
        .background {
            Button("") { zoom = clampZoom(zoom * zoomStep) }.keyboardShortcut("=", modifiers: .command)
                .opacity(0).allowsHitTesting(false).accessibilityHidden(true)
        }
        .onAppear(perform: refresh)
        .onChange(of: store.isLoading) { _, _ in refresh() }
        .onChange(of: showPacks) { _, showing in
            if !showing { selected = []; refresh() }
        }
        .onChange(of: dictFilter) { _, _ in selected = []; refresh() }
        .onChange(of: dictSourcesRaw) { _, _ in selected = []; refresh() }
        .onChange(of: flags) { _, _ in selected = []; refresh() }
        .onChange(of: enabled) { _, _ in selected = []; flags = []; refresh() }
        .onChange(of: status) { _, new in selected = []; sortMode = new == .pending ? .suspicion : .newest; refresh() }
        .onChange(of: sortMode) { _, _ in refresh() }
        .onChange(of: search) { _, _ in refresh() }
        .onChange(of: searchMode) { _, _ in refresh() }
        .confirmationDialog("Select all \(shown.count) words?", isPresented: $confirmSelectAll, titleVisibility: .visible) {
            Button("Select \(shown.count)") { selected = Set(shown.map(\.word)) }
        }
        .confirmationDialog("\(confirm?.rawValue.capitalized ?? "") \(selected.count) words?", isPresented: Binding(get: { confirm != nil }, set: { if !$0 { confirm = nil } }), titleVisibility: .visible) {
            Button("\(confirm?.rawValue.capitalized ?? "") \(selected.count)", role: confirm == .delete ? .destructive : nil) { if let a = confirm { act(a) } }
        }
    }

    // MARK: Box selection

    private var boxGesture: some Gesture {
        // Locations are in the scroll content's own coordinate space, so scroll offset and insets never enter the math.
        DragGesture(minimumDistance: 6, coordinateSpace: .named("content"))
            .onChanged { v in
                if dragStart == nil {
                    dragStart = v.startLocation
                    baseSel = selected
                    startAutoScroll()
                }
                dragNow = v.location
                dragAnchor = geo.offsetY
                updateBox()
            }
            .onEnded { _ in
                dragStart = nil
                autoTask?.cancel()
            }
    }

    /// Finger position in content coordinates, kept correct while auto-scroll moves the content under a still finger.
    private var fingerPoint: CGPoint { CGPoint(x: dragNow.x, y: dragNow.y + geo.offsetY - dragAnchor) }



    @ViewBuilder private var marquee: some View {
        if let a = dragStart {
            let b = fingerPoint
            Rectangle().fill(Color.blue.opacity(0.15))
                .overlay(Rectangle().stroke(Color.blue, lineWidth: 1.5))
                .frame(width: abs(a.x - b.x), height: abs(a.y - b.y))
                .offset(x: min(a.x, b.x), y: min(a.y, b.y))
                .allowsHitTesting(false)
        }
    }


    private func updateBox() {
        guard let s = dragStart else { return }
        let n = fingerPoint
        let rect = CGRect(x: min(s.x, n.x), y: min(s.y, n.y), width: abs(s.x - n.x), height: abs(s.y - n.y))
        let hits = Set(indices(in: rect).map { shown[$0].word })
        // Touch has no modifier keys, so it always adds. With a mouse, Ctrl/Cmd/Shift adds and a plain drag replaces.
        let additive = modifierHeld || !ProcessInfo.processInfo.isiOSAppOnMac
        selected = additive ? baseSel.union(hits) : hits
    }

    /// True while Ctrl, Cmd, Shift or Option is held on a hardware keyboard.
    private var modifierHeld: Bool {
        guard let kb = GCKeyboard.coalesced?.keyboardInput else { return false }
        let keys: [GCKeyCode] = [.leftControl, .rightControl, .leftGUI, .rightGUI, .leftShift, .rightShift, .leftAlt, .rightAlt]
        return keys.contains { kb.button(forKeyCode: $0)?.isPressed == true }
    }

    private func indices(in r: CGRect) -> [Int] {
        let pitch = cardH + gap, cw = cellW, c = cols
        guard r.maxY >= gap, !shown.isEmpty else { return [] }
        let r0 = max(0, Int(floor((r.minY - gap) / pitch)))
        let r1 = min((shown.count - 1) / c, Int(floor((r.maxY - gap) / pitch)))
        guard r0 <= r1 else { return [] }
        var out: [Int] = []
        for row in r0...r1 {
            let top = gap + CGFloat(row) * pitch
            if r.maxY < top || r.minY > top + cardH { continue }
            for col in 0..<c {
                let left = gap + CGFloat(col) * (cw + gap)
                if r.maxX < left || r.minX > left + cw { continue }
                let i = row * c + col
                if i < shown.count { out.append(i) }
            }
        }
        return out
    }

    private func startAutoScroll() {
        autoTask?.cancel()
        autoTask = Task { @MainActor in
            while !Task.isCancelled && dragStart != nil {
                let edge: CGFloat = 80
                let y = fingerPoint.y
                var dy: CGFloat = 0
                if y < geo.visTop + edge { dy = -22 * min(1, (geo.visTop + edge - y) / edge) }
                else if y > geo.visBottom - edge { dy = 22 * min(1, (y - (geo.visBottom - edge)) / edge) }
                if dy != 0 {
                    // scrollTo(y:) is measured from the top of the content, while contentOffset includes the top inset.
                    let maxY = max(0, geo.contentH + geo.insetTop + geo.insetBottom - geo.viewH)
                    scrollPos.scrollTo(y: min(max(geo.offsetY + geo.insetTop + dy, 0), maxY))
                    updateBox()
                }
                try? await Task.sleep(for: .milliseconds(16))
            }
        }
    }


    /// Zoom slider on a log scale, so 0.5x-10x feels even.
    private var zoomPanel: some View {
        VStack(spacing: 10) {
            Text(String(format: "Zoom %.2f×", zoom)).font(.headline).monospacedDigit()
            Slider(value: Binding(get: { log2(clampZoom(zoom)) }, set: { zoom = clampZoom(pow(2, $0)) }),
                   in: log2(zoomRange.lowerBound)...log2(zoomRange.upperBound))
            HStack {
                Text("0.5×").font(.caption2).foregroundStyle(.secondary)
                Spacer()
                Button("Reset") { zoom = 1 }
                Spacer()
                Text("10×").font(.caption2).foregroundStyle(.secondary)
            }
        }
        .padding().frame(width: 260)
    }

    @ViewBuilder private var leftButtons: some View {
        Button("Select all \(shown.count)") { if shown.count > 500 { confirmSelectAll = true } else { selected = Set(shown.map(\.word)) } }
            .keyboardShortcut("a", modifiers: .command).fixedSize()
        Button("Clear") { selected = [] }.disabled(selected.isEmpty)
            .keyboardShortcut(.escape, modifiers: []).fixedSize()
    }

    @ViewBuilder private var rightButtons: some View {
        if status == .deleted || status == .kept {
            Button("Reset \(selected.count)") { ask(.clear) }
                .buttonStyle(.borderedProminent).disabled(selected.isEmpty).fixedSize()
        } else {
            Button("Keep \(selected.count)") { ask(.keep) }
                .buttonStyle(.borderedProminent).tint(.green).disabled(selected.isEmpty)
                .keyboardShortcut("k", modifiers: []).fixedSize()
            Button("Delete \(selected.count)") { ask(.delete) }
                .buttonStyle(.borderedProminent).tint(.red).disabled(selected.isEmpty)
                .keyboardShortcut(.delete, modifiers: []).fixedSize()
        }
    }

    /// Filters that differ from the defaults (shown as a badge when the panel is hidden).
    private var activeFilterCount: Int {
        flags.count + (dictFilter != .any ? 1 : 0) + (enabled == [.suspicious] ? 0 : 1)
    }

    private var modeChips: some View {
        FlowLayout(spacing: 4) {
            let all = enabled.count == Mode.allCases.count
            chip(all ? "All ✓" : "All", on: all) { enabled = all ? [] : Set(Mode.allCases) }
            ForEach(Mode.allCases) { m in
                chip("\(m.title) \(compact(store.modeCounts[m] ?? 0))", on: enabled.contains(m)) {
                    if enabled.contains(m) { enabled.remove(m) } else { enabled.insert(m) }
                }
            }
        }
        .frame(maxWidth: .infinity)
    }

    private var dictMask: UInt8 { UInt8(dictSourcesRaw & 0xFF) }

    /// Search field with the match mode as compact glyphs: …ab… contains, ab… starts with, …ab ends with.
    private var searchBar: some View {
        HStack(spacing: 8) {
            HStack(spacing: 6) {
                Image(systemName: "magnifyingglass").foregroundStyle(.secondary)
                TextField("Search words", text: $search)
                    .textInputAutocapitalization(.never).autocorrectionDisabled()
                if !search.isEmpty {
                    Button { search = "" } label: { Image(systemName: "xmark.circle.fill").foregroundStyle(.secondary) }.buttonStyle(.plain)
                }
            }
            .padding(.horizontal, 10).padding(.vertical, 7)
            .background(.quaternary, in: .rect(cornerRadius: 10))
            Button { showAI = true } label: { Image(systemName: "sparkles").padding(.vertical, 2) }
                .buttonStyle(.bordered).controlSize(.small).accessibilityLabel("AI check")
            Menu {
                Picker("Sort", selection: $sortMode) { ForEach(SortMode.allCases) { Text($0.rawValue).tag($0) } }
            } label: {
                Image(systemName: "arrow.up.arrow.down").padding(.vertical, 2)
            }
            .menuStyle(.button).buttonStyle(.bordered).controlSize(.small).accessibilityLabel("Sort: \(sortMode.rawValue)")
            Picker("Match", selection: $searchMode) {
                ForEach(SearchMode.allCases) { Text($0.glyph).font(.system(.callout, design: .monospaced)).tag($0) }
            }
            .pickerStyle(.segmented).fixedSize()
            .help("Match: contains / starts with / ends with")
            .accessibilityLabel("Search match mode")
        }
        .frame(maxWidth: 520)
    }

    private func groupLabel(_ t: String) -> some View {
        Text(t.uppercased()).font(.system(size: 9, weight: .semibold)).tracking(0.8).foregroundStyle(.secondary)
    }

    /// Dictionary filter: Found / Not found is checked against the sources ticked in "Check against".
    private var dictChips: some View {
        VStack(spacing: 4) {
            Picker("Dictionary", selection: $dictFilter) {
                ForEach(DictFilter.allCases) { Text($0.rawValue).tag($0) }
            }
            .pickerStyle(.segmented).controlSize(.mini).frame(maxWidth: 320)
            if dictFilter != .any {
                FlowLayout(spacing: 4) {
                    Text("Check against:").font(.caption2).foregroundStyle(.secondary)
                    ForEach(DictSource.allCases) { d in
                        let on = dictSourcesRaw & Int(d.bit) != 0
                        Button { dictSourcesRaw ^= Int(d.bit) } label: { Text(d.title + (on ? " ✓" : "")).font(.caption2).lineLimit(1) }
                            .buttonStyle(.borderedProminent).controlSize(.mini)
                            .tint(on ? .indigo : .indigo.opacity(0.18)).foregroundStyle(on ? .white : .indigo)
                    }
                }
                .frame(maxWidth: .infinity)
            }
        }
    }

    /// Sub-selection: flags present in the current list; selected ones combine with AND.
    @ViewBuilder private var flagChips: some View {
        if !flagCounts.isEmpty {
            FlowLayout(spacing: 4) {
                ForEach(flagCounts, id: \.name) { f in
                    let on = flags.contains(f.name)
                    Button { if on { flags.remove(f.name) } else { flags.insert(f.name) } } label: {
                        Text("\(f.name) \(compact(f.count))").font(.caption2).lineLimit(1)
                    }
                    .buttonStyle(.borderedProminent).controlSize(.mini)
                    .tint(on ? .orange : .orange.opacity(0.18))
                    .foregroundStyle(on ? .white : .orange)
                }
            }
            .frame(maxWidth: .infinity)
        }
    }

    @ViewBuilder private func chip(_ title: String, on: Bool, _ tap: @escaping () -> Void) -> some View {
        Button(action: tap) { Text(title).font(.caption).lineLimit(1) }
            .buttonStyle(.borderedProminent).controlSize(.mini).tint(on ? .blue : .gray.opacity(0.4))
            .foregroundStyle(on ? .white : .primary)
    }

    private func compact(_ n: Int) -> String { n >= 1000 ? String(format: "%.1fk", Double(n) / 1000) : "\(n)" }

    private var summary: String {
        let d = store.decisions.values.filter { $0 == .delete }.count
        let k = store.decisions.values.filter { $0 == .keep }.count
        return "\(shown.count) shown · \(d) deleted · \(k) kept · \(selected.count) selected"
    }

    private func ask(_ a: Action) {
        if selected.count > 500 { confirm = a } else { act(a) }
    }

    private func act(_ a: Action) {
        store.apply(Array(selected), a)
        selected = []
        refresh()
    }

    private func refresh() {
        gen += 1
        let g = gen
        let cands = store.candidates, dec = store.decisions, times = store.decisionTime, sort = sortMode
        let enabledBits = enabled.reduce(UInt8(0)) { $0 | $1.bit }, flagMask = maskFor(flags: flags), st = status, q = search.lowercased(), dm = dictMask, df = dictFilter, sm = searchMode
        Task { @MainActor in
            let (out, counts) = await Task.detached(priority: .userInitiated) { () -> ([Candidate], [(name: String, count: Int)]) in
                var base = cands.filter { c in
                    if c.modes & enabledBits == 0 { return false }
                    if let fm = flagMask, c.mask & fm != fm { return false }
                    switch df {
                    case .any: break
                    case .found: if c.known & dm == 0 { return false }
                    case .missing: if c.known & dm != 0 { return false }
                    }
                    if !q.isEmpty {
                        switch sm {
                        case .contains: if !c.word.contains(q) { return false }
                        case .starts: if !c.word.hasPrefix(q) { return false }
                        case .ends: if !c.word.hasSuffix(q) { return false }
                        }
                    }
                    switch st {
                    case .pending: return dec[c.word] == nil
                    case .deleted: return dec[c.word] == .delete
                    case .kept: return dec[c.word] == .keep
                    case .all: return true
                    }
                }
                var cnt: [(name: String, count: Int)] = []
                for (i, n) in flagNames.enumerated() {
                    let k = base.reduce(0) { $0 + ($1.mask & (UInt16(1) << UInt16(i)) != 0 ? 1 : 0) }
                    if k > 0 { cnt.append((n, k)) }
                }
                switch sort {
                case .suspicion: base.sort { $0.rate != $1.rate ? $0.rate > $1.rate : $0.word < $1.word }
                case .newest: base.sort { let a = times[$0.word] ?? 0, b = times[$1.word] ?? 0; return a != b ? a > b : $0.word < $1.word }
                case .oldest: base.sort { let a = times[$0.word] ?? 0, b = times[$1.word] ?? 0; return a != b ? a < b : $0.word < $1.word }
                case .az: base.sort { $0.word < $1.word }
                case .za: base.sort { $0.word > $1.word }
                case .longest: base.sort { $0.word.count != $1.word.count ? $0.word.count > $1.word.count : $0.word < $1.word }
                }
                return (base, cnt)
            }.value
            if g == gen { shown = out; flagCounts = counts }
        }
    }
}

struct Card: View {
    let c: Candidate
    let decision: Action?
    let isSelected: Bool

    var body: some View {
        VStack(alignment: .leading, spacing: 2) {
            Text(c.word).font(.title3.bold()).lineLimit(1).minimumScaleFactor(0.5)
            Text(c.latin.isEmpty ? "—" : c.latin).font(.caption).foregroundStyle(.secondary).lineLimit(1)
            Text(c.bitik).font(.caption).lineLimit(1)
            HStack(spacing: 6) {
                GeometryReader { g in
                    ZStack(alignment: .leading) {
                        Capsule().fill(Color.secondary.opacity(0.25))
                        Capsule().fill(rateColor).frame(width: max(3, g.size.width * CGFloat(c.rate) / 100))
                    }
                }
                .frame(height: 6)
                Text("\(c.rate)%").font(.caption2.bold()).monospacedDigit().foregroundStyle(rateColor)
            }
            .padding(.top, 2)
            Text(c.flags.isEmpty ? " " : c.flags.replacingOccurrences(of: ",", with: " · ")).font(.caption2).foregroundStyle(.orange).lineLimit(1)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(8)
        .background(RoundedRectangle(cornerRadius: 8).fill(tint))
        .overlay(RoundedRectangle(cornerRadius: 8).stroke(isSelected ? Color.blue : .clear, lineWidth: 3))
        .background(GeometryReader { Color.clear.preference(key: CardHeightKey.self, value: $0.size.height) })
        .contentShape(Rectangle())
    }

    /// Green (fine) through yellow to red (surely bad).
    private var rateColor: Color { Color(hue: 0.33 * (1 - Double(c.rate) / 100), saturation: 0.85, brightness: 0.95) }

    private var tint: Color {
        switch decision {
        case .delete: return .red.opacity(0.18)
        case .keep: return .green.opacity(0.18)
        default: return Color.secondary.opacity(0.10)
        }
    }
}

extension View {
    @ViewBuilder func navigationBarTitleDisplayModeInline() -> some View {
        #if os(iOS)
        self.navigationBarTitleDisplayMode(.inline)
        #else
        self
        #endif
    }
}
