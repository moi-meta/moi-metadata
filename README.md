# moi-metadata

Read tags, directory entries and embedded artwork without opening a player. Requires moi 0.46.0 or later in the 0.x series.

```sh
moi add moi-metadata@0.1.0
```

```scheme
(import moi-metadata:metadata)

(defn inspect [path]
  (list (metadata/display-name path)
        (metadata/media-tags path)
        (metadata/cover-art path 256)))
```

Use a local path on Windows and Linux or a granted content URI on Android. Run potentially blocking reads on a worker. `cover-art` returns a square bitmap or `#f`. `cover-rgba` returns the raw RGBA bytes or `#f`. Pass a side from 1 to 1024 pixels. `directory-entries` enumerates the immediate children of a directory or document tree. Pass a second argument of `'versioned` for change tracking.

Windows uses Shell properties and WIC. Linux requires MediaInfo and GdkPixbuf development packages. Android uses the system content resolver and MediaMetadataRetriever. Native plugins can query the `moi.metadata` revision 1 table defined in [metadata.h](native/metadata.h).

The package requires neither moi-playback nor a decoder. [MIT license](LICENSE).
