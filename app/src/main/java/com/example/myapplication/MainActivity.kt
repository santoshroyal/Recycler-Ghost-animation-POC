package com.example.myapplication

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.RecyclerView
import com.example.myapplication.databinding.ActivityMainBinding
import com.example.myapplication.databinding.LayoutOverlayRedCellBinding
import com.google.android.material.tabs.TabLayoutMediator

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private var stickyScrollHandler: StickyScrollHandler? = null
    private lateinit var overlayBinding: LayoutOverlayRedCellBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)

        // Initialize Overlay
        overlayBinding = LayoutOverlayRedCellBinding.inflate(layoutInflater, binding.overlayContainer, true)
        binding.overlayContainer.visibility = View.VISIBLE

        val adapter = ViewPagerAdapter(this)
        binding.viewPager.adapter = adapter

        TabLayoutMediator(binding.tabLayout, binding.viewPager) { tab, position ->
            tab.text = "Tab ${position + 1}"
        }.attach()
    }

    fun setupSync(recyclerView: RecyclerView) {
        val topOffset = binding.appBarLayout.height 
        
        stickyScrollHandler = StickyScrollHandler(
            recyclerView,
            overlayBinding,
            binding.tabLayout
        )
    }

    fun updateAnchor(view: View, isAttached: Boolean) {
        if (isAttached) {
            stickyScrollHandler?.attachAnchor(view)
        } else {
            stickyScrollHandler?.detachAnchor()
        }
    }
}
