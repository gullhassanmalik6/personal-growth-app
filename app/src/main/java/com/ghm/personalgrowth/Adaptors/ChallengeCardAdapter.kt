package com.ghm.personalgrowth.Adaptors

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.ghm.personalgrowth.Database.ChallengeStatus
import com.ghm.personalgrowth.R
import com.ghm.personalgrowth.challenges.ChallengeLabels
import com.ghm.personalgrowth.challenges.ChallengeLibraryItem
import com.ghm.personalgrowth.challenges.ChallengeSummary
import com.ghm.personalgrowth.databinding.ItemChallengeCardBinding

/** Display model shared by library cards and active-challenge cards. */
data class ChallengeCardItem(
    /** Stable key, e.g. "template:hydration" or "user:12". */
    val key: String,
    val title: String,
    val meta: String,
    val description: String,
    val badge: String? = null,
    /** Null hides the progress bar. */
    val progressPercent: Int? = null,
    val progressText: String? = null,
    /** Template id (library) or null. */
    val templateId: String? = null,
    /** User challenge id (active) or null. */
    val userChallengeId: Long? = null
)

/** Builders that turn repository models into [ChallengeCardItem]s. */
object ChallengeCardItems {

    fun fromLibrary(context: Context, item: ChallengeLibraryItem): ChallengeCardItem {
        val t = item.template
        return ChallengeCardItem(
            key = "template:${t.id}",
            title = t.title,
            meta = ChallengeLabels.meta(context, t.category, t.durationDays, t.difficulty),
            description = t.description,
            badge = if (item.ongoingChallengeId != null) {
                context.getString(R.string.challenge_badge_active)
            } else null,
            templateId = t.id,
            userChallengeId = item.ongoingChallengeId
        )
    }

    fun fromSummary(context: Context, summary: ChallengeSummary): ChallengeCardItem {
        val c = summary.challenge
        val paused = c.status == ChallengeStatus.PAUSED
        return ChallengeCardItem(
            key = "user:${c.id}",
            title = c.title,
            meta = context.getString(
                R.string.challenge_meta_format,
                ChallengeLabels.category(context, c.category),
                context.getString(R.string.challenge_duration_days, c.durationDays),
                context.resources.getQuantityString(
                    R.plurals.challenge_days_left, summary.daysRemaining, summary.daysRemaining
                )
            ),
            description = summary.template?.checkInPrompt.orEmpty(),
            badge = if (paused) context.getString(R.string.challenge_badge_paused) else null,
            progressPercent = summary.progressPercent,
            progressText = if (paused) {
                context.getString(R.string.challenge_card_paused_progress, summary.progressPercent)
            } else {
                context.getString(
                    R.string.challenge_card_progress,
                    summary.currentDay.coerceAtLeast(1),
                    c.durationDays,
                    summary.progressPercent
                )
            },
            templateId = c.templateId,
            userChallengeId = c.id
        )
    }
}

class ChallengeCardAdapter(
    private val onClick: (ChallengeCardItem) -> Unit
) : ListAdapter<ChallengeCardItem, ChallengeCardAdapter.Holder>(Diff) {

    class Holder(val binding: ItemChallengeCardBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val binding = ItemChallengeCardBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return Holder(binding)
    }

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val item = getItem(position)
        val b = holder.binding
        b.challengeTitle.text = item.title
        b.challengeMeta.text = item.meta
        b.challengeDescription.text = item.description
        b.challengeDescription.visibility = if (item.description.isBlank()) View.GONE else View.VISIBLE

        b.challengeBadge.visibility = if (item.badge == null) View.GONE else View.VISIBLE
        b.challengeBadge.text = item.badge

        val percent = item.progressPercent
        b.challengeProgress.visibility = if (percent == null) View.GONE else View.VISIBLE
        b.challengeProgress.progress = percent ?: 0
        b.challengeProgressText.visibility = if (item.progressText == null) View.GONE else View.VISIBLE
        b.challengeProgressText.text = item.progressText

        b.challengeCard.setOnClickListener { onClick(item) }
    }

    private object Diff : DiffUtil.ItemCallback<ChallengeCardItem>() {
        override fun areItemsTheSame(old: ChallengeCardItem, new: ChallengeCardItem) = old.key == new.key
        override fun areContentsTheSame(old: ChallengeCardItem, new: ChallengeCardItem) = old == new
    }
}
