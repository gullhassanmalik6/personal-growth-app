package com.ghm.personalgrowth.utils

import android.view.View
import android.widget.TextView
import androidx.core.view.isVisible
import com.ghm.personalgrowth.R

object UiStateViews {

    fun showEmpty(
        emptyRoot: View?,
        loadingRoot: View? = null,
        errorRoot: View? = null,
        title: CharSequence? = null,
        body: CharSequence? = null,
        actionLabel: CharSequence? = null,
        onAction: (() -> Unit)? = null
    ) {
        loadingRoot?.isVisible = false
        errorRoot?.isVisible = false
        emptyRoot ?: return
        emptyRoot.isVisible = true
        title?.let { emptyRoot.findViewById<TextView>(R.id.stateEmptyTitle)?.text = it }
        body?.let { emptyRoot.findViewById<TextView>(R.id.stateEmptyBody)?.text = it }
        val action = emptyRoot.findViewById<TextView>(R.id.stateEmptyAction)
        val show = !actionLabel.isNullOrBlank() && onAction != null
        action?.isVisible = show
        if (show && action != null) {
            action.text = actionLabel
            action.setOnClickListener { onAction?.invoke() }
        }
    }

    fun showLoading(loadingRoot: View?, emptyRoot: View? = null, errorRoot: View? = null) {
        emptyRoot?.isVisible = false
        errorRoot?.isVisible = false
        loadingRoot?.isVisible = true
    }

    fun showError(
        errorRoot: View?,
        emptyRoot: View? = null,
        loadingRoot: View? = null,
        title: CharSequence? = null,
        body: CharSequence? = null,
        onRetry: (() -> Unit)? = null
    ) {
        emptyRoot?.isVisible = false
        loadingRoot?.isVisible = false
        errorRoot ?: return
        errorRoot.isVisible = true
        title?.let { errorRoot.findViewById<TextView>(R.id.stateErrorTitle)?.text = it }
        body?.let { errorRoot.findViewById<TextView>(R.id.stateErrorBody)?.text = it }
        errorRoot.findViewById<TextView>(R.id.stateErrorAction)?.setOnClickListener {
            onRetry?.invoke()
        }
    }

    fun hideAll(emptyRoot: View?, loadingRoot: View?, errorRoot: View?) {
        emptyRoot?.isVisible = false
        loadingRoot?.isVisible = false
        errorRoot?.isVisible = false
    }
}
