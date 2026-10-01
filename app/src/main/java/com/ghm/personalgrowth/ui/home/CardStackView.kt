package com.ghm.personalgrowth.ui.home

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ObjectAnimator
import android.content.Context
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import kotlin.math.*

class CardStackView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr) {

    private var currentCardIndex = 0
    private var cards = mutableListOf<View>()
    private var isDragging = false
    private var startX = 0f
    private var startY = 0f
    private var cardStartX = 0f
    private var cardStartY = 0f
    private var dragThreshold = 200f
    private var rotationFactor = 0.15f
    
    var onCardRemoved: (() -> Unit)? = null
    var onDragStarted: (() -> Unit)? = null
    var onDragEnded: (() -> Unit)? = null

    fun addCard(view: View) {
        cards.add(view)
        addView(view)
        if (cards.size == 1) {
            bringCardToFront(0)
        }
    }

    fun removeTopCard() {
        if (cards.isNotEmpty()) {
            removeView(cards[0])
            cards.removeAt(0)
            if (cards.isNotEmpty()) {
                bringCardToFront(0)
            }
        }
    }

    private fun bringCardToFront(index: Int) {
        if (index < cards.size) {
            cards[index].bringToFront()
        }
    }

    override fun onInterceptTouchEvent(event: MotionEvent): Boolean {
        // Only intercept when we have cards and are starting to drag
        if (cards.isEmpty()) return false
        
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                // Request parent to not intercept touch events
                parent?.requestDisallowInterceptTouchEvent(true)
                return true
            }
        }
        return isDragging
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (cards.isEmpty()) return false
        
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                isDragging = true
                startX = event.x
                startY = event.y
                cardStartX = cards[0].translationX
                cardStartY = cards[0].translationY
                onDragStarted?.invoke()
                return true
            }
            
            MotionEvent.ACTION_MOVE -> {
                if (isDragging) {
                    val deltaX = event.x - startX
                    val deltaY = event.y - startY
                    
                    cards[0].translationX = cardStartX + deltaX
                    cards[0].translationY = cardStartY + deltaY
                    
                    // Add rotation based on horizontal movement
                    val rotation = deltaX * rotationFactor
                    cards[0].rotation = rotation
                    
                    // Add scale effect for cards behind
                    updateCardStack()
                }
                return true
            }
            
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (isDragging) {
                    val deltaX = event.x - startX
                    val deltaY = event.y - startY
                    val distance = sqrt(deltaX * deltaX + deltaY * deltaY)
                    
                    if (distance > dragThreshold) {
                        // Remove card with animation
                        animateCardRemoval(deltaX, deltaY)
                    } else {
                        // Snap back to original position
                        animateCardReturn()
                    }
                    
                    isDragging = false
                    onDragEnded?.invoke()
                }
                return true
            }
        }
        return false
    }
    
    private fun animateCardRemoval(deltaX: Float, deltaY: Float) {
        val card = cards[0]
        val screenWidth = width.toFloat()
        val screenHeight = height.toFloat()
        
        // Calculate exit direction
        val exitX = if (deltaX > 0) screenWidth + card.width.toFloat() else -card.width.toFloat()
        val exitY = deltaY + cardStartY
        
        val animatorX = ObjectAnimator.ofFloat(card, "translationX", *floatArrayOf(card.translationX, exitX))
        animatorX.duration = 300
        animatorX.start()
        
        val animatorY = ObjectAnimator.ofFloat(card, "translationY", *floatArrayOf(card.translationY, exitY))
        animatorY.duration = 300
        animatorY.start()
        
        val animatorRotation = ObjectAnimator.ofFloat(card, "rotation", *floatArrayOf(card.rotation, if (deltaX > 0) 30f else -30f))
        animatorRotation.duration = 300
        animatorRotation.start()
        
        ObjectAnimator.ofFloat(card, "alpha", 1f, 0f).apply {
            duration = 300
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    removeTopCard()
                    onCardRemoved?.invoke()
                }
            })
            start()
        }
    }
    
    private fun animateCardReturn() {
        val card = cards[0]
        
        val animatorX = ObjectAnimator.ofFloat(card, "translationX", *floatArrayOf(card.translationX, 0f))
        animatorX.duration = 200
        animatorX.start()
        
        val animatorY = ObjectAnimator.ofFloat(card, "translationY", *floatArrayOf(card.translationY, 0f))
        animatorY.duration = 200
        animatorY.start()
        
        val animatorRotation = ObjectAnimator.ofFloat(card, "rotation", *floatArrayOf(card.rotation, 0f))
        animatorRotation.duration = 200
        animatorRotation.start()
    }
    
    private fun updateCardStack() {
        cards.forEachIndexed { index, card ->
            if (index > 0) {
                val scale = 1f - (index * 0.05f)
                val translationY = index * 10f
                val translationX = index * 5f
                
                card.scaleX = scale
                card.scaleY = scale
                card.translationY = translationY
                card.translationX = translationX
                card.alpha = 1f - (index * 0.1f)
            }
        }
    }
}
