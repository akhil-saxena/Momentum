package com.momentum.app.ui.theme

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * The app's icon set: Material Symbols in the Rounded style, looked up by name.
 *
 * Names are the ones already stored in the database for a goal's icon (they date from an
 * earlier icon set, hence "zap" or "pen-tool"), plus names used by the UI itself. Keeping
 * the lookup in one place means the whole app changes icon style together, which is what the
 * classic look does: there the same names come from [ClassicIcons].
 */
object AppIcons {
    private val icons: Map<String, ImageVector> = mapOf(
        // Goal icons the user can pick
        "target" to Icons.Rounded.TrackChanges,
        // Marks a task as important; nothing else uses a flag.
        "important" to Icons.Rounded.Flag,
        "book" to Icons.AutoMirrored.Rounded.MenuBook,
        "book-open" to Icons.Rounded.AutoStories,
        "code" to Icons.Rounded.Code,
        "briefcase" to Icons.Rounded.Work,
        "activity" to Icons.AutoMirrored.Rounded.DirectionsRun,
        "award" to Icons.Rounded.EmojiEvents,
        "star" to Icons.Rounded.Star,
        "zap" to Icons.Rounded.Bolt,
        "heart" to Icons.Rounded.Favorite,
        "globe" to Icons.Rounded.Public,
        "music" to Icons.Rounded.MusicNote,
        "pen-tool" to Icons.Rounded.Brush,
        "edit-3" to Icons.Rounded.Edit,
        "sun" to Icons.Rounded.WbSunny,
        // Navigation and actions
        "home" to Icons.Rounded.Home,
        "check-circle" to Icons.Rounded.TaskAlt,
        "calendar" to Icons.Rounded.CalendarMonth,
        "settings" to Icons.Rounded.Settings,
        "chevron-right" to Icons.Rounded.ChevronRight,
        "chevron-left" to Icons.Rounded.ChevronLeft,
        "arrow-left" to Icons.AutoMirrored.Rounded.ArrowBack,
        "x" to Icons.Rounded.Close,
        "plus" to Icons.Rounded.Add,
        "minus" to Icons.Rounded.Remove,
        "pin" to Icons.Rounded.PushPin,
        "note" to Icons.Rounded.StickyNote2,
        "journal" to Icons.Rounded.AutoStories,
        "list" to Icons.Rounded.FormatListBulleted,
        "list-numbered" to Icons.Rounded.FormatListNumbered,
        "heading" to Icons.Rounded.Title,
        "place" to Icons.Rounded.Place,
        "tag" to Icons.Rounded.Tag,
        "image" to Icons.Rounded.Image,
        "vibration" to Icons.Rounded.Vibration,
        "arrow-up" to Icons.Rounded.ArrowUpward,
        "arrow-down" to Icons.Rounded.ArrowDownward,
        "lock" to Icons.Rounded.Lock,
        "history" to Icons.Rounded.History,
        "mood-1" to Icons.Rounded.SentimentVeryDissatisfied,
        "mood-2" to Icons.Rounded.SentimentDissatisfied,
        "mood-3" to Icons.Rounded.SentimentNeutral,
        "mood-4" to Icons.Rounded.SentimentSatisfied,
        "mood-5" to Icons.Rounded.SentimentVerySatisfied,
        "check" to Icons.Rounded.Check,
        "more-horizontal" to Icons.Rounded.MoreHoriz,
        "trash-2" to Icons.Rounded.DeleteOutline,
        "search" to Icons.Rounded.Search,
        "share" to Icons.Rounded.IosShare,
        "share-2" to Icons.Rounded.IosShare,
        "send" to Icons.AutoMirrored.Rounded.Send,
        "external-link" to Icons.AutoMirrored.Rounded.OpenInNew,
        "download" to Icons.Rounded.Download,
        "upload" to Icons.Rounded.Upload,
        "refresh-cw" to Icons.Rounded.Refresh,
        "repeat" to Icons.Rounded.Repeat,
        "navigation" to Icons.Rounded.Navigation,
        // Kinds of things
        "check-square" to Icons.Rounded.Checklist,
        "flag" to Icons.Rounded.SportsScore,
        "clock" to Icons.Rounded.Schedule,
        "inbox" to Icons.Rounded.Inventory2,
        "bookmark" to Icons.Rounded.Bookmark,
        "file-text" to Icons.Rounded.Description,
        "feather" to Icons.Rounded.HistoryEdu,
        "smile" to Icons.Rounded.SentimentSatisfied,
        "grid" to Icons.Rounded.GridView,
        "layers" to Icons.Rounded.Layers,
        "shield" to Icons.Rounded.Shield,
        "cpu" to Icons.Rounded.Memory,
        "trending-up" to Icons.AutoMirrored.Rounded.TrendingUp,
        "bar-chart-2" to Icons.Rounded.BarChart,
        "sunset" to Icons.Rounded.WbTwilight,
        "moon" to Icons.Rounded.Bedtime,
        "flame" to Icons.Rounded.LocalFireDepartment,
        "archive" to Icons.Rounded.Inventory2,
        "palette" to Icons.Rounded.Palette,
        "volume" to Icons.AutoMirrored.Rounded.VolumeUp,
        "volume-low" to Icons.AutoMirrored.Rounded.VolumeMute,
        "bell" to Icons.Rounded.Notifications,
        "alarm" to Icons.Rounded.Alarm,
        "cloud" to Icons.Rounded.Cloud,
        "info" to Icons.Rounded.Info,
        "mail" to Icons.Rounded.Mail,
        "link" to Icons.Rounded.Link,
        "link-off" to Icons.Rounded.LinkOff,
        "circle" to Icons.Rounded.Circle,
    )

    /** Outlined counterparts, used for unselected navigation tabs. */
    private val outlined: Map<String, ImageVector> = mapOf(
        "home" to Icons.Outlined.Home,
        "check-circle" to Icons.Outlined.TaskAlt,
        "target" to Icons.Outlined.TrackChanges,
        "sun" to Icons.Outlined.WbSunny,
        "note" to Icons.Outlined.StickyNote2,
        "journal" to Icons.Outlined.AutoStories,
        "search" to Icons.Outlined.Search,
        "settings" to Icons.Outlined.Settings,
        "calendar" to Icons.Outlined.CalendarMonth,
        "grid" to Icons.Outlined.GridView,
    )

    /** Returns the icon for [name], or a neutral dot if the name is unknown. */
    fun resolve(name: String): ImageVector =
        of(name, AppLook.current)

    /** The icon for [name] as drawn in [look], for showing a look other than the one in use. */
    internal fun of(name: String, look: Look): ImageVector =
        if (look == Look.CLASSIC) ClassicIcons.resolve(name) else icons[name] ?: Icons.Rounded.Circle

    /** Returns the outlined version of [name] where one exists, else the regular icon. */
    fun resolveOutlined(name: String): ImageVector =
        if (AppLook.classic) ClassicIcons.resolve(name) else outlined[name] ?: resolve(name)

    /** Every name the app can ask for. */
    internal val names: Set<String> get() = icons.keys
}
