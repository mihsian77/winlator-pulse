package com.winlator.box64.rc;

import android.content.Context;

import androidx.annotation.NonNull;

import com.winlator.core.FileUtils;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

public class RCFile implements Comparable<RCFile> {
    public final int id;
    private String name = "";
    private ArrayList<RCGroup> groups = new ArrayList<>();
    private final Context context;

    public RCFile(Context context, int id) {
        this.context = context;
        this.id = id;
    }

    public List<RCGroup> getGroups() {
        return groups;
    }

    public void removeGroup(RCGroup group) {
        groups.remove(group);
    }

    public JSONObject toJson() throws JSONException {
        JSONObject profileData = new JSONObject();
        profileData.put("id", id);
        profileData.put("name", name);
        JSONArray groupsJSONArray = new JSONArray();

        for (RCGroup group : groups) {
            JSONObject groupData = new JSONObject();
            groupData.put("name", group.getGroupName());
            groupData.put("desc", group.getGroupDesc());
            groupData.put("enabled", group.isEnabled());
            JSONArray itemsJSONArray = new JSONArray();
            for (RCItem item : group.getItems()) {
                JSONObject itemData = new JSONObject();
                itemData.put("processName", item.getProcessName());
                itemData.put("desc", item.getItemDesc());
                itemData.put("vars", new JSONObject(item.getVarMap()));
                itemsJSONArray.put(itemData);
            }
            groupData.put("items", itemsJSONArray);
            groupsJSONArray.put(groupData);
        }
        profileData.put("groups", groupsJSONArray);
        return profileData;
    }
    public void save() {
        File file = getRCFile(context, id);
        try {
            FileUtils.writeString(file, this.toJson().toString());
        } catch (JSONException e) {
            e.printStackTrace();
        }
    }

    public static File getRCFile(Context context, int id) {
        return new File(RCManager.getRCFilesDir(context), "box86_64rc-" + id + ".rcp");
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String generateBox86_64rc() {
        TreeMap<String, TreeMap<String, String>> rcMap = new TreeMap<>();
        for (RCGroup group : groups) {
            if (!group.isEnabled())
                continue;
            for (RCItem item : group.getItems()) {
                TreeMap<String, String> varMap;
                String processName = item.getProcessName();
                if (rcMap.containsKey(processName))
                    varMap = rcMap.get(processName);
                else {
                    varMap = new TreeMap<>();
                    rcMap.put(processName, varMap);
                }
                varMap.putAll(item.getVarMap());
            }
        }

        StringBuilder strBuilder = new StringBuilder();
        for (String processName : rcMap.keySet()) {
            Map<String, String> varMap = rcMap.get(processName);
            strBuilder.append('[').append(processName).append(']').append('\n');
            for (String varName : varMap.keySet())
                strBuilder.append(varName).append('=').append(varMap.get(varName)).append('\n');
            strBuilder.append('\n');
        }

        return strBuilder.toString();
    }

    private static String parseSectionName(String line) {
        String trimmed = line.trim();
        if (trimmed.startsWith("#")) return null;
        if (trimmed.startsWith("[") && trimmed.contains("]")) {
            int end = trimmed.indexOf(']');
            return trimmed.substring(1, end).trim();
        }
        return null;
    }

    /**
     * 把本文件里启用的程序段合并进一份现有的 box64rc 文本。
     * 同名的默认段不新开一段（box64 对同名段是整段替换，会丢掉默认值），
     * 而是把变量并到默认段末尾，同键覆盖、其余保留。
     */
    public String mergeInto(String baseContent) {
        LinkedHashMap<String, String> displayNames = new LinkedHashMap<>();
        LinkedHashMap<String, TreeMap<String, String>> sections = new LinkedHashMap<>();
        for (RCGroup group : groups) {
            if (!group.isEnabled()) continue;
            for (RCItem item : group.getItems()) {
                String name = item.getProcessName() == null ? "" : item.getProcessName().trim();
                if (name.isEmpty()) continue;
                String key = name.toLowerCase(Locale.ROOT);
                if (!sections.containsKey(key)) {
                    sections.put(key, new TreeMap<>());
                    displayNames.put(key, name);
                }
                for (Map.Entry<String, String> entry : item.getVarMap().entrySet()) {
                    String varName = entry.getKey() == null ? "" : entry.getKey().trim();
                    if (!varName.isEmpty()) sections.get(key).put(varName, entry.getValue() == null ? "" : entry.getValue().trim());
                }
            }
        }
        if (sections.isEmpty()) return baseContent;

        ArrayList<String> lines = new ArrayList<>(Arrays.asList(baseContent.split("\r?\n", -1)));
        for (Map.Entry<String, TreeMap<String, String>> entry : sections.entrySet()) {
            String key = entry.getKey();
            TreeMap<String, String> vars = entry.getValue();
            if (vars.isEmpty()) continue;

            int headerIdx = -1;
            for (int i = 0; i < lines.size(); i++) {
                String sectionName = parseSectionName(lines.get(i));
                if (sectionName != null && sectionName.toLowerCase(Locale.ROOT).equals(key)) {
                    headerIdx = i;
                    break;
                }
            }

            if (headerIdx >= 0) {
                int end = lines.size();
                for (int i = headerIdx + 1; i < lines.size(); i++) {
                    if (parseSectionName(lines.get(i)) != null) {
                        end = i;
                        break;
                    }
                }
                int insertAt = end;
                while (insertAt > headerIdx + 1 && lines.get(insertAt - 1).trim().isEmpty()) insertAt--;

                for (Map.Entry<String, String> var : vars.entrySet()) {
                    boolean replaced = false;
                    for (int i = headerIdx + 1; i < insertAt; i++) {
                        String line = lines.get(i);
                        int eq = line.indexOf('=');
                        if (eq > 0 && line.substring(0, eq).trim().equalsIgnoreCase(var.getKey())) {
                            lines.set(i, var.getKey() + "=" + var.getValue());
                            replaced = true;
                            break;
                        }
                    }
                    if (!replaced) {
                        lines.add(insertAt, var.getKey() + "=" + var.getValue());
                        insertAt++;
                    }
                }
            }
            else {
                if (!lines.isEmpty() && !lines.get(lines.size() - 1).trim().isEmpty()) lines.add("");
                lines.add("[" + displayNames.get(key) + "]");
                for (Map.Entry<String, String> var : vars.entrySet()) lines.add(var.getKey() + "=" + var.getValue());
            }
        }

        StringBuilder strBuilder = new StringBuilder();
        for (int i = 0; i < lines.size(); i++) {
            if (i > 0) strBuilder.append('\n');
            strBuilder.append(lines.get(i));
        }
        if (strBuilder.length() > 0 && strBuilder.charAt(strBuilder.length() - 1) != '\n') strBuilder.append('\n');
        return strBuilder.toString();
    }

    @NonNull
    @Override
    public String toString() {
        return name;
    }

    @Override
    public int compareTo(RCFile o) {
        return Integer.compare(id, o.id);
    }
}
