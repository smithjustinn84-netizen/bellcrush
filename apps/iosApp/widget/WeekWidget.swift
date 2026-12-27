import SwiftUI
import WidgetKit

// The Home Screen widget, Android's `WeekWidget` on iOS: the app's bell standing on this week's days trained, both
// kinds, on its own yellow, with how far the goal set on Plan is, the streak, and Workout and Strength, which
// open the app as its quick actions do (`bellcrush://shortcut/<id>`, handled by `SceneDelegate`, so a workout
// already running is kept). Swift alone: the extension can't link the app's Kotlin, so the app writes each
// standing to the App Group as a `WeekSnapshot` (`WidgetFeed.kt`) and asks WidgetKit to redraw.

/// `WeekSnapshot` in apps/app/src/data/WeekSnapshot.kt, as `WidgetFeed.kt` stores it: the names are the JSON's.
struct WeekSnapshot: Decodable, Equatable {
    let count: Int
    let goal: Int?
    let streak: Int
    /// The Monday of the week it stands for, an epoch day in the phone's time zone.
    let weekStart: Int

    static let appGroup = "group.dev.justinsmith.bellcrush"
    static let key = "week"

    /// What the app last wrote, or nil before it has run.
    static func stored() -> WeekSnapshot? {
        guard let json = UserDefaults(suiteName: appGroup)?.string(forKey: key) else { return nil }
        return try? JSONDecoder().decode(WeekSnapshot.self, from: Data(json.utf8))
    }

    var goalMet: Bool { goal.map { count >= $0 } ?? false }

    /// As the week stands on `date` with nothing done since: a later week holds nothing, and the streak survives
    /// one turn only if this week met its goal (`weeksMeetingGoal` counts back from last week until this one does).
    func asOf(_ date: Date, calendar: Calendar = .current) -> WeekSnapshot {
        let week = Days.weekStart(of: Days.epochDay(of: date, calendar: calendar))
        switch week - weekStart {
        case ...0: return self
        case 7: return WeekSnapshot(count: 0, goal: goal, streak: goalMet ? streak : 0, weekStart: week)
        default: return WeekSnapshot(count: 0, goal: goal, streak: 0, weekStart: week)
        }
    }

    /// Before the app has run: an empty week with no goal.
    static let empty = WeekSnapshot(count: 0, goal: nil, streak: 0, weekStart: 0)
    /// The gallery's preview: a week part way to its goal, on a streak, so each part shows (Android's PREVIEW_WEEK).
    static let preview = WeekSnapshot(count: 3, goal: 5, streak: 2, weekStart: 0) // shown as is, never `asOf`
}

/// Epoch days as core-time counts them (`CalendarDays.kt`): day 0 is Thursday 1 January 1970, weeks start Monday.
enum Days {
    static func epoch(_ calendar: Calendar) -> Date {
        calendar.date(from: DateComponents(year: 1970, month: 1, day: 1))!
    }

    static func epochDay(of date: Date, calendar: Calendar) -> Int {
        calendar.dateComponents([.day], from: epoch(calendar), to: calendar.startOfDay(for: date)).day ?? 0
    }

    static func weekStart(of epochDay: Int) -> Int {
        let weekday = ((epochDay + 3) % 7 + 7) % 7 // 0 is Monday
        return epochDay - weekday
    }

    /// Local midnight starting the week after the one holding `date`.
    static func nextWeek(after date: Date, calendar: Calendar) -> Date {
        let start = weekStart(of: epochDay(of: date, calendar: calendar))
        return calendar.date(byAdding: .day, value: start + 7, to: epoch(calendar))!
    }
}

struct WeekEntry: TimelineEntry {
    let date: Date
    let week: WeekSnapshot
}

struct WeekProvider: TimelineProvider {
    func placeholder(in context: Context) -> WeekEntry { WeekEntry(date: .now, week: .preview) }

    func getSnapshot(in context: Context, completion: @escaping (WeekEntry) -> Void) {
        let week = context.isPreview ? .preview : (WeekSnapshot.stored() ?? .empty).asOf(.now)
        completion(WeekEntry(date: .now, week: week))
    }

    // Now, and the week's turn at Monday's midnight (Android's `WidgetDayAlarm`): the app needn't run for the blocks
    // to empty. A new timeline is asked for after the turn, and whenever the app writes a standing.
    func getTimeline(in context: Context, completion: @escaping (Timeline<WeekEntry>) -> Void) {
        let now = Date.now
        let stored = WeekSnapshot.stored() ?? .empty
        let turn = Days.nextWeek(after: now, calendar: .current)
        let entries = [WeekEntry(date: now, week: stored.asOf(now)), WeekEntry(date: turn, week: stored.asOf(turn))]
        completion(Timeline(entries: entries, policy: .atEnd))
    }
}

/// The app's colours, on every appearance: a widget is the bell's wall in its own paint, and a Live Activity the
/// workout's page with the lights down (core's `BellPaint` and `PhaseColors`, Android's res/values/colors.xml).
enum Palette {
    static let wall = Color(red: 0xF5 / 255, green: 0xB2 / 255, blue: 0x1A / 255)
    static let ink = Color(red: 0x15 / 255, green: 0x16 / 255, blue: 0x17 / 255) // on `wall` and `done`
    static let card = Color(red: 0x10 / 255, green: 0x11 / 255, blue: 0x12 / 255) // ground
    static let done = Color(red: 0xF3 / 255, green: 0xF3 / 255, blue: 0xEE / 255)
    static let upcoming = Color(red: 0x37 / 255, green: 0x3B / 255, blue: 0x3F / 255)
    static let onGround = Color(red: 0xF3 / 255, green: 0xF3 / 255, blue: 0xEE / 255)
    static let onGroundDim = Color(red: 0xA7 / 255, green: 0xAC / 255, blue: 0xAF / 255)
}

/// The app's `Shortcut` ids, as the quick actions in Info.plist carry them.
enum Start {
    case workout, lift

    var url: URL {
        switch self {
        case .workout: URL(string: "bellcrush://shortcut/start-workout")!
        case .lift: URL(string: "bellcrush://shortcut/lift-session")!
        }
    }

    var label: LocalizedStringKey {
        switch self {
        case .workout: "Workout"
        case .lift: "Strength"
        }
    }

    var description: Text {
        switch self {
        case .workout: Text("Start a workout")
        case .lift: Text("Start a strength session")
        }
    }
}

struct WeekWidgetView: View {
    let week: WeekSnapshot
    @Environment(\.widgetFamily) private var family

    var body: some View {
        switch family {
        case .systemMedium:
            MediumWeek(week: week).containerBackground(Palette.wall, for: .widget)
        case .accessoryCircular:
            LockRing(week: week).containerBackground(.clear, for: .widget)
        case .accessoryRectangular:
            LockCard(week: week).containerBackground(.clear, for: .widget)
        case .accessoryInline:
            LockLine(week: week).containerBackground(.clear, for: .widget)
        default:
            SmallWeek(week: week).containerBackground(Palette.wall, for: .widget)
        }
    }
}

/// The week over the two starts, with how far it has to go beside it, before its shadow.
struct SmallWeek: View {
    let week: WeekSnapshot

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            GeometryReader { room in
                WeekPicture(week: week)
                Words(week: week, streak: false, size: 15)
                    .padding(.top, 14)
                    .padding(.trailing, 10)
                    .frame(width: max(0, room.size.width - room.size.height * 1.08), alignment: .leading)
                    .frame(maxWidth: .infinity, alignment: .trailing)
            }
            HStack(spacing: 8) {
                StartButton(start: .workout)
                StartButton(start: .lift)
            }
            .padding([.horizontal, .bottom], 12)
        }
    }
}

/// The week from the widget's top to its foot, its shadow run out behind the words and the starts.
struct MediumWeek: View {
    let week: WeekSnapshot

    var body: some View {
        ZStack(alignment: .trailing) {
            WeekPicture(week: week)
            VStack(alignment: .leading, spacing: 8) {
                Words(week: week)
                Spacer(minLength: 0)
                StartButton(start: .workout)
                StartButton(start: .lift)
            }
            .frame(width: 112)
            .padding(16)
        }
    }
}

/// The words every size says, so the Lock Screen's read as the Home Screen's do.
extension WeekSnapshot {
    /// "3/4", or the count alone with no goal.
    var figure: String { goal.map { "\(count)/\($0)" } ?? "\(count)" }

    /// The gauge's share of the goal: full at a goal of 0, and empty with no goal.
    var share: Double { goal.map { $0 > 0 ? min(Double(count) / Double($0), 1) : 1 } ?? 0 }

    var caption: Text {
        guard let goal else { return Text("This week") }
        return goalMet ? Text("Goal met this week") : Text("\(goal - count) to go")
    }

    var streakWords: Text? { streak > 0 ? Text("\(streak)-week streak") : nil }

    var spoken: Text {
        goal.map { Text("\(count) of \($0) days trained this week") }
            ?? Text("^[\(count) day](inflect: true) trained this week")
    }
}

/// A picture out of the extension's bundle, one of those `tools/render_icon_3d.py` has the app draw of its bell: the
/// extension links no Kotlin, so it can't.
struct Drawn: View {
    let name: String

    var body: some View {
        if let picture = UIImage(named: "\(name).webp") {
            Image(uiImage: picture).resizable().widgetAccentedRenderingMode(.fullColor)
        }
    }
}

/// The bell standing on the days trained, as tall as it is given room for, read as "3 of 5 days trained". The picture
/// is twice as wide as it is tall for the shadow it throws on the wall, which runs on as far as the widget does.
struct WeekPicture: View {
    let week: WeekSnapshot

    var body: some View {
        GeometryReader { room in
            Drawn(name: "week_\(min(max(week.count, 0), 7))")
                .frame(width: room.size.height * 2, height: room.size.height)
        }
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(week.spoken)
    }
}

/// Where the week stands in words, and the streak when there is one.
struct Words: View {
    let week: WeekSnapshot
    var streak = true
    var size: CGFloat = 17

    var body: some View {
        VStack(alignment: .leading, spacing: 2) {
            week.caption.font(.system(size: size, weight: .heavy).width(.expanded))
            if streak, let words = week.streakWords {
                words.font(.system(size: 14, weight: .medium)).lineLimit(1)
            }
        }
        .foregroundStyle(Palette.ink)
        .lineLimit(4)
        .minimumScaleFactor(0.7)
    }
}

// The Lock Screen's sizes. The system draws them in the wallpaper's tint, so they take its foreground rather than the
// palette, with the gauge as the tinted part. The whole widget is one tap there, and it opens the app as it was: no
// Workout or Lift, since a glance at the Lock Screen shouldn't start anything.

/// The figure in a gauge of the goal, or the count on the system's disc with none.
struct LockRing: View {
    let week: WeekSnapshot

    var body: some View {
        Group {
            if week.goal != nil {
                Gauge(value: week.share) {
                    Text("This week")
                } currentValueLabel: {
                    Text(verbatim: week.figure).minimumScaleFactor(0.6)
                }
                .gaugeStyle(.accessoryCircularCapacity)
                .widgetAccentable()
            } else {
                ZStack {
                    AccessoryWidgetBackground().clipShape(Circle()) // a square anywhere but the circular size
                    VStack(spacing: 0) {
                        Text(verbatim: week.figure).font(.system(size: 20, weight: .bold))
                        Text("this week").font(.system(size: 9)).lineLimit(1).minimumScaleFactor(0.8)
                    }
                    .widgetAccentable()
                }
            }
        }
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(week.spoken)
    }
}

/// The gauge beside the words: "This week", how far to go (the count, with no goal) and the streak.
struct LockCard: View {
    let week: WeekSnapshot

    var body: some View {
        HStack(spacing: 6) {
            LockRing(week: week).frame(width: 50, height: 50) // smaller than the circular size, so the words fit
            VStack(alignment: .leading, spacing: 0) {
                Text("This week").font(.headline).widgetAccentable()
                (week.goal == nil ? Text("^[\(week.count) day](inflect: true) trained") : week.caption)
                    .font(.subheadline)
                if let streak = week.streakWords { streak.font(.subheadline).foregroundStyle(.secondary) }
            }
            .lineLimit(1)
            .minimumScaleFactor(0.8)
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .accessibilityElement(children: .combine)
    }
}

/// One line over the clock: the figure and the streak, or the figure alone where the streak won't fit.
struct LockLine: View {
    let week: WeekSnapshot

    var body: some View {
        ViewThatFits {
            if let streak = week.streakWords {
                Text("\(week.figure) this week · \(streak)")
            }
            Text("\(week.figure) this week")
        }
        .accessibilityLabel(week.spoken)
    }
}

/// A workout as solid as the number, a strength session beside it in its shade; each opens the app on its quick action.
struct StartButton: View {
    let start: Start

    var body: some View {
        Link(destination: start.url) {
            Text(start.label)
                .font(.system(size: 14, weight: .bold))
                .lineLimit(1)
                .minimumScaleFactor(0.75)
                .padding(.horizontal, 4)
                .foregroundStyle(start == .workout ? Palette.done : Palette.ink)
                .frame(maxWidth: .infinity, minHeight: 36)
                .background(
                    start == .workout ? Palette.ink : Palette.ink.opacity(0.14),
                    in: RoundedRectangle(cornerRadius: 10)
                )
        }
        .accessibilityLabel(start.description)
    }
}

/// The extension's widgets: the week, and the Live Activity of the workout or a Lift run (`WorkoutLiveActivity.swift`).
@main
struct BellcrushWidgets: WidgetBundle {
    var body: some Widget {
        WeekWidget()
        WorkoutLiveActivity()
    }
}

struct WeekWidget: Widget {
    var body: some WidgetConfiguration {
        StaticConfiguration(kind: "WeekWidget", provider: WeekProvider()) { entry in
            WeekWidgetView(week: entry.week)
        }
        .configurationDisplayName("This week")
        .description("This week's days trained against your goal")
        .supportedFamilies([.systemSmall, .systemMedium, .accessoryCircular, .accessoryRectangular, .accessoryInline])
        .contentMarginsDisabled()
    }
}
