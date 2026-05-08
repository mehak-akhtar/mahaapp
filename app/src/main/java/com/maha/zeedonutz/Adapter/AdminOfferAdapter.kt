package com.maha.zeedonutz.Adapter

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.maha.zeedonutz.Model.OfferModel
import com.maha.zeedonutz.R

class AdminOfferAdapter (
    private var offers: List<OfferModel>,
    private val onEndClicked: (OfferModel) -> Unit,
    private val onDeleteClicked: (OfferModel) -> Unit
) : RecyclerView.Adapter<AdminOfferAdapter.OfferViewHolder>() {

    class OfferViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvTitle: TextView = view.findViewById(R.id.tvOfferTitle)
        val tvProduct: TextView = view.findViewById(R.id.tvProductName)
        val tvDiscount: TextView = view.findViewById(R.id.tvDiscount)
        val tvStatus: TextView = view.findViewById(R.id.tvStatus)
        val btnEnd: Button = view.findViewById(R.id.btnEndOffer)
        val btnDelete: Button = view.findViewById(R.id.btnDeleteOffer)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): OfferViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_admin_offer, parent, false)
        return OfferViewHolder(view)
    }

    override fun onBindViewHolder(holder: OfferViewHolder, position: Int) {
        val offer = offers[position]
        holder.tvTitle.text = offer.title
        holder.tvProduct.text = "Product: ${offer.productName}"
        holder.tvDiscount.text = "Discount: ${offer.discount}%"

        // 🔴 CHANGED HERE: Using 'offerActive' instead of 'isActive'
        if (offer.offerActive && offer.endTime > System.currentTimeMillis()) {
            holder.tvStatus.text = "Status: Active"
            holder.tvStatus.setTextColor(Color.parseColor("#4CAF50"))
            holder.btnEnd.isEnabled = true
            holder.btnEnd.alpha = 1.0f // Full color
        } else {
            holder.tvStatus.text = "Status: Ended / Expired"
            holder.tvStatus.setTextColor(Color.RED)
            holder.btnEnd.isEnabled = false
            holder.btnEnd.alpha = 0.5f // Greyed out visually
        }

        holder.btnEnd.setOnClickListener { onEndClicked(offer) }
        holder.btnDelete.setOnClickListener { onDeleteClicked(offer) }
    }

    override fun getItemCount() = offers.size

    fun updateList(newList: List<OfferModel>) {
        offers = newList
        notifyDataSetChanged()
    }
}