package com.maha.zeedonutz.util



import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.maha.zeedonutz.Adapter.AdminOrderAdapter
import com.maha.zeedonutz.Model.OrderModel

import com.maha.zeedonutz.databinding.FragmentAdminOrdersBinding

import com.maha.zeedonutz.repository.OrderRepository

import android.text.Editable
import android.text.TextWatcher
import com.maha.zeedonutz.R


class AdminOrdersFragment : Fragment() {

    private var _binding: FragmentAdminOrdersBinding? = null
    private val binding get() = _binding!!

    private val orderRepo = OrderRepository()

    // We keep the FULL list from Firebase, and a FILTERED list for the screen
    private val fullOrderList = mutableListOf<OrderModel>()
    private val filteredOrderList = mutableListOf<OrderModel>()

    private lateinit var adapter: AdminOrderAdapter
    private var currentStatusFilter = "All"
    private var currentSearchQuery = ""

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAdminOrdersBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecyclerView()
        setupSearchAndFilters()
        fetchOrders()
    }

    private fun setupRecyclerView() {
        adapter = AdminOrderAdapter(filteredOrderList) { order ->
            // Instead of opening a dialog, we now route to the massive Order Details Screen!
            // TODO: We will create AdminOrderDetailsActivity in Step 2
            val intent = Intent(requireContext(), AdminOrderDetailsActivity::class.java)
            intent.putExtra("ORDER_ID", order.orderId)
            startActivity(intent)
        }
        binding.rvAdminOrders.layoutManager = LinearLayoutManager(requireContext())
        binding.rvAdminOrders.adapter = adapter
    }

    private fun setupSearchAndFilters() {
        // 1. Search Bar Logic
        binding.etSearchOrders.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                currentSearchQuery = s.toString().trim()
                applyFilters()
            }
        })

        // 2. Status Chips Logic
        binding.chipGroupStatus.setOnCheckedStateChangeListener { _, checkedIds ->
            currentStatusFilter = when (checkedIds.firstOrNull()) {
                R.id.chipPending -> "Pending"
                R.id.chipPreparing -> "Preparing"
                R.id.chipDelivered -> "Delivered"
                else -> "All"
            }
            applyFilters()
        }
    }

    private fun fetchOrders() {
        binding.progressBar.visibility = View.VISIBLE
        orderRepo.getAllOrders { isSuccess, list, errorMsg ->
            binding.progressBar.visibility = View.GONE
            if (isSuccess && list != null) {
                fullOrderList.clear()
                fullOrderList.addAll(list)
                updateSummaryCards()
                applyFilters() // Apply any active filters right away
            } else {
                Toast.makeText(requireContext(), "Failed: $errorMsg", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun updateSummaryCards() {
        val total = fullOrderList.size
        val pending = fullOrderList.count { it.status.equals("Pending", ignoreCase = true) }
        val completed = fullOrderList.count { it.status.equals("Delivered", ignoreCase = true) }

        binding.tvTotalOrders.text = total.toString()
        binding.tvPendingOrders.text = pending.toString()
        binding.tvCompletedOrders.text = completed.toString()
    }

    private fun applyFilters() {
        filteredOrderList.clear()

        for (order in fullOrderList) {
            // Check Status Filter
            val matchesStatus = currentStatusFilter == "All" || order.status.equals(currentStatusFilter, ignoreCase = true)

            // Check Search Query (matches ID or Customer Name)
            val matchesSearch = currentSearchQuery.isEmpty() ||
                    order.orderId.contains(currentSearchQuery, ignoreCase = true) ||
                    order.customerName.contains(currentSearchQuery, ignoreCase = true)

            if (matchesStatus && matchesSearch) {
                filteredOrderList.add(order)
            }
        }

        adapter.notifyDataSetChanged()
    }

    override fun onResume() {
        super.onResume()
        // Refresh orders when we come back from the Details screen!
        fetchOrders()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}