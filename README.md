# moi-metadata

Read tags, directory entries and embedded artwork without opening a player.

**[0.2.1](https://github.com/moi-meta/moi-metadata/releases/tag/v0.2.1)** · [moi SDK](https://github.com/moi-meta/moi#installation) 0.71.0 or later in the 0.x series

**Targets** Windows x64, Linux x64, macOS ARM64 and x64, Android ARM64 and x86-64

The [editor metadata](moi-editor.json) ships with this version. Run `moi deps .` in your project to load it in VS Code and Zed. For an older SDK, keep the [previous release](https://github.com/moi-meta/moi-metadata/releases/tag/v0.2.0).

## Use in a project

Run from the directory containing `moi.json`.

```sh
moi add moi-metadata@0.2.1
```

```scheme
(import moi-metadata:metadata)

(defn inspect-track [path]
  (list (metadata/display-name path)
        (metadata/media-tags path)
        (metadata/cover-art path 256)))
```

Use a local path on Windows, macOS and Linux or a granted content URI on Android. Run potentially blocking reads on a [worker](https://github.com/moi-meta/moi/blob/main/docs/async.md). Compare versioned entries before rereading tags and artwork during a rescan. `cover-art` returns a square bitmap or `#f`. `cover-rgba` returns the raw RGBA bytes or `#f`. Pass a side from 1 to 1024 pixels. `directory-entries` enumerates the immediate children of a directory or document tree. Pass a second argument of `'versioned` for change tracking.

macOS uses AVFoundation for local tags and duration and ImageIO for embedded JPEG and PNG covers. Windows uses Shell properties and WIC. Linux requires MediaInfo and GdkPixbuf development packages. Android uses the system content resolver and MediaMetadataRetriever. Native plugins can query the `moi.metadata` revision 1 table defined in [metadata.h](native/metadata.h).

The package requires neither moi-playback nor a decoder. [MIT license](LICENSE).

See [Sona](https://github.com/moi-meta/moi/tree/main/examples/sona) for a working example.

## Release probe

From a [moi 0.83.0 or later](https://github.com/moi-meta/moi/blob/main/docs/testing.md#testing-an-app) checkout, run `moi test --suite package-probe --source ../moi-metadata`. This builds a temporary release from the local package and runs [the probe](tests/probe/main.moi) with the SDK’s expectations.
