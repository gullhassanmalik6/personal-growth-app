package com.ghm.personalgrowth
import android.content.Context
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class CustomLinearLayoutManager(context: Context) : LinearLayoutManager(context, HORIZONTAL, false) {

    override fun onLayoutChildren(recycler: RecyclerView.Recycler?, state: RecyclerView.State?) {
        super.onLayoutChildren(recycler, state)
        scaleItems()
    }

    override fun scrollHorizontallyBy(dx: Int, recycler: RecyclerView.Recycler?, state: RecyclerView.State?): Int {
        val scrolled = super.scrollHorizontallyBy(dx, recycler, state)
        scaleItems()
        return scrolled
    }

    private fun scaleItems() {
        val midpoint = width / 2f
        val d0 = 0f
        val d1 = 0.9f * midpoint
        val s0 = 0.8f
        val s1 = 1f

        for (i in 0 until childCount) {
            val child = getChildAt(i)
            val childMidpoint = (getDecoratedLeft(child!!) + getDecoratedRight(child)) / 2f
            val d = Math.min(d1, Math.abs(midpoint - childMidpoint))
            val scale = s0 + (s1 - s0) * (1 - d / d1)
            child.scaleX = scale
            child.scaleY = scale
        }
    }
}
