package com.example.myapplication

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.myapplication.databinding.FragmentTabBinding
import androidx.recyclerview.widget.DividerItemDecoration

class TabFragment : Fragment() {

    private var _binding: FragmentTabBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTabBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Create a list with a "RED_CELL" at index 3
        val items = ArrayList<String>()
        for (i in 0..20) {
            if (i == 3) {
                items.add("RED_CELL")
            } else {
                items.add("Headline Item $i: Lorem ipsum dolor sit amet")
            }
        }

        // Pass the anchor state callback
        val adapter = RecyclerAdapter(items) { view, isAttached ->
            (activity as? MainActivity)?.updateAnchor(view, isAttached)
        }

        binding.recyclerView.layoutManager = LinearLayoutManager(context)
        binding.recyclerView.addItemDecoration(
            DividerItemDecoration(context, DividerItemDecoration.VERTICAL)
        )
        binding.recyclerView.adapter = adapter
        
        // Setup Swipe Refresh
        binding.swipeRefreshLayout.setOnRefreshListener {
            // Simulate network delay of 2 seconds
            binding.swipeRefreshLayout.postDelayed({
                binding.swipeRefreshLayout.isRefreshing = false
            }, 2000)
        }

        // Connect to MainActivity's Sticky Handler
        (activity as? MainActivity)?.setupSync(binding.recyclerView)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}