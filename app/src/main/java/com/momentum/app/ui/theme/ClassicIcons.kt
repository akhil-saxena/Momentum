package com.momentum.app.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp
import compose.icons.FeatherIcons
import compose.icons.feathericons.*

/**
 * The classic look's icons, under the same names as [AppIcons]: Feather, the thin line icons
 * the first version of the app was drawn with. The few things Feather has no icon for (a
 * flame, a pin, the five moods) are drawn here in the same two-pixel line, most of them from
 * Lucide, the set that carries Feather on.
 */
internal object ClassicIcons {
    private val icons: Map<String, ImageVector> by lazy {
        mapOf(
            "target" to FeatherIcons.Target,
            "book" to FeatherIcons.Book,
            "book-open" to FeatherIcons.BookOpen,
            "code" to FeatherIcons.Code,
            "briefcase" to FeatherIcons.Briefcase,
            "activity" to FeatherIcons.Activity,
            "award" to FeatherIcons.Award,
            "star" to FeatherIcons.Star,
            "zap" to FeatherIcons.Zap,
            "heart" to FeatherIcons.Heart,
            "globe" to FeatherIcons.Globe,
            "music" to FeatherIcons.Music,
            "pen-tool" to FeatherIcons.PenTool,
            "edit-3" to FeatherIcons.Edit2,
            "sun" to FeatherIcons.Sun,
            "important" to FeatherIcons.Flag,
            "home" to FeatherIcons.Home,
            "check-circle" to FeatherIcons.CheckCircle,
            "calendar" to FeatherIcons.Calendar,
            "settings" to FeatherIcons.Settings,
            "chevron-right" to FeatherIcons.ChevronRight,
            "chevron-left" to FeatherIcons.ChevronLeft,
            "arrow-left" to FeatherIcons.ArrowLeft,
            "x" to FeatherIcons.X,
            "plus" to FeatherIcons.Plus,
            "minus" to FeatherIcons.Minus,
            "journal" to FeatherIcons.BookOpen,
            "list" to FeatherIcons.List,
            "place" to FeatherIcons.MapPin,
            "tag" to FeatherIcons.Hash,
            "image" to FeatherIcons.Image,
            "arrow-up" to FeatherIcons.ArrowUp,
            "arrow-down" to FeatherIcons.ArrowDown,
            "lock" to FeatherIcons.Lock,
            "check" to FeatherIcons.Check,
            "more-horizontal" to FeatherIcons.MoreHorizontal,
            "trash-2" to FeatherIcons.Trash2,
            "search" to FeatherIcons.Search,
            "share" to FeatherIcons.Share2,
            "share-2" to FeatherIcons.Share2,
            "send" to FeatherIcons.Send,
            "external-link" to FeatherIcons.ExternalLink,
            "download" to FeatherIcons.Download,
            "upload" to FeatherIcons.Upload,
            "refresh-cw" to FeatherIcons.RefreshCw,
            "repeat" to FeatherIcons.Repeat,
            "navigation" to FeatherIcons.Navigation,
            "check-square" to FeatherIcons.CheckSquare,
            "clock" to FeatherIcons.Clock,
            "inbox" to FeatherIcons.Inbox,
            "bookmark" to FeatherIcons.Bookmark,
            "file-text" to FeatherIcons.FileText,
            "feather" to FeatherIcons.Feather,
            "smile" to FeatherIcons.Smile,
            "grid" to FeatherIcons.Grid,
            "layers" to FeatherIcons.Layers,
            "shield" to FeatherIcons.Shield,
            "cpu" to FeatherIcons.Cpu,
            "trending-up" to FeatherIcons.TrendingUp,
            "bar-chart-2" to FeatherIcons.BarChart2,
            "sunset" to FeatherIcons.Sunset,
            "moon" to FeatherIcons.Moon,
            "archive" to FeatherIcons.Archive,
            "volume" to FeatherIcons.Volume2,
            "volume-low" to FeatherIcons.Volume1,
            "bell" to FeatherIcons.Bell,
            "cloud" to FeatherIcons.Cloud,
            "info" to FeatherIcons.Info,
            "mail" to FeatherIcons.Mail,
            "link" to FeatherIcons.Link2,
            "circle" to FeatherIcons.Circle,
            "flag" to line(
                "flag",
                "M12 13v8",
                "M12 3v3",
                "M4 6a1 1 0 0 0-1 1v5a1 1 0 0 0 1 1h13a2 2 0 0 0 1.152-.365l3.424-2.317a1 1 0 0 0 0-1.635l-3.424-2.318A2 2 0 0 0 17 6z",
            ),
            "flame" to line(
                "flame",
                "M8.5 14.5A2.5 2.5 0 0 0 11 12c0-1.38-.5-2-1-3-1.072-2.143-.224-4.054 2-6 .5 2.5 2 4.9 4 6.5 2 1.6 3 3.5 3 5.5a7 7 0 1 1-14 0c0-1.153.433-2.294 1-3a2.5 2.5 0 0 0 2.5 2.5z",
            ),
            "palette" to line(
                "palette",
                "M12 22a1 1 0 0 1 0-20 10 9 0 0 1 10 9 5 5 0 0 1-5 5h-2.25a1.75 1.75 0 0 0-1.4 2.8l.3.4a1.75 1.75 0 0 1-1.4 2.8z",
                "M13.5 6.5h.01",
                "M17.5 10.5h.01",
                "M6.5 12.5h.01",
                "M8.5 7.5h.01",
            ),
            "history" to line(
                "history",
                "M3 12a9 9 0 1 0 9-9 9.75 9.75 0 0 0-6.74 2.74L3 8",
                "M3 3v5h5",
                "M12 7v5l4 2",
            ),
            "pin" to line(
                "pin",
                "M12 17v5",
                "M9 10.76a2 2 0 0 1-1.11 1.79l-1.78.9A2 2 0 0 0 5 15.24V16a1 1 0 0 0 1 1h12a1 1 0 0 0 1-1v-.76a2 2 0 0 0-1.11-1.79l-1.78-.9A2 2 0 0 1 15 10.76V7a1 1 0 0 1 1-1 2 2 0 0 0 0-4H8a2 2 0 0 0 0 4 1 1 0 0 1 1 1z",
            ),
            "note" to line(
                "note",
                "M16 3H5a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2V8z",
                "M15 3v4a2 2 0 0 0 2 2h4",
            ),
            "heading" to line(
                "heading",
                "M6 12h12",
                "M6 20V4",
                "M18 20V4",
            ),
            "list-numbered" to line(
                "list-numbered",
                "M10 6h11",
                "M10 12h11",
                "M10 18h11",
                "M4 6h1v4",
                "M4 10h2",
                "M6 18H4c0-1 2-2 2-3s-1-1.5-2-1",
            ),
            "vibration" to line(
                "vibration",
                "M2 8l2 2-2 2 2 2-2 2",
                "M22 8l-2 2 2 2-2 2 2 2",
                "M9 5h6a1 1 0 0 1 1 1v12a1 1 0 0 1-1 1H9a1 1 0 0 1-1-1V6a1 1 0 0 1 1-1z",
            ),
            "alarm" to line(
                "alarm",
                "M12 5a8 8 0 1 0 0 16a8 8 0 1 0 0-16z",
                "M12 9v4l2 2",
                "M5 3L2 6",
                "M22 6l-3-3",
                "M6.38 18.7L4 21",
                "M17.64 18.67L20 21",
            ),
            "link-off" to line(
                "link-off",
                "M18.84 12.25l1.72-1.71a5 5 0 0 0-.12-7.07 5 5 0 0 0-6.95 0l-1.72 1.71",
                "M5.17 11.75l-1.71 1.71a5 5 0 0 0 .12 7.07 5 5 0 0 0 6.95 0l1.71-1.71",
                "M8 2v3",
                "M2 8h3",
                "M16 19v3",
                "M19 16h3",
            ),
            "mood-1" to line(
                "mood-1",
                "M12 2a10 10 0 1 0 0 20a10 10 0 1 0 0-20z",
                "M16.5 16.5s-1.6-2.5-4.5-2.5-4.5 2.5-4.5 2.5",
                "M7.5 9.7L10 8.5",
                "M16.5 9.7L14 8.5",
                "M9 11.3h.01",
                "M15 11.3h.01",
            ),
            "mood-2" to line(
                "mood-2",
                "M12 2a10 10 0 1 0 0 20a10 10 0 1 0 0-20z",
                "M16 16s-1.5-2-4-2-4 2-4 2",
                "M9 9h.01",
                "M15 9h.01",
            ),
            "mood-3" to line(
                "mood-3",
                "M12 2a10 10 0 1 0 0 20a10 10 0 1 0 0-20z",
                "M8 15h8",
                "M9 9h.01",
                "M15 9h.01",
            ),
            "mood-4" to line(
                "mood-4",
                "M12 2a10 10 0 1 0 0 20a10 10 0 1 0 0-20z",
                "M8 14s1.5 2 4 2 4-2 4-2",
                "M9 9h.01",
                "M15 9h.01",
            ),
            "mood-5" to line(
                "mood-5",
                "M12 2a10 10 0 1 0 0 20a10 10 0 1 0 0-20z",
                "M18 13a6 6 0 0 1-6 5 6 6 0 0 1-6-5h12z",
                "M9 9h.01",
                "M15 9h.01",
            ),
        )
    }

    internal val names: Set<String> get() = icons.keys

    /** Returns the icon for [name], or a plain ring if the name is unknown. */
    fun resolve(name: String): ImageVector = icons[name] ?: FeatherIcons.Circle

    /** An icon made of unfilled lines on Feather's 24 by 24 grid. */
    private fun line(name: String, vararg paths: String): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
            paths.forEach {
                addPath(
                    pathData = addPathNodes(it),
                    stroke = SolidColor(Color.Black),
                    strokeLineWidth = 2f,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round,
                )
            }
        }.build()
}
