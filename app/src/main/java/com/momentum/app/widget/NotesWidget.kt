package com.momentum.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.View
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.momentum.app.MainActivity
import com.momentum.app.R

/**
 * Home-screen widget listing notes, pinned ones first. Tapping a note opens it; the plus
 * starts a new one.
 */
class NotesWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { id -> updateWidget(context, manager, id) }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == WidgetSync.ACTION_REFRESH) {
            val manager = AppWidgetManager.getInstance(context)
            manager.getAppWidgetIds(ComponentName(context, NotesWidget::class.java)).forEach { id ->
                manager.notifyAppWidgetViewDataChanged(id, R.id.notes_list)
                updateWidget(context, manager, id)
            }
        }
    }

    private fun updateWidget(context: Context, manager: AppWidgetManager, id: Int) {
        val views = RemoteViews(context.packageName, R.layout.widget_notes)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

        // The header opens the Notes list; the plus goes straight to a new note.
        views.setOnClickPendingIntent(
            R.id.widget_notes_root,
            PendingIntent.getActivity(context, 500, launch(context).putExtra(EXTRA_OPEN_NOTES, true), flags),
        )
        views.setOnClickPendingIntent(
            R.id.notes_add,
            PendingIntent.getActivity(context, 501, launch(context).putExtra(EXTRA_NEW_NOTE, true), flags),
        )

        if (WidgetDataProvider.readNotes(context).isEmpty()) {
            views.setViewVisibility(R.id.notes_empty, View.VISIBLE)
            views.setViewVisibility(R.id.notes_list, View.GONE)
        } else {
            views.setViewVisibility(R.id.notes_empty, View.GONE)
            views.setViewVisibility(R.id.notes_list, View.VISIBLE)
            val service = Intent(context, NoteListService::class.java).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                data = Uri.parse(toUri(Intent.URI_INTENT_SCHEME))
            }
            views.setRemoteAdapter(R.id.notes_list, service)
            views.setEmptyView(R.id.notes_list, R.id.notes_empty)
            // Each row fills in which note; the template says where a tap goes.
            views.setPendingIntentTemplate(
                R.id.notes_list,
                PendingIntent.getActivity(
                    context, 502, launch(context),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
                ),
            )
        }
        manager.updateAppWidget(id, views)
    }

    private fun launch(context: Context) = Intent(context, MainActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)

    companion object {
        /** Intent extras the app reads to open a note, start a new one, or show the list. */
        const val EXTRA_NOTE_ID = "note_id"
        const val EXTRA_NEW_NOTE = "open_new_note"
        const val EXTRA_OPEN_NOTES = "open_notes"
    }
}

/** Supplies the rows of the Notes widget. */
class NoteListService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory = NoteListFactory(applicationContext)
}

private class NoteListFactory(private val context: Context) : RemoteViewsService.RemoteViewsFactory {
    private var notes: List<WidgetNoteData> = emptyList()

    override fun onCreate() {}
    override fun onDestroy() {}
    override fun onDataSetChanged() {
        notes = WidgetDataProvider.readNotes(context)
    }
    override fun getCount(): Int = notes.size
    override fun hasStableIds(): Boolean = true
    override fun getItemId(position: Int): Long = notes[position].id.hashCode().toLong()
    override fun getLoadingView(): RemoteViews? = null
    override fun getViewTypeCount(): Int = 1

    override fun getViewAt(position: Int): RemoteViews {
        val note = notes[position]
        val views = RemoteViews(context.packageName, R.layout.widget_note_row)
        views.setTextViewText(R.id.note_title, note.title)
        views.setTextViewText(R.id.note_detail, note.detail)
        views.setTextViewText(R.id.note_preview, note.preview)
        views.setViewVisibility(R.id.note_preview, if (note.preview.isEmpty()) View.GONE else View.VISIBLE)
        views.setOnClickFillInIntent(R.id.note_row_root, Intent().putExtra(NotesWidget.EXTRA_NOTE_ID, note.id))
        return views
    }
}
