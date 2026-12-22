import Foundation

/// What the app writes for the widget into the App Group: `widget.json`. Format in iosApp/README.md.
struct StreakSnapshot: Codable, Equatable {
    /// Monday of the week the app wrote this in, as "yyyy-MM-dd" on the phone's calendar.
    var weekStart: String
    /// Monday first: whether each day of that week has a sitting.
    var done: [Bool]
    /// The weekly streak when the app wrote this.
    var weeks: Int
    /// "LIGHT", "DARK" or "DEVICE", the same as Profile → Theme.
    var theme: String
    /// The account's language, such as "hi". Nil (left out of the file) follows the phone.
    var language: String? = nil

    static let appGroup = "group.com.dalmia.anicca"
    static let fileName = "widget.json"

    /// Nil for a new install or after sign-out (no file), or a file that does not read.
    static func read() -> StreakSnapshot? {
        guard let url = FileManager.default.containerURL(forSecurityApplicationGroupIdentifier: appGroup)?
            .appendingPathComponent(fileName),
            let data = try? Data(contentsOf: url)
        else { return nil }
        return try? JSONDecoder().decode(StreakSnapshot.self, from: data)
    }
}

/// The same marks as DayMark in the shared Kotlin code.
enum DayMark: Equatable { case done, doneToday, today, missed, future }

extension DayMark {
    /// Today until it is done, and the days to come, show their date inside the ring.
    var showsDate: Bool { self == .today || self == .future }
    var isToday: Bool { self == .today || self == .doneToday }
    var isDone: Bool { self == .done || self == .doneToday }
}

/// The weekly streak and this week's 7 days, Monday first, as the widget shows them at `now`.
struct StreakWeek: Equatable {
    var weeks: Int
    var days: [DayMark]
    var dates: [Int]
}

/// Works out the week at `now` from the last snapshot, so the days move on at midnight without the app.
/// In a later week than the snapshot, no day is done yet; the streak stays only if the snapshot's week had a sitting
/// (the streak then ends last week, as in the shared weeklyStreak rule), and is 0 after a week with none.
func streakWeek(_ snapshot: StreakSnapshot?, now: Date, calendar: Calendar = .gregorian) -> StreakWeek {
    let today = calendar.startOfDay(for: now)
    let fromMonday = (calendar.component(.weekday, from: today) + 5) % 7
    let monday = calendar.date(byAdding: .day, value: -fromMonday, to: today)!
    let dates = (0..<7).map { calendar.component(.day, from: calendar.date(byAdding: .day, value: $0, to: monday)!) }

    var done = Array(repeating: false, count: 7)
    var weeks = 0
    if let snapshot, snapshot.done.count == 7, let start = date(snapshot.weekStart, calendar) {
        let weeksLater = (calendar.dateComponents([.day], from: start, to: monday).day ?? 0) / 7
        if weeksLater == 0 {
            done = snapshot.done
            weeks = snapshot.weeks
        } else if weeksLater == 1, snapshot.done.contains(true) {
            weeks = snapshot.weeks
        }
    }
    let days = (0..<7).map { i -> DayMark in
        if i < fromMonday { return done[i] ? .done : .missed }
        if i == fromMonday { return done[i] ? .doneToday : .today }
        return .future
    }
    return StreakWeek(weeks: weeks, days: days, dates: dates)
}

private func date(_ text: String, _ calendar: Calendar) -> Date? {
    let parts = text.split(separator: "-").compactMap { Int($0) }
    guard parts.count == 3 else { return nil }
    return calendar.date(from: DateComponents(year: parts[0], month: parts[1], day: parts[2]))
}

/// The start of the next day, when the days move on.
func nextMidnight(after now: Date, calendar: Calendar = .gregorian) -> Date {
    calendar.date(byAdding: .day, value: 1, to: calendar.startOfDay(for: now))!
}

extension Calendar {
    /// Dates as the app counts them: Gregorian, in the phone's time zone, whatever calendar the phone shows.
    static var gregorian: Calendar {
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = .current
        return calendar
    }
}
