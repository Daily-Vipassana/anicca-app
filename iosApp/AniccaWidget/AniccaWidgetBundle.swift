import SwiftUI
import WidgetKit

@main
struct AniccaWidgetBundle: WidgetBundle {
    var body: some Widget { StreakWidget() }
}

struct StreakEntry: TimelineEntry {
    let date: Date
    let snapshot: StreakSnapshot?
}

/// Reads widget.json once, then shows now and the next midnight, and asks again after that midnight.
/// The app asks for a new timeline whenever it writes widget.json.
struct StreakProvider: TimelineProvider {
    func placeholder(in context: Context) -> StreakEntry { StreakEntry(date: Date(), snapshot: nil) }

    func getSnapshot(in context: Context, completion: @escaping (StreakEntry) -> Void) {
        completion(StreakEntry(date: Date(), snapshot: StreakSnapshot.read()))
    }

    func getTimeline(in context: Context, completion: @escaping (Timeline<StreakEntry>) -> Void) {
        let now = Date()
        let snapshot = StreakSnapshot.read()
        let entries = [now, nextMidnight(after: now)].map { StreakEntry(date: $0, snapshot: snapshot) }
        completion(Timeline(entries: entries, policy: .atEnd))
    }
}

struct StreakWidget: Widget {
    var body: some WidgetConfiguration {
        StaticConfiguration(kind: "StreakWidget", provider: StreakProvider()) { entry in
            StreakEntryView(entry: entry)
        }
        .configurationDisplayName(Words().string("home_app_name"))
        .description(Words().string("widget_description"))
        .supportedFamilies([.systemMedium])
    }
}

struct StreakEntryView: View {
    let entry: StreakEntry
    @Environment(\.colorScheme) private var colorScheme

    var body: some View {
        let palette = palette(theme: entry.snapshot?.theme, phoneDark: colorScheme == .dark)
        let content = StreakWidgetView(week: streakWeek(entry.snapshot, now: entry.date), palette: palette, words: Words(language: entry.snapshot?.language))
        if #available(iOS 17.0, *) {
            content.containerBackground(palette.surface, for: .widget)
        } else {
            content.padding(16).background(palette.surface)
        }
    }
}
