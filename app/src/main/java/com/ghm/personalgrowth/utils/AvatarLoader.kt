package com.ghm.personalgrowth.utils

import android.widget.ImageView
import com.bumptech.glide.Glide
import com.ghm.personalgrowth.R
import java.io.File

object AvatarLoader {
    fun load(imageView: ImageView, photoPath: String?) {
        if (photoPath.isNullOrBlank() || !File(photoPath).exists()) {
            imageView.setImageResource(R.drawable.ic_onboarding_hero)
            imageView.scaleType = ImageView.ScaleType.CENTER_CROP
            return
        }
        Glide.with(imageView)
            .load(File(photoPath))
            .centerCrop()
            .placeholder(R.drawable.ic_onboarding_hero)
            .error(R.drawable.ic_onboarding_hero)
            .into(imageView)
    }
}
