# Stacks

A reader for your comics and books, straight from your Calibre library.

You point it at the Content server on your computer, and your shelf appears as a wall of covers. Tap one, and it opens.

## What it does

- **Browse and search the library.** Covers, titles, authors, series. Search runs on the server, so it works the same as Calibre's own search box.
- **Groups.** Switch the shelf to Series, Authors, Publishers or Tags to browse by those instead of one long list. Open a group to get its books, with a series in reading order and its first cover on the row.
- **Shelves or list.** Covers stand on wooden shelves against a grain back panel that scrolls with them. Pick two to five books per shelf, and turn the titles on the shelf lip on or off; even covers alone sit in a real case. The wood comes in warm oak, walnut or black ash. Switch the layout to get rows that lead with the title instead.
- **Your taps.** A tap can open the details or go straight into the book, and a long press can do the other. Finished covers can carry a green tick on their top corner, or leave it off. The filter and the settings cog are on every shelf and group page.
- **Filter and sort.** Narrow the whole shelf to what you haven't read, and sort by title, series, date added or date published.
- **The next issue.** Finish an issue and the next one in the series is a tap away.
- **Read comics.** Page by page, pinch to zoom, a slider when you want to jump. Tap the right side to go on, the left to go back, the middle for the controls.
- **Keep books on the phone.** One tap downloads a book and keeps it in the Saved tab, for when there's no signal.
- **Remember your place.** Stacks saves where you are, and writes it back to the server, so Calibre knows how far through a book you are.
- **Your language.** Leave it on the phone's language, or pick one of thirty in the settings. Right-to-left languages flip the whole layout.

## Getting it onto your phone

Open the [latest release](https://github.com/cqrt/stacks/releases/latest) and install the APK. Android will ask whether to allow the install; that's normal for an app that doesn't come from the Play Store.

Later releases install over the top without losing your place.

## Connecting

In Calibre, open Connect/share and start the content server. It shows an address and a port, usually something like `192.168.1.20:8080`.

Type that address into Stacks, with a username and password from the server's user accounts.

Progress is only saved on the server for a signed-in user. Without an account, Stacks still reads, but your place stays on the phone.

## Reading

Comics open full screen. Swipe a page across, or tap its right side to go on and the left to go back. Tap the middle for the page slider. Pinch to zoom in on a panel, and double tap to jump back out.

At the end of an issue, tap forward once more and you get the end card: the next issue in the series, with Read next. It's also in the menu.

Novels (EPUB) open a chapter at a time. Tap the right side to scroll down, the middle for the controls, and the contents button to jump to a chapter. Text size is in the settings.

Reading right to left, as manga is printed, is a switch in the settings.

## Keeping books offline

Open a book, then tap Keep offline. It lands in the Saved tab and stays until you remove it.

Books you read without keeping them are cached on the phone for a while. Settings has Clear cache for those.

Covers are kept on the phone too, so the shelf opens without fetching them again every time.

Covers per shelf sets two to five books on each board; the cover is fetched a little sharper when fewer share a shelf. Titles on the shelf puts the title on the board's lip, or hides it for shorter shelves. Covers can load the small thumbnail or the full cover. In the list layout, the thumbnail beside each row has its own size, so the title keeps its room. The covers on the series, author, publisher and tag rows follow the same size and the same Cover quality choice, so a bigger row doesn't turn soft.

In the list layout, each series row says how many of its issues you've read, with a thin bar under the name. Each issue row says where it sits in the series, its format, size and page count, then when it was added and its tags.

## What it doesn't do yet

- PDFs and audiobooks.
- Calibre-Web or other OPDS servers. This talks to Calibre's own Content server.
- Adding or editing books. It's a reader.
- EPUB layout is plain: chapters scroll, images fit the width, and a fixed-layout cover may not look like Calibre's own viewer.

## How it's built

Kotlin and Jetpack Compose, with Material 3. It uses the Content server's own JSON API, with digest authentication, because that is what the server speaks over plain HTTP. Comic pages are decoded from the archive one at a time and cached in a small bitmap pool, so a 300 MB book costs one page in memory.

Notes on the server side are in [docs/calibre-api.md](docs/calibre-api.md).








