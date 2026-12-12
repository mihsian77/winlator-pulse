package com.winlator.core;

import android.content.Context;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 图形驱动 / DX 包装器的清单加载器，数据在 assets/component_catalog.json。
 *
 * 只负责「列表 + 说明文字」这一层：读失败就返回 null，调用方回落到代码里的
 * 硬编码名字，所以清单坏了最多是说明文字没了，不会让容器页崩掉。
 * 运行时的 env、配置对话框这些还是按 id 走代码分支，没做成数据驱动。
 */
public final class ComponentCatalog {
    private static final String TAG = "ComponentCatalog";
    private static final String ASSET_PATH = "component_catalog.json";

    private static Map<String, Entry> cache;
    private static boolean loadFailed;

    private ComponentCatalog() {}

    public static final class Entry {
        public final String id;
        public final String api;
        public final String name;
        public final String description;
        public final String author;
        public final String license;
        public final String[] gpuTargets;
        public final String[] bundled;

        private Entry(JSONObject obj) {
            id = obj.optString("id");
            api = obj.optString("api");
            name = obj.optString("name", id);
            description = obj.optString("description", "");
            author = obj.optString("author", "");
            license = obj.optString("license", "");
            gpuTargets = toStringArray(obj.optJSONArray("gpuTargets"));
            bundled = toStringArray(obj.optJSONArray("bundled"));
        }

        /** 长按 / 点齿轮时弹的说明文字。 */
        public String info() {
            StringBuilder sb = new StringBuilder(name);
            if (!description.isEmpty()) sb.append("\n\n").append(description);
            if (!author.isEmpty()) sb.append("\n\n来源: ").append(author);
            if (!license.isEmpty()) sb.append("\n许可: ").append(license);
            if (gpuTargets.length > 0 && !(gpuTargets.length == 1 && "all".equals(gpuTargets[0]))) {
                sb.append("\n适配 GPU: ").append(join(gpuTargets));
            }
            if (bundled.length > 0) sb.append("\n随包: ").append(join(bundled));
            return sb.toString();
        }

        private static String join(String[] values) {
            StringBuilder sb = new StringBuilder();
            for (String value : values) {
                if (sb.length() > 0) sb.append(", ");
                sb.append(value);
            }
            return sb.toString();
        }
    }

    private static synchronized Map<String, Entry> load(Context context) {
        if (cache != null || loadFailed) return cache;

        Map<String, Entry> map = new LinkedHashMap<>();
        try {
            String json = readAsset(context, ASSET_PATH);
            JSONObject root = new JSONObject(json);
            putAll(map, root.optJSONArray("drivers"));
            putAll(map, root.optJSONArray("wrappers"));
        }
        catch (Exception e) {
            Log.w(TAG, "清单读取失败，回落到代码里的名字: " + e.getMessage());
            loadFailed = true;
            return null;
        }

        if (map.isEmpty()) {
            loadFailed = true;
            return null;
        }
        cache = map;
        return cache;
    }

    private static void putAll(Map<String, Entry> map, JSONArray array) {
        if (array == null) return;
        for (int i = 0; i < array.length(); i++) {
            JSONObject obj = array.optJSONObject(i);
            if (obj == null) continue;
            Entry entry = new Entry(obj);
            if (!entry.id.isEmpty()) map.put(entry.id, entry);
        }
    }

    private static String readAsset(Context context, String path) throws Exception {
        try (InputStream input = context.getAssets().open(path)) {
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            int length;
            while ((length = input.read(buffer)) != -1) output.write(buffer, 0, length);
            return output.toString(StandardCharsets.UTF_8.name());
        }
    }

    private static String[] toStringArray(JSONArray array) {
        if (array == null) return new String[0];
        String[] values = new String[array.length()];
        for (int i = 0; i < array.length(); i++) values[i] = array.optString(i, "");
        return values;
    }

    public static Entry get(Context context, String id) {
        if (context == null || id == null || id.isEmpty()) return null;
        Map<String, Entry> map = load(context);
        return map == null ? null : map.get(id);
    }

    public static String displayName(Context context, String id, String fallback) {
        Entry entry = get(context, id);
        return entry != null && !entry.name.isEmpty() ? entry.name : fallback;
    }

    public static String info(Context context, String id) {
        Entry entry = get(context, id);
        return entry == null ? null : entry.info();
    }

    /** 按 api 取 id 顺序，vulkan / opengl / d3d / d3d12 / ddraw。没有就返回空数组。 */
    public static String[] idsFor(Context context, String api) {
        if (context == null || api == null) return new String[0];
        Map<String, Entry> map = load(context);
        if (map == null) return new String[0];

        int count = 0;
        for (Entry entry : map.values()) if (api.equals(entry.api)) count++;
        String[] ids = new String[count];
        int index = 0;
        for (Entry entry : map.values()) if (api.equals(entry.api)) ids[index++] = entry.id;
        return ids;
    }
}
