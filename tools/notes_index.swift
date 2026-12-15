// Builds app/src/main/assets/notes_index.tsv: subjectCode, file, chapterNo, title, page (1-based), topics.
// The PDFs have no outline and their text layer garbles Devanagari, so chapter start pages are found from the
// page headers ("NNअध्याय N" in the notes, "↑ विषय-सूची" in the two question banks) and the titles come from
// tools/notes_titles.tsv, typed from each PDF's contents page. Fails when the counts disagree.
// Run: swift tools/notes_index.swift <Notes dir> tools/notes_titles.tsv app/src/main/assets/notes_index.tsv
import Foundation
import PDFKit

let args = CommandLine.arguments
guard args.count == 4 else { print("usage: notes_index <notesDir> <titles.tsv> <out.tsv>"); exit(2) }
let notesDir = args[1], titlesPath = args[2], outPath = args[3]

var pdfs: [String: String] = [:]
let walker = FileManager.default.enumerator(atPath: notesDir)!
while let rel = walker.nextObject() as? String {
    if rel.hasSuffix(".pdf") { pdfs[(rel as NSString).lastPathComponent] = notesDir + "/" + rel }
}

let chapterHead = try! NSRegularExpression(pattern: "^\\s*\\d{1,2}\\s*अध्याय\\s*(\\d+)\\s*$", options: [.anchorsMatchLines])

func startPages(_ path: String) -> [Int] {
    let doc = PDFDocument(url: URL(fileURLWithPath: path))!
    var notes: [Int] = [], bank: [Int] = []
    for i in 0..<doc.pageCount {
        let text = (doc.page(at: i)?.string ?? "").precomposedStringWithCanonicalMapping
        let lines = text.split(separator: "\n")
        let head = lines.prefix(2).joined(separator: "\n")
        if let m = chapterHead.firstMatch(in: head, range: NSRange(head.startIndex..., in: head)) {
            let n = Int((head as NSString).substring(with: m.range(at: 1)))!
            if n == notes.count + 1 { notes.append(i + 1) }
        }
        if lines.count > 1 && lines[1].hasPrefix("↑") { bank.append(i + 1) }
    }
    return notes.isEmpty ? bank : notes
}

var rows: [[String]] = []
var byFile: [String: [[String]]] = [:]
var order: [String] = []
for line in try! String(contentsOfFile: titlesPath, encoding: .utf8).split(separator: "\n") {
    if line.hasPrefix("#") || line.isEmpty { continue }
    var f = line.split(separator: "\t", omittingEmptySubsequences: false).map(String.init)
    while f.count < 5 { f.append("") }
    if byFile[f[1]] == nil { order.append(f[1]) }
    byFile[f[1], default: []].append(f)
}

var failed = false
var out = ""
for file in order {
    guard let path = pdfs[file] else { print("missing PDF:", file); failed = true; continue }
    let pages = startPages(path)
    let titles = byFile[file]!
    if pages.count != titles.count {
        print("\(file): \(pages.count) chapter pages found, \(titles.count) titles"); failed = true; continue
    }
    for (k, t) in titles.enumerated() {
        guard Int(t[2]) == k + 1 else { print("\(file): chapter \(t[2]) out of order"); failed = true; continue }
        if k > 0 && pages[k] <= pages[k - 1] { print("\(file): pages do not increase at \(k + 1)"); failed = true }
        out += [t[0], file, t[2], t[3], String(pages[k]), t[4]].joined(separator: "\t") + "\n"
    }
    print(file, titles.count, "chapters, pages", pages.first!, "…", pages.last!)
}
if failed { exit(1) }
try! out.precomposedStringWithCanonicalMapping.write(toFile: outPath, atomically: true, encoding: .utf8)
print("wrote", outPath)
