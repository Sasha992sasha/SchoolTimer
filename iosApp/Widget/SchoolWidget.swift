import SwiftUI
import WidgetKit

struct Phase: Decodable, TimelineEntry {
    let start: Int64
    let end: Int64?
    let subject: String
    var date: Date { Date(timeIntervalSince1970: TimeInterval(start)) }
}

struct Provider: TimelineProvider {
    func placeholder(in context: Context) -> Phase {
        Phase(start: Int64(Date().timeIntervalSince1970), end: nil, subject: "SchoolTimer")
    }

    private func entries() -> [Phase] {
        let now = Date()
        guard let container = FileManager.default.containerURL(
            forSecurityApplicationGroupIdentifier: "group.com.schooltimer.app"
        ) else { return [] }
        do {
            let data = try Data(contentsOf: container.appendingPathComponent("timeline.json"))
            let phases = try JSONDecoder().decode([Phase].self, from: data)
            guard let index = phases.lastIndex(where: { $0.date <= now }),
                  Calendar.current.isDateInToday(phases[index].date) else { return [] }
            return Array(phases[index...].prefix(48))
        } catch {
            NSLog("SchoolTimer widget snapshot unavailable.")
            return []
        }
    }

    func getSnapshot(in context: Context, completion: @escaping (Phase) -> Void) {
        completion(entries().first ?? placeholder(in: context))
    }

    func getTimeline(in context: Context, completion: @escaping (Timeline<Phase>) -> Void) {
        let phases = entries()
        if phases.isEmpty {
            let entry = Phase(start: Int64(Date().timeIntervalSince1970), end: nil, subject: "Open SchoolTimer")
            completion(Timeline(entries: [entry], policy: .never))
        } else {
            completion(Timeline(entries: phases, policy: .atEnd))
        }
    }
}

struct Countdown: View {
    let phase: Phase
    var body: some View {
        VStack(alignment: .leading, spacing: 5) {
            Text("SchoolTimer").font(.caption.bold())
            Text(phase.subject).font(.headline).lineLimit(1)
            if let end = phase.end {
                let deadline = Date(timeIntervalSince1970: TimeInterval(end))
                if #available(iOS 16, *) {
                    Text(timerInterval: phase.date...deadline, countsDown: true).font(.title.bold())
                } else {
                    Text(deadline, style: .timer).font(.title.bold())
                }
            } else {
                Text("✓").font(.title.bold())
            }
        }.frame(maxWidth: .infinity, alignment: .leading)
    }
}

@main
struct SchoolWidget: Widget {
    var body: some WidgetConfiguration {
        StaticConfiguration(kind: "SchoolTimer", provider: Provider()) { entry in
            if #available(iOS 17, *) {
                Countdown(phase: entry).containerBackground(.background, for: .widget)
            } else {
                Countdown(phase: entry).padding()
            }
        }
        .configurationDisplayName("SchoolTimer")
        .description("Your main schedule and countdown.")
        .supportedFamilies([.systemSmall, .systemMedium])
    }
}
