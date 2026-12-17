package com.linebook.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.GestureDetector
import android.view.Gravity
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Full-screen, Reels-inspired sentence cards.
 * Gallery photos are shown in saved or shuffled order and loop as the reader swipes through sentences.
 */
/**
 * Observes tap timing at the page root. It never consumes touch events, so ViewPager2
 * still owns vertical swipes. A double tap is recognized after the second UP event.
 */
class ReelsPageFrameLayout(context: Context) : FrameLayout(context) {
    init {
        // Ensure the page remains the touch target even when a tap lands on an empty area.
        isClickable = true
        isFocusable = true
    }

    var onReaderDoubleTap: (() -> Unit)? = null

    private val tapSlop = ViewConfiguration.get(context).scaledTouchSlop * 2f
    private val doubleTapTimeout = ViewConfiguration.getDoubleTapTimeout().toLong()

    private var downX = 0f
    private var downY = 0f
    private var movedTooFar = false
    private var lastTapTime = 0L
    private var lastTapX = 0f
    private var lastTapY = 0f

    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        val handled = super.dispatchTouchEvent(event)

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.x
                downY = event.y
                movedTooFar = false
            }
            MotionEvent.ACTION_MOVE -> {
                if (kotlin.math.abs(event.x - downX) > tapSlop ||
                    kotlin.math.abs(event.y - downY) > tapSlop
                ) {
                    movedTooFar = true
                }
            }
            MotionEvent.ACTION_UP -> {
                if (!movedTooFar) {
                    val elapsed = event.eventTime - lastTapTime
                    val dx = event.x - lastTapX
                    val dy = event.y - lastTapY
                    val nearPreviousTap = dx * dx + dy * dy <= tapSlop * tapSlop * 4f

                    if (lastTapTime != 0L && elapsed in 1..doubleTapTimeout && nearPreviousTap) {
                        lastTapTime = 0L
                        onReaderDoubleTap?.invoke()
                    } else {
                        lastTapTime = event.eventTime
                        lastTapX = event.x
                        lastTapY = event.y
                    }
                } else {
                    lastTapTime = 0L
                }
            }
            MotionEvent.ACTION_CANCEL -> {
                movedTooFar = true
                lastTapTime = 0L
            }
        }
        return handled
    }
}

class LinePagerAdapter(
    private val book: Book,
    private val context: Context,
    private val readerBackground: Int,
    private val backgroundImagePaths: List<String>,
    private val isLiked: (Int) -> Boolean,
    private val onToggleLike: (Int) -> Unit
) : RecyclerView.Adapter<LinePagerAdapter.LineViewHolder>() {

    class LineViewHolder(val page: ReelsPageFrameLayout) : RecyclerView.ViewHolder(page) {
        lateinit var backgroundImage: ImageView
        lateinit var pageInfo: TextView
        lateinit var sentenceText: TextView
        lateinit var likeContainer: LinearLayout
        lateinit var heartGlyph: TextView
        lateinit var likeLabel: TextView
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): LineViewHolder {
        val page = ReelsPageFrameLayout(context).apply {
            setBackgroundColor(readerBackground)
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }
        val holder = LineViewHolder(page)

        holder.backgroundImage = ImageView(context).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            isClickable = false
            isFocusable = false
        }
        page.addView(holder.backgroundImage, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        ))

        holder.pageInfo = TextView(context).apply {
            textSize = 12f
            setTextColor(Color.WHITE)
            alpha = 0.92f
            gravity = Gravity.CENTER
            setPadding(context.dp(12), context.dp(8), context.dp(12), context.dp(8))
            background = GradientDrawable().apply {
                setColor(0x66000000)
                cornerRadius = context.dp(18).toFloat()
            }
        }
        page.addView(holder.pageInfo, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            Gravity.TOP or Gravity.CENTER_HORIZONTAL
        ).apply {
            topMargin = context.dp(18)
        })

        holder.sentenceText = TextView(context).apply {
            textSize = 26f
            setTextColor(Color.WHITE) // Keep the text fully opaque.
            gravity = Gravity.CENTER
            includeFontPadding = true
            setLineSpacing(context.dp(4).toFloat(), 1.04f)
            setPadding(context.dp(22), context.dp(16), context.dp(22), context.dp(16))
            background = GradientDrawable().apply {
                // Slightly translucent (~67%) caption stripe; the white letters remain opaque.
                setColor(Color.argb(170, 0, 0, 0))
                cornerRadius = 0f
            }
        }
        page.addView(holder.sentenceText, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            Gravity.TOP or Gravity.CENTER_HORIZONTAL
        ).apply {
            leftMargin = 0
            rightMargin = 0
        })

        holder.likeContainer = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(context.dp(4), context.dp(6), context.dp(4), context.dp(6))
            isClickable = true
            isFocusable = true
            contentDescription = "Like sentence"
        }
        holder.heartGlyph = TextView(context).apply {
            text = "♡"
            textSize = 44f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            includeFontPadding = false
            setShadowLayer(context.dp(3).toFloat(), 0f, context.dp(1).toFloat(), Color.BLACK)
        }
        holder.likeLabel = TextView(context).apply {
            text = "Like"
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setShadowLayer(context.dp(3).toFloat(), 0f, context.dp(1).toFloat(), Color.BLACK)
        }
        holder.likeContainer.addView(holder.heartGlyph, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ))
        holder.likeContainer.addView(holder.likeLabel, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ))
        page.addView(holder.likeContainer, FrameLayout.LayoutParams(
            context.dp(84),
            ViewGroup.LayoutParams.WRAP_CONTENT,
            Gravity.END or Gravity.TOP
        ).apply {
            rightMargin = context.dp(8)
        })

        // Place the caption stripe around the upper fifth and the heart around the lower
        // right-hand area, proportionally to the reader height on different phone sizes.
        page.addOnLayoutChangeListener { view, _, _, _, _, _, _, _, _ ->
            val pageHeight = view.height
            if (pageHeight > 0) {
                val stripeParams = holder.sentenceText.layoutParams as FrameLayout.LayoutParams
                val stripeTop = (pageHeight * 0.20f).roundToInt()
                if (stripeParams.topMargin != stripeTop) {
                    stripeParams.topMargin = stripeTop
                    holder.sentenceText.layoutParams = stripeParams
                }
                val likeParams = holder.likeContainer.layoutParams as FrameLayout.LayoutParams
                val likeTop = (pageHeight * 0.72f).roundToInt()
                if (likeParams.topMargin != likeTop) {
                    likeParams.topMargin = likeTop
                    holder.likeContainer.layoutParams = likeParams
                }
            }
        }

        // A double tap anywhere in the reader likes this sentence (but never unlikes it).
        fun ensureLiked() {
            val index = holder.bindingAdapterPosition
            if (index != RecyclerView.NO_POSITION && !isLiked(index)) {
                animateHeart(holder)
                onToggleLike(index)
            }
        }

        // The page container observes taps without consuming touch events. ViewPager2
        // continues to receive swipe gestures normally.
        page.onReaderDoubleTap = { ensureLiked() }

        // Single tap on the heart toggles. A double tap on it behaves like a Reels
        // double tap: it guarantees a liked state instead of toggling twice back to off.
        val heartTapListener = object : GestureDetector.SimpleOnGestureListener() {
            override fun onDown(event: MotionEvent): Boolean = true

            override fun onSingleTapConfirmed(event: MotionEvent): Boolean {
                val index = holder.bindingAdapterPosition
                if (index != RecyclerView.NO_POSITION) {
                    animateHeart(holder)
                    onToggleLike(index)
                }
                return true
            }

            override fun onDoubleTap(event: MotionEvent): Boolean {
                ensureLiked()
                return true
            }
        }
        val heartDetector = GestureDetector(context, heartTapListener)
        holder.likeContainer.setOnTouchListener { _, event ->
            heartDetector.onTouchEvent(event)
            true // Heart taps are handled by the detector, not by two separate click events.
        }

        return holder
    }

    override fun onBindViewHolder(holder: LineViewHolder, position: Int) {
        val sentence = book.lines[position]
        holder.pageInfo.text = "PAGE ${sentence.page}  ·  SENTENCE ${position + 1}"
        holder.sentenceText.text = sentence.text

        if (backgroundImagePaths.isNotEmpty()) {
            val path = backgroundImagePaths[position % backgroundImagePaths.size]
            holder.backgroundImage.setImageBitmap(decodeSizedBitmap(path))
            holder.backgroundImage.visibility = View.VISIBLE
        } else {
            holder.backgroundImage.setImageDrawable(null)
            holder.backgroundImage.visibility = View.GONE
            holder.page.setBackgroundColor(readerBackground)
        }

        val liked = isLiked(position)
        holder.heartGlyph.text = if (liked) "♥" else "♡"
        holder.heartGlyph.setTextColor(if (liked) Color.rgb(255, 55, 95) else Color.WHITE)
        holder.likeLabel.text = if (liked) "Liked" else "Like"
    }

    private fun animateHeart(holder: LineViewHolder) {
        holder.likeContainer.animate().cancel()
        holder.likeContainer.scaleX = 1f
        holder.likeContainer.scaleY = 1f
        holder.likeContainer.animate()
            .scaleX(1.28f)
            .scaleY(1.28f)
            .setDuration(110)
            .withEndAction {
                holder.likeContainer.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(110)
                    .start()
            }
            .start()
    }

    /** Decode gallery photos near the device size instead of loading full-resolution originals. */
    private fun decodeSizedBitmap(path: String): Bitmap? {
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            val targetWidth = max(1, context.resources.displayMetrics.widthPixels)
            val targetHeight = max(1, context.resources.displayMetrics.heightPixels)
            val targetMaxDimension = max(targetWidth, targetHeight)
            var sample = 1
            while (max(bounds.outWidth / (sample * 2), bounds.outHeight / (sample * 2)) >
                targetMaxDimension * 1.5f
            ) {
                sample *= 2
            }
            val options = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            BitmapFactory.decodeFile(path, options)
        }.getOrNull()
    }

    override fun getItemCount(): Int = book.lines.size
}

fun android.content.Context.dp(value: Int): Int =
    (value * resources.displayMetrics.density).toInt()
