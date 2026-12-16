# moi-metadata

Read tags, directory entries and embedded artwork without opening a player.

**[0.1.0](https://github.com/moi-meta/moi-metadata/releases/tag/v0.1.0)** · [moi SDK](https://github.com/moi-meta/moi#installation) 0.46.0 or later in the 0.x series

**Targets** Windows x64, Android ARM64, Android x86-64 and Linux x64

## Use in a project

Run from the directory containing `moi.json`.

```sh
moi add moi-metadata@0.1.0
```

```scheme
(import moi-metadata:metadata)

(defn inspect-track [path]
  (list (metadata/display-name path)
        (metadata/media-tags path)
        (metadata/cover-art path 256)))
```

Use a local path on Windows and Linux or a granted content URI on Android. Run potentially blocking reads on a [worker](https://github.com/moi-meta/moi/blob/main/docs/async.md). Compare versioned entries before rereading tags and artwork during a rescan. `cover-art` returns a square bitmap or `#f`. `cover-rgba` returns the raw RGBA bytes or `#f`. Pass a side from 1 to 1024 pixels. `directory-entries` enumerates the immediate children of a directory or document tree. Pass a second argument of `'versioned` for change tracking.

Windows uses Shell properties and WIC. Linux requires MediaInfo and GdkPixbuf development packages. Android uses the system content resolver and MediaMetadataRetriever. Native plugins can query the `moi.metadata` revision 1 table defined in [metadata.h](native/metadata.h).

The package requires neither moi-playback nor a decoder. [MIT license](LICENSE).

See [Sona](https://github.com/moi-meta/moi/tree/main/examples/sona) for a working example.
