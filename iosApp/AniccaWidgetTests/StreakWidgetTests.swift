import SwiftUI
import XCTest

final class StreakWidgetTests: XCTestCase {
    private var calendar: Calendar {
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = TimeZone(identifier: "Asia/Kolkata")!
        return calendar
    }

    /// Tuesday 22 December 2026, plus `days`, at 9 in the morning.
    private func tuesday(plus days: Int = 0) -> Date {
        calendar.date(from: DateComponents(year: 2026, month: 12, day: 22 + days, hour: 9))!
    }

    private func snapshot(weeks: Int, done: [Bool], theme: String = "DEVICE") -> StreakSnapshot {
        StreakSnapshot(weekStart: "2026-12-21", done: done + Array(repeating: false, count: 7 - done.count), weeks: weeks, theme: theme)
    }

    func testDaysOfTheSnapshotWeekShowAsWritten() {
        let week = streakWeek(snapshot(weeks: 6, done: [true, true]), now: tuesday(), calendar: calendar)
        XCTAssertEqual(week, StreakWeek(weeks: 6, days: [.done, .doneToday] + Array(repeating: .future, count: 5), dates: Array(21...27)))
    }

    func testTodayMovesOnAtMidnightWithoutTheApp() {
        let week = streakWeek(snapshot(weeks: 6, done: [true]), now: tuesday(plus: 1), calendar: calendar)
        XCTAssertEqual(week.days, [.done, .missed, .today, .future, .future, .future, .future])
        XCTAssertEqual(week.weeks, 6)
    }

    func testNextWeekKeepsTheStreakWhenTheLastWeekHadASitting() {
        let week = streakWeek(snapshot(weeks: 6, done: [true]), now: tuesday(plus: 7), calendar: calendar)
        XCTAssertEqual(week.weeks, 6)
        XCTAssertEqual(week.days, [.missed, .today] + Array(repeating: .future, count: 5))
        XCTAssertEqual(week.dates, [28, 29, 30, 31, 1, 2, 3])
    }

    func testNextWeekEndsTheStreakWhenTheLastWeekHadNone() {
        XCTAssertEqual(streakWeek(snapshot(weeks: 6, done: []), now: tuesday(plus: 7), calendar: calendar).weeks, 0)
    }

    func testTwoWeeksLaterEndsTheStreak() {
        XCTAssertEqual(streakWeek(snapshot(weeks: 6, done: [true]), now: tuesday(plus: 14), calendar: calendar).weeks, 0)
    }

    func testNoSnapshotShowsNoStreak() {
        let week = streakWeek(nil, now: tuesday(), calendar: calendar)
        XCTAssertEqual(week.weeks, 0)
        XCTAssertEqual(week.days, [.missed, .today] + Array(repeating: .future, count: 5))
    }

    func testSnapshotFileReadsBackTheDocumentedFormat() throws {
        let json = #"{"weekStart":"2026-12-21","done":[true,true,false,false,false,false,false],"weeks":6,"theme":"DARK"}"#
        XCTAssertEqual(try JSONDecoder().decode(StreakSnapshot.self, from: Data(json.utf8)), snapshot(weeks: 6, done: [true, true], theme: "DARK"))
    }

    func testThemeFollowsProfileThenThePhone() {
        XCTAssertEqual(palette(theme: "LIGHT", phoneDark: true).surface, Palette.light.surface)
        XCTAssertEqual(palette(theme: "DARK", phoneDark: false).surface, Palette.night.surface)
        XCTAssertEqual(palette(theme: "DEVICE", phoneDark: true).surface, Palette.night.surface)
        XCTAssertEqual(palette(theme: nil, phoneDark: false).surface, Palette.light.surface)
    }

    func testWeeksWordAndScreenReaderText() {
        let words = Words(language: "en")
        XCTAssertEqual(words.weeks(1), "Week")
        XCTAssertEqual(words.weeks(6), "Weeks")
        XCTAssertEqual(words.string("home_streak", 6), "6 week streak")
        XCTAssertEqual(words.string("widget_day_done", words.dayName(0)), "Monday, done")
        XCTAssertEqual(words.string("widget_day_not_done", words.dayName(6)), "Sunday, not done")
    }

    func testWordsFollowTheAccountsLanguageNotThePhones() {
        let hindi = Words(language: "hi")
        XCTAssertEqual(hindi.string("home_day_letters_0"), "सो")
        XCTAssertEqual(hindi.dayName(0), "सोमवार")
        XCTAssertEqual(Words(language: "zh").string("home_day_letters_0"), "一")
    }

    func testSnapshotFileReadsTheLanguage() throws {
        let json = #"{"weekStart":"2026-12-21","done":[true,true,false,false,false,false,false],"weeks":6,"theme":"DARK","language":"hi"}"#
        XCTAssertEqual(try JSONDecoder().decode(StreakSnapshot.self, from: Data(json.utf8)).language, "hi")
    }

    /// Writes the four mockup states, light and dark, as PNGs when SHOTS_DIR is set
    /// (run with TEST_RUNNER_SHOTS_DIR=/some/folder xcodebuild test ...).
    @MainActor
    func testRenderMockupStates() throws {
        guard #available(iOS 16.0, *), let dir = ProcessInfo.processInfo.environment["SHOTS_DIR"] else {
            throw XCTSkip("SHOTS_DIR not set")
        }
        let states: [(String, StreakSnapshot?)] = [
            ("WNormal", snapshot(weeks: 6, done: [true, true])),
            ("WTodayLeft", snapshot(weeks: 6, done: [true])),
            ("WNoStreak", nil),
            ("WBig", snapshot(weeks: 104, done: [true, true])),
        ]
        for (name, snap) in states {
            for (mode, colors) in [("Light", Palette.light), ("Dark", Palette.night)] {
                let card = StreakWidgetView(week: streakWeek(snap, now: tuesday(), calendar: calendar), palette: colors, words: Words(language: "en"))
                    .padding(16)
                    .frame(width: 338, height: 158)
                    .background(colors.surface)
                    .clipShape(RoundedRectangle(cornerRadius: 22, style: .continuous))
                    .padding(26)
                    .background(colors.background)
                let renderer = ImageRenderer(content: card)
                renderer.scale = 2
                let png = try XCTUnwrap(renderer.uiImage?.pngData())
                try png.write(to: URL(fileURLWithPath: dir).appendingPathComponent("01-\(name)\(mode).png"))
            }
        }
    }
}
