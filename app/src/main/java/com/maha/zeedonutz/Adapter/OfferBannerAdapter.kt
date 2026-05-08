// Adapter/OfferBannerAdapter.kt
package com.maha.zeedonutz.Adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.maha.zeedonutz.Model.OfferModel
import com.maha.zeedonutz.R

class OfferBannerAdapter(
    private var offers: List<OfferModel>,
    private val onOfferClick: (OfferModel) -> Unit
) : RecyclerView.Adapter<OfferBannerAdapter.BannerViewHolder>() {

    class BannerViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val ivImage: ImageView = view.findViewById(R.id.ivOfferImage)
        val tvTitle: TextView = view.findViewById(R.id.tvOfferTitle)
        val tvDetails: TextView = view.findViewById(R.id.tvOfferDetails)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BannerViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_offer_banner, parent, false)
        return BannerViewHolder(view)
    }

    override fun onBindViewHolder(holder: BannerViewHolder, position: Int) {
        val offer = offers[position]
        holder.tvTitle.text = offer.title

        // 🔴 Show combo products or single product
        val productText = if (offer.isCombo) {
            "Products: ${offer.productNames.joinToString(", ")}"
        } else {
            offer.productName.ifEmpty { "Specific product" }
        }

        val priceText = if (offer.comboPrice != null && offer.comboPrice > 0) {
            "Combo price: ₹${offer.comboPrice}"
        } else {
            "Flat ${offer.discount}% off"
        }

        holder.tvDetails.text = "$priceText\n$productText"

        if (offer.imageUrl.isNotEmpty()) {
            Glide.with(holder.itemView.context).load(offer.imageUrl).into(holder.ivImage)
        }

        holder.itemView.setOnClickListener { onOfferClick(offer) }
    }

    override fun getItemCount() = offers.size

    fun updateOffers(newOffers: List<OfferModel>) {
        offers = newOffers
        notifyDataSetChanged()
    }
}