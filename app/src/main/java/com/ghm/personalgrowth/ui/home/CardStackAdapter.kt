package com.ghm.personalgrowth.ui.home

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.ghm.personalgrowth.R

data class OfferCard(
    val title: String,
    val details: String,
    val price: String,
    val loadPrice: String,
    val tax: String,
    val imageRes: Int
)

class CardStackAdapter(
    private val offers: List<OfferCard>,
    private val onCardClick: (OfferCard) -> Unit
) : RecyclerView.Adapter<CardStackAdapter.CardViewHolder>() {

    class CardViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val title: TextView = view.findViewById(R.id.offerTitle)
        val details: TextView = view.findViewById(R.id.offerDetails)
        val price: TextView = view.findViewById(R.id.offerPrice)
        val loadPrice: TextView = view.findViewById(R.id.offerLoadPrice)
        val tax: TextView = view.findViewById(R.id.offerTax)
        val image: ImageView = view.findViewById(R.id.offerImage)
        val buyButton: androidx.appcompat.widget.AppCompatButton = view.findViewById(R.id.buyButton)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CardViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_offer_card, parent, false)
        return CardViewHolder(view)
    }

    override fun onBindViewHolder(holder: CardViewHolder, position: Int) {
        val offer = offers[position]
        
        holder.title.text = offer.title
        holder.details.text = offer.details
        holder.price.text = offer.price
        holder.loadPrice.text = offer.loadPrice
        holder.tax.text = offer.tax
        holder.image.setImageResource(offer.imageRes)
        
        holder.buyButton.setOnClickListener {
            onCardClick(offer)
        }
    }

    override fun getItemCount(): Int = offers.size
}
