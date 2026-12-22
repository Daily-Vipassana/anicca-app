import CoreText
import SwiftUI

/// One line, the same as the Android widget: the fire with the streak in weeks, then this week's 7 days.
/// Sizes come from design/mockups/iphone-widget/source/gen.py; text stays 12 to 15 points.
struct StreakWidgetView: View {
    let week: StreakWeek
    let palette: Palette
    let words: Words

    var body: some View {
        HStack(spacing: 4) {
            Fire(weeks: week.weeks, palette: palette, words: words)
            HStack(spacing: 0) {
                ForEach(0..<7, id: \.self) { i in
                    DayView(mark: week.days[i], date: week.dates[i], letter: words.string("home_day_letters_\(i)"), palette: palette)
                        .accessibilityElement(children: .ignore)
                        .accessibilityLabel(words.string(week.days[i].isDone ? "widget_day_done" : "widget_day_not_done", words.dayName(i)))
                }
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .overlay(Lamp(base: palette.inkSoft).frame(width: 11, height: 14).offset(x: 4, y: -6), alignment: .topTrailing)
        .foregroundColor(palette.ink)
    }
}

/// Profile → Theme: Light, Dark, or Device (follows the phone). No snapshot follows the phone.
func palette(theme: String?, phoneDark: Bool) -> Palette {
    switch theme {
    case "LIGHT": return .light
    case "DARK": return .night
    default: return phoneDark ? .night : .light
    }
}

private struct Fire: View {
    let weeks: Int
    let palette: Palette
    let words: Words

    var body: some View {
        let lit = weeks > 0
        VStack(spacing: 1) {
            FireShape()
                .fill(lit ? palette.accent : palette.switchOffLight)
                .frame(width: 36, height: 43)
                .overlay(
                    Text("\(weeks)")
                        .font(Inter.bold(weeks >= 100 ? 13 : 17).monospacedDigit())
                        .foregroundColor(Palette.light.ink) // same in both themes: always on orange or grey
                        .position(x: 18, y: 29)
                )
            Text(words.weeks(weeks))
                .font(Inter.bold(15))
                .foregroundColor(lit ? palette.accentText : palette.ink)
                .lineLimit(1)
                .minimumScaleFactor(0.8)
        }
        .frame(width: 52)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(words.string("home_streak", weeks))
    }
}

private struct DayView: View {
    let mark: DayMark
    let date: Int
    let letter: String
    let palette: Palette

    var body: some View {
        VStack(spacing: 3) {
            ZStack {
                if mark == .doneToday {
                    Circle().stroke(palette.accent, lineWidth: 1.76).frame(width: 33.4, height: 33.4)
                }
                switch mark {
                case .done, .doneToday:
                    Circle().fill(palette.accent).frame(width: 25.5, height: 25.5)
                    Tick().stroke(palette.onAccent, style: StrokeStyle(lineWidth: 2, lineCap: .round, lineJoin: .round))
                        .frame(width: 15.8, height: 15.8)
                case .missed:
                    Circle().fill(palette.hairline).frame(width: 25.5, height: 25.5)
                case .today, .future:
                    Circle().stroke(mark == .today ? palette.accent : palette.futureDay, lineWidth: 1.76)
                        .frame(width: 23.7, height: 23.7)
                    Text("\(date)").font(Inter.regular(12).monospacedDigit())
                }
            }
            .frame(width: 35.2, height: 35.2)
            Text(letter).font(mark.isToday ? Inter.bold(13) : Inter.regular(13))
        }
        .frame(maxWidth: .infinity)
    }
}

/// design/system/assets/icons/streak-fire.svg, viewBox 40 × 48.
private struct FireShape: Shape {
    func path(in rect: CGRect) -> Path {
        var p = Path()
        p.move(to: CGPoint(x: 21, y: 1))
        p.addCurve(to: CGPoint(x: 37, y: 31), control1: CGPoint(x: 28, y: 9), control2: CGPoint(x: 37, y: 16))
        p.addArc(center: CGPoint(x: 20, y: 31), radius: 17, startAngle: .degrees(0), endAngle: .degrees(180), clockwise: false)
        p.addCurve(to: CGPoint(x: 11, y: 14), control1: CGPoint(x: 3, y: 23), control2: CGPoint(x: 7, y: 18))
        p.addCurve(to: CGPoint(x: 16, y: 22), control1: CGPoint(x: 11, y: 19), control2: CGPoint(x: 13, y: 22))
        p.addCurve(to: CGPoint(x: 21, y: 1), control1: CGPoint(x: 16, y: 14), control2: CGPoint(x: 16, y: 8))
        p.closeSubpath()
        return p.applying(CGAffineTransform(scaleX: rect.width / 40, y: rect.height / 48))
    }
}

/// The tick from the mockup, viewBox 24 × 24.
private struct Tick: Shape {
    func path(in rect: CGRect) -> Path {
        var p = Path()
        p.move(to: CGPoint(x: 5, y: 12.5))
        p.addLine(to: CGPoint(x: 9.5, y: 17))
        p.addLine(to: CGPoint(x: 19, y: 7.5))
        return p.applying(CGAffineTransform(scaleX: rect.width / 24, y: rect.height / 24))
    }
}

/// design/system/assets/icons/logo-diya.svg, viewBox 52 × 64: the orange flame and the base.
private struct Lamp: View {
    let base: Color

    var body: some View {
        ZStack {
            Scaled { p in
                p.move(to: CGPoint(x: 26, y: 3))
                p.addCurve(to: CGPoint(x: 41, y: 34), control1: CGPoint(x: 34, y: 15), control2: CGPoint(x: 41, y: 23))
                p.addCurve(to: CGPoint(x: 26, y: 50), control1: CGPoint(x: 41, y: 44), control2: CGPoint(x: 34, y: 50))
                p.addCurve(to: CGPoint(x: 11, y: 34), control1: CGPoint(x: 18, y: 50), control2: CGPoint(x: 11, y: 44))
                p.addCurve(to: CGPoint(x: 26, y: 3), control1: CGPoint(x: 11, y: 23), control2: CGPoint(x: 18, y: 15))
            }.fill(Palette.light.accent)
            Scaled { p in
                p.move(to: CGPoint(x: 5, y: 51))
                p.addCurve(to: CGPoint(x: 26, y: 61), control1: CGPoint(x: 9, y: 58), control2: CGPoint(x: 17, y: 61))
                p.addCurve(to: CGPoint(x: 47, y: 51), control1: CGPoint(x: 35, y: 61), control2: CGPoint(x: 43, y: 58))
            }.fill(base)
        }
        .accessibilityHidden(true)
    }

    private struct Scaled: Shape {
        let draw: @Sendable (inout Path) -> Void
        func path(in rect: CGRect) -> Path {
            var p = Path()
            draw(&p)
            p.closeSubpath()
            return p.applying(CGAffineTransform(scaleX: rect.width / 52, y: rect.height / 64))
        }
    }
}

/// Inter, the app's font, from Inter.ttf next to this file. Registered once, on first use.
enum Inter {
    private static let registered: Void = {
        if let url = Bundle(for: BundleToken.self).url(forResource: "Inter", withExtension: "ttf") {
            CTFontManagerRegisterFontsForURL(url as CFURL, .process, nil)
        }
    }()

    static func regular(_ size: CGFloat) -> Font {
        _ = registered
        return .custom("InterVariable", fixedSize: size)
    }

    static func bold(_ size: CGFloat) -> Font {
        _ = registered
        return .custom("InterVariable-Bold", fixedSize: size)
    }
}

/// The widget's words, from Localizable.xcstrings (made from the Android strings), in the account's language
/// from widget.json, or the phone's when there is none.
struct Words {
    let bundle: Bundle
    let locale: Locale

    init(language: String? = nil) {
        let base = Bundle(for: BundleToken.self)
        if let language,
           let match = Bundle.preferredLocalizations(from: base.localizations, forPreferences: [language]).first,
           let path = base.path(forResource: match, ofType: "lproj"),
           let chosen = Bundle(path: path) {
            bundle = chosen
            locale = Locale(identifier: match)
        } else {
            bundle = base
            locale = Locale(identifier: base.preferredLocalizations.first ?? "en")
        }
    }

    func string(_ key: String, _ args: CVarArg...) -> String {
        let format = NSLocalizedString(key, bundle: bundle, comment: "")
        return args.isEmpty ? format : String(format: format, locale: locale, arguments: args)
    }

    func weeks(_ count: Int) -> String { string("home_streak_weeks", count) }

    /// "Monday" for 0, in the language of the words.
    func dayName(_ index: Int) -> String {
        var calendar = Calendar(identifier: .gregorian)
        calendar.locale = locale
        return calendar.standaloneWeekdaySymbols[(index + 1) % 7]
    }
}

private final class BundleToken {}
