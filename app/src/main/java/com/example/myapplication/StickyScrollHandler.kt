package com.example.myapplication

import android.graphics.Rect
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import androidx.recyclerview.widget.RecyclerView
import com.example.myapplication.databinding.LayoutOverlayRedCellBinding
import kotlin.math.max

class StickyScrollHandler(
    private val recyclerView: RecyclerView,
    private val overlayBinding: LayoutOverlayRedCellBinding,
    private val topOffsetPx: Int = 0 // Optional offset if needed
) : ViewTreeObserver.OnPreDrawListener {

    private var activeAnchorView: View? = null
    
    // Track state when anchor is not visible
    private var isPipModeActive = false 
    
    private val overlayView = overlayBinding.redCellActor
    private val blackBackground = overlayBinding.blackBackground
    
    // Animation Constants
    private val pipWidthPercent = 0.45f // PIP is 45% of screen width

    init {
        // Register PreDraw listener for perfect frame synchronization
        overlayBinding.root.viewTreeObserver.addOnPreDrawListener(this)
        
        overlayBinding.root.visibility = View.VISIBLE
        overlayView.visibility = View.INVISIBLE 
        blackBackground.visibility = View.INVISIBLE
    }

    // Called directly by the ViewHolder when attached/detached
    fun attachAnchor(view: View) {
        activeAnchorView = view
        updateOverlay()
    }

    fun detachAnchor() {
        if (activeAnchorView != null) {
             val anchorCoords = IntArray(2)
             activeAnchorView!!.getLocationOnScreen(anchorCoords)
             val anchorBottom = anchorCoords[1] + activeAnchorView!!.height
             
             val overlayParent = overlayBinding.root as View
             val parentCoords = IntArray(2)
             overlayParent.getLocationOnScreen(parentCoords)
             val parentTop = parentCoords[1]
             
             // If the bottom of the anchor is near the top of the container, it went UP.
             if (anchorBottom <= parentTop + 200) { 
                 isPipModeActive = true
             } else {
                 isPipModeActive = false
             }
        }
        
        activeAnchorView = null
        updateOverlay()
    }

    override fun onPreDraw(): Boolean {
        updateOverlay()
        return true // Proceed with drawing
    }

    private fun updateOverlay() {
        val parentView = overlayBinding.root as View
        val parentWidth = parentView.width.toFloat()
        if (parentWidth == 0f) return 

        val anchor = activeAnchorView
        val maxAppHeight = (parentWidth * 9 / 16).toInt()

        if (anchor != null) {
            // === ANCHOR IS VISIBLE ===
            val anchorCoords = IntArray(2)
            anchor.getLocationOnScreen(anchorCoords)
            val anchorTop = anchorCoords[1]
            
            val parentCoords = IntArray(2)
            parentView.getLocationOnScreen(parentCoords)
            val parentTop = parentCoords[1]
            
            val relativeY = (anchorTop - parentTop).toFloat()
            
            if (relativeY >= 0) {
                // === INLINE MODE ===
                overlayView.visibility = View.VISIBLE
                blackBackground.visibility = View.INVISIBLE
                
                // Reset Transforms
                overlayView.scaleX = 1f
                overlayView.scaleY = 1f
                overlayView.translationY = relativeY
                overlayView.translationX = 0f
                
                // Ensure Full Size Layout
                if (overlayView.width != parentWidth.toInt() || overlayView.height != maxAppHeight) {
                    val params = overlayView.layoutParams
                    params.width = ViewGroup.LayoutParams.MATCH_PARENT
                    params.height = maxAppHeight
                    overlayView.layoutParams = params
                }
                
                isPipModeActive = false 
                
            } else {
                // === STICKY / SHRINK MODE ===
                overlayView.visibility = View.VISIBLE
                blackBackground.visibility = View.VISIBLE
                
                // Ensure Full Size Layout for Scaling
                if (overlayView.width != parentWidth.toInt() || overlayView.height != maxAppHeight) {
                    val params = overlayView.layoutParams
                    params.width = ViewGroup.LayoutParams.MATCH_PARENT
                    params.height = maxAppHeight
                    overlayView.layoutParams = params
                }
                
                // Ensure Black BG Full Size Layout
                if (blackBackground.height != maxAppHeight) {
                    val bParams = blackBackground.layoutParams
                    bParams.height = maxAppHeight
                    blackBackground.layoutParams = bParams
                }

                // Dynamic Shrink: Strictly 1:1 with scroll distance to keep bottom aligned
                val scrollPast = -relativeY
                val currentTheoreticalHeight = maxAppHeight - scrollPast
                
                // Calculate minimum PIP height (e.g. 45% width * 9/16)
                val minPipWidth = parentWidth * pipWidthPercent
                val minPipHeight = minPipWidth * 9 / 16
                
                // Clamp height: Don't get smaller than PIP size
                val targetHeight = max(currentTheoreticalHeight, minPipHeight)
                
                // Calculate Scale based on Height ratio
                val scale = targetHeight / maxAppHeight
                
                applyPipScale(scale, parentWidth)
                isPipModeActive = true 
            }
            
        } else {
            // === ANCHOR OFF-SCREEN ===
            if (isPipModeActive) {
                overlayView.visibility = View.VISIBLE
                blackBackground.visibility = View.VISIBLE
                
                // Ensure Layouts
                if (overlayView.width != parentWidth.toInt()) {
                    val params = overlayView.layoutParams
                    params.width = ViewGroup.LayoutParams.MATCH_PARENT
                    params.height = maxAppHeight
                    overlayView.layoutParams = params
                }
                 if (blackBackground.height != maxAppHeight) {
                    val bParams = blackBackground.layoutParams
                    bParams.height = maxAppHeight
                    blackBackground.layoutParams = bParams
                }
                
                // Keep at minimum scale
                val minPipWidth = parentWidth * pipWidthPercent
                val minPipHeight = minPipWidth * 9 / 16
                val minScale = minPipHeight / maxAppHeight
                
                applyPipScale(minScale, parentWidth)
            } else {
                overlayView.visibility = View.INVISIBLE
                blackBackground.visibility = View.INVISIBLE
            }
        }
    }
    
    private fun applyPipScale(scale: Float, parentWidth: Float) {
        // Pivot: Top Center
        overlayView.pivotX = parentWidth / 2f
        overlayView.pivotY = 0f
        
        // Apply Scale (GPU Accelerated)
        overlayView.scaleX = scale
        overlayView.scaleY = scale
        
        // Reset Translation (Pivot handles centering)
        overlayView.translationX = 0f
        overlayView.translationY = 0f
        
        // Black Background: Scale Y to match Red Cell height
        blackBackground.pivotY = 0f
        blackBackground.scaleY = scale
    }
}
