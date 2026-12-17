package com.linebook.app

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

/** Full-screen, Reels-inspired sentence cards with a translucent caption stripe and heart rail. */
class LinePagerAdapter(
    private val book: Book,
    private val context: Context,
    private val readerBackground: Int,
    private val isLiked: (Int) -> Boolean,
    private val onToggleLike: (Int) -> Unit
) : RecyclerView.Adapter<LinePagerAdapter.LineViewHolder>() {

    class LineViewHolder(val page: FrameLayout) : RecyclerView.ViewHolder(page) {
        lateinit var pageInfo: TextView
        lateinit var sentenceText: TextView
        lateinit var likeButton: TextView
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): LineViewHolder {
        val page = FrameLayout(context).apply {
            setBackgroundColor(readerBackground)
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }
        val holder = LineViewHolder(page)

        holder.pageInfo = TextView(context).apply {
            textSize = 12f
            setTextColor(Color.WHITE)
            alpha = 0.82f
            gravity = Gravity.CENTER
            setPadding(context.dp(12), context.dp(8), context.dp(12), context.dp(8))
            background = GradientDrawable().apply {
                setColor(0x55000000)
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
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            includeFontPadding = true
            setLineSpacing(context.dp(4).toFloat(), 1.04f)
            setPadding(context.dp(14), context.dp(12), context.dp(14), context.dp(12))
            background = GradientDrawable().apply {
                setColor(Color.argb(184, 0, 0, 0))
                cornerRadius = context.dp(8).toFloat()
            }
        }
        page.addView(holder.sentenceText, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            Gravity.CENTER
        ).apply {
            leftMargin = context.dp(24)
            rightMargin = context.dp(84)
            topMargin = context.dp(24)
            bottomMargin = context.dp(24)
        })

        holder.likeButton = TextView(context).apply {
            textSize = 17f
            gravity = Gravity.CENTER
            setPadding(context.dp(4), context.dp(12), context.dp(4), context.dp(12))
            isClickable = true
            isFocusable = true
            setTextColor(Color.WHITE)
        }
        page.addView(holder.likeButton, FrameLayout.LayoutParams(
            context.dp(72),
            ViewGroup.LayoutParams.WRAP_CONTENT,
            Gravity.END or Gravity.CENTER_VERTICAL
        ).apply {
            rightMargin = context.dp(4)
        })

        return holder
    }

    override fun onBindViewHolder(holder: LineViewHolder, position: Int) {
        val sentence = book.lines[position]
        holder.pageInfo.text = "PAGE ${sentence.page}  ·  SENTENCE ${position + 1}"
        holder.sentenceText.text = sentence.text
        val liked = isLiked(position)
        holder.likeButton.text = if (liked) "♥\nLiked" else "♡\nLike"
        holder.likeButton.setTextColor(if (liked) Color.rgb(255, 75, 105) else Color.WHITE)
        holder.likeButton.setOnClickListener {
            val index = holder.bindingAdapterPosition
            if (index != RecyclerView.NO_POSITION) onToggleLike(index)
        }
    }

    override fun getItemCount(): Int = book.lines.size
}

fun android.content.Context.dp(value: Int): Int =
    (value * resources.displayMetrics.density).toInt()
