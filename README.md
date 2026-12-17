# Linebook Android

A small, offline-first Android PDF reader that turns a book into a vertical, swipe-through sentence reader.

## Version 1.1 features

- Import PDF files from Android's document picker.
- Extract selectable PDF text and use on-device Latin OCR for scanned pages.
- Split extracted text into sentence cards at sentence-ending punctuation (`.`, `?`, `!`).
- Swipe vertically through one sentence at a time.
- Reels-inspired reader layout with a right-side like control and a semi-transparent caption stripe.
- Like/unlike sentences and browse the liked-sentences list.
- Jump to any PDF page using the page indicator, or move to the previous/next page with the controls.
- Dark mode for the app interface.
- Choose among eight solid reader backgrounds.
- Remove an imported book from the Linebook library, including its extracted text, likes, and reading position.
- Remember reading position locally on the device.

Books, likes, and reading progress stay on the device. The app does not upload book content.

## Build with GitHub Actions

The repository includes `.github/workflows/android.yml`. Push to `main` or manually run **Build Linebook APK** from the Actions tab. Download the `linebook-debug-apk` artifact and extract `app-debug.apk`.

## Notes

- Removing a book removes it from Linebook and deletes Linebook's extracted copy. It does not delete the original PDF in Downloads or another folder.
- Sentence splitting is punctuation-based and may not perfectly handle abbreviations, initials, decimals, or unusual book formatting.
- Scanned-page OCR currently uses ML Kit's bundled Latin recognizer.
