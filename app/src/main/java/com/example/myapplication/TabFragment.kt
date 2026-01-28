package com.example.myapplication

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.myapplication.databinding.FragmentTabBinding
import androidx.recyclerview.widget.DividerItemDecoration
import com.google.android.material.tabs.TabLayout

class TabFragment : Fragment() {

    private var _binding: FragmentTabBinding? = null
    private val binding get() = _binding!!

    // Fragment-scoped handler
    private var stickyScrollHandler: StickyScrollHandler? = null

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTabBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val tabLayout = requireActivity().findViewById<TabLayout>(R.id.tabLayout)

        // Initialize handler with container and inflater for dynamic overlay creation
        stickyScrollHandler = StickyScrollHandler(
            binding.overlayContainer,
            tabLayout,
            layoutInflater
        )

        // Set up PIP close listener for any fragment-level cleanup
        stickyScrollHandler?.setOnPipClosedListener {
            // Optional: any fragment-level cleanup when PIP is closed
        }

        // Create a list with RED_CELL at positions 5, 15, and 25
        val items = ArrayList<String>()
        val redCellPositions = setOf(5, 15, 25)
        for (i in 0..50) {
            if (i in redCellPositions) {
                items.add("RED_CELL")
            } else {
                items.add("Headline Item $i: Lorem ipsum dolor sit amet")
            }
        }

        // First RED_CELL position (for auto PIP-eligibility)
        val firstRedCellPosition = redCellPositions.min()

        // Pass the anchor state callback, click callback, and removal callback
        val adapter = RecyclerAdapter(
            items,
            onAnchorStateChanged = { anchorView, isAttached, position ->
                handleAnchorStateChange(anchorView, isAttached, position, position == firstRedCellPosition)
            },
            onAnchorClicked = { _, position ->
                // When user clicks a RED_CELL, make it PIP-eligible
                stickyScrollHandler?.setPipEligible(position)
            },
            onItemRemoved = { removedPosition ->
                stickyScrollHandler?.onItemRemoved(removedPosition)
            }
        )

        binding.recyclerView.layoutManager = LinearLayoutManager(context)
        binding.recyclerView.addItemDecoration(
            DividerItemDecoration(context, DividerItemDecoration.VERTICAL)
        )
        binding.recyclerView.adapter = adapter

        // Track scroll direction for PIP detection
        binding.recyclerView.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                stickyScrollHandler?.onScroll(dy)
            }
        })

        // Setup Swipe Refresh
        binding.swipeRefreshLayout.setOnRefreshListener {
            // Simulate network delay of 2 seconds
            binding.swipeRefreshLayout.postDelayed({
                binding.swipeRefreshLayout.isRefreshing = false
            }, 2000)
        }
    }

    private fun handleAnchorStateChange(anchorView: View, isAttached: Boolean, position: Int, isFirstCell: Boolean) {
        if (isAttached) {
            stickyScrollHandler?.attachAnchor(anchorView, position, isFirstCell)
        } else {
            stickyScrollHandler?.detachAnchor(position)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()

        // Cleanup handler to prevent memory leaks
        stickyScrollHandler?.cleanup()
        stickyScrollHandler = null

        _binding = null
    }
}
