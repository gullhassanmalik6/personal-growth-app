package com.ghm.personalgrowth.Adaptors

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Typeface
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.ghm.personalgrowth.CustomizationDialog
import com.ghm.personalgrowth.R
import com.ghm.personalgrowth.model.CardItem
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

class CardAdapter(private val items: List<CardItem>, private val context: Context) : RecyclerView.Adapter<CardAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val titleTextView: TextView = view.findViewById(R.id.card_title)
        val descriptionTextView: TextView = view.findViewById(R.id.card_description)
        val imageView: ImageView = view.findViewById(R.id.card_image)
        val shareButton: Button = view.findViewById(R.id.share_button)
        val downloadButton: Button = view.findViewById(R.id.download_button)
        val cardView: androidx.cardview.widget.CardView = view.findViewById(R.id.cardView)
        val constraintLayout: androidx.constraintlayout.widget.ConstraintLayout = view.findViewById(R.id.constraintLayout) // Add this line
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_card, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        holder.titleTextView.text = item.title
        holder.descriptionTextView.text = item.description

        // Enhanced Glide implementation with better caching and performance
        Glide.with(context)
            .load(item.imageUrl)
            .placeholder(R.drawable.splash_fitness)
            .error(R.drawable.splash_todo_bg)
            .fallback(R.drawable.splash_fitness) // Fallback for null URLs
            .centerCrop() // Better image scaling
            .diskCacheStrategy(com.bumptech.glide.load.engine.DiskCacheStrategy.ALL) // Cache all images
            .skipMemoryCache(false) // Use memory cache for better performance
            .thumbnail(0.1f) // Show thumbnail while loading
            .into(holder.imageView)

        // Generate a random background color
        val backgroundColor = getRandomColor()

        // Calculate the contrasting text color
        val textColor = getContrastTextColor(backgroundColor)

        // Apply the background color to the ConstraintLayout
        holder.constraintLayout.setBackgroundColor(backgroundColor)

        // Apply the contrasting text color to the TextViews
        holder.titleTextView.setTextColor(textColor)
        holder.descriptionTextView.setTextColor(textColor)
        // Share button click listener
        holder.shareButton.setOnClickListener {
            val shareText = "${item.description} - ${item.title}"
            val tempImageFile = File(context.cacheDir, "shared_image.png")

            // Hide the buttons temporarily
            holder.shareButton.visibility = View.GONE
            holder.downloadButton.visibility = View.GONE

            // Capture the CardView as a Bitmap
            val bitmap = captureCardViewAsBitmap(holder.cardView)

            if (bitmap != null) {
                try {
                    // Save the Bitmap to a temporary file
                    FileOutputStream(tempImageFile).use { out ->
                        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                    }

                    // Create a URI for the temporary file
                    val imageUri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", tempImageFile)

                    // Create a share intent
                    val shareIntent = Intent().apply {
                        action = Intent.ACTION_SEND
                        putExtra(Intent.EXTRA_TEXT, shareText)
                        putExtra(Intent.EXTRA_STREAM, imageUri)
                        type = "image/png"
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }

                    // Start the share activity
                    context.startActivity(Intent.createChooser(shareIntent, "Share via"))
                } catch (e: IOException) {
                    Toast.makeText(context, "Error sharing image", Toast.LENGTH_SHORT).show()
                }
            } else {
                Toast.makeText(context, "Failed to capture CardView", Toast.LENGTH_SHORT).show()
            }
            // Restore the buttons
            holder.shareButton.visibility = View.VISIBLE
            holder.downloadButton.visibility = View.VISIBLE
        }

        holder.downloadButton.setOnClickListener {
            // Show the customization dialog
            val dialog = CustomizationDialog(
                context = context,
                onCustomize = { textColor, textSize, backgroundColor, backgroundImage ->
                    // Apply customizations to the CardView
                    holder.titleTextView.setTextColor(textColor)
                    holder.descriptionTextView.setTextColor(textColor)
                    holder.titleTextView.textSize = textSize
                    holder.descriptionTextView.textSize = textSize

                    // Set the background color or image
                    if (backgroundImage != null) {
                        holder.constraintLayout.setBackgroundResource(backgroundImage)
                    } else {
                        holder.constraintLayout.setBackgroundColor(backgroundColor)
                    }

                    // Hide the buttons temporarily
                    holder.shareButton.visibility = View.GONE
                    holder.downloadButton.visibility = View.GONE

                    // Capture the CardView as a Bitmap
                    val bitmap = captureCardViewAsBitmap(holder.cardView)

                    // Save the Bitmap to storage
                    if (bitmap != null) {
                        saveBitmapToFile(bitmap)
                    } else {
                        Toast.makeText(context, "Failed to capture CardView", Toast.LENGTH_SHORT).show()
                    }

                    // Restore the buttons
                    holder.shareButton.visibility = View.VISIBLE
                    holder.downloadButton.visibility = View.VISIBLE
                },
                onSaveOriginal = {
                    // Handle saving original (without customization)
                    // Hide the buttons temporarily
                    holder.shareButton.visibility = View.GONE
                    holder.downloadButton.visibility = View.GONE

                    // Capture the CardView as a Bitmap (original state)
                    val bitmap = captureCardViewAsBitmap(holder.cardView)

                    // Save the Bitmap to storage
                    if (bitmap != null) {
                        saveBitmapToFile(bitmap)
                    } else {
                        Toast.makeText(context, "Failed to capture CardView", Toast.LENGTH_SHORT).show()
                    }

                    // Restore the buttons
                    holder.shareButton.visibility = View.VISIBLE
                    holder.downloadButton.visibility = View.VISIBLE
                }
            )
            dialog.show()
        }
    }

    override fun getItemCount(): Int = items.size

    // Function to capture the CardView as a Bitmap
    private fun captureCardViewAsBitmap(cardView: androidx.cardview.widget.CardView): Bitmap? {
        cardView.isDrawingCacheEnabled = true
        cardView.buildDrawingCache()
        val bitmap = Bitmap.createBitmap(cardView.drawingCache)
        cardView.isDrawingCacheEnabled = false
        return bitmap
    }

    // Utility function to generate a random color
    private fun getRandomColor(): Int {
        val red = (0..255).random()
        val green = (0..255).random()
        val blue = (0..255).random()
        return Color.rgb(red, green, blue)
    }

    // Utility function to calculate text color based on background color
    private fun getContrastTextColor(backgroundColor: Int): Int {
        val luminance = (0.299 * Color.red(backgroundColor) +
                0.587 * Color.green(backgroundColor) +
                0.114 * Color.blue(backgroundColor)) / 255

        // Use white text for dark backgrounds and black text for light backgrounds
        return if (luminance > 0.5) Color.BLACK else Color.WHITE
    }
    // Function to save the Bitmap to a file
    private fun saveBitmapToFile(bitmap: Bitmap) {
        try {
            val imagesDir = File(context.cacheDir, "shared_images").apply { mkdirs() }
            val file = File(imagesDir, "quotation_${System.currentTimeMillis()}.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            Toast.makeText(context, "Quotation saved.", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "Failed to save quotation.", Toast.LENGTH_SHORT).show()
        }
    }
}