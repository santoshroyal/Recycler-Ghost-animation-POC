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
import com.example.myapplication.databinding.LayoutOverlayRedCellBinding
import com.google.android.material.tabs.TabLayout

class TabFragment : Fragment() {

    private var _binding: FragmentTabBinding? = null
    private val binding get() = _binding!!

    // Fragment-scoped handler
    private var stickyScrollHandler: StickyScrollHandler? = null
    private var overlayBinding: LayoutOverlayRedCellBinding? = null

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTabBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Initialize overlay and handler
        overlayBinding = LayoutOverlayRedCellBinding.inflate(
            layoutInflater,
            binding.overlayContainer,
            true
        )

        val tabLayout = requireActivity().findViewById<TabLayout>(R.id.tabLayout)

        stickyScrollHandler = StickyScrollHandler(
            overlayBinding!!,
            tabLayout
        )

        // Create a list with RED_CELL every 10 items starting at position 5
        val items = ArrayList<String>()
        for (i in 0..50) {
            if (i == 5) {
                items.add("RED_CELL")
            } else {
                items.add("Headline Item $i: Lorem ipsum dolor sit amet")
            }
        }

        // Pass the anchor state callback
        val adapter = RecyclerAdapter(items) { view, isAttached ->
            handleAnchorStateChange(view, isAttached)
        }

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

    private fun handleAnchorStateChange(view: View, isAttached: Boolean) {
        if (isAttached) {
            stickyScrollHandler?.attachAnchor(view)
        } else {
            stickyScrollHandler?.detachAnchor()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()

        // Cleanup handler to prevent memory leaks
        stickyScrollHandler?.cleanup()
        stickyScrollHandler = null
        overlayBinding = null

        _binding = null
    }
}