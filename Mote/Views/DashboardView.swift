import Charts
import SwiftUI

struct DashboardView: View {
    @EnvironmentObject private var session: SiteSessionStore
    @ObservedObject var model: DashboardViewModel
    @Binding var selectedTab: AppTab

    @State private var showRebindPopover = false
    @State private var showRebind = false
    @State private var rebindHaptic = 0

    private let columns = [
        GridItem(.flexible(), spacing: 12),
        GridItem(.flexible(), spacing: 12)
    ]

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 16) {
                    header

                    if let notice = session.notice {
                        noticeBanner(notice)
                    }

                    heroCard

                    if let errorMessage = model.errorMessage, model.stats == nil {
                        AdminErrorCard(message: errorMessage) {
                            Task { await reload() }
                        }
                    }

                    metricsSection
                    quickActionsCard
                    insightsSection
                    recentActivityCard
                }
                .frame(maxWidth: 620, alignment: .leading)
                .padding(.horizontal, 20)
                .padding(.top, 12)
                .padding(.bottom, 92)
                .frame(maxWidth: .infinity)
            }
            .background(Theme.groupedBackground)
            .scrollBounceBehavior(.basedOnSize)
            .refreshable {
                await reload()
            }
            .task {
                await model.loadIfNeeded(using: session.apiClient)
            }            .toolbar(.hidden, for: .navigationBar)
            .fullScreenCover(isPresented: $showRebind) {
                BindView(isRebind: true) {
                    showRebind = false
                }
            }
            .onChange(of: session.site) { _, _ in
                if showRebind {
                    showRebind = false
                }
            }
        }
    }

    private var rebindPopover: some View {
        VStack(alignment: .leading, spacing: 18) {
            VStack(alignment: .leading, spacing: 6) {
                HStack(spacing: 7) {
                    Image(systemName: "qrcode.viewfinder")
                        .font(.system(size: 15, weight: .semibold))
                        .foregroundStyle(AppTheme.accent.opacity(0.85))
                    Text("dashboard.rebindConfirmTitle")
                        .font(.system(size: 17, weight: .semibold))
                        .foregroundStyle(AppTheme.textPrimary)
                }
                Text("dashboard.rebindConfirmMessage")
                    .font(.system(size: 14))
                    .foregroundStyle(AppTheme.textSecondary)
                    .lineSpacing(3)
                    .fixedSize(horizontal: false, vertical: true)
            }

            HStack(spacing: 10) {
                Button {
                    rebindHaptic += 1
                    showRebindPopover = false
                } label: {
                    Text("common.cancel")
                        .font(.system(size: 15, weight: .medium))
                        .foregroundStyle(AppTheme.textSecondary)
                        .frame(width: 94, height: 44)
                        .background(Color.primary.opacity(0.07), in: Capsule())
                        .contentShape(Capsule())
                }
                .buttonStyle(RebindPopoverButtonStyle())

                Button {
                    rebindHaptic += 1
                    showRebindPopover = false
                    showRebind = true
                } label: {
                    HStack(spacing: 6) {
                        Image(systemName: "qrcode.viewfinder")
                            .font(.system(size: 14, weight: .semibold))
                            .accessibilityHidden(true)
                        Text("dashboard.rebindConfirm")
                            .font(.system(size: 15, weight: .semibold))
                    }
                    .foregroundStyle(rebindPrimaryLabel)
                    .frame(maxWidth: .infinity)
                    .frame(height: 44)
                    .background(AppTheme.accent, in: Capsule())
                    .contentShape(Capsule())
                }
                .buttonStyle(RebindPopoverButtonStyle())
                .accessibilityLabel(Text("dashboard.rebindConfirm"))
            }
        }
        .padding(20)
        .frame(width: 276)
        .sensoryFeedback(.impact(weight: .light), trigger: rebindHaptic)
    }

    private var rebindPrimaryLabel: Color {
        Color(uiColor: UIColor { traits in
            traits.userInterfaceStyle == .dark
                ? UIColor(red: 0x18 / 255, green: 0x16 / 255, blue: 0x14 / 255, alpha: 1)
                : .white
        })
    }

    private var header: some View {
        HStack(spacing: 12) {
            siteMark

            VStack(alignment: .leading, spacing: 1) {
                Text(session.siteTitle)
                    .font(.system(.title3, design: .serif, weight: .bold))
                    .lineLimit(1)
                Text(session.domain)
                    .font(.caption)
                    .foregroundStyle(AppTheme.textSecondary)
                    .lineLimit(1)
            }

            Spacer(minLength: 16)

            Button {
                showRebindPopover = true
            } label: {
                Image(systemName: "qrcode.viewfinder")
            }
            .buttonStyle(MoteIconButtonStyle())
            .accessibilityLabel("dashboard.rebind")
            .help("dashboard.rebind")
            .popover(
                isPresented: $showRebindPopover,
                attachmentAnchor: .rect(.bounds),
                arrowEdge: .top
            ) {
                rebindPopover
                    .presentationCompactAdaptation(.popover)
            }

            Button {
                Task { await reload() }
            } label: {
                if session.isRefreshing || model.isLoading {
                    ProgressView()
                        .controlSize(.small)
                        .tint(Theme.accent)
                } else {
                    Image(systemName: "arrow.clockwise")
                }
            }
            .buttonStyle(MoteIconButtonStyle())
            .disabled(session.isRefreshing || model.isLoading)
            .accessibilityLabel("common.refresh")
            .help("common.refresh")
        }
    }

    private var siteMark: some View {
        Group {
            if session.logoPath != nil {
                AuthorizedAsyncImage(path: session.logoPath) {
                    LogoMark(size: 38)
                }
            } else {
                LogoMark(size: 38)
            }
        }
        .frame(width: 38, height: 38)
        .clipShape(RoundedRectangle(cornerRadius: 11, style: .continuous))
        .overlay {
            RoundedRectangle(cornerRadius: 11, style: .continuous)
                .strokeBorder(Theme.separator.opacity(0.35), lineWidth: 0.5)
        }
    }

    private var heroCard: some View {
        VStack(alignment: .leading, spacing: 18) {
            HStack(alignment: .top, spacing: 12) {
                VStack(alignment: .leading, spacing: 5) {
                    Text("dashboard.hello")
                        .font(.system(size: 12, weight: .semibold, design: .rounded))
                        .foregroundStyle(Theme.accent)
                    Text(session.siteTitle)
                        .font(.system(.title, design: .serif, weight: .bold))
                        .lineLimit(2)
                    Text(session.siteDescription ?? String(localized: "dashboard.connectedSubtitle"))
                        .font(.subheadline)
                        .foregroundStyle(AppTheme.textSecondary)
                        .lineLimit(2)
                }

                Spacer(minLength: 12)

                HStack(spacing: 6) {
                    MoteStatusPill(text: "dashboard.connected", color: Theme.success)
                    if session.siteInfo?.isPrivate == true {
                        MoteStatusPill(text: "dashboard.privateOn", color: Theme.warning)
                    }
                }
            }

            VStack(spacing: 0) {
                metaRow(
                    icon: "clock",
                    label: "dashboard.lastSync",
                    value: lastSyncText
                )
                Divider()
                    .overlay(Theme.separator.opacity(0.45))
                metaRow(
                    icon: "key",
                    label: "dashboard.scope",
                    value: String(localized: "dashboard.scope.write")
                )
                Divider()
                    .overlay(Theme.separator.opacity(0.45))
                metaRow(
                    icon: "tag",
                    label: "dashboard.version",
                    value: versionText
                )
            }
        }
        .moteCard(padding: 22)
    }

    private var metricsSection: some View {
        VStack(alignment: .leading, spacing: 12) {
            MoteSectionTitle(
                title: "dashboard.overview",
                subtitle: "dashboard.overviewSubtitle"
            )

            if let stats = model.stats {
                LazyVGrid(columns: columns, spacing: 12) {
                    MetricCard(
                        icon: "doc.text.fill",
                        label: "dashboard.publishedPosts",
                        value: stats.posts.formatted(),
                        detail: "\(stats.drafts) \(String(localized: "dashboard.draftsUnit"))",
                        tint: Theme.accent
                    ) {
                        selectedTab = .content
                    }
                    MetricCard(
                        icon: "bolt.horizontal.fill",
                        label: "dashboard.moments",
                        value: stats.moments.formatted(),
                        detail: String(localized: "dashboard.momentsDetail"),
                        tint: Theme.accent
                    ) {
                        selectedTab = .moments
                    }
                    MetricCard(
                        icon: "text.bubble.fill",
                        label: "dashboard.pendingComments",
                        value: stats.commentsPending.formatted(),
                        detail: String(localized: "dashboard.pendingDetail"),
                        tint: stats.commentsPending > 0 ? .orange : Theme.accent
                    ) {
                        selectedTab = .comments
                    }
                    MetricCard(
                        icon: "photo.on.rectangle.angled",
                        label: "dashboard.media",
                        value: stats.media.formatted(),
                        detail: String(localized: "dashboard.mediaDetail"),
                        tint: Theme.accent
                    ) {
                        openMediaLibrary()
                    }
                }
            } else if model.isLoading {
                LazyVGrid(columns: columns, spacing: 12) {
                    ForEach(0..<4, id: \.self) { _ in
                        MetricPlaceholder()
                    }
                }
            } else {
                AdminErrorCard(message: String(localized: "dashboard.metricsUnavailable")) {
                    Task { await reload() }
                }
            }
        }
    }

    private var quickActionsCard: some View {
        VStack(alignment: .leading, spacing: 13) {
            HStack {
                Text("dashboard.quickActions")
                    .font(.system(.headline, design: .rounded, weight: .bold))
                Spacer()
            }

            HStack(spacing: 6) {
                QuickActionButton(
                    title: "dashboard.writePost",
                    icon: "square.and.pencil",
                    tint: Theme.accent
                ) {
                    selectedTab = .content
                }
                QuickActionButton(
                    title: "dashboard.newMoment",
                    icon: "bolt.fill",
                    tint: Theme.accent
                ) {
                    selectedTab = .moments
                }
                QuickActionButton(
                    title: "dashboard.uploadMedia",
                    icon: "photo.badge.plus",
                    tint: Theme.accent
                ) {
                    openMediaLibrary()
                }
                QuickActionButton(
                    title: "dashboard.reviewComments",
                    icon: "checkmark.bubble",
                    tint: Theme.warning,
                    badge: model.pendingCommentCount
                ) {
                    selectedTab = .comments
                }
            }
        }
        .moteCard()
    }

    @ViewBuilder
    private var insightsSection: some View {
        if let insights = model.insights {
            VStack(alignment: .leading, spacing: 12) {
                if !insights.monthly.isEmpty {
                    trendCard(insights)
                }
                insightDetailCard(insights)
            }
        }
    }

    private func trendCard(_ insights: Insights) -> some View {
        let months = Array(insights.monthly.suffix(12))
        return VStack(alignment: .leading, spacing: 12) {
            HStack {
                VStack(alignment: .leading, spacing: 2) {
                    Text("dashboard.trend")
                        .font(.system(.headline, design: .rounded, weight: .bold))
                    Text("dashboard.trendSubtitle")
                        .font(.caption)
                        .foregroundStyle(AppTheme.textSecondary)
                }
                Spacer()
                Image(systemName: "chart.bar.fill")
                    .foregroundStyle(Theme.accent)
            }

            Chart(months) { item in
                BarMark(
                    x: .value("Month", item.month),
                    y: .value("Posts", item.count)
                )
                .foregroundStyle(Theme.accent.gradient)
                .cornerRadius(4)
            }
            .chartLegend(.hidden)
            .chartXAxis {
                AxisMarks(values: .automatic(desiredCount: 6)) { value in
                    AxisGridLine()
                        .foregroundStyle(Theme.separator.opacity(0.45))
                    AxisValueLabel {
                        if let month = value.as(String.self) {
                            Text(monthLabel(month))
                                .font(.caption2)
                        }
                    }
                }
            }
            .chartYAxis {
                AxisMarks(position: .leading) { _ in
                    AxisGridLine()
                        .foregroundStyle(Theme.separator.opacity(0.45))
                    AxisValueLabel()
                        .font(.caption2)
                }
            }
            .frame(height: 158)
        }
        .moteCard()
    }

    private func insightDetailCard(_ insights: Insights) -> some View {
        VStack(alignment: .leading, spacing: 14) {
            Text("dashboard.insights")
                .font(.system(.headline, design: .rounded, weight: .bold))

            HStack(spacing: 10) {
                InsightStat(
                    label: "dashboard.totalWords",
                    value: insights.totals.words.formatted(),
                    icon: "text.alignleft"
                )
                InsightStat(
                    label: "dashboard.totalViews",
                    value: insights.totals.views.formatted(),
                    icon: "eye"
                )
            }

            if !insights.topPosts.isEmpty {
                Divider()
                    .overlay(Theme.separator.opacity(0.5))
                Text("dashboard.topPosts")
                    .font(.system(.footnote, design: .rounded, weight: .semibold))
                    .foregroundStyle(AppTheme.textSecondary)
                ForEach(Array(insights.topPosts.prefix(3).enumerated()), id: \.element.id) { index, post in
                    HStack(spacing: 8) {
                        Text("\(index + 1)")
                            .font(.system(size: 11, weight: .bold, design: .rounded))
                            .foregroundStyle(Theme.accent)
                            .frame(width: 18)
                        Text(post.title)
                            .font(.footnote.weight(.medium))
                            .lineLimit(1)
                        Spacer(minLength: 8)
                        Text("\(post.views.formatted()) \(String(localized: "dashboard.viewsUnit"))")
                            .font(.caption2)
                            .foregroundStyle(AppTheme.textSecondary)
                    }
                }
            }

            if !insights.categories.isEmpty || !insights.tags.isEmpty {
                Divider()
                    .overlay(Theme.separator.opacity(0.5))
                Text("dashboard.categoriesTags")
                    .font(.system(.footnote, design: .rounded, weight: .semibold))
                    .foregroundStyle(AppTheme.textSecondary)
                LazyVGrid(columns: [GridItem(.adaptive(minimum: 90), spacing: 6)], alignment: .leading, spacing: 6) {
                    ForEach(Array(insights.categories.prefix(4))) { item in
                        CountChip(name: item.name, count: item.count, tint: Theme.accent)
                    }
                    ForEach(Array(insights.tags.prefix(4))) { item in
                        CountChip(name: item.name, count: item.count, tint: Theme.warning)
                    }
                }
            }
        }
        .moteCard()
    }

    private var recentActivityCard: some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack {
                Text("dashboard.recentActivity")
                    .font(.system(.headline, design: .rounded, weight: .bold))
                Spacer()
                Image(systemName: "clock.arrow.circlepath")
                    .foregroundStyle(Theme.accent)
            }

            let items = activityItems
            if items.isEmpty {
                Text("dashboard.noActivity")
                    .font(.footnote)
                    .foregroundStyle(AppTheme.textSecondary)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .padding(.vertical, 8)
            } else {
                VStack(spacing: 0) {
                    ForEach(Array(items.enumerated()), id: \.element.id) { index, item in
                        Button {
                            selectedTab = item.target
                        } label: {
                            ActivityRow(item: item)
                        }
                        .buttonStyle(.plain)

                        if index < items.count - 1 {
                            Divider()
                                .overlay(Theme.separator.opacity(0.5))
                                .padding(.leading, 34)
                        }
                    }
                }
            }
        }
        .moteCard()
    }

    private var lastSyncText: String {
        guard let lastRefreshed = session.lastRefreshed else {
            return String(localized: "dashboard.neverSynced")
        }
        return lastRefreshed.formatted(date: .abbreviated, time: .shortened)
    }

    private var versionText: String {
        if let display = model.version?.display, !display.isEmpty {
            return display
        }
        if let version = model.version?.version, !version.isEmpty {
            return "v\(version)"
        }
        return "—"
    }

    private var activityItems: [ActivityItem] {
        var items: [ActivityItem] = []

        for post in model.recentPosts {
            items.append(
                ActivityItem(
                    id: "post-\(post.id)",
                    date: post.updatedAt,
                    icon: "doc.text.fill",
                    title: post.title,
                    subtitle: post.status == "published"
                        ? String(localized: "common.published")
                        : String(localized: "common.draft"),
                    tint: Theme.accent,
                    target: .content
                )
            )
        }

        for moment in model.recentMoments {
            let snippet = (moment.content ?? "")
                .replacingOccurrences(of: "\n", with: " ")
                .trimmingCharacters(in: .whitespacesAndNewlines)
            items.append(
                ActivityItem(
                    id: "moment-\(moment.id)",
                    date: moment.createdAt,
                    icon: "bolt.fill",
                    title: snippet.isEmpty ? String(localized: "moments.empty") : snippet,
                    subtitle: String(localized: "dashboard.momentActivity"),
                    tint: Theme.accent,
                    target: .moments
                )
            )
        }

        for comment in model.pendingComments {
            items.append(
                ActivityItem(
                    id: "comment-\(comment.id)",
                    date: comment.createdAt,
                    icon: "text.bubble.fill",
                    title: comment.postTitle ?? String(localized: "comments.unknownPost"),
                    subtitle: "\(comment.name): \(comment.content)",
                    tint: .orange,
                    target: .comments
                )
            )
        }

        return Array(items.sorted(by: { $0.date > $1.date }).prefix(5))
    }

    private func metaRow(icon: String, label: LocalizedStringKey, value: String) -> some View {
        HStack(spacing: 10) {
            Image(systemName: icon)
                .font(.system(size: 12, weight: .semibold))
                .foregroundStyle(Theme.accent)
                .frame(width: 26, height: 26)
                .background(Theme.accentSoft, in: Circle())

            Text(label)
                .font(.caption)
                .foregroundStyle(AppTheme.textSecondary)

            Spacer(minLength: 12)

            Text(value)
                .font(.system(.footnote, design: .rounded, weight: .semibold))
                .multilineTextAlignment(.trailing)
                .lineLimit(1)
                .minimumScaleFactor(0.82)
        }
        .padding(.vertical, 9)
    }

    private func noticeBanner(_ message: String) -> some View {
        HStack(alignment: .top, spacing: 9) {
            Image(systemName: "exclamationmark.triangle.fill")
                .foregroundStyle(Theme.warning)
            Text(message)
                .font(.footnote)
                .fixedSize(horizontal: false, vertical: true)
            Spacer(minLength: 0)
        }
        .padding(12)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(Theme.warning.opacity(0.1), in: RoundedRectangle(cornerRadius: 12, style: .continuous))
    }

    private func reload() async {
        await session.refresh()
        await model.reload(using: session.apiClient)
    }

    private func openMediaLibrary() {
        selectedTab = .more
        NotificationCenter.default.post(name: .moteOpenMedia, object: nil)
    }

    private func monthLabel(_ month: String) -> String {
        guard let date = Self.monthFormatter.date(from: month) else {
            return month
        }
        return date.formatted(.dateTime.month(.abbreviated))
    }

    private static let monthFormatter: DateFormatter = {
        let formatter = DateFormatter()
        formatter.locale = Locale(identifier: "en_US_POSIX")
        formatter.dateFormat = "yyyy-MM"
        return formatter
    }()
}

private struct MetricCard: View {
    let icon: String
    let label: LocalizedStringKey
    let value: String
    let detail: String
    let tint: Color
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            VStack(alignment: .leading, spacing: 10) {
                HStack {
                    Image(systemName: icon)
                        .font(.system(size: 14, weight: .semibold))
                        .foregroundStyle(tint)
                        .frame(width: 30, height: 30)
                        .background(tint.opacity(0.11), in: RoundedRectangle(cornerRadius: 9, style: .continuous))
                    Spacer()
                    Image(systemName: "chevron.right")
                        .font(.system(size: 9, weight: .bold))
                        .foregroundStyle(AppTheme.textSecondary.opacity(0.68))
                }

                VStack(alignment: .leading, spacing: 2) {
                    Text(value)
                        .font(.system(.title2, design: .rounded, weight: .bold))
                        .lineLimit(1)
                    Text(label)
                        .font(.system(.caption, design: .rounded, weight: .semibold))
                        .foregroundStyle(AppTheme.textSecondary)
                    Text(detail)
                        .font(.caption2)
                        .foregroundStyle(AppTheme.textSecondary.opacity(0.68))
                        .lineLimit(2)
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            .moteCard(padding: 15)
        }
        .buttonStyle(.plain)
    }
}

private struct MetricPlaceholder: View {
    var body: some View {
        VStack(alignment: .leading, spacing: 10) {
            RoundedRectangle(cornerRadius: 9)
                .fill(Theme.raisedFill)
                .frame(width: 30, height: 30)
            RoundedRectangle(cornerRadius: 5)
                .fill(Theme.raisedFill)
                .frame(width: 54, height: 20)
            RoundedRectangle(cornerRadius: 4)
                .fill(Theme.raisedFill)
                .frame(width: 76, height: 10)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .moteCard(padding: 15)
        .redacted(reason: .placeholder)
    }
}

private struct QuickActionButton: View {
    let title: LocalizedStringKey
    let icon: String
    let tint: Color
    var badge: Int = 0
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            VStack(spacing: 7) {
                ZStack(alignment: .topTrailing) {
                    Image(systemName: icon)
                        .font(.system(size: 15, weight: .semibold))
                        .foregroundStyle(tint)
                        .frame(width: 34, height: 34)
                        .background(tint.opacity(0.1), in: RoundedRectangle(cornerRadius: 10, style: .continuous))

                    if badge > 0 {
                        Circle()
                            .fill(.red)
                            .frame(width: 7, height: 7)
                            .offset(x: 2, y: -2)
                    }
                }
                Text(title)
                    .font(.system(size: 11, weight: .semibold, design: .rounded))
                    .foregroundStyle(AppTheme.textSecondary)
                    .lineLimit(1)
                    .minimumScaleFactor(0.8)
            }
            .frame(maxWidth: .infinity)
        }
        .buttonStyle(.plain)
    }
}

private struct InsightStat: View {
    let label: LocalizedStringKey
    let value: String
    let icon: String

    var body: some View {
        HStack(spacing: 8) {
            Image(systemName: icon)
                .font(.system(size: 12, weight: .semibold))
                .foregroundStyle(Theme.accent)
                .frame(width: 26, height: 26)
                .background(Theme.accentSoft, in: Circle())

            VStack(alignment: .leading, spacing: 1) {
                Text(value)
                    .font(.system(.subheadline, design: .rounded, weight: .bold))
                    .lineLimit(1)
                Text(label)
                    .font(.caption2)
                    .foregroundStyle(AppTheme.textSecondary)
                    .lineLimit(1)
            }
            Spacer(minLength: 0)
        }
        .padding(9)
        .frame(maxWidth: .infinity)
        .background(Theme.raisedFill, in: RoundedRectangle(cornerRadius: 10, style: .continuous))
    }
}

private struct CountChip: View {
    let name: String
    let count: Int64
    let tint: Color

    var body: some View {
        HStack(spacing: 4) {
            Text(name)
                .lineLimit(1)
            Text("\(count.formatted())")
                .font(.system(size: 9, weight: .bold, design: .rounded))
                .foregroundStyle(tint)
        }
        .font(.system(size: 10, weight: .medium, design: .rounded))
        .padding(.horizontal, 8)
        .padding(.vertical, 5)
        .background(tint.opacity(0.09), in: Capsule())
    }
}

private struct ActivityItem: Identifiable {
    let id: String
    let date: Int64
    let icon: String
    let title: String
    let subtitle: String
    let tint: Color
    let target: AppTab
}

private struct ActivityRow: View {
    let item: ActivityItem

    var body: some View {
        HStack(spacing: 10) {
            Image(systemName: item.icon)
                .font(.system(size: 12, weight: .semibold))
                .foregroundStyle(item.tint)
                .frame(width: 26, height: 26)
                .background(item.tint.opacity(0.1), in: Circle())

            VStack(alignment: .leading, spacing: 2) {
                Text(item.title)
                    .font(.system(.footnote, design: .rounded, weight: .semibold))
                    .lineLimit(1)
                Text(item.subtitle)
                    .font(.caption2)
                    .foregroundStyle(AppTheme.textSecondary)
                    .lineLimit(1)
            }

            Spacer(minLength: 8)

            Text(item.date.adminDateText())
                .font(.caption2)
                .foregroundStyle(AppTheme.textSecondary.opacity(0.68))
                .lineLimit(1)
        }
        .padding(.vertical, 9)
    }
}

private struct RebindPopoverButtonStyle: ButtonStyle {
    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .scaleEffect(configuration.isPressed ? 0.96 : 1)
            .animation(.spring(response: 0.22, dampingFraction: 0.72), value: configuration.isPressed)
    }
}
