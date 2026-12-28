package com.momentum.app.ui.sound

/**
 * Everything in the app that makes a sound. Each has its own short effect in every
 * [SoundPack]; the file for an event is `res/raw/<pack>_<event>.wav`, both in lower case.
 */
enum class SoundEvent {
    /** A plain tap: opening an item, a round button. */
    TAP,

    /** A choice changed: a chip, a segment, a switch, a filter. */
    TOGGLE,

    /** Moving between the main tabs. */
    NAV,

    /** Picking a day in the week row or the calendar. */
    DAY_SELECT,

    /** Something opens over the screen: the add button, a long-press menu. */
    SHEET_OPEN,

    /** A task ticked off. */
    TASK_COMPLETE,

    /** A tick taken back (a task reopened, a habit day cleared). */
    TASK_UNDO,

    /** One more of a counted habit; played higher as the count climbs. */
    HABIT_STEP,

    /** A habit finished for the day. */
    HABIT_DONE,

    /** Progress logged against a goal. */
    GOAL_LOGGED,

    /** Something saved: a new task, goal, habit or milestone, or an edit. */
    CREATED,

    /** Something put away in the archive. */
    ARCHIVED,

    /** Something deleted for good. */
    DELETED,

    /** Something could not be done. */
    ERROR,

    /** A streak reached a milestone. */
    STREAK_MILESTONE,

    /** A badge earned. */
    BADGE_EARNED,

    /** A goal milestone reached. */
    MILESTONE_HIT,
}
