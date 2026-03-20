package com.momentum.app.ui.sound

import com.momentum.app.R

/**
 * Curated sound packs. Each pack maps every [SoundEvent] to a raw resource ID.
 *
 * @property label Display name shown in Settings.
 * @property sounds Map of event to raw resource ID.
 */
enum class SoundPack(val label: String, val sounds: Map<SoundEvent, Int>) {
    SOFT("Soft", mapOf(
        SoundEvent.TASK_COMPLETE to R.raw.soft_task_complete,
        SoundEvent.GOAL_LOGGED to R.raw.soft_goal_logged,
        SoundEvent.STREAK_MILESTONE to R.raw.soft_streak_milestone,
        SoundEvent.BADGE_EARNED to R.raw.soft_badge_earned,
        SoundEvent.MILESTONE_HIT to R.raw.soft_milestone_hit,
    )),
    PLAYFUL("Playful", mapOf(
        SoundEvent.TASK_COMPLETE to R.raw.playful_task_complete,
        SoundEvent.GOAL_LOGGED to R.raw.playful_goal_logged,
        SoundEvent.STREAK_MILESTONE to R.raw.playful_streak_milestone,
        SoundEvent.BADGE_EARNED to R.raw.playful_badge_earned,
        SoundEvent.MILESTONE_HIT to R.raw.playful_milestone_hit,
    )),
    MECHANICAL("Mechanical", mapOf(
        SoundEvent.TASK_COMPLETE to R.raw.mechanical_task_complete,
        SoundEvent.GOAL_LOGGED to R.raw.mechanical_goal_logged,
        SoundEvent.STREAK_MILESTONE to R.raw.mechanical_streak_milestone,
        SoundEvent.BADGE_EARNED to R.raw.mechanical_badge_earned,
        SoundEvent.MILESTONE_HIT to R.raw.mechanical_milestone_hit,
    ));
}
