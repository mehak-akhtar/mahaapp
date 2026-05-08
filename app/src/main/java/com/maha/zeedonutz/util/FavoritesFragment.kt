package com.maha.zeedonutz.util



import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.GridLayoutManager
import com.maha.zeedonutz.Adapter.RecommendationAdapter
import com.maha.zeedonutz.databinding.FragmentFavoritesBinding
import com.maha.zeedonutz.repository.FavoritesRepository
import com.maha.zeedonutz.sharedpref.SharedPrefManager

class FavoritesFragment : Fragment() {

    private var _binding: FragmentFavoritesBinding? = null
    private val binding get() = _binding!!

    private val favRepo = FavoritesRepository()
    private lateinit var sharedPref: SharedPrefManager

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentFavoritesBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        sharedPref = SharedPrefManager(requireContext())
        fetchFavorites()
    }

    private fun fetchFavorites() {
        val userId = sharedPref.getUserId() ?: return

        favRepo.getFavorites(userId) { isSuccess, list ->
            if (isSuccess && list != null) {
                if (list.isEmpty()) {
                    binding.tvEmpty.visibility = View.VISIBLE
                } else {
                    val adapter = RecommendationAdapter(list) { product ->
                        val intent = Intent(requireContext(), ProductDetailsActivity::class.java)
                        intent.putExtra("PRODUCT_DATA", product)
                        startActivity(intent)
                    }
                    binding.rvFavorites.layoutManager = GridLayoutManager(requireContext(), 2)
                    binding.rvFavorites.adapter = adapter
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}