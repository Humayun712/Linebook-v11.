package com.linebook.app

import android.app.AlertDialog
import android.content.ContentResolver
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.OpenableColumns
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.viewpager2.widget.ViewPager2
import java.io.File
import java.util.UUID
import java.util.concurrent.Executors

class MainActivity : ComponentActivity() {
    private lateinit var store: BookStore
    private val worker = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())
    private var currentBook: Book? = null
    private var showingLikes = false
    private var progressMessage: TextView? = null

    private val readerBackgrounds = listOf(
        "Midnight black" to Color.rgb(12, 12, 14),
        "Charcoal" to Color.rgb(38, 40, 46),
        "Deep navy" to Color.rgb(20, 35, 59),
        "Forest green" to Color.rgb(28, 54, 43),
        "Plum" to Color.rgb(66, 37, 68),
        "Warm paper" to Color.rgb(235, 224, 203),
        "Soft rose" to Color.rgb(221, 190, 194),
        "White" to Color.WHITE
    )

    private val openPdf = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) importBook(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = BookStore(this)
        setTheme(if (store.isDarkMode()) R.style.AppThemeDark else R.style.AppTheme)
        applySystemBars()

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (currentBook != null) {
                    currentBook = null
                    showHome(showingLikes)
                } else {
                    finish()
                }
            }
        })
        showHome(false)
    }

    private fun applySystemBars() {
        val dark = store.isDarkMode()
        setTheme(if (dark) R.style.AppThemeDark else R.style.AppTheme)
        val barColor = if (dark) Color.rgb(16, 17, 20) else Color.rgb(248, 248, 250)
        window.statusBarColor = barColor
        window.navigationBarColor = barColor
        window.decorView.systemUiVisibility = if (dark) 0 else
            View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
    }

    private fun isDark(): Boolean = store.isDarkMode()
    private fun screenColor(): Int = if (isDark()) Color.rgb(16, 17, 20) else Color.rgb(248, 248, 250)
    private fun cardColor(): Int = if (isDark()) Color.rgb(30, 32, 38) else Color.WHITE
    private fun mainTextColor(): Int = if (isDark()) Color.WHITE else Color.rgb(25, 26, 30)
    private fun mutedTextColor(): Int = if (isDark()) Color.rgb(174, 177, 186) else Color.rgb(105, 108, 116)

    private fun showHome(showLikes: Boolean) {
        currentBook = null
        showingLikes = showLikes
        progressMessage = null
        applySystemBars()

        val root = verticalRoot()
        val header = horizontalRow()
        val title = TextView(this).apply {
            text = "Linebook"
            textSize = 26f
            setTextColor(mainTextColor())
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, dp(54), 1f)
        }
        header.addView(title)
        header.addView(actionButton("Appearance") { showAppearanceDialog() })
        root.addView(header)

        val tabs = horizontalRow().apply { setPadding(0, dp(6), 0, dp(12)) }
        tabs.addView(tabButton("Library", !showLikes) { showHome(false) }, weightedParams())
        tabs.addView(tabButton("Liked sentences", showLikes) { showHome(true) }, weightedParams())
        root.addView(tabs)

        val scroll = ScrollView(this)
        val list = verticalRoot().apply { setPadding(0, 0, 0, dp(8)) }
        if (showLikes) {
            val liked = store.loadLikedLines()
            if (liked.isEmpty()) {
                list.addView(emptyMessage("No liked sentences yet. Tap the heart while reading."))
            } else {
                liked.forEach { item ->
                    val card = cardContainer()
                    val sentence = TextView(this).apply {
                        text = item.line.text
                        textSize = 16f
                        setTextColor(mainTextColor())
                    }
                    val meta = TextView(this).apply {
                        text = "${item.book.title}  ·  Page ${item.line.page}"
                        textSize = 12f
                        setTextColor(mutedTextColor())
                        setPadding(0, dp(7), 0, 0)
                    }
                    card.addView(sentence)
                    card.addView(meta)
                    card.setOnClickListener { showReader(item.book, item.lineIndex) }
                    val wrapper = horizontalRow().apply {
                        gravity = Gravity.CENTER_VERTICAL
                        setPadding(0, 0, 0, dp(8))
                    }
                    wrapper.addView(card, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                    wrapper.addView(actionButton("♥") {
                        store.toggleLike(item.book.id, item.lineIndex)
                        showHome(true)
                    })
                    list.addView(wrapper)
                }
            }
        } else {
            val books = store.loadBooks()
            if (books.isEmpty()) {
                list.addView(emptyMessage("Your library is empty. Import a PDF to start reading."))
            } else {
                books.forEach { book ->
                    val current = store.getPosition(book.id).coerceIn(0, (book.lines.size - 1).coerceAtLeast(0))
                    val card = cardContainer()
                    val bookTitle = TextView(this).apply {
                        text = book.title
                        textSize = 18f
                        typeface = Typeface.DEFAULT_BOLD
                        setTextColor(mainTextColor())
                    }
                    val details = TextView(this).apply {
                        val currentPage = book.lines.getOrNull(current)?.page
                        text = "${book.lines.size} sentences  ·  ${currentPage?.let { "Page $it" } ?: "Ready to read"}"
                        textSize = 13f
                        setTextColor(mutedTextColor())
                        setPadding(0, dp(5), 0, dp(10))
                    }
                    card.addView(bookTitle)
                    card.addView(details)
                    val actions = horizontalRow()
                    actions.addView(actionButton("Read") { showReader(book, current) })
                    actions.addView(actionButton("Remove") {
                        AlertDialog.Builder(this)
                            .setTitle("Remove ${book.title}?")
                            .setMessage("This removes the book and its saved likes and reading position from Linebook. It cannot be undone.")
                            .setNegativeButton("Cancel", null)
                            .setPositiveButton("Remove") { _, _ ->
                                store.deleteBook(book.id)
                                showHome(false)
                            }
                            .show()
                    })
                    card.addView(actions)
                    val wrapper = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                        setPadding(0, 0, 0, dp(10))
                    }
                    wrapper.addView(card)
                    list.addView(wrapper)
                }
            }
        }
        scroll.addView(list)
        root.addView(scroll, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            0,
            1f
        ))

        // Import is deliberately placed in the lower action area, not beside the title.
        root.addView(actionButton("＋  Import PDF") {
            openPdf.launch(arrayOf("application/pdf"))
        }.apply {
            textSize = 16f
            minHeight = dp(54)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(54)
            ).apply { topMargin = dp(10) }
        })
        setContentView(root)
    }

    private fun showAppearanceDialog() {
        val options = arrayOf(
            if (isDark()) "Turn dark mode off" else "Turn dark mode on",
            "Choose reading background"
        )
        AlertDialog.Builder(this)
            .setTitle("Appearance")
            .setItems(options) { _, which ->
                if (which == 0) {
                    store.setDarkMode(!isDark())
                    showHome(showingLikes)
                } else {
                    chooseReaderBackground { showHome(showingLikes) }
                }
            }
            .setNegativeButton("Close", null)
            .show()
    }

    private fun chooseReaderBackground(onSelected: () -> Unit) {
        val names = readerBackgrounds.map { it.first }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("Reader background")
            .setSingleChoiceItems(names, store.getReaderBackground().coerceIn(readerBackgrounds.indices)) { dialog, which ->
                store.setReaderBackground(which)
                dialog.dismiss()
                onSelected()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun importBook(uri: Uri) {
        val displayName = queryDisplayName(contentResolver, uri) ?: "Imported book.pdf"
        val title = displayName.substringBeforeLast('.', displayName).ifBlank { "Untitled book" }
        showImporting("Copying PDF…")

        worker.execute {
            val tempFile = File(cacheDir, "linebook_${UUID.randomUUID()}.pdf")
            try {
                val input = contentResolver.openInputStream(uri)
                    ?: throw IllegalArgumentException("Could not open that PDF.")
                input.use { source -> tempFile.outputStream().use { target -> source.copyTo(target) } }

                val book = PdfBookImporter.importPdf(this, tempFile, title) { page, total ->
                    mainHandler.post { progressMessage?.text = "Reading page $page of $total…" }
                }
                store.saveBook(book)
                mainHandler.post { showReader(book, 0) }
            } catch (error: Exception) {
                val message = error.message ?: "The PDF could not be imported."
                mainHandler.post {
                    showHome(false)
                    AlertDialog.Builder(this)
                        .setTitle("Could not import PDF")
                        .setMessage(message)
                        .setPositiveButton("OK", null)
                        .show()
                }
            } finally {
                tempFile.delete()
            }
        }
    }

    private fun showImporting(message: String) {
        currentBook = null
        val root = verticalRoot().apply {
            gravity = Gravity.CENTER
            setPadding(dp(28), dp(28), dp(28), dp(28))
        }
        val label = TextView(this).apply {
            text = message
            textSize = 17f
            setTextColor(mainTextColor())
            gravity = Gravity.CENTER
        }
        progressMessage = label
        root.addView(ProgressBar(this).apply { isIndeterminate = true })
        root.addView(label, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(18) })
        root.addView(TextView(this).apply {
            text = "Text stays on this device. Large scanned books can take a little longer."
            textSize = 13f
            setTextColor(mutedTextColor())
            gravity = Gravity.CENTER
            setPadding(0, dp(12), 0, 0)
        })
        setContentView(root)
    }

    private fun showReader(book: Book, startAt: Int) {
        if (book.lines.isEmpty()) {
            Toast.makeText(this, "This book has no readable sentences.", Toast.LENGTH_LONG).show()
            showHome(false)
            return
        }
        currentBook = book
        applySystemBars()

        val root = verticalRoot()
        val header = horizontalRow().apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(2), 0, dp(4))
        }
        header.addView(actionButton("‹") {
            currentBook = null
            showHome(false)
        })
        val title = TextView(this).apply {
            text = book.title
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(mainTextColor())
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, dp(48), 1f)
        }
        header.addView(title)
        header.addView(actionButton("BG") { chooseReaderBackground { showReader(book, store.getPosition(book.id)) } })
        header.addView(actionButton("♥") { showHome(true) })
        root.addView(header)

        val backgroundIndex = store.getReaderBackground().coerceIn(readerBackgrounds.indices)
        val readerBackground = readerBackgrounds[backgroundIndex].second
        val pager = ViewPager2(this).apply {
            orientation = ViewPager2.ORIENTATION_VERTICAL
            setBackgroundColor(readerBackground)
            isSaveEnabled = false
        }
        val adapter = LinePagerAdapter(
            book = book,
            context = this,
            readerBackground = readerBackground,
            isLiked = { index -> store.getLikedIndices(book.id).contains(index) },
            onToggleLike = { index ->
                store.toggleLike(book.id, index)
                pager.adapter?.notifyItemChanged(index)
            }
        )
        pager.adapter = adapter
        val initialPosition = startAt.coerceIn(0, book.lines.lastIndex)

        val pageStatus = TextView(this).apply {
            textSize = 12f
            setTextColor(mutedTextColor())
            gravity = Gravity.CENTER
            setPadding(dp(4), dp(6), dp(4), dp(6))
            isClickable = true
            isFocusable = true
        }

        fun updateStatus(position: Int) {
            val sentence = book.lines[position]
            pageStatus.text = "Page ${sentence.page}  ·  Sentence ${position + 1} of ${book.lines.size}  ·  Tap to jump"
            store.savePosition(book.id, position)
        }

        fun goToPage(page: Int) {
            val index = book.lines.indexOfFirst { it.page == page }
            if (index >= 0) pager.setCurrentItem(index, true)
        }

        pageStatus.setOnClickListener {
            val pages = book.lines.map { it.page }.distinct().sorted()
            val labels = pages.map { "Page $it" }.toTypedArray()
            val currentPage = book.lines[pager.currentItem.coerceIn(book.lines.indices)].page
            val selected = pages.indexOf(currentPage).coerceAtLeast(0)
            AlertDialog.Builder(this)
                .setTitle("Jump to page")
                .setSingleChoiceItems(labels, selected) { dialog, which ->
                    goToPage(pages[which])
                    dialog.dismiss()
                }
                .setNegativeButton("Cancel", null)
                .show()
        }

        pager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                updateStatus(position.coerceIn(0, book.lines.lastIndex))
            }
        })

        root.addView(pager, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            0,
            1f
        ))
        root.addView(pageStatus)

        val pageControls = horizontalRow().apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(4), 0, dp(2))
        }
        pageControls.addView(actionButton("‹ Previous page") {
            val currentPage = book.lines[pager.currentItem.coerceIn(book.lines.indices)].page
            val previousPage = book.lines.lastOrNull { it.page < currentPage }?.page
            if (previousPage == null) {
                Toast.makeText(this, "You're on the first page.", Toast.LENGTH_SHORT).show()
            } else goToPage(previousPage)
        }, LinearLayout.LayoutParams(0, dp(46), 1f))
        pageControls.addView(actionButton("Next page ›") {
            val currentPage = book.lines[pager.currentItem.coerceIn(book.lines.indices)].page
            val nextPage = book.lines.firstOrNull { it.page > currentPage }?.page
            if (nextPage == null) {
                Toast.makeText(this, "You're on the last page.", Toast.LENGTH_SHORT).show()
            } else goToPage(nextPage)
        }, LinearLayout.LayoutParams(0, dp(46), 1f))
        root.addView(pageControls)
        root.addView(TextView(this).apply {
            text = "Swipe up or down to move sentence by sentence"
            textSize = 11f
            setTextColor(mutedTextColor())
            gravity = Gravity.CENTER
            setPadding(0, dp(3), 0, dp(4))
        })

        setContentView(root)
        pager.setCurrentItem(initialPosition, false)
        updateStatus(initialPosition)
    }

    private fun queryDisplayName(resolver: ContentResolver, uri: Uri): String? {
        return resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }

    private fun verticalRoot(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setBackgroundColor(screenColor())
        setPadding(dp(16), dp(10), dp(16), dp(10))
    }

    private fun horizontalRow(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }

    private fun cardContainer(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(14), dp(13), dp(14), dp(13))
        background = GradientDrawable().apply {
            setColor(cardColor())
            cornerRadius = dp(12).toFloat()
        }
    }

    private fun emptyMessage(message: String): TextView = TextView(this).apply {
        text = message
        textSize = 15f
        setTextColor(mutedTextColor())
        gravity = Gravity.CENTER
        setPadding(dp(22), dp(48), dp(22), dp(48))
    }

    private fun actionButton(label: String, onClick: () -> Unit): Button = Button(this).apply {
        text = label
        isAllCaps = false
        textSize = 13f
        setTextColor(mainTextColor())
        backgroundTintList = ColorStateList.valueOf(if (isDark()) Color.rgb(48, 51, 60) else Color.rgb(230, 232, 237))
        setOnClickListener { onClick() }
    }

    private fun actionButton(
        label: String,
        params: LinearLayout.LayoutParams,
        onClick: () -> Unit
    ): Button = actionButton(label, onClick).apply { layoutParams = params }

    private fun tabButton(label: String, selected: Boolean, onClick: () -> Unit): Button =
        Button(this).apply {
            text = label
            isAllCaps = false
            textSize = 13f
            setTextColor(if (selected) Color.WHITE else mainTextColor())
            backgroundTintList = ColorStateList.valueOf(
                if (selected) Color.rgb(68, 104, 190) else if (isDark()) Color.rgb(48, 51, 60) else Color.rgb(230, 232, 237)
            )
            setOnClickListener { onClick() }
        }

    private fun weightedParams() = LinearLayout.LayoutParams(0, dp(44), 1f)
    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onDestroy() {
        super.onDestroy()
        if (isFinishing) worker.shutdown()
    }
}
