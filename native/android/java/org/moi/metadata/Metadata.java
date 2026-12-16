package org.moi.metadata;

import android.app.Activity;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.provider.DocumentsContract;
import android.provider.OpenableColumns;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

public final class Metadata {
    private Metadata() {}

    // Provider queries can block. This runs independently of the UI player.
    public static byte[] metadata(Activity owner, byte[] raw, int side) {
        String path = new String(raw, StandardCharsets.UTF_8);
        if (side < 0) {
            try {
                String result = side == -7 ? tags(owner, Uri.parse(path))
                    : (side == -6 || side == -9) ? directory(owner, Uri.parse(path), side == -9) : null;
                return result == null ? null : result.getBytes(StandardCharsets.UTF_8);
            } catch (RuntimeException e) { return null; }
        }
        Uri uri = Uri.parse(path);
        if (!"content".equals(uri.getScheme())) return null;
        if (side > 0) return artwork(owner, uri, side);
        String[] columns = {OpenableColumns.DISPLAY_NAME};
        try {
            // Providers expose the root's name through its document, not the tree grant.
            if (DocumentsContract.isTreeUri(uri) && !DocumentsContract.isDocumentUri(owner, uri))
                uri = DocumentsContract.buildDocumentUriUsingTree(uri, DocumentsContract.getTreeDocumentId(uri));
            try (Cursor cursor = owner.getContentResolver().query(uri, columns, null, null, null)) {
                if (cursor != null && cursor.moveToFirst() && !cursor.isNull(0))
                    return cursor.getString(0).getBytes(StandardCharsets.UTF_8);
            }
        } catch (RuntimeException ignored) {
            // Access may have expired or the provider may not implement this column.
        }
        return null;
    }

    private static String directory(Activity owner, Uri tree, boolean versioned) {
        if (!DocumentsContract.isTreeUri(tree)) return null;
        String id = DocumentsContract.isDocumentUri(owner, tree)
            ? DocumentsContract.getDocumentId(tree) : DocumentsContract.getTreeDocumentId(tree);
        Uri children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, id);
        String[] fields = {DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            OpenableColumns.DISPLAY_NAME, DocumentsContract.Document.COLUMN_MIME_TYPE};
        Cursor listing;
        if (versioned) {
            String[] extended = {fields[0], fields[1], fields[2],
                DocumentsContract.Document.COLUMN_LAST_MODIFIED, OpenableColumns.SIZE};
            try {
                listing = owner.getContentResolver().query(children, extended, null, null, null);
            } catch (IllegalArgumentException | UnsupportedOperationException unsupported) {
                listing = owner.getContentResolver().query(children, fields, null, null, null);
            }
        } else listing = owner.getContentResolver().query(children, fields, null, null, null);
        StringBuilder out = new StringBuilder();
        try (Cursor cursor = listing) {
            if (cursor == null || cursor.getExtras().getBoolean(DocumentsContract.EXTRA_LOADING, false))
                return null;
            int modified = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED);
            int size = cursor.getColumnIndex(OpenableColumns.SIZE);
            while (cursor.moveToNext()) {
                String name = cursor.getString(1);
                if (cursor.isNull(0) || name == null || name.indexOf('\0') >= 0) continue;
                boolean dir = DocumentsContract.Document.MIME_TYPE_DIR.equals(cursor.getString(2));
                out.append(dir ? 'd' : 'f').append('\0')
                   .append(DocumentsContract.buildDocumentUriUsingTree(tree, cursor.getString(0)))
                   .append('\0').append(name).append('\0');
                if (versioned) {
                    boolean dated = !dir && modified >= 0 && !cursor.isNull(modified);
                    boolean sized = !dir && size >= 0 && !cursor.isNull(size);
                    if (dated) out.append(cursor.getLong(modified));
                    if (dated || sized) out.append(':');
                    if (sized) out.append(cursor.getLong(size));
                    out.append('\0');
                }
                if (out.length() >= 4194304) return null;
            }
        }
        return out.append('\0').toString();
    }

    private static String tags(Activity owner, Uri uri) {
        if (!"content".equals(uri.getScheme())) return null;
        MediaMetadataRetriever reader = new MediaMetadataRetriever();
        try {
            reader.setDataSource(owner, uri);
            StringBuilder out = new StringBuilder();
            for (int field : new int[]{MediaMetadataRetriever.METADATA_KEY_TITLE,
                    MediaMetadataRetriever.METADATA_KEY_ARTIST, MediaMetadataRetriever.METADATA_KEY_ALBUM,
                    MediaMetadataRetriever.METADATA_KEY_DURATION}) {
                String value = reader.extractMetadata(field);
                if (value != null) out.append(value.replace('\0', ' '));
                out.append('\0');
            }
            return out.toString();
        } finally {
            try { reader.release(); } catch (Exception ignored) {}
        }
    }

    private static byte[] artwork(Activity owner, Uri uri, int side) {
        MediaMetadataRetriever reader = new MediaMetadataRetriever();
        Bitmap source = null, target = null;
        try {
            reader.setDataSource(owner, uri);
            byte[] data = reader.getEmbeddedPicture();
            if (data != null) {
                if (data.length > 16 * 1024 * 1024) return null;
                BitmapFactory.Options opts = new BitmapFactory.Options();
                opts.inJustDecodeBounds = true;
                BitmapFactory.decodeByteArray(data, 0, data.length, opts);
                int w = opts.outWidth, h = opts.outHeight;
                if (w < 1 || h < 1 || (long)w * h > 32000000) return null;
                opts.inJustDecodeBounds = false;
                opts.inSampleSize = 1;
                while (Math.max(w, h) / opts.inSampleSize > 2 * side) opts.inSampleSize *= 2;
                source = BitmapFactory.decodeByteArray(data, 0, data.length, opts);
            } else if (android.os.Build.VERSION.SDK_INT >= 27 &&
                       "yes".equals(reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO))) {
                source = reader.getScaledFrameAtTime(-1, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, side, side);
            }
            if (source == null) return null;
            int edge = Math.min(source.getWidth(), source.getHeight());
            int x = (source.getWidth() - edge) / 2, y = (source.getHeight() - edge) / 2;
            target = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(target);
            canvas.drawColor(0xff171b24);
            canvas.drawBitmap(source, new Rect(x, y, x + edge, y + edge),
                new Rect(0, 0, side, side), new Paint(Paint.FILTER_BITMAP_FLAG));
            ByteBuffer rgba = ByteBuffer.allocate(4 * side * side);
            target.copyPixelsToBuffer(rgba);
            return rgba.array();
        } catch (RuntimeException ignored) {
            return null;
        } finally {
            if (source != null) source.recycle();
            if (target != null) target.recycle();
            try { reader.release(); } catch (Exception ignored) {}
        }
    }
}
