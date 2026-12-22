# moi-metadata

Read media tags, directory entries and embedded artwork independently of playback.

**0.5.0** for moi 2.0.0-beta.1 · [API reference](https://moi-meta.github.io/moi/v2.0.0-beta.1/#moi-metadata@0.5.0) · [Registry](https://moi-meta.github.io/moi-registry/?package=moi-metadata@0.5.0) · [For moi 1.1](https://github.com/moi-meta/moi-metadata/tree/v0.4.0)

Read tags, directory entries and embedded artwork without opening a player.

**Targets** Windows x64, Linux x64, macOS ARM64 and x64, Android ARM64 and x86-64

The [editor metadata](moi-editor.json) ships with this version. Run `moi deps .` in your project to load it in VS Code and Zed.

## Use in a project

Run from the directory containing `moi.json`.

```sh
moi add moi-metadata@0.5.0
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

From a [moi 2.0.0-beta.1](https://github.com/moi-meta/moi/blob/v2.0.0-beta.1/docs/testing.md#testing-an-app) checkout, run `moi test --suite package-probe --source ../moi-metadata`. This builds a temporary release from the local package and runs [the probe](tests/probe/main.moi) with the SDK’s expectations.

## Public API

Select a call for its parameters, return value, examples and source. For local help use `moi api list moi-metadata`.

### `moi-metadata`

`(import moi-metadata:metadata)`

| Call | Purpose |
| --- | --- |
| [`(metadata/cover-art path side)`](https://moi-meta.github.io/moi/v2.0.0-beta.1/#moi-metadata@0.5.0/cover-art) | Decode embedded artwork into a square bitmap. The side length must be 1 to 1024 pixels. |
| [`(metadata/cover-rgba path side)`](https://moi-meta.github.io/moi/v2.0.0-beta.1/#moi-metadata@0.5.0/cover-rgba) | Decode embedded cover art to raw square RGBA pixels. The integer side length must be 1 to 1024. |
| [`(metadata/directory-entries path)`<br>`(metadata/directory-entries path mode)`](https://moi-meta.github.io/moi/v2.0.0-beta.1/#moi-metadata@0.5.0/directory-entries) | List one folder level. Pass `'versioned` to include a change token for incremental indexing. Run expensive scans on a worker. |
| [`(metadata/display-name path)`](https://moi-meta.github.io/moi/v2.0.0-beta.1/#moi-metadata@0.5.0/display-name) | Read the last path component or ask the Android document provider for a display name. |
| [`(metadata/media-tags path)`](https://moi-meta.github.io/moi/v2.0.0-beta.1/#moi-metadata@0.5.0/media-tags) | Read the title, artist, album and duration from a file or content URI. |
