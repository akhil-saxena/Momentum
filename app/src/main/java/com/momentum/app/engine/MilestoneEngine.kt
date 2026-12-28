package com.momentum.app.engine

import com.momentum.app.data.model.MilestoneEntity
import com.momentum.app.data.model.MilestoneHealth
import com.momentum.app.data.model.ProjectEntity
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlin.math.max

/**
 * Pure Kotlin engine that evaluates milestone status and computes milestone health.
 *
 * Milestones are intermediate checkpoints within a project. Each has a target expressed
 * as either an absolute unit count or a percentage of the project's total target, plus
 * an optional deadline date. This engine determines which milestones have been completed,
 * which have been missed, and how much daily effort is needed to hit upcoming ones.
 */
object MilestoneEngine {

    private val dateFmt = DateTimeFormatter.ISO_LOCAL_DATE

    /**
     * Result of evaluating all milestones for a project.
     *
     * @property milestones The full list of milestones with updated statuses (completed/missed/pending).
     * @property justCompleted True if at least one milestone transitioned to "completed" in this evaluation.
     */
    data class EvalResult(
        val milestones: List<MilestoneEntity>,
        val justCompleted: Boolean,
    )

    /**
     * Evaluates all milestones for a project and updates their statuses.
     *
     * For each pending milestone:
     * - If `totalLogged` meets or exceeds the milestone's target, it is marked **completed**.
     * - If the milestone's deadline has passed without completion, it is marked **missed**.
     * - Otherwise it remains **pending**.
     *
     * Milestone targets can be specified as absolute units ([MilestoneEntity.targetUnits])
     * or as a percentage of the project's total target ([MilestoneEntity.targetPercent]).
     *
     * @param milestones All milestones for the project (any status).
     * @param totalLogged Cumulative amount logged for the project to date.
     * @param project The parent project entity (used to resolve percent-based targets).
     * @param todayStr ISO-8601 date string representing today (injectable for testing).
     * @return An [EvalResult] with updated milestones and a flag indicating if any were just completed.
     */
    fun evaluate(
        milestones: List<MilestoneEntity>,
        totalLogged: Double,
        project: ProjectEntity,
        todayStr: String = LocalDate.now().format(dateFmt),
    ): EvalResult {
        var justCompleted = false
        val updated = milestones.map { m ->
            if (m.status != "pending") return@map m

            // Resolve the milestone target: prefer percent-based (relative to project total), fall back to absolute units
            val mTarget = if (m.targetPercent != null && (project.totalTarget ?: 0.0) > 0) {
                project.totalTarget!! * (m.targetPercent / 100.0)
            } else {
                m.targetUnits ?: 0.0
            }

            // A milestone with no resolvable target (percent set on a project with no total, or
            // neither field populated) resolves to 0. Treating that as "reached" marked it
            // completed on sight and fired the celebration confetti, so leave it pending.
            if (mTarget <= 0.0) return@map m

            when {
                totalLogged >= mTarget -> {
                    justCompleted = true
                    m.copy(status = "completed")
                }
                // Milestone deadline has passed without reaching the target
                m.date.isNotBlank() && ChronoUnit.DAYS.between(
                    LocalDate.parse(m.date, dateFmt),
                    LocalDate.parse(todayStr, dateFmt),
                ) > 0 -> {
                    m.copy(status = "missed")
                }
                else -> m
            }
        }

        return EvalResult(updated, justCompleted)
    }

    /**
     * Computes the health/progress snapshot for a single milestone.
     *
     * Calculates how much work has been done toward the milestone's target, how many
     * days remain until its deadline, and the required daily pace to finish on time.
     *
     * @param milestone The milestone to evaluate.
     * @param totalTarget The project's overall total target (used to resolve percent-based milestone targets).
     * @param totalLogged Cumulative amount logged for the project to date.
     * @param todayStr ISO-8601 date string representing today.
     * @return A [MilestoneHealth] with target amounts, current progress, days left, and required daily pace.
     */
    fun computeHealth(
        milestone: MilestoneEntity,
        totalTarget: Double,
        totalLogged: Double,
        todayStr: String = LocalDate.now().format(dateFmt),
    ): MilestoneHealth {
        val targetAmount = if (milestone.targetPercent != null && totalTarget > 0) {
            totalTarget * (milestone.targetPercent / 100.0)
        } else {
            milestone.targetUnits ?: 0.0
        }

        val currentPercent = if (targetAmount > 0) (totalLogged / targetAmount) * 100.0 else 0.0
        val daysLeft = if (milestone.date.isNotBlank()) max(
            ChronoUnit.DAYS.between(
                LocalDate.parse(todayStr, dateFmt),
                LocalDate.parse(milestone.date, dateFmt),
            ), 0
        ) else 0L
        val remaining = max(targetAmount - totalLogged, 0.0)
        val requiredPerDay = if (daysLeft > 0) remaining / daysLeft else remaining

        return MilestoneHealth(
            milestone = milestone,
            targetAmount = targetAmount,
            currentAmount = totalLogged,
            targetPercent = 100.0,
            currentPercent = minOf(currentPercent, 100.0),
            daysLeft = daysLeft,
            requiredPerDay = requiredPerDay,
        )
    }
}
