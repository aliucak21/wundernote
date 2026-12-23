package com.aliucak21.wundernote;

import android.content.Context;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;

public class WunderNoteBackup {

    public static void write(Context context, String json) {
        try {
            File dir = new File(context.getExternalFilesDir(null), "Documents/WunderNote");
            if (!dir.exists()) dir.mkdirs();
            File file = new File(dir, "wundernote-auto-backup.json");
            FileOutputStream fos = new FileOutputStream(file, false);
            OutputStreamWriter writer = new OutputStreamWriter(fos, StandardCharsets.UTF_8);
            writer.write(json);
            writer.flush();
            writer.close();
        } catch (Exception ignored) {
        }
    }
}
