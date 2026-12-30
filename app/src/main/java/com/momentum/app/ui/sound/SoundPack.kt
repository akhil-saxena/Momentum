package com.momentum.app.ui.sound

import com.momentum.app.R

/**
 * The sound packs offered in Settings. Each pack has its own voice and maps every
 * [SoundEvent] to a raw resource: Soft is a warm kalimba, Playful a bright marimba, and
 * Mechanical a set of wooden clicks. The files are synthesised, not sampled.
 *
 * @property label Display name shown in Settings.
 * @property sounds Map of event to raw resource ID.
 */
enum class SoundPack(val label: String, val sounds: Map<SoundEvent, Int>) {
    SOFT("Soft", mapOf(
        SoundEvent.TAP to R.raw.soft_tap,
        SoundEvent.TOGGLE to R.raw.soft_toggle,
        SoundEvent.NAV to R.raw.soft_nav,
        SoundEvent.DAY_SELECT to R.raw.soft_day_select,
        SoundEvent.SHEET_OPEN to R.raw.soft_sheet_open,
        SoundEvent.TASK_COMPLETE to R.raw.soft_task_complete,
        SoundEvent.TASK_UNDO to R.raw.soft_task_undo,
        SoundEvent.HABIT_STEP to R.raw.soft_habit_step,
        SoundEvent.HABIT_DONE to R.raw.soft_habit_done,
        SoundEvent.GOAL_LOGGED to R.raw.soft_goal_logged,
        SoundEvent.CREATED to R.raw.soft_created,
        SoundEvent.ARCHIVED to R.raw.soft_archived,
        SoundEvent.DELETED to R.raw.soft_deleted,
        SoundEvent.ERROR to R.raw.soft_error,
        SoundEvent.STREAK_MILESTONE to R.raw.soft_streak_milestone,
        SoundEvent.BADGE_EARNED to R.raw.soft_badge_earned,
        SoundEvent.MILESTONE_HIT to R.raw.soft_milestone_hit,
    )),
    PLAYFUL("Playful", mapOf(
        SoundEvent.TAP to R.raw.playful_tap,
        SoundEvent.TOGGLE to R.raw.playful_toggle,
        SoundEvent.NAV to R.raw.playful_nav,
        SoundEvent.DAY_SELECT to R.raw.playful_day_select,
        SoundEvent.SHEET_OPEN to R.raw.playful_sheet_open,
        SoundEvent.TASK_COMPLETE to R.raw.playful_task_complete,
        SoundEvent.TASK_UNDO to R.raw.playful_task_undo,
        SoundEvent.HABIT_STEP to R.raw.playful_habit_step,
        SoundEvent.HABIT_DONE to R.raw.playful_habit_done,
        SoundEvent.GOAL_LOGGED to R.raw.playful_goal_logged,
        SoundEvent.CREATED to R.raw.playful_created,
        SoundEvent.ARCHIVED to R.raw.playful_archived,
        SoundEvent.DELETED to R.raw.playful_deleted,
        SoundEvent.ERROR to R.raw.playful_error,
        SoundEvent.STREAK_MILESTONE to R.raw.playful_streak_milestone,
        SoundEvent.BADGE_EARNED to R.raw.playful_badge_earned,
        SoundEvent.MILESTONE_HIT to R.raw.playful_milestone_hit,
    )),
    MECHANICAL("Mechanical", mapOf(
        SoundEvent.TAP to R.raw.mechanical_tap,
        SoundEvent.TOGGLE to R.raw.mechanical_toggle,
        SoundEvent.NAV to R.raw.mechanical_nav,
        SoundEvent.DAY_SELECT to R.raw.mechanical_day_select,
        SoundEvent.SHEET_OPEN to R.raw.mechanical_sheet_open,
        SoundEvent.TASK_COMPLETE to R.raw.mechanical_task_complete,
        SoundEvent.TASK_UNDO to R.raw.mechanical_task_undo,
        SoundEvent.HABIT_STEP to R.raw.mechanical_habit_step,
        SoundEvent.HABIT_DONE to R.raw.mechanical_habit_done,
        SoundEvent.GOAL_LOGGED to R.raw.mechanical_goal_logged,
        SoundEvent.CREATED to R.raw.mechanical_created,
        SoundEvent.ARCHIVED to R.raw.mechanical_archived,
        SoundEvent.DELETED to R.raw.mechanical_deleted,
        SoundEvent.ERROR to R.raw.mechanical_error,
        SoundEvent.STREAK_MILESTONE to R.raw.mechanical_streak_milestone,
        SoundEvent.BADGE_EARNED to R.raw.mechanical_badge_earned,
        SoundEvent.MILESTONE_HIT to R.raw.mechanical_milestone_hit,
    ));
}

/** A few words on how the pack sounds, for the place where one is chosen. */
val SoundPack.blurb: String
    get() = when (this) {
        SoundPack.SOFT -> "Rounded and quiet, like a soft chime"
        SoundPack.PLAYFUL -> "Brighter and bouncier"
        SoundPack.MECHANICAL -> "Short clicks, like keys and switches"
    }
