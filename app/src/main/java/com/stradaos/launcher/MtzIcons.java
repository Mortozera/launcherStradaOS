package com.stradaos.launcher;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import java.io.*;
import java.util.*;
import java.util.zip.*;

/** Reads authorized MTZ icon images only; never executes theme code. */
final class MtzIcons {
    private static final long LIMIT = 100L * 1024 * 1024;
    private static final int ENTRY_LIMIT = 8 * 1024 * 1024;
    private static final int MAX_ICONS = 256;
    private long total;
    private int entries;
    private final Map<String, Bitmap> icons = new LinkedHashMap<>();
    static Map<String, Bitmap> read(InputStream input) throws IOException {
        if (input == null) throw new IOException("Arquivo indisponível");
        MtzIcons reader = new MtzIcons();
        try (InputStream in = input) { reader.scan(in, false); }
        return reader.icons;
    }
    private void scan(InputStream input, boolean nested) throws IOException {
        try (ZipInputStream zip = new ZipInputStream(input)) {
            ZipEntry entry;
            byte[] buffer = new byte[8192];
            while ((entry = zip.getNextEntry()) != null) {
                if (++entries > 4096) throw new IOException("Pacote grande demais");
                String name = entry.getName();
                boolean archive = !nested && (name.equals("icons") || name.equals("icons.zip"));
                boolean image = !entry.isDirectory() && (nested || name.startsWith("icons/"))
                    && name.toLowerCase(Locale.ROOT).matches(".*\\.(png|webp|jpg|jpeg)");
                ByteArrayOutputStream out = archive || image ? new ByteArrayOutputStream() : null;
                int n;
                while ((n = zip.read(buffer)) != -1) {
                    total += n;
                    if (total > LIMIT) throw new IOException("Limite de extração");
                    if (out != null) {
                        if (out.size() + n > (archive ? 32 * 1024 * 1024 : ENTRY_LIMIT))
                            throw new IOException("Recurso grande demais");
                        out.write(buffer, 0, n);
                    }
                }
                if (archive) scan(new ByteArrayInputStream(out.toByteArray()), true);
                else if (image && icons.size() < MAX_ICONS) {
                    String key = name.substring(name.lastIndexOf('/') + 1);
                    key = key.substring(0, key.lastIndexOf('.'));
                    if (!key.matches("[A-Za-z0-9_.$-]{1,200}") || icons.containsKey(key)) continue;
                    byte[] data = out.toByteArray();
                    BitmapFactory.Options o = new BitmapFactory.Options();
                    o.inJustDecodeBounds = true;
                    BitmapFactory.decodeByteArray(data, 0, data.length, o);
                    if (o.outWidth <= 0 || o.outHeight <= 0 || o.outWidth > 8192 || o.outHeight > 8192) continue;
                    o.inSampleSize = 1;
                    while (Math.max(o.outWidth, o.outHeight) / o.inSampleSize > 384) o.inSampleSize *= 2;
                    o.inJustDecodeBounds = false;
                    Bitmap b = BitmapFactory.decodeByteArray(data, 0, data.length, o);
                    if (b != null) { Bitmap fitted = AppIcons.fit(b); b.recycle(); icons.put(key, fitted); }
                }
            }
        }
    }
    static Bitmap match(Map<String, Bitmap> icons, String pkg, String cls) {
        Bitmap b = icons.get(pkg + "." + cls);
        if (b == null) b = icons.get(cls);
        if (b == null) b = icons.get(pkg);
        return b;
    }
}
