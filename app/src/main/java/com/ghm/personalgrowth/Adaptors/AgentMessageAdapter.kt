package com.ghm.personalgrowth.Adaptors

import android.view.Gravity
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.ghm.personalgrowth.R
import com.ghm.personalgrowth.agent.AgentUiMessage
import com.ghm.personalgrowth.databinding.ItemAgentMessageBinding
import com.ghm.personalgrowth.ui.PgColors

class AgentMessageAdapter : ListAdapter<AgentUiMessage, AgentMessageAdapter.Holder>(Diff) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val binding = ItemAgentMessageBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return Holder(binding)
    }

    override fun onBindViewHolder(holder: Holder, position: Int) {
        holder.bind(getItem(position))
    }

    class Holder(private val binding: ItemAgentMessageBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: AgentUiMessage) {
            binding.messageText.text = item.text
            val user = item.role == "user"
            val params = binding.bubble.layoutParams as FrameLayout.LayoutParams
            params.gravity = if (user) Gravity.END else Gravity.START
            binding.bubble.layoutParams = params
            binding.bubble.setCardBackgroundColor(if (user) PgColors.softBlueFill else PgColors.surface)
            binding.messageText.setTextColor(PgColors.navy)
        }
    }

    private object Diff : DiffUtil.ItemCallback<AgentUiMessage>() {
        override fun areItemsTheSame(oldItem: AgentUiMessage, newItem: AgentUiMessage) = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: AgentUiMessage, newItem: AgentUiMessage) = oldItem == newItem
    }
}
