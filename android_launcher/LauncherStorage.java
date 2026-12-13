package com.stepspro.psychout;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Environment;
import android.os.StatFs;
import org.json.JSONObject;
import java.io.*;
import java.util.*;
import java.util.zip.*;

public class LauncherStorage {

    public static class ModEntry {
        public String folderName;
        public String title;
        public String description;
        public boolean enabled;
        public Bitmap icon;
        public File folder;
    }

    public static File getBaseDir() {
        File dir = new File(Environment.getExternalStorageDirectory(), ".PsychOutEngine");
        if (!dir.exists()) dir.mkdirs();
        return dir;
    }

    public static File getModsDir() {
        File dir = new File(getBaseDir(), "mods");
        if (!dir.exists()) dir.mkdirs();
        return dir;
    }

    public static String getFreeSpaceText() {
        try {
            StatFs stat = new StatFs(Environment.getExternalStorageDirectory().getPath());
            long availBytes = stat.getAvailableBlocksLong() * stat.getBlockSizeLong();
            double gb = availBytes / (1024.0 * 1024.0 * 1024.0);
            return String.format(Locale.US, "%.1f ГБ свободно", gb);
        } catch (Exception e) {
            return "Память доступна";
        }
    }

    public static List<ModEntry> loadMods() {
        List<ModEntry> result = new ArrayList<>();
        File modsDir = getModsDir();
        File listFile = new File(getBaseDir(), "modsList.txt");

        Map<String, Boolean> statusMap = new LinkedHashMap<>();
        if (listFile.exists()) {
            try (BufferedReader br = new BufferedReader(new FileReader(listFile))) {
                String line;
                while ((line = br.readLine()) != null) {
                    line = line.trim();
                    if (line.isEmpty() || !line.contains("|")) continue;
                    String[] parts = line.split("\\|", 2);
                    statusMap.put(parts[0], "1".equals(parts[1]));
                }
            } catch (Exception ignored) {}
        }

        File[] files = modsDir.listFiles();
        Set<String> existingFolders = new HashSet<>();
        if (files != null) {
            Arrays.sort(files);
            for (File f : files) {
                if (!f.isDirectory() || f.getName().startsWith(".")) continue;
                existingFolders.add(f.getName());
                if (!statusMap.containsKey(f.getName())) {
                    statusMap.put(f.getName(), true);
                }
            }
        }

        for (Map.Entry<String, Boolean> entry : statusMap.entrySet()) {
            String name = entry.getKey();
            if (!existingFolders.contains(name)) continue;
            File modFolder = new File(modsDir, name);
            ModEntry m = new ModEntry();
            m.folderName = name;
            m.folder = modFolder;
            m.enabled = entry.getValue();
            m.title = name;
            m.description = "Нет описания (отсутствует pack.json)";

            File packJson = new File(modFolder, "pack.json");
            if (packJson.exists()) {
                try {
                    String raw = readTextFile(packJson);
                    JSONObject obj = new JSONObject(raw);
                    if (obj.has("name") && !obj.getString("name").trim().isEmpty()) {
                        m.title = obj.getString("name");
                    }
                    if (obj.has("description") && !obj.getString("description").trim().isEmpty()) {
                        m.description = obj.getString("description");
                    }
                } catch (Exception ignored) {}
            }

            File packPng = new File(modFolder, "pack.png");
            if (packPng.exists()) {
                try {
                    m.icon = BitmapFactory.decodeFile(packPng.getAbsolutePath());
                } catch (Exception ignored) {}
            }
            result.add(m);
        }
        saveModsList(result);
        return result;
    }

    public static void saveModsList(List<ModEntry> mods) {
        File listFile = new File(getBaseDir(), "modsList.txt");
        try (PrintWriter pw = new PrintWriter(new FileWriter(listFile))) {
            for (ModEntry m : mods) {
                pw.println(m.folderName + "|" + (m.enabled ? "1" : "0"));
            }
        } catch (Exception ignored) {}
    }

    public static void deleteRecursive(File fileOrDir) {
        if (fileOrDir.isDirectory()) {
            File[] children = fileOrDir.listFiles();
            if (children != null) {
                for (File child : children) deleteRecursive(child);
            }
        }
        fileOrDir.delete();
  }
      public static String installModFromUri(Context ctx, Uri uri, String displayName) throws Exception {
        File tempDir = new File(ctx.getCacheDir(), "mod_unpack_" + System.currentTimeMillis());
        tempDir.mkdirs();

        try (InputStream is = ctx.getContentResolver().openInputStream(uri);
             ZipInputStream zis = new ZipInputStream(new BufferedInputStream(is))) {
            ZipEntry entry;
            byte[] buffer = new byte[8192];
            while ((entry = zis.getNextEntry()) != null) {
                String name = entry.getName().replace("\\", "/");
                if (name.startsWith("/")) name = name.substring(1);
                if (name.isEmpty() || name.startsWith("__MACOSX") || name.contains("..")) continue;

                File outFile = new File(tempDir, name);
                if (entry.isDirectory()) {
                    outFile.mkdirs();
                } else {
                    if (outFile.getParentFile() != null) outFile.getParentFile().mkdirs();
                    try (FileOutputStream fos = new FileOutputStream(outFile)) {
                        int len;
                        while ((len = zis.read(buffer)) > 0) {
                            fos.write(buffer, 0, len);
                        }
                    }
                }
                zis.closeEntry();
            }
        }

        File[] topItems = tempDir.listFiles();
        File sourceRoot = tempDir;
        String finalModName = displayName.replaceAll("(?i)\\.zip$", "").trim();
        if (finalModName.isEmpty()) finalModName = "InstalledMod";

        if (topItems != null && topItems.length == 1 && topItems[0].isDirectory()) {
            sourceRoot = topItems[0];
            finalModName = sourceRoot.getName();
        }

        File destDir = new File(getModsDir(), finalModName);
        if (destDir.exists()) deleteRecursive(destDir);
        copyDirectory(sourceRoot, destDir);
        deleteRecursive(tempDir);
        return finalModName;
    }

    private static void copyDirectory(File src, File dst) throws IOException {
        if (src.isDirectory()) {
            if (!dst.exists()) dst.mkdirs();
            String[] children = src.list();
            if (children != null) {
                for (String child : children) {
                    copyDirectory(new File(src, child), new File(dst, child));
                }
            }
        } else {
            try (InputStream in = new FileInputStream(src); OutputStream out = new FileOutputStream(dst)) {
                byte[] buf = new byte[8192];
                int len;
                while ((len = in.read(buf)) > 0) out.write(buf, 0, len);
            }
        }
    }

    public static String validateActiveMods() {
        List<ModEntry> mods = loadMods();
        int activeCount = 0;
        int warnings = 0;
        StringBuilder sb = new StringBuilder();

        for (ModEntry m : mods) {
            if (!m.enabled) continue;
            activeCount++;
            File pack = new File(m.folder, "pack.json");
            if (!pack.exists()) {
                warnings++;
                sb.append("• [").append(m.folderName).append("]: нет pack.json\n");
            }
            File songsDir = new File(m.folder, "songs");
            if (songsDir.exists() && songsDir.isDirectory()) {
                File[] songs = songsDir.listFiles();
                if (songs != null) {
                    for (File s : songs) {
                        if (!s.isDirectory()) continue;
                        File inst = new File(s, "Inst.ogg");
                        if (!inst.exists()) {
                            warnings++;
                            sb.append("• [").append(m.folderName).append("/").append(s.getName()).append("]: нет Inst.ogg\n");
                        }
                        File[] jsons = s.listFiles((d, n) -> n.endsWith(".json"));
                        if (jsons != null) {
                            for (File jf : jsons) {
                                try {
                                    new JSONObject(readTextFile(jf));
                                } catch (Exception e) {
                                    warnings++;
                                    sb.append("• Битый JSON: ").append(s.getName()).append("/").append(jf.getName()).append("\n");
                                }
                            }
                        }
                    }
                }
            }
        }
        if (activeCount == 0) return "Нет включённых модов для проверки.";
        if (warnings == 0) return "Проверено модов: " + activeCount + ". Ошибок не найдено!";
        return "Проверено модов: " + activeCount + ", проблем: " + warnings + ":\n" + sb.toString().trim();
    }

    public static String getLatestCrashLog() {
        File crashDir = new File(getBaseDir(), "crash");
        if (!crashDir.exists() || !crashDir.isDirectory()) {
            return "Папка crash/ пуста — вылетов ещё не зафиксировано.";
        }
        File[] logs = crashDir.listFiles();
        if (logs == null || logs.length == 0) {
            return "Краш-логов не найдено.";
        }
        Arrays.sort(logs, (a, b) -> Long.compare(b.lastModified(), a.lastModified()));
        try {
            String content = readTextFile(logs[0]);
            if (content.length() > 1800) content = content.substring(0, 1800) + "\n... [обрезано]";
            return "Файл: " + logs[0].getName() + "\n\n" + content;
        } catch (Exception e) {
            return "Ошибка чтения лога: " + e.getMessage();
        }
    }

    public static File exportModToZip(Context ctx, ModEntry mod) throws IOException {
        File outZip = new File(ctx.getCacheDir(), mod.folderName + ".zip");
        if (outZip.exists()) outZip.delete();
        try (ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(outZip))) {
            zipFolderRecursive(mod.folder, mod.folderName, zos);
        }
        return outZip;
    }

    private static void zipFolderRecursive(File file, String entryName, ZipOutputStream zos) throws IOException {
        if (file.isDirectory()) {
            File[] children = file.listFiles();
            if (children != null) {
                for (File child : children) {
                    zipFolderRecursive(child, entryName + "/" + child.getName(), zos);
                }
            }
        } else {
            zos.putNextEntry(new ZipEntry(entryName));
            try (FileInputStream fis = new FileInputStream(file)) {
                byte[] buf = new byte[8192];
                int len;
                while ((len = fis.read(buf)) > 0) zos.write(buf, 0, len);
            }
            zos.closeEntry();
        }
    }

    public static String optimizeModsForMobile() {
        List<ModEntry> mods = loadMods();
        int heavyVideos = 0;
        int patchedScripts = 0;

        for (ModEntry m : mods) {
            if (!m.enabled) continue;
            List<File> allFiles = new ArrayList<>();
            collectFiles(m.folder, allFiles);
            for (File f : allFiles) {
                String lower = f.getName().toLowerCase(Locale.US);
                if (lower.endsWith(".mp4") && f.length() > 15 * 1024 * 1024) {
                    heavyVideos++;
                } else if (lower.endsWith(".lua") || lower.endsWith(".hx")) {
                    try {
                        String code = readTextFile(f);
                        if (code.contains("initLuaShader") || code.contains("setSpriteShader")) {
                            File bak = new File(f.getAbsolutePath() + ".bak");
                            if (!bak.exists()) writeTextFile(bak, code);
                            String patched = code.replace("initLuaShader", "-- initLuaShader")
                                                 .replace("setSpriteShader", "-- setSpriteShader");
                            writeTextFile(f, patched);
                            patchedScripts++;
                        }
                    } catch (Exception ignored) {}
                }
            }
        }
        return "Оптимизация завершена!\n• Отключены тяжёлые шейдеры в скриптах: " + patchedScripts + " (созданы .bak)\n• Найдено тяжёлых видео (>15 МБ): " + heavyVideos;
    }

    private static void collectFiles(File dir, List<File> out) {
        File[] list = dir.listFiles();
        if (list == null) return;
        for (File f : list) {
            if (f.isDirectory()) collectFiles(f, out);
            else out.add(f);
        }
    }

    private static String readTextFile(File f) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (FileInputStream fis = new FileInputStream(f)) {
            byte[] buf = new byte[4096];
            int len;
            while ((len = fis.read(buf)) > 0) baos.write(buf, 0, len);
        }
        return baos.toString("UTF-8");
    }

    private static void writeTextFile(File f, String content) throws IOException {
        try (FileOutputStream fos = new FileOutputStream(f)) {
            fos.write(content.getBytes("UTF-8"));
        }
    }
}
