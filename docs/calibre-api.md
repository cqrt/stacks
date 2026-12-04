# The Calibre Content server, as Stacks uses it

The Content server has its own JSON API, which its web reader uses. Stacks talks
to that rather than to OPDS, which struggles with large libraries and carries
less information.

## Authentication

`/ajax/...` and `/get/...` require a login whenever the server runs with
`--enable-auth`.

Over plain HTTP the server's default `auto` mode answers with **digest**; behind
TLS it uses basic. Stacks answers both from an OkHttp `Authenticator`.

Digest needs the request URI exactly as sent. The URI is
`url.encodedPath` plus `?encodedQuery`.

Progress sync needs a signed-in user: the server stores positions per user, and
rejects anonymous writes.

## Endpoints Stacks uses

| Request | What it gives |
| --- | --- |
| `GET /ajax/library-info` | The default library id and its display name |
| `GET /ajax/search/{lib}?query=&num=&offset=&sort=&sort_order=` | `book_ids` and `total_num` |
| `GET /ajax/books/{lib}?ids=1,2&category_urls=false` | Metadata per book: title, authors, series, series_index, formats, format_metadata (size), thumbnail, cover, timestamp, tags, comments, pages |
| `GET /get/thumb/{id}/{lib}` | A small JPEG for the grid |
| `GET /get/cover/{id}/{lib}` | The full cover |
| `GET /get/{fmt}/{id}/{lib}` | The book file, for example `/get/cbz/12/lib` |
| `POST /book-set-last-read-position/{lib}/{id}/{fmt}` | Saves a position. Body: `{"device": "...", "cfi": "...", "pos_frac": 0.0-1.0}` |
| `GET /book-get-last-read-position/{lib}/{id}-{fmt}` | Positions for that book, per device |

The `cfi` field is opaque to the server. Its own viewer puts an EPUB CFI there.
Stacks puts a small JSON record (page, pages, percent, spine, scroll, updated
time) in it, and uses `pos_frac` for the percentage, so Calibre can still show
how far through a book you are.

## Sorting

`sort` takes a Calibre field name: `title`, `timestamp`, `author_sort`.
`sort_order` is `asc` or `desc`.

## Things worth knowing

- The server's `auto` auth mode picks digest over plain HTTP and basic over
  TLS. Both are answered.
- A library can only be written by one program at a time. `calibredb` refuses
  to add books while `calibre-server` has the same library open.
- Cover generation can be slow the first time a book is shown; a 408 means the
  server was busy, and a retry usually works.
