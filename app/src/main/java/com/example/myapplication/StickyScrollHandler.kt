package com.example.myapplication

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import com.example.myapplication.databinding.LayoutOverlayRedCellBinding
import kotlin.math.max

class StickyScrollHandler(
    private val overlayContainer: ViewGroup,
    private val stickyHeaderView: View,
    private val layoutInflater: LayoutInflater
) : ViewTreeObserver.OnPreDrawListener {

    /**
     * Holds the overlay views for a single anchor
     */
    data class OverlayViewHolder(
        val binding: LayoutOverlayRedCellBinding,
        val redCellActor: View,
        val blackBackground: View
    )

    /**
     * Holds anchor info by position
     */
    data class AnchorInfo(
        var view: View,
        val overlay: OverlayViewHolder
    )

    // Map of adapter position to its anchor info
    private val anchorsByPosition = mutableMapOf<Int, AnchorInfo>()

    // The position that is currently eligible for PIP mode (only one at a time)
    private var pipEligiblePosition: Int = -1

    // Track state when PIP-eligible anchor is not visible
    private var isPipModeActive = false

    // Overlay for PIP mode when anchor is off-screen
    private var pipOverlay: OverlayViewHolder? = null

    // Track scroll direction for PIP detection
    private var lastScrollDy = 0

    // When true, no anchors can enter PIP mode until user clicks a RED_CELL
    private var pipDisabled = false

    // Callback for when PIP is closed
    private var onPipClosed: (() -> Unit)? = null

    // Animation Constants
    private val pipWidthPercent = 0.45f

    init {
        overlayContainer.viewTreeObserver.addOnPreDrawListener(this)
        overlayContainer.visibility = View.VISIBLE
    }

    /**
     * Called when a RED_CELL anchor becomes visible on screen
     */
    fun attachAnchor(view: View, position: Int, isFirstCell: Boolean = false) {
        // Create or update anchor info for this position
        val existingInfo = anchorsByPosition[position]
        if (existingInfo != null) {
            // Update the view reference (RecyclerView may have created a new View)
            existingInfo.view = view
        } else {
            // Create new overlay for this position
            val binding = LayoutOverlayRedCellBinding.inflate(
                layoutInflater, overlayContainer, true
            )
            // Set up close button click listener
            binding.btnClosePip.setOnClickListener { closePip() }
            anchorsByPosition[position] = AnchorInfo(
                view,
                OverlayViewHolder(binding, binding.redCellActor, binding.blackBackground)
            )
        }

        // First cell automatically becomes PIP-eligible if none is set
        // But NOT if PIP is disabled (user clicked close button)
        if (pipEligiblePosition < 0 && isFirstCell && !pipDisabled) {
            pipEligiblePosition = position
        }

        // If this is the PIP-eligible anchor returning to view, clean up PIP overlay
        if (position == pipEligiblePosition && isPipModeActive) {
            cleanupPipOverlay()
            isPipModeActive = false
        }

        updateAllOverlays()
    }

    fun onScroll(dy: Int) {
        if (dy != 0) {
            lastScrollDy = dy
        }
    }

    /**
     * Called when a RED_CELL anchor goes off screen
     */
    fun detachAnchor(position: Int) {
        val anchorInfo = anchorsByPosition.remove(position)
        if (anchorInfo != null) {
            overlayContainer.removeView(anchorInfo.overlay.binding.root)
        }

        // Only enter PIP if:
        // - The detached position is the PIP-eligible one
        // - Scrolled up (dy > 0)
        // - PIP is not disabled
        if (position == pipEligiblePosition && lastScrollDy > 0 && !pipDisabled) {
            isPipModeActive = true
            // Create PIP overlay for the off-screen eligible anchor
            createPipOverlay()
        }

        updateAllOverlays()
    }

    /**
     * Called when user clicks on a RED_CELL to make it PIP-eligible
     */
    fun setPipEligible(position: Int) {
        // Exit any current PIP mode when switching eligibility
        isPipModeActive = false
        cleanupPipOverlay()
        pipEligiblePosition = position
        pipDisabled = false  // Re-enable PIP when user clicks a cell
        updateAllOverlays()
    }

    /**
     * Check if a position is currently the PIP-eligible anchor
     */
    fun isPipEligible(position: Int): Boolean {
        return position == pipEligiblePosition
    }

    /**
     * Set a listener for when the PIP close button is clicked
     */
    fun setOnPipClosedListener(listener: () -> Unit) {
        onPipClosed = listener
    }

    /**
     * Close PIP mode and disable it until user clicks another RED_CELL
     */
    fun closePip() {
        cleanupPipOverlay()
        isPipModeActive = false
        pipDisabled = true
        pipEligiblePosition = -1
        updateAllOverlays()
        onPipClosed?.invoke()
    }

    /**
     * Called when an item is removed from the adapter.
     * Adjusts pipEligiblePosition and anchor map to account for position shifts.
     */
    fun onItemRemoved(position: Int) {
        // Adjust pipEligiblePosition if removed item was before it
        if (pipEligiblePosition > position) {
            pipEligiblePosition--
        } else if (pipEligiblePosition == position) {
            // The PIP-eligible cell itself was removed (shouldn't happen for RED_CELL)
            pipEligiblePosition = -1
            isPipModeActive = false
            cleanupPipOverlay()
        }

        // Update anchor positions in the map
        val updatedAnchors = mutableMapOf<Int, AnchorInfo>()
        for ((pos, info) in anchorsByPosition) {
            val newPos = if (pos > position) pos - 1 else pos
            updatedAnchors[newPos] = info
        }
        anchorsByPosition.clear()
        anchorsByPosition.putAll(updatedAnchors)

        updateAllOverlays()
    }

    override fun onPreDraw(): Boolean {
        updateAllOverlays()
        return true
    }

    private fun createPipOverlay() {
        if (pipOverlay == null) {
            val binding = LayoutOverlayRedCellBinding.inflate(
                layoutInflater, overlayContainer, true
            )
            // Set up close button click listener
            binding.btnClosePip.setOnClickListener { closePip() }
            pipOverlay = OverlayViewHolder(
                binding,
                binding.redCellActor,
                binding.blackBackground
            )
        }
    }

    private fun cleanupPipOverlay() {
        pipOverlay?.let { overlay ->
            overlayContainer.removeView(overlay.binding.root)
        }
        pipOverlay = null
    }

    private fun updateAllOverlays() {
        val parentWidth = overlayContainer.width.toFloat()
        if (parentWidth == 0f) return

        val maxHeight = (parentWidth * 9 / 16).toInt()

        // Update all visible anchor overlays
        for ((position, anchorInfo) in anchorsByPosition) {
            val isPipEligible = (position == pipEligiblePosition)
            updateSingleOverlay(anchorInfo.view, anchorInfo.overlay, parentWidth, maxHeight, isPipEligible)
        }

        // Handle PIP-eligible anchor when off-screen
        val pipEligibleIsVisible = pipEligiblePosition in anchorsByPosition
        if (isPipModeActive && !pipEligibleIsVisible) {
            pipOverlay?.let { overlay ->
                showPipForOffscreenAnchor(overlay, parentWidth, maxHeight)
            }
        } else {
            // Hide PIP overlay if not needed
            pipOverlay?.let { overlay ->
                overlay.redCellActor.visibility = View.INVISIBLE
                overlay.blackBackground.visibility = View.INVISIBLE
            }
        }
    }

    private fun updateSingleOverlay(
        anchor: View,
        overlay: OverlayViewHolder,
        parentWidth: Float,
        maxHeight: Int,
        isPipEligible: Boolean
    ) {

        // Get positions
        val anchorCoords = IntArray(2)
        anchor.getLocationOnScreen(anchorCoords)
        val anchorTop = anchorCoords[1]

        val parentCoords = IntArray(2)
        overlayContainer.getLocationOnScreen(parentCoords)
        val parentTop = parentCoords[1]

        val headerCoords = IntArray(2)
        stickyHeaderView.getLocationOnScreen(headerCoords)
        val stickyThresholdY = headerCoords[1] + stickyHeaderView.height

        val anchorRelativeY = (anchorTop - parentTop).toFloat()
        val stickyRelativeY = (stickyThresholdY - parentTop).toFloat()

        // Ensure overlay size
        ensureOverlaySize(overlay, parentWidth.toInt(), maxHeight)

        if (anchorTop >= stickyThresholdY) {
            // INLINE MODE - all overlays show at anchor position
            overlay.redCellActor.visibility = View.VISIBLE
            overlay.blackBackground.visibility = View.INVISIBLE
            overlay.binding.btnClosePip.visibility = View.GONE  // Hide close button in inline mode
            overlay.binding.btnClosePip.translationY = 0f  // Reset translation
            overlay.redCellActor.scaleX = 1f
            overlay.redCellActor.scaleY = 1f
            overlay.redCellActor.translationY = anchorRelativeY
            overlay.redCellActor.translationX = 0f

            if (isPipEligible) {
                isPipModeActive = false
            }

        } else if (isPipEligible) {
            // STICKY/SHRINK MODE - only for PIP-eligible anchor
            overlay.redCellActor.visibility = View.VISIBLE
            overlay.blackBackground.visibility = View.VISIBLE
            overlay.binding.btnClosePip.visibility = View.VISIBLE  // Show close button in PIP mode

            val scrollPast = stickyThresholdY - anchorTop
            val currentHeight = (maxHeight - scrollPast).toFloat()
            val minPipHeight = parentWidth * pipWidthPercent * 9 / 16
            val targetHeight = max(currentHeight, minPipHeight)
            val scale = targetHeight / maxHeight

            applyPipScale(overlay, scale, parentWidth, stickyRelativeY)
            isPipModeActive = true
        } else {
            // NON-PIP anchor above threshold - follow anchor position naturally
            // It will slide behind the PIP due to z-order (bringToFront on PIP)
            overlay.redCellActor.visibility = View.VISIBLE
            overlay.blackBackground.visibility = View.INVISIBLE
            overlay.binding.btnClosePip.visibility = View.GONE  // Hide close button for non-PIP anchors
            overlay.binding.btnClosePip.translationY = 0f  // Reset translation
            overlay.redCellActor.scaleX = 1f
            overlay.redCellActor.scaleY = 1f
            overlay.redCellActor.translationY = anchorRelativeY
            overlay.redCellActor.translationX = 0f
        }
    }

    private fun showPipForOffscreenAnchor(
        overlay: OverlayViewHolder,
        parentWidth: Float,
        maxHeight: Int
    ) {
        overlay.redCellActor.visibility = View.VISIBLE
        overlay.blackBackground.visibility = View.VISIBLE
        overlay.binding.btnClosePip.visibility = View.VISIBLE  // Show close button in PIP mode

        // Ensure PIP is always on top
        overlay.binding.root.bringToFront()

        // Ensure overlay size
        ensureOverlaySize(overlay, parentWidth.toInt(), maxHeight)

        // Get sticky position
        val headerCoords = IntArray(2)
        stickyHeaderView.getLocationOnScreen(headerCoords)
        val stickyThresholdY = headerCoords[1] + stickyHeaderView.height

        val parentCoords = IntArray(2)
        overlayContainer.getLocationOnScreen(parentCoords)
        val parentTop = parentCoords[1]
        val stickyRelativeY = (stickyThresholdY - parentTop).toFloat()

        // Keep at minimum scale
        val minPipWidth = parentWidth * pipWidthPercent
        val minPipHeight = minPipWidth * 9 / 16
        val minScale = minPipHeight / maxHeight

        applyPipScale(overlay, minScale, parentWidth, stickyRelativeY)
    }

    private fun ensureOverlaySize(overlay: OverlayViewHolder, width: Int, height: Int) {
        if (overlay.redCellActor.width != width || overlay.redCellActor.height != height) {
            val params = overlay.redCellActor.layoutParams
            params.width = ViewGroup.LayoutParams.MATCH_PARENT
            params.height = height
            overlay.redCellActor.layoutParams = params
        }

        if (overlay.blackBackground.height != height) {
            val bParams = overlay.blackBackground.layoutParams
            bParams.height = height
            overlay.blackBackground.layoutParams = bParams
        }
    }

    private fun applyPipScale(
        overlay: OverlayViewHolder,
        scale: Float,
        parentWidth: Float,
        translationY: Float
    ) {
        // Ensure PIP overlay is on top
        overlay.binding.root.bringToFront()

        // Pivot: Top Center
        overlay.redCellActor.pivotX = parentWidth / 2f
        overlay.redCellActor.pivotY = 0f

        // Apply Scale
        overlay.redCellActor.scaleX = scale
        overlay.redCellActor.scaleY = scale

        // Apply Translation
        overlay.redCellActor.translationX = 0f
        overlay.redCellActor.translationY = translationY

        // Black Background
        overlay.blackBackground.pivotY = 0f
        overlay.blackBackground.scaleY = scale
        overlay.blackBackground.translationY = translationY

        // Position close button at fixed top-right (doesn't scale with video)
        // Button is at end of parent, so we just need to set the Y position
        overlay.binding.btnClosePip.translationY = translationY
    }

    fun cleanup() {
        // Remove PreDraw listener
        overlayContainer.viewTreeObserver.removeOnPreDrawListener(this)

        // Remove all overlay views
        for ((_, anchorInfo) in anchorsByPosition) {
            overlayContainer.removeView(anchorInfo.overlay.binding.root)
        }
        anchorsByPosition.clear()

        // Clean up PIP overlay
        cleanupPipOverlay()

        // Clear state
        pipEligiblePosition = -1
        isPipModeActive = false
        pipDisabled = false
        onPipClosed = null
    }
}
