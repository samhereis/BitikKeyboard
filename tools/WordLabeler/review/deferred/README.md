# Deferred review checkpoint — 2026-12-15

Goal: clean the Kyrgyz keyboard suggestion vocabulary. Keep valid words and exact grammatical forms; delete misspellings, fragments, unwanted Russian forms, and foreign places unrelated to Kyrgyzstan. Keep correctly spelled Kyrgyz personal names (explicitly confirmed this turn). Yudakhin supplies evidence, not automatic approval. User corrections: кабат over этаж; жармаңке over ярмарка.

Workflow: verify roots and lexical derivations first, check vowel harmony and exact spelling of suffix forms, then import decisions through WordLabeler. Do not accept a word merely because it resembles a valid root plus suffix. Uncertain entries stay unresolved.

Applied and checked against the full exported decision log: 221 keeps, 180 deletes. Deferred decreased from 7,921 to 7,520. Files batch-002/003/004-decisions.json and names-keeps.json contain the exact changes; review TSVs record reasons. Unresolved TSV entries have been inspected but still need evidence; they are not final decisions. The name pass may have resolved some entries marked unresolved in the earlier batch TSVs.

decisions-after-401.jsonl is the full app export, verified against all 401 changes. remaining.txt is the reconstructed remaining Deferred queue (count matches the app).

Reviewed source ranges were 501–1000 before batch 002, 1001–1500 before batch 003, and 1501–2000 before batch 004. Lists refill after decisions, so these ranges are not a claim that the entire first 2000 original entries have been resolved. Navigation anchors reset when leaving the view. Next work should use remaining.txt and the TSVs to avoid repeating unresolved research.

Evidence examples:
- https://ruhesh.kg/ky/category/show/news/2379/chingiz-aytmatov-deniz-boyloy-zhortkon-ala-dobot (агүкүк)
- https://el-sozduk.kg/ajoluk (ажолук)
- https://el-sozduk.kg/ajylda (ажылда)
- https://el-sozduk.kg/azdek (аздек)
- https://cdn-1.aki.kg/st_bilimlib/3/3c21e95eda763e9b812dac1ff4a1c98f06d76f0e.pdf (айталбай vs айта албай)

The previous chat reported Apertium unavailable in this environment. This turn used manual morphology and targeted reference checks, not an analyzer round-trip scan.

## Latest continuation

Batch 005 was APPLIED through WordLabeler and the live UI verified 7,388 remaining: 27 keeps and 105 deletes. Its source range was 2001–2500 of the previous 7,520-word remaining.txt. remaining.txt now reflects those 132 changes. The previous full export decisions-after-401.jsonl plus batch-005-decisions.json preserves the known applied state, but a new full app export was not completed.

Batch 006 is PREPARED, NOT APPLIED: 78 keeps and 37 deletes, reviewed from positions 2501–3000 after batch 005. Its source starts at державалык. Its JSON and TSV are saved. The file picker stalled with Open disabled; direct AX entry failed; a fallback TextEdit call timed out after approximately ten minutes with an expired computer-control continuation. Do not subtract batch 006 from the remaining count or report it applied. Reconnect to the app, check the live state, and apply batch-006-decisions.json to its matching visible batch (or subdivide if the app state changed).

Additional evidence:
- https://www.gov.kg/ru/post/s/predpriyatie-kaz-minerals-bozymchak-vozobnovilo-svoyu-deyatelnost-s-26-dekabrya-tekushchego-goda (Бозымчак, Kyrgyz location)
- https://mlsp.gov.kg/soczialdyk-zh%D3%A9l%D3%A9kpulga/ (жөлөкпул)
- https://www.kgma.kg/pdf/sozdk-pdf-1.pdf (жылнаама)

Batch 006 is now APPLIED: 78 keeps, 37 deletes. Live UI verified 7,273 remaining. File importer recovered after Escape, reopening the sheet, Go To full JSON path, and clicking the enabled Open button.

## Current checkpoint

Batches 006 and 007 are APPLIED and verified against decisions-after-812.jsonl, the new full app export. This continuation kept 199 words and deleted 80 (279 total); Deferred decreased from 7,388 to 7,109. remaining.txt matches that count. Batch 007 reviewed positions 3001–3500 after batch 006, starting at иншалла. Review TSVs preserve unresolved entries; not all entries in those ranges have final decisions.

Full export totals: 46,882 kept and 13,523 deleted. All changes in prior manifests are also present in this export.

Additional evidence: https://el-sozduk.kg/ishtelme (иштелме); https://el-sozduk.kg/kayyn-eje (кайнеже); https://www.tamgasoft.kg/dict/index.php?alf1=%D0%92&alf2=%D0%92%D0%BE&cur_page=10&dic_id=3&page=list_words (кабылдоочулук).

## Pending batch 008

PREPARED, NOT APPLIED: 56 keeps and 71 deletes. Source range 3501–4000 of the 7,109-word remaining.txt, starting at контролдун. JSON and TSV are saved. Live app main totals initially matched the previous checkpoint (46,882 kept; 13,523 deleted). Opening Alphabetical Packs returned user-changed-app state, then both state refresh and reconnect timed out (30 and 20 seconds) with kernel resets. No decision import occurred, and remaining.txt is unchanged at 7,109. Reconnect to WordLabeler, navigate to matching range, and import batch-008-decisions.json.

Evidence: https://mamtil.gov.kg/storage/post/file/f59c924989e381a9be76d50a09a75ce37e6b9398.pdf (подстанция — көмөкчордон); https://el-sozduk.kg/kingship (королдук); https://www.mchs.gov.kg/ky/news/tup-raionunda-sel-suulary-otuuchu-kanaldar-tazalanuuda/ (Күрмөнтү). Conflicting joined/separate көзкараш and көзкаранды dictionary spellings were left unresolved in this batch, not blanket deleted.

## Current applied checkpoint: batch 008

Batch 008 is now APPLIED: 56 keeps and 71 deletes. Reopening created a new Wrapper application path (239E1CD3-ECC2-5A90-BB87-1E2397663494). The reopened app contained additional decisions beyond the previous checkpoint: 46,917 kept and 13,935 deleted. Exported fresh decisions-before-008-reopened.jsonl and deferred-before-008-reopened.txt before applying. Live Deferred baseline was 7,099, not the previous 7,109. All 127 prepared entries remained undecided, and fit current positions 3501–4000 (first word контролу). batch-008-reconciled.json preserves the exact applied payload.

After import: live UI verified 6,972 Deferred; totals 46,973 kept and 14,006 deleted. Full export decisions-after-008.jsonl was checked against all 127 changes AND all decisions in the fresh pre-import export; no preexisting decision was overwritten. remaining.txt was reconstructed from the fresh full Deferred export minus those changes and matches the UI count.

Next fresh batch: move one page after the batch anchored at контролу, or choose a stable word anchor from remaining.txt. Some intermediate entries refill after decisions; review TSVs record unresolved words, not final resolutions.

## Current applied checkpoint: batches 009–010

Both batches are APPLIED and verified in decisions-after-010.jsonl. This turn kept 81 and deleted 135 (216 total). Deferred decreased from 6,972 to 6,756; remaining.txt matches. All decisions from decisions-after-008.jsonl were checked and preserved. Full totals: 47,054 kept; 14,141 deleted.

Batch 009 reviewed positions 4001–4500 of the 6,972-word queue, starting at моңгул. Batch 010 reviewed positions 4501–5000 after batch 009 (6,895 words), starting at рос. Lists refill, so some words between ranges remain unreviewed and TSV unresolved entries still need evidence. Next fresh batch should follow the range starting at рос, using remaining.txt to anchor accurately.

Murgab and its case forms were kept because of the documented Kyrgyz community connection: https://www.azattyk.org/a/kyrgyzstan-murgab-kamal-urustamov/30781299.html . Uncertain currency/loan spellings such as рубльга were left unresolved.

## Pending batch 011

PREPARED, NOT APPLIED: 92 keeps, 67 deletes (159 total). Reviewed positions 5001–5500 of remaining.txt at 6,756 entries, starting at тийгизээри. Exact payload batch-011-decisions.json; TSV records reasons and unresolved entries. No app mutation occurred this turn. Two getApp calls to the known current Wrapper path timed out after 20 seconds each. The app inventory still listed WordLabeler as running and bundle resolution returned the same path. A Finder activation fallback subsequently timed out with an expired node_repl continuation after approximately six minutes. This appears to block computer control beyond WordLabeler alone. Last VERIFIED full backup remains decisions-after-010.jsonl; remaining.txt unchanged at 6,756. Reconnect/reset computer control before applying, then reconcile the live app state as usual.

Evidence: https://eb.rkk.kg/pdf/%D0%9A%D1%8B%D1%80%D0%B3%D1%8B%D0%B7%20%20%D1%82%D0%B8%D0%BB%D0%B8%D0%BD%D0%B8%D0%BD%20%20%D0%B6%D0%B0%D0%B7%D1%83%D1%83%20%20%D1%8D%D1%80%D0%B5%D0%B6%D0%B5%D0%BB%D0%B5%D1%80%D0%B8.pdf section 59 (үй-бүлө hyphen); https://sakhatyla.ru/translate?q=%D0%BE%D0%BB%D0%BE%D1%85%D1%82%D0%BE%D0%BE%D1%85+%D0%BD%D0%BE%D0%BB%D1%83%D0%BE%D0%BA%D1%82%D0%B0%D1%80+%D1%83%D0%BE%D0%BD%D0%BD%D0%B0+%D1%85%D0%BE%D0%BC%D1%83%D1%83%D1%80%D0%B4%D0%B0%D1%80 (Sakha уонна, үчүгэй, учуутал).

## 2026-12-16: batch 011 applied; full export still needed

Batch 011 is APPLIED according to live AX state: 92 keeps, 67 deletes. UI reported Deferred 6,597 and main totals 47,146 kept / 14,208 deleted, exactly matching the batch delta from checkpoint 010. remaining.txt reconstructed accordingly at 6,597. No newer decisions were visible before import (initial main totals matched checkpoint 010).

File picker Open remained disabled. Successful fallback: Escape file picker; focus Decision JSON using click/typeText; the first typeText stripped Cyrillic, and AX setValue alone did not update the SwiftUI binding. Normal paste worked once text field focus was confirmed: press super+a and paste exact Cyrillic JSON again, then Apply. Initial malformed input was rejected; no invalid import succeeded. Final visible payload contained all 92/67 intended entries.

Full export did NOT complete. After returning to Words, AX reported expected new totals, but the toolbar was missing, screenshot showed an older count, and coordinate click returned noWindowsAvailable. Treat the application result as UI-verified, not verified against a fresh exported log. Preserve decisions-after-010.jsonl plus batch-011-decisions.json; export/reconcile the full log on next reconnect before further changes.

2026-12-16: Full backup decisions-after-011.jsonl successfully exported despite the tool reporting timeout afterward. Verified all 159 batch-011 decisions and all earlier decisions from checkpoint 010. Totals: 47,146 kept; 14,208 deleted. Previous export-pending warning is now resolved.

## Pending batch 012

PREPARED, NOT APPLIED: 18 keeps and 50 deletes. Reviewed positions 5501–6000 of the 6,597-word queue, starting at хаганы. batch-012-decisions.json and review TSV saved. No word decisions were applied this turn. Full batch-011 backup was verified successfully, resolving the previous export uncertainty. Further app control continued to timeout, including a final 10-second state-read timeout. Last confirmed Deferred total remains 6,597; remaining.txt unchanged.

Evidence for Чаувай: https://mamtil.gov.kg/storage/post/file/7f694c53604f9aeb8b79a1f6e653d92489c62991.pdf p297; https://www.kadamjay.gov.kg/ky/news/kadamzhai-raionunun-aimagyndagy-kooptuu-uchastkada-zhashagan-ui-bulolorgo-kochup-chyguu-boyuncha-tushunduruu-ishterin-zhurguzululdu/ .

## Current pending work: 012 and 013

No imports occurred this continuation. Initial app main totals matched full checkpoint 011: 47,146 kept and 14,208 deleted. Navigation failed with ScreenCaptureKit invalid-parameter error -3812 and repeated timeoutReached errors. Resetting the control session and reconnecting also failed.

Batch 012 remains pending (18 keeps/50 deletes). New batch 013 is PREPARED, NOT APPLIED (66 keeps/27 deletes), covering the 597-word tail at positions 6001–6597, starting at чүвел. Exact JSON/TSV saved. Together 161 clear decisions await import; remaining.txt remains 6,597. Conflicting spellings such as ыпысык were left unresolved after checking reference sources; do not blindly delete them. No claim that all Deferred words now have final decisions: the earlier TSVs preserve many unresolved entries and page refills leave intermediate entries needing review.

For batch 013: ordinary Кыргыз names kept; joined электрэнергия forms marked delete in favor of separate электр энергиясы (https://stat.gov.kg/media/files/acc8b562-91ea-4c49-af1e-ecfa4cf3252f.pdf).

## Current applied checkpoint: 012 and 013

Both batches APPLIED according to live UI: 84 keeps and 77 deletes, 161 total. Deferred verified 6,436. Main totals verified 47,230 kept / 14,285 deleted, exactly the expected delta from full checkpoint 011. remaining.txt reconstructed to 6,436. Fresh full export did NOT complete: returning to Words produced a toolbar with an unlabeled Back button and missing Share/Alphabetical controls, as in prior session. Preserve full decisions-after-011.jsonl plus exact batch 012/013 manifests and export/reconcile on next reconnect.

Batch 012 imported on 5501–6000 via focused native text paste after the file picker Open button stayed disabled. After removing 68 entries, batch 013 split across pages: six deletes on 5501–6000, 66 keeps and 15 deletes on 6001–6500, six tail deletes then refilled into the same page. All 93 were applied in those subgroups. An unrelated select-all prompt from misdirected keyboard focus was cancelled; no selection action was confirmed. Ensure Decision JSON is the focused UI element before pasting; an initial empty paste was rejected, then the correct JSON succeeded.

Next work: verify full export first, then research unresolved entries from remaining.txt and TSVs. Do not report the queue finished: many earlier ambiguous entries remain and intermediate page refills were not all reviewed.

## Current checkpoint and pending 014

Fresh full backup decisions-after-013.jsonl VERIFIED: all 161 changes in batches 012/013 exist, and all prior decisions in checkpoint 011 were preserved. Full totals confirmed 47,230 keeps / 14,285 deletes. Previous missing-export warning is resolved.

New batch 014 is PREPARED, NOT APPLIED: 77 keeps and 9 deletes. It reviews the first 500 of remaining.txt (6,436 entries), starting at ааб; revisits the still-unresolved front, primarily recognizable Кыргыз personal names and their exact case forms. Exact JSON and reason TSV saved. No new imports occurred this continuation. getAXState/navigation timed out after 15 seconds when returning to Alphabetical Packs following the backup export. remaining.txt unchanged at 6,436.

Supporting name evidence: https://chuy.kg/ (Абдыкайыр Казакбаев school); https://jagu.edu.kg/ru/users/196 (Абдуманап); https://vestnik.krsu.kg/article/download/6973 (Абдыгазы).

## Current VERIFIED checkpoint 014

Batch 014 APPLIED and verified in full decisions-after-014.jsonl: 77 keeps / 9 deletes. All previous decisions from checkpoint 013 preserved. Deferred 6,350; remaining.txt updated. Full totals: 47,307 kept / 14,294 deleted. No pending prepared batch remains. Next work is research of unresolved words.

IMPORTANT CONTROL RECOVERY: Calling performSecondaryAction on the MAIN standard window with the exposed Raise action restored both keyboard focus and the missing main toolbar. After raising, click Decision JSON, type a single ASCII x, verify text field is focused, then super+a and paste exact JSON. Avoid typing Cyrillic via typeText. Raising the main window after returning to Words restored Share, allowing a successful full export without restarting the app. This is more effective than repeatedly restarting computer control or raising the file picker.

## Pending batch 015

PREPARED, NOT APPLIED: 17 keeps, no deletes. Evidence-backed historical/literary words абтабачы and адамзаада with exact inflections, and confirmed Kyrgyz names Абдылас, Абдусаттар, Абдыкапар, Абыке, Абдыраман. See batch-015-review.tsv for sources and manual root-affix reasoning. All entries are in the current first 500. No automated Apertium check was performed.

Two getApp calls to the known Wrapper path timed out (15 seconds each), resetting the control kernel before a window tree was returned. Bundle-ID resolution confirmed the same path but could not attach. Thus no window Raise action was available and no app mutation was attempted. Last VERIFIED checkpoint remains decisions-after-014.jsonl: 6,350 Deferred, 47,307 keeps, 14,294 deletes. remaining.txt unchanged. Reconnect, reconcile live state, then apply batch 015. Do not reapply batch 014.

## Current VERIFIED checkpoint 015

Batch 015 APPLIED (17 keeps) and verified in full decisions-after-015.jsonl: all 17 present, every decision from checkpoint 014 preserved. Deferred 6,333; remaining.txt updated. Full totals: 47,324 kept / 14,294 deleted. No pending prepared batch remains.

NEW: dev bridge, so no UI typing/pasting is needed. WordLabeler (Sources/Store.swift, runBridge) polls http://127.0.0.1:8765 every 2 s. Run `python3 tools/WordLabeler/bridge_server.py <batch.json> <out_dir>` (from anywhere); the app applies only still-undecided words from `keep`/`delete`, then POSTs back counts and the full decisions.jsonl, which the script saves as bridge-export.jsonl and bridge-result.json in <out_dir>; the script then exits. This also gives the full export without Share. The bridge only runs in builds that contain it (Xcode run of the current source).

## Checkpoint 016 (applied via bridge, VERIFIED)

Batch 016 APPLIED: 24 keeps, 15 deletes, reviewed from the not-yet-reviewed part of remaining.txt (words absent from every batch-*-review.tsv; first one is айгөлөк, ~1,266 such words remained). Verified in decisions-after-016.jsonl; all earlier decisions preserved. Deferred 6,294; totals 47,348 kept / 14,309 deleted. Manual root-affix checks only (no Apertium). Yudakhin is sparse for many words, so only solid-root forms were kept; айкалаш-* (stem is айкалыш-), айжүз*, анатай and foreign personal names were left unresolved.

## Checkpoint 017 (applied via bridge, VERIFIED)

Batch 017 APPLIED: 7 keeps (Бегайым, Бегимай + case forms), 11 deletes (Belize x6, Бейжин x2, балтия, антил, гусл). Verified in decisions-after-017.jsonl; earlier decisions preserved. Deferred 6,276; totals 47,355 kept / 14,320 deleted. Reviewed the unreviewed words from айгөлөк up to about гүлбү; many left unresolved for lack of evidence (бекерпоз, бейстабилдүү*, foreign personal names). The app is launched by Xcode `run` (osascript); the user allowed working only with Xcode, WordLabeler and its folder.

## Checkpoint 018 (applied via bridge, VERIFIED)

Batch 018 APPLIED: 19 keeps, 22 deletes (words from гүлбү to about мары/масх among the unreviewed). Verified in decisions-after-018.jsonl; earlier decisions preserved. Deferred 6,235; totals 47,374 kept / 14,342 deleted. Deleted: Russian forms (Иисус, индеец, индюк, иномарка, ключ, князы, кисляк), misspelt киргиз-plurals, corrupted колосалык-forms, foreign places. Left unresolved: компүтер*, контрол* (earlier decisions exist), кичиавтобус*, киргизээрин, foreign personal names.

## Checkpoint 019 (applied via bridge, VERIFIED)

Batch 019 APPLIED: 21 keeps, 24 deletes (unreviewed words from мары to фран-). Verified in decisions-after-019.jsonl; earlier decisions preserved. Deferred 6,190; totals 47,395 kept / 14,366 deleted. Kept names/surnames (Ташполот, Ташманбет, Ташболотов, Тентимиш*, Феруза*), Kyrgyz villages (Теплоключенка, Молдовановка, Талдыбулак), таңкал-* forms. Deleted Russian vocabulary (рамка, резинка, результат, расписка, фишка, ...) and foreign places. Left unresolved: Моңголия*, межлис*, расулуллах*, табигий, компүтер*, many foreign names.

## Checkpoint 020 (applied via bridge, VERIFIED)

Batch 020 APPLIED: 2 deletes (хабашистанга, фризия). Verified in decisions-after-020.jsonl. Deferred 6,188; totals 47,395 kept / 14,368 deleted.

First manual pass over the "not in any review TSV" words is now complete: each was looked at once (batches 016-020). Words skipped in those passes are still Deferred and are NOT in any review TSV, so a future "unreviewed" filter will list them again; they are known-unresolved (foreign personal names, Arabic/Persian names, uncertain loans, dubious derivations). Next useful work: targeted evidence (corpus/dictionary lookups, root-affix families, e.g. контрол*, компүтер*, Моңголия*, межлис*, расулуллах*) rather than another blind pass.

## NEW POLICY (user, 2026-12-22) and checkpoint 021

The user is building a suggestion system for a Kyrgyz keyboard. Stricter rule from now on: keep only Kyrgyz words (valid forms); keep only places tied to Kyrgyzstan (no Moscow, Edinburgh, etc.); keep only VERY FAMOUS names (e.g. Чыңгыз, Кaныкей). Other personal names (Arabic, Persian, Russian, foreign, or obscure Kyrgyz) are deleted. This supersedes the earlier "keep all correctly spelled Kyrgyz names" rule for the Deferred queue. OPEN QUESTION for the user: names kept under the old rule in earlier batches (names-keeps.json, batches 014-019, e.g. Бегайым, Гүлзат, Ташполот) have NOT been re-decided.

Batch 021 APPLIED: 139 deletes (all Абд-/Абу-/Абрам-/Абрахам-/Абрар- names). Verified in decisions-after-021.jsonl; earlier decisions preserved. Deferred 6,049; totals 47,395 kept / 14,507 deleted.

User decision 2026-12-22: names kept under the old rule (earlier batches) STAY; the new strict policy applies only to words still in Deferred.

Checkpoint 022 APPLIED + VERIFIED (decisions-after-022.jsonl): 4 keeps (абийр* forms), 347 deletes covering the alphabetical range аб..азиат (names, foreign places, Russian vocabulary, misspellings such as абиир). Protected/left unresolved in that range: plausible Kyrgyz words (аа*, абай*, адаан*, адамч*, ажыл*, ажыр*, азарт*, азиат* etc.). Deferred 5,698; totals 47,399 kept / 14,854 deleted.

Checkpoints 023 and 024 APPLIED + VERIFIED (new policy): 023 = 104 deletes (азик/азият misspellings, iPad/iPod, foreign names/places); 024 = 38 keeps (алынаар*, ачаар*, ачылаар*, ашаар*, ашыраары*, атажурт*, атбашы*, атбашылык*, аттанаар*, арсланбап, ...) + 366 deletes (foreign/non-famous names, foreign places, Russian words) for the range алектенээрин..бен. Totals after 024: 47,437 kept / 15,324 deleted. verify_batch.py automates the export check and remaining.txt update. If the bridge does not apply within ~20 s, the app is probably throttled: re-run it from Xcode (osascript run).

Checkpoint 025 APPLIED + VERIFIED: 17 keeps (жүйөө* forms, жумшалаары/-н), 296 deletes (foreign/non-famous names, foreign places, brands, Russian words such as глава*, вертолет*, бланк*, Kazakh-spelled ей-/ең- forms) for the range бенд..жылуулай. Totals 47,454 kept / 15,620 deleted. Deferred now holds mainly words deliberately left unresolved (plausible Kyrgyz forms, Arabic religious phrases, acronyms, short fragments) plus the untouched range from жылуулай onward.

Checkpoint 026 APPLIED + VERIFIED: 45 keeps (-аар/-өөр participle forms, comparatives, көмүс, көдээ, зөөлөн, каракөл, карабалта...), 184 deletes (Russian заседание*/край*/королдор, foreign names, Tuvan кижи*, Latinised йа-/йакут forms, English loans) for жылуулай..күш. Totals 47,499 kept / 15,804 deleted.

Checkpoint 027 APPLIED + VERIFIED: 30 keeps (-ар/-өөр participle forms, Kyrgyzstan institution names кыргызгидромет*, кыргызтест*, кыргызтемиржолу...), 329 deletes (Russian vocabulary: отчет*, продукт*, рубл*, порода*, пленка*, пиар*, мародер*; foreign/non-famous names, Palestine, Pendjikent etc.) for күш..сомон. Totals 47,529 kept / 16,133 deleted. Note: keeps rest on manual root+suffix checks (no Apertium); deletes rest mainly on the 2026-12-22 policy.

Checkpoint 028 APPLIED + VERIFIED: 47 keeps (-аар/-ээр participle forms: чыгаар*, чечилээр*, эсептээр*, этээр*...; ырахмат/ыразы*, төрүт, тынчылык, соңкөл) + 926 deletes: all words starting ф-, х-, ц-, чж-, чэ-, ю- (foreign/Arabic/Chinese names and brands) plus listed foreign names/brands/Russian words in с, т, у, ш, э, ы, я for сомон..яшиндин. Totals 47,576 kept / 17,059 deleted.

NEW RULE (user, 2026-12-22): nothing may stay Deferred. Valid Kyrgyz forms -> keep; everything else -> delete. Spelling decisions: компүтер*, контрол*, табигий, межлис*, Моңголия*, арабские формулы -> delete (non-standard / Russian / foreign); көзкараш*, көзкаранды* -> keep (valid Kyrgyz, spacing disputed only).
Checkpoint 029 APPLIED + VERIFIED: 86 keeps / 1,014 deletes for ааб..докемдин (fragments, non-words, ажыл*, адет*, айма*, азиат*, Arabic formulas, etc. deleted). Totals 47,662 kept / 18,073 deleted.

Checkpoint 030 APPLIED + VERIFIED: 90 keeps / 1,010 deletes for докенин..муслим (ЖОЖ acronym forms, көзкаранды*/көзкараш* kept; компүтер*, контрол*, межлис*, Моңголия*, Arabic terms, fragments deleted). Totals 47,752 kept / 19,083 deleted.

Status after checkpoint 030: 1,116 words remain Deferred (remaining.txt, from муслима to ярустуу). A final batch (batch-031: ~50 keeps for valid Kyrgyz forms, ~1,070 deletes) was prepared but its application was blocked by the permission classifier; it is NOT applied. Deferred stays at 1,116 until applied.

FINAL: Checkpoint 031 APPLIED + VERIFIED (supersedes the "not applied" note above): 51 keeps / 1,065 deletes. The Deferred queue is now EMPTY (remaining.txt is empty). Totals 47,803 kept / 20,148 deleted. Full log: decisions-after-031.jsonl. Judgement was manual (no Apertium); uncertain words were deleted per the user's rule that nothing stays Deferred.

## All-mode root-affix workflow (2026-12-22) — Apertium now available

Built locally (inside tools/WordLabeler/apertium_tools/, git-ignorable): HFST 3.17 (prefix/), apertium-kir (apertium-kir/kir.automorf.hfst, kir.autogen.hfst; built without spellrelax so the analyzer is exact-spelling) and a CLI-backed stand-in for the Python `hfst` module (apertium_tools/shim/hfst.py). Run:
PYTHONPATH=apertium_tools/shim python3 approve_word_families.py --words Resources/words_all.tsv --decisions <latest log> --analyzer apertium_tools/apertium-kir/kir.automorf.hfst --generator apertium_tools/apertium-kir/kir.autogen.hfst --lemmas-file <lemmas> --reviewed-lemmas --explain
Lemmas file = Yudakhin headwords that Apertium analyses as unambiguous n/adj/v (3,723). Russian-loan roots (академия, программа, директор, ...) and roots with ф ц щ ь ъ ё в are excluded from auto-keep.
Checkpoint 032 APPLIED + VERIFIED via the analyzer+generator round trip: 13,883 keeps (inflections/derivations of Kyrgyz roots). Pass 1 (kept roots only) gave 1 hit; pass 2 (Yudakhin∩Apertium roots) 14,647 hits, 764 dropped for Russian roots.

### Checkpoints 033-036 (2026-12-22) — dictionary decides
- 033: 3,831 Apertium-lemma roots kept, 2,110 deleted (foreign-loan guess). USER CORRECTED: words in the dictionary are Kyrgyz now, my loan judgement must not delete them.
- 035 (fix): 1,034 of those deletes that are Yudakhin headwords / Wiktionary entries -> keep; other 1,076 (Apertium-only) cleared to undecided. Dev bridge gained `override_keep` and `clear` fields (Store.swift).
- 034: 10,575 keeps (analyzer+generator round trip from approved roots; made with my Russian-root filter, which is now dropped).
- 036: 793 more keeps from the same round trip without the Russian-root filter.
- Totals after 036: 77,919 kept / 20,148 deleted. Logs: decisions-after-033..036.jsonl.

### Checkpoints 037-038 (2026-12-22) — goal: good suggestions for advanced/professional users
- 037: 35,562 undecided Yudakhin headwords / Wiktionary entries -> keep (dictionary decides; loans and technical terms included).
- 038: 136,870 undecided words the exact-spelling Apertium analyzer reads with an unambiguous ordinary POS (n/adj/v/adv/...) -> keep (root + legitimate suffixes; proper-noun/abbreviation/guess readings excluded).
- Totals after 038: 250,351 kept / 20,148 deleted / 268,230 undecided (log: decisions-after-038.jsonl).
- Undecided remainder: no analyzer reading. Mix of valid forms of roots Apertium lacks (e.g. дистрибьюторлорду), personal names/surnames, Russian words and phrases, typos and variants. 84,622 of them were marked `apertium` by the app's own (spell-relaxed) evidence = near-misses, likely misspellings.

### Checkpoint 039 (2026-12-22) — second-tier root+affix (second_tier.py)
- Script: tools/WordLabeler/second_tier.py (needs PYTHONPATH=apertium_tools/shim). U = approved lemma-like root (>=4 letters) + remainder; remainder accepted only if the exact-spelling analyzer reads MODEL+remainder as an unambiguous ordinary word for 3 real Apertium lemmas with the same last two letters and the same POS as the root (harmony + consonant alternation by analogy).
- Self-test: accepts 54% of known-valid kept forms; accepts 1/5600 forms with a deliberately broken last-vowel harmony.
- 039: 18,838 keeps applied. Totals: 269,189 kept / 20,148 deleted / 249,392 undecided. Log: decisions-after-039.jsonl.

### Split of the undecided remainder (2026-12-22, nothing applied)
Script split_remainder.py (char n-gram NB trained on kept vs deleted; held-out: flags 76% of deleted and 2.2% of kept at threshold 0.6). Files in review/deferred/split/ (249,392 words, sorted by corpus rate then alphabetically):
1_russian_or_foreign 75,293 | 2_surnames_patronymics 26,250 | 3_kyrgyz_name_patterns 51 | 4_typo_or_odd_shape 30,621 | 5_looks_kyrgyz_manual 117,177.
Groups are review aids, not verdicts: group 1 also holds names and typos; group 5 is mostly valid Kyrgyz forms whose root is unknown to the dictionaries.
Correction: the `rate` column in words_all.tsv is the app's suspicion percentage (not corpus frequency); split files are sorted by it, most suspicious first.
Group 5 sample (300 random words, hand-labelled, split/5_sample_300.txt): ~69% valid, ~9% questionable, ~22% wrong (mostly typos with a plain letter for н/ү/ө/ң, transpositions, truncations). Not safe to keep wholesale.

### Checkpoint 040 (2026-12-22) — third tier: family evidence (family_tier.py)
- family_tier.py: a stem is approved when >=K (10) different suffix chains learned from the analyzer attach to it in the corpus and each passes the model-analogy check; typos/garbled words rarely form families. Promoted forms are further filtered: suspicion rate 0 and no one-edit neighbour (confusable letter swap, transposition, single deletion) among kept words.
- Hand-check of 120 random promoted words: ~92% valid (remaining: rarities/names/typos like говорунун, докемден).
- 040: 26,629 keeps applied. Totals: 295,818 kept / 20,148 deleted / 222,763 undecided. Log: decisions-after-040.jsonl.
- Tested and NOT applied: looser second tier (min-root 3, 1-2 models; +1.7k-2.8k words, little gain); tighten_group5.py (drops only 5.6% of group 5; noise stays 21%) -> group 5 stays undecided.
- Second iteration after 040 yields only ~7.6k more (family, unfiltered) -> diminishing returns.

### App/bridge update (2026-12-22)
Store.swift: the dev bridge now polls every 1 s, holds a ProcessInfo activity (no App Nap throttling when the window is in the background), commits batches in 1,500-word chunks (screen updates while a batch lands), and keeps live kept/deleted totals. Alphabetical Packs header shows "Queue pending N · all words kept N · deleted N".

### Checkpoint 043 + simple UI (2026-12-22)
- 043: manual pack 1 (500 most suspicious undecided): 340 keep (standard loan terms like валидация/визуализация/цифровизация, valid боё-/актёр- derivations), 160 delete (misspelt -ция words, Russian words/names with ё, place names). Totals 302,762 kept / 36,506 deleted / 199,461 to review.
- 041: second family pass, 6,604 keeps. 042: 16,198 Russian-style surnames/patronymics (-ов/-ев/-ович/-овна + case) deleted under the "only very famous names" policy (excluding -овка/-евка words).
- App root is now SimpleReview (WordLabelerApp.swift): three numbers (To review / Deleted / Kept) + list of pending words (alphabetical, 300 at a time) with keep/delete buttons and swipe actions. The old screens (ContentView, AlphabeticalReview, GeminiReview) are still in the project but no longer shown.

### Checkpoint 044 + export buttons (2026-12-22)
- 044: manual pack 2 (next 900 most suspicious): 166 keep (professional loans: волонтёр/каскадёр/режиссёр/кадастр/инстинкт/магистр/медпункт/..., валид derivations), 734 delete (ё-corrupted tokens, vowel-stripped abbreviations, Russian words, foreign names/places, typos). Totals 302,928 kept / 37,240 deleted / 198,561 to review.
- SimpleReview now has: Undo (this session's decisions), Share decisions log (the full decisions.jsonl, same as the old toolbar Share button) and Export lists -> Kept words / Deleted words (.txt, one word per line).

### Checkpoints 045-046: suspicious list finished (2026-12-22)
- 045 (manual pack 3, 900 words, rate 15-30): 369 keep (correctly spelt -ция/-тр/-кт loan derivations, regular verbal nouns), 531 delete.
- 046 (last 876 suspicious words): 282 keep, 594 delete. Rest were Russian inflected forms (-ого/-ому/-ым), names with -ого, vowel-stripped abbreviations.
- Rule for verbal nouns: negative -боого/-поого/-моого kept (stem >= 2 letters); positive -оого kept only when >= 9 letters and no vowel before the suffix; -ганым kept only when the analyzer reads the participle. The Apertium analyzer has no negative verbal nouns, so absence of a reading is NOT evidence against them.
- 14 clearly malformed -оого/-ганым keeps from 045 reversed (clear, then delete).
- After this, no undecided word has suspicion rate > 0. Undecided = words with rate 0 only (alphabetical queue + group 5).

### Checkpoint 047: the pack loop (2026-12-22)
- Process (one task): take the first 500 undecided words of the alphabetical queue -> run the root-affix tiers (second_tier + family_tier, whole corpus, latest decisions, typo filter) -> apply what passes -> rebuild the 500 -> repeat until none of the current 500 passes -> label that pack by hand -> repeat. Script: `pack_loop.py decisions.jsonl out_dir` (prints auto_in_pack).
- Iteration 1 on queue words айтиевдей..акебай: auto_in_pack = 0 (family tier proposes 859 corpus-wide, all are one-letter typo variants of kept words, filtered out). Pack labelled by hand: 102 keep / 398 delete (batch 047). Re-run: auto_in_pack = 0 again.
- Delete-side auto checks tested against these 500 hand labels: one-letter typo variant of a kept word flags 115 (84% truly deleted), strict confusable/transposition only flags 36 (94%), glued kept words flags 99 (74%). None precise enough to apply.
- Totals: 303,667 kept / 38,777 deleted / ~196,285 undecided (queue 141,452).

### Checkpoints 048-056: pack loop, packs 2-10 (2026-12-22)
- Queue words айтиевдей .. аралчан (alphabetical, 9 packs of 500). Every iteration: pack_loop.py -> auto_in_pack = 0 -> pack labelled by hand (loop_apply.py + loop_run.sh) -> next pack. Keeps per pack: 113, 133, 78, 97, 84, 134, 168, 184, 144 (047: 102).
- What got kept by hand: professional/technical loans with all their forms (аккаунт, аккредитация, акцент, акциз, аннотация, алкалоид, анестезия, антибиотик-type anti- terms, апелляция, апостол, аптечка...), valid Kyrgyz derivations (акмалоо, алачык, албарсты, алектенүү, аңсезим, аңкылдоо, араалоо ...). Deleted: typos (ы/и, ң/н, ө/о), merged tokens, Russian inflections, foreign names/places, vowel-stripped abbreviations.
- Totals after 056: 304,802 kept / 42,142 deleted / queue 136,952 undecided.

### Root-approval acceleration: tested, NOT applied (2026-12-22)
Scored against the 5,000 hand labels of packs 047-056 (1,237 keeps, base rate 25%), with decisions rolled back to before those packs:
- third_tier.py (second_tier with models keyed by harmony class + final consonant instead of last two letters): accepts 1,476 corpus-wide, 14 in the labelled packs (11 correct). Recall ~1%: the roots I approve (аккаунт, акциз, ...) are not analyzable lemmas.
- kept_family.py (chains learned from the reviewed kept set: undecided U = kept root R + chain c, c supported by >=30 roots and >=97% kept among existing R+c): precision 35-56% for 7k-55k proposals depending on min chain/root length. Wrong cases are forms used as roots (акакта+н), short chains (н, ы, да) and plausible-but-nonstandard forms I deleted by policy.
- Conclusion: no auto-keep with precision close to the 92% of earlier tiers. The manual pack loop continues as is.

### Checkpoints 057-064 and app filters (2026-12-22)
- Loop packs 11-18 (аральскка .. бактериофагдын): auto_in_pack = 0 every time; hand-labelled keeps per pack: 101, 150, 103, 150, 126, 66, 75, ~110.
- Undecided 190k = 135k with no dictionary hit (loop queue) + 54.8k with `apertium` evidence only (names like алмазбек/айгерим, ambiguous forms like акшнын). The analyzer reads none of the 54.8k, so they are NOT covered by the auto checks and NOT yet visited by the loop; the app list shows both groups mixed alphabetically (that is why it starts at "аак").
- SimpleReview now has a filter: All / No dictionary hit / Apertium only, plus a "Starts with…" box.
- TODO after the queue: run the same loop on the 54.8k Apertium-only group (pack_loop.py needs a --include-evidence switch).

### Batch checks added (2026-12-22): orth_check.py and batch_classifier.py
- orth_check.py: Apertium spells derived forms with -йу-/-йа-/-йо- (бай+ы+уу -> 'байуу'), standard Kyrgyz writes ю/я/ё ('баюу'). Variant read by the analyzer as unambiguous ordinary word -> keep. Found 56 (баюусу, суюлду, уюшуна ...), 1/1 correct in hand-labelled packs; applied as batch 068. Why the derivation tool missed `бай`: kyrgyz_derivations.derive() has no noun/adj -> verb (-ы/-ю) step.
- batch_classifier.py: pure-Python logistic regression trained on the 10,500 hand labels of packs 047-067; features from the reviewed vocabulary excluding those words (kept-root family and chain rate, typo twins, trigram log-odds, Russian-only letters, harmony mixing, ending kept rate, frequency rank). Grouped 5-fold CV: DELETE side p<=0.05 -> 19% of words at 97.1% precision; p<=0.1 -> 35% at 95.0%; p<=0.2 -> 57% at 91.3%. KEEP side weak (p>=0.9 -> 2% of true keeps at 89%), so not used for keeping.
- Batch 069: classifier p<=0.05, no-dictionary-hit words only: 28,937 deleted (CV precision 97%). Batch 070: hand pack (123 keep / 377 delete). Batch 071: retrained classifier p<=0.1, no-dictionary-hit only (CV precision ~95%, so expect ~5% valid words among them; the -review.tsv lists every word with its score for reversal). "Apertium only" words are never touched by the classifier.
- Checkpoint 2026-12-22: hand packs 072-087 labelled (batch-072..087), batch 088 = third classifier round (retrained on hand packs 047-067,070,072-087; p<=0.1, no-dictionary-hit only; the -review.tsv has every word and score for reversal). Next: keep running pack loop (pack_loop.py -> label -> loop_apply.py -> loop_run.sh), retrain batch_classifier.py every ~15 packs with `--last N` (skips automatic batches 68,69,71,88 via --skip; add new automatic batch numbers). Then the 54,833 "Apertium only" words.
- Checkpoint 2026-12-22 (2): hand packs 089-111 labelled; 106b restored 139 valid words cut off from view in pack 106; batch 112 = fourth classifier round (p<=0.1, no-dictionary-hit only, CV precision ~94%). batch_classifier.py --skip now 68,69,71,88,106,112 (note: 106 is a hand pack skipped because its labels were partly wrong before 106b).
- Checkpoint 2026-12-22 (3): hand packs 113-114 done; no-dictionary-hit queue 50,033. Next: pack 115 (rebuild with pack_loop.py if the scratchpad was cleared).
- Checkpoint 2026-12-22 (4): hand packs 115-137 done. Retrained classifier (round 5) found only 47 non-Apertium words at p<=0.1, several of them valid, so nothing was applied from it. No-dictionary-hit queue 38,533. Next: pack 138.
- Checkpoint 2026-12-23: hand packs 138-215 done; the no-dictionary-hit queue is EMPTY. Batch 216 restored 9 valid words (сутралар, хакастыктар, хакастын, хакасиялык, чартердин, чемирчеги, чемирчегине, шиншилласымак, этноборборунда) deleted because the keep list mistyped or missed them. Totals replayed from decisions-latest.jsonl: 342,367 kept / 141,533 deleted. Next, not started: the "Apertium only" words (54,833 at last count; pack_loop.py needs an --include-evidence switch).
