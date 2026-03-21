package com.momentum.app.ui.theme

import androidx.compose.ui.graphics.vector.ImageVector
import compose.icons.FeatherIcons
import compose.icons.feathericons.*

/**
 * Registry that maps string icon names to Feather [ImageVector] instances.
 * Used to resolve user-chosen goal icons stored as plain strings in the database.
 */
object FeatherIcon {
    private val iconMap: Map<String, ImageVector> = mapOf(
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
        "check-circle" to FeatherIcons.CheckCircle,
        "calendar" to FeatherIcons.Calendar,
        "chevron-right" to FeatherIcons.ChevronRight,
        "chevron-left" to FeatherIcons.ChevronLeft,
        "x" to FeatherIcons.X,
        "plus" to FeatherIcons.Plus,
        "more-horizontal" to FeatherIcons.MoreHorizontal,
        "trash-2" to FeatherIcons.Trash2,
        "check" to FeatherIcons.Check,
        "settings" to FeatherIcons.Settings,
        "navigation" to FeatherIcons.Navigation,
        "feather" to FeatherIcons.Feather,
        "trending-up" to FeatherIcons.TrendingUp,
        "edit-3" to FeatherIcons.Edit3,
        "shield" to FeatherIcons.Shield,
        "clock" to FeatherIcons.Clock,
        "cpu" to FeatherIcons.Cpu,
        "layers" to FeatherIcons.Layers,
        "circle" to FeatherIcons.Circle,
        "refresh-cw" to FeatherIcons.RefreshCw,
        "flag" to FeatherIcons.Flag,
        "inbox" to FeatherIcons.Inbox,
        "sun" to FeatherIcons.Sun,
        "share" to FeatherIcons.Share2,
        "share-2" to FeatherIcons.Share2,
        "send" to FeatherIcons.Send,
        "external-link" to FeatherIcons.ExternalLink,
        "download" to FeatherIcons.Download,
        "upload" to FeatherIcons.Upload,
        "home" to FeatherIcons.Home,
    )

    private val fallback: ImageVector = FeatherIcons.Circle

    /** Returns the [ImageVector] for [name], or a circle fallback if not found. */
    fun resolve(name: String): ImageVector = iconMap[name] ?: fallback
}
