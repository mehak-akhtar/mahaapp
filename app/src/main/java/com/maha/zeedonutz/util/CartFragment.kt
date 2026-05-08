package com.maha.zeedonutz.util

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.maha.zeedonutz.Adapter.CartAdapter
import com.maha.zeedonutz.Adapter.RecommendationAdapter
import com.maha.zeedonutz.Model.CartModel
import com.maha.zeedonutz.databinding.FragmentCartBinding
import com.maha.zeedonutz.repository.CartRepository
import com.maha.zeedonutz.repository.ProductRepository
import com.maha.zeedonutz.sharedpref.SharedPrefManager

class CartFragment : Fragment() {

    private var _binding: FragmentCartBinding? = null
    private val binding get() = _binding!!

    private lateinit var sharedPref: SharedPrefManager
    private val cartRepo = CartRepository()
    private val productRepo = ProductRepository()

    private val cartItems = mutableListOf<CartModel>()
    private lateinit var cartAdapter: CartAdapter

    private val DELIVERY_FEE = 50.0

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCartBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        sharedPref = SharedPrefManager(requireContext())

        binding.tvDeliveryCity.text = sharedPref.getDeliveryCity()

        binding.btnChangeLocation.setOnClickListener {
            startActivity(Intent(requireContext(), LocationPickerActivity::class.java))
        }

        setupRecyclerViews()
        fetchCart()
        fetchPopularItems()

        binding.btnCheckout.setOnClickListener {
            if (cartItems.isEmpty()) {
                Toast.makeText(requireContext(), "Cart is empty!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            var total = DELIVERY_FEE
            for (item in cartItems) total += item.totalPrice

            val intent = Intent(requireContext(), CheckoutActivity::class.java)
            intent.putExtra("TOTAL_AMOUNT", total)
            startActivity(intent)
        }
    }

    override fun onResume() {
        super.onResume()
        binding.tvDeliveryCity.text = sharedPref.getDeliveryCity()
    }

    private fun setupRecyclerViews() {
        cartAdapter = CartAdapter(
            cartList = cartItems,
            onIncreaseClick = { item -> handleQuantityChange(item, true) },
            onDecreaseClick = { item -> handleQuantityChange(item, false) }
        )
        binding.rvCartItems.layoutManager = LinearLayoutManager(requireContext())
        binding.rvCartItems.adapter = cartAdapter

        binding.rvPopularItems.layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
    }

    private fun fetchPopularItems() {
        productRepo.getAllProducts { isSuccess, productList, errorMsg ->
            if (isSuccess && productList != null) {
                val popularList = productList.take(5)
                val recommendationAdapter = RecommendationAdapter(popularList) { product ->
                    val intent = Intent(requireContext(), ProductDetailsActivity::class.java)
                    intent.putExtra("PRODUCT_DATA", product)
                    startActivity(intent)
                }
                binding.rvPopularItems.adapter = recommendationAdapter
            }
        }
    }

    // 🔴 UPDATED: Use cartItemId for updates
    private fun handleQuantityChange(item: CartModel, isIncrease: Boolean) {
        val userId = sharedPref.getUserId() ?: return

        if (isIncrease) {
            item.quantity += 1
            item.totalPrice = item.price * item.quantity
            updateCartInDb(userId, item)
        } else {
            if (item.quantity > 1) {
                item.quantity -= 1
                item.totalPrice = item.price * item.quantity
                updateCartInDb(userId, item)
            } else {
                deleteItem(item)
            }
        }
    }

    private fun updateCartInDb(userId: String, item: CartModel) {
        cartRepo.updateCartItemQuantity(userId, item.cartItemId, item.quantity, item.totalPrice) { isSuccess, _ ->
            if (isSuccess) {
                cartAdapter.notifyDataSetChanged()
                updateUI()
            }
        }
    }

    private fun fetchCart() {
        val userId = sharedPref.getUserId() ?: return

        cartRepo.getCartItems(userId) { isSuccess, list, errorMsg ->
            if (isSuccess && list != null) {
                cartItems.clear()
                cartItems.addAll(list)
                cartAdapter.notifyDataSetChanged()
                updateUI()
            } else {
                Toast.makeText(requireContext(), "Failed to load cart: $errorMsg", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun deleteItem(item: CartModel) {
        val userId = sharedPref.getUserId() ?: return

        cartRepo.removeCartItem(userId, item.cartItemId) { isSuccess, errorMsg ->
            if (isSuccess) {
                cartItems.remove(item)
                cartAdapter.notifyDataSetChanged()
                updateUI()
                Toast.makeText(requireContext(), "${item.name} removed", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(requireContext(), "Error: $errorMsg", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun updateUI() {
        if (cartItems.isEmpty()) {
            binding.tvEmptyCart.visibility = View.VISIBLE
            binding.rvCartItems.visibility = View.GONE
            binding.tvSubtotal.text = "Rs. 0.00"
            binding.tvDeliveryFee.text = "Rs. 0.00"
            binding.tvSummaryGrandTotal.text = "Rs. 0.00"
            binding.tvFooterTotal.text = "Rs. 0.00"
            binding.btnCheckout.isEnabled = false
        } else {
            binding.tvEmptyCart.visibility = View.GONE
            binding.rvCartItems.visibility = View.VISIBLE
            binding.btnCheckout.isEnabled = true

            var subTotal = 0.0
            for (item in cartItems) {
                subTotal += item.totalPrice
            }

            val grandTotal = subTotal + DELIVERY_FEE

            binding.tvSubtotal.text = String.format("Rs. %.2f", subTotal)
            binding.tvDeliveryFee.text = String.format("Rs. %.2f", DELIVERY_FEE)
            binding.tvSummaryGrandTotal.text = String.format("Rs. %.2f", grandTotal)
            binding.tvFooterTotal.text = String.format("Rs. %.2f", grandTotal)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}