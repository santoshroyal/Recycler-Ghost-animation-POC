package com.example.myapplication

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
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

        // Initialize the Single Sticky Handler
        stickyScrollHandler = StickyScrollHandler(
            overlayBinding,
            binding.tabLayout
        )

        val adapter = ViewPagerAdapter(this)
        binding.viewPager.adapter = adapter

        TabLayoutMediator(binding.tabLayout, binding.viewPager) { tab, position ->
            tab.text = "Tab ${position + 1}"
        }.attach()
    }

    fun updateAnchor(view: View, isAttached: Boolean) {
        if (isAttached) {
            stickyScrollHandler?.attachAnchor(view)
        } else {
            stickyScrollHandler?.detachAnchor()
        }
    }
}