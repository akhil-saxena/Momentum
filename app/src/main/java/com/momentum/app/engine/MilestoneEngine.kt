package com.momentum.app.engine

import com.momentum.app.data.model.MilestoneEntity
import com.momentum.app.data.model.MilestoneHealth
import com.momentum.app.data.model.ProjectEntity
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlin.math.max

object MilestoneEngine {

    private val dateFmt = DateTimeFormatter.ISO_LOCAL_DATE

    data class EvalResult(
        val milestones: List<MilestoneEntity>,
        val justCompleted: Boolean,
    )

    fun evaluate(
        milestones: List<MilestoneEntity>,
        totalLogged: Double,
        project: ProjectEntity,
        todayStr: String = LocalDate.now().format(dateFmt),
    ): EvalResult {
        var justCompleted = false
        val updated = milestones.map { m ->
            if (m.status != "pending") return@map m

            val mTarget = if (m.targetPercent != null && (project.totalTarget ?: 0.0) > 0) {
                project.totalTarget!! * (m.targetPercent / 100.0)
            } else {
                m.targetUnits ?: 0.0
            }

            when {
                totalLogged >= mTarget -> {
                    justCompleted = true
                    m.copy(status = "completed")
                }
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
