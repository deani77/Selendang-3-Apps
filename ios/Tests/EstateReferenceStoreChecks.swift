import Foundation

func storageCheck(_ condition: Bool) { precondition(condition) }

@MainActor
func checkReferenceStorage() throws {
    let directory = FileManager.default.temporaryDirectory.appendingPathComponent(UUID().uuidString)
    let suite = "s3-storage-check-" + UUID().uuidString
    let defaults = UserDefaults(suiteName: suite)!
    defer {
        try? FileManager.default.removeItem(at: directory)
        defaults.removePersistentDomain(forName: suite)
    }
    let sample = try Data(contentsOf: URL(fileURLWithPath: "sample-data/estate-update.example.json"))
    var root = try JSONSerialization.jsonObject(with: sample) as! [String: Any]
    root["revision"] = 2
    let second = try JSONSerialization.data(withJSONObject: root)
    let store = EstateReferenceStore(directory: directory, defaults: defaults)
    precondition(store.reference == nil && store.storageError == nil)
    try store.apply(sample)
    try store.apply(second)
    let current = directory.appendingPathComponent("estate-reference-v1.json")
    let previous = directory.appendingPathComponent("estate-reference-previous.json")
    storageCheck(try Data(contentsOf: previous) == sample)
    let reloaded = EstateReferenceStore(directory: directory, defaults: defaults)
    precondition(reloaded.reference?.revision == 2)
    for rejected in [sample, second, Data("invalid".utf8)] {
        do { try reloaded.apply(rejected); fatalError("Invalid replacement accepted") } catch {}
        precondition(reloaded.reference?.revision == 2)
        storageCheck(try Data(contentsOf: current) == second)
    }
    try Data("corrupt saved file".utf8).write(to: current)
    let corrupt = EstateReferenceStore(directory: directory, defaults: defaults)
    precondition(corrupt.reference == nil && corrupt.storageError != nil)
    storageCheck(try String(contentsOf: current, encoding: .utf8) == "corrupt saved file")
    try corrupt.apply(sample)
    precondition(corrupt.reference?.revision == 1 && corrupt.storageError == nil)
    // A directory occupying the backup file path forces a write failure.
    try FileManager.default.removeItem(at: previous)
    try FileManager.default.createDirectory(at: previous, withIntermediateDirectories: false)
    do { try corrupt.apply(second); fatalError("Failed save reported success") } catch {}
    precondition(corrupt.reference?.revision == 1)
    storageCheck(try Data(contentsOf: current) == sample)
    print("iOS snapshot persistence, revision rejection, recovery and failed-save preservation checks passed")
}
try await checkReferenceStorage()
