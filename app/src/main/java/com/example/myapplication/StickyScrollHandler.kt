package com.example.myapplication

import android.graphics.Rect
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import androidx.recyclerview.widget.RecyclerView
import com.example.myapplication.databinding.LayoutOverlayRedCellBinding
import kotlin.math.max

class StickyScrollHandler(
    private val overlayBinding: LayoutOverlayRedCellBinding,
    private val stickyHeaderView: View // The view we want to stick below (TabLayout)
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
             
             // Use Sticky Header bottom as the top boundary
             val headerCoords = IntArray(2)
             stickyHeaderView.getLocationOnScreen(headerCoords)
             val stickyThresholdY = headerCoords[1] + stickyHeaderView.height
             
             // If the bottom of the anchor is near the sticky threshold, it went UP.
             if (anchorBottom <= stickyThresholdY + 200) { 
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
            // === CALCULATE COORDINATES ===
            val anchorCoords = IntArray(2)
            anchor.getLocationOnScreen(anchorCoords)
            val anchorTop = anchorCoords[1]
            
            val parentCoords = IntArray(2)
            parentView.getLocationOnScreen(parentCoords)
            val parentTop = parentCoords[1]
            
            // Get Sticky Header (Tab Layout) Bottom Position
            val headerCoords = IntArray(2)
            stickyHeaderView.getLocationOnScreen(headerCoords)
            val stickyThresholdY = headerCoords[1] + stickyHeaderView.height
            
            // Calculate Y relative to the Parent
            val anchorRelativeY = (anchorTop - parentTop).toFloat()
            val stickyRelativeY = (stickyThresholdY - parentTop).toFloat()
            
            // Check if Anchor is below the Sticky Threshold
            // If anchorTop >= stickyThresholdY, we are Inline.
            
            if (anchorTop >= stickyThresholdY) {
                // === INLINE MODE ===
                overlayView.visibility = View.VISIBLE
                blackBackground.visibility = View.INVISIBLE
                
                // Reset Transforms
                overlayView.scaleX = 1f
                overlayView.scaleY = 1f
                overlayView.translationY = anchorRelativeY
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

                // Scroll Past is how far the anchor has moved ABOVE the threshold
                val scrollPast = stickyThresholdY - anchorTop
                val currentTheoreticalHeight = (maxAppHeight - scrollPast).toFloat()
                
                // Calculate minimum PIP height (e.g. 45% width * 9/16)
                val minPipWidth = parentWidth * pipWidthPercent
                val minPipHeight = minPipWidth * 9 / 16
                
                // Clamp height
                val targetHeight = max(currentTheoreticalHeight, minPipHeight)
                
                // Calculate Scale
                val scale = targetHeight / maxAppHeight
                
                // Apply Scale & Position
                // IMPORTANT: TranslationY must now be the Sticky Threshold (relative to parent)
                applyPipScale(scale, parentWidth, stickyRelativeY)
                isPipModeActive = true 
            }
            
        } else {
            // === ANCHOR OFF-SCREEN ===
            if (isPipModeActive) {
                overlayView.visibility = View.VISIBLE
                blackBackground.visibility = View.VISIBLE
                
                // Re-calculate sticky position as it might change (e.g. AppBar collapse)
                val headerCoords = IntArray(2)
                stickyHeaderView.getLocationOnScreen(headerCoords)
                val stickyThresholdY = headerCoords[1] + stickyHeaderView.height
                
                val parentCoords = IntArray(2)
                parentView.getLocationOnScreen(parentCoords)
                val parentTop = parentCoords[1]
                val stickyRelativeY = (stickyThresholdY - parentTop).toFloat()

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
                
                applyPipScale(minScale, parentWidth, stickyRelativeY)
            } else {
                overlayView.visibility = View.INVISIBLE
                blackBackground.visibility = View.INVISIBLE
            }
        }
    }
    
    private fun applyPipScale(scale: Float, parentWidth: Float, translationY: Float) {
        // Pivot: Top Center
        overlayView.pivotX = parentWidth / 2f
        overlayView.pivotY = 0f

        // Apply Scale
        overlayView.scaleX = scale
        overlayView.scaleY = scale

        // Apply Translation (Stick to the calculated threshold)
        overlayView.translationX = 0f
        overlayView.translationY = translationY

        // Black Background
        blackBackground.pivotY = 0f
        blackBackground.scaleY = scale
        // Black Background also needs to stick to the threshold?
        // Yes, likely, or it should fill the space relative to the overlay.
        // Assuming blackBackground is match_parent/top-aligned in overlay frame,
        // we should translate it too.
        blackBackground.translationY = translationY
    }

    fun cleanup() {
        // Remove PreDraw listener to prevent memory leaks
        overlayBinding.root.viewTreeObserver.removeOnPreDrawListener(this)

        // Clear anchor reference
        activeAnchorView = null

        // Hide overlay views
        overlayView.visibility = View.INVISIBLE
        blackBackground.visibility = View.INVISIBLE
    }
}
