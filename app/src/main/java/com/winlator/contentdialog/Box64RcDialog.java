package com.winlator.contentdialog;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.winlator.R;
import com.winlator.box64.rc.RCFile;
import com.winlator.box64.rc.RCGroup;
import com.winlator.box64.rc.RCItem;
import com.winlator.box64.rc.RCManager;
import com.winlator.core.Callback;

import org.json.JSONException;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

public class Box64RcDialog extends ContentDialog {
    private final Context context;
    private final List<RCItem> items = new ArrayList<>();
    private final Callback<String> onSave;
    private final LinearLayout llItems;
    private final ScrollView svItems;
    private final TextView tvEmpty;

    public Box64RcDialog(final Context context, String rcJson, final Callback<String> onSave) {
        super(context, R.layout.box64_rc_dialog);
        this.context = context;
        this.onSave = onSave;
        setTitle(R.string.box64_rc_per_exe);

        llItems = findViewById(R.id.LLItems);
        svItems = findViewById(R.id.SVItems);
        tvEmpty = findViewById(R.id.TVEmpty);

        items.addAll(parse(context, rcJson));
        findViewById(R.id.BTAdd).setOnClickListener((v) -> new Box64RcItemDialog(context, null, this::addItem).show());

        setOnConfirmCallback(() -> {
            if (this.onSave != null) this.onSave.call(buildJson(context, items));
        });

        refresh();
    }

    public static int countItems(Context context, String rcJson) {
        return parse(context, rcJson).size();
    }

    private static List<RCItem> parse(Context context, String rcJson) {
        ArrayList<RCItem> result = new ArrayList<>();
        if (rcJson == null || rcJson.trim().isEmpty()) return result;
        RCFile rcFile = RCManager.loadRCFile(context, rcJson);
        if (rcFile == null) return result;
        for (RCGroup group : rcFile.getGroups())
            for (RCItem item : group.getItems()) result.add(RCItem.copy(item));
        return result;
    }

    private static String buildJson(Context context, List<RCItem> sourceItems) {
        LinkedHashMap<String, RCItem> merged = new LinkedHashMap<>();
        for (RCItem item : sourceItems) {
            String name = item.getProcessName().trim();
            if (name.isEmpty()) continue;
            String key = name.toLowerCase(Locale.ROOT);
            RCItem existing = merged.get(key);
            if (existing == null) {
                merged.put(key, new RCItem(name, item.getItemDesc(), new TreeMap<>(item.getVarMap())));
            }
            else {
                existing.getVarMap().putAll(item.getVarMap());
            }
        }
        if (merged.isEmpty()) return "";

        RCFile rcFile = new RCFile(context, 1);
        rcFile.setName("custom");
        rcFile.getGroups().add(new RCGroup("custom", "", true, new ArrayList<>(merged.values())));
        try {
            return rcFile.toJson().toString();
        }
        catch (JSONException e) {
            return "";
        }
    }

    private static RCItem mergeItems(RCItem target, RCItem source) {
        TreeMap<String, String> vars = new TreeMap<>(target.getVarMap());
        vars.putAll(source.getVarMap());
        return new RCItem(target.getProcessName(), target.getItemDesc(), vars);
    }

    private void addItem(RCItem newItem) {
        String key = newItem.getProcessName().toLowerCase(Locale.ROOT);
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).getProcessName().toLowerCase(Locale.ROOT).equals(key)) {
                items.set(i, mergeItems(items.get(i), newItem));
                refresh();
                return;
            }
        }
        items.add(newItem);
        refresh();
    }

    private void replaceItem(int index, RCItem newItem) {
        String key = newItem.getProcessName().toLowerCase(Locale.ROOT);
        for (int i = 0; i < items.size(); i++) {
            if (i != index && items.get(i).getProcessName().toLowerCase(Locale.ROOT).equals(key)) {
                items.set(i, mergeItems(items.get(i), newItem));
                items.remove(index);
                refresh();
                return;
            }
        }
        items.set(index, newItem);
        refresh();
    }

    private void refresh() {
        llItems.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(context);
        for (int i = 0; i < items.size(); i++) {
            final int index = i;
            final RCItem item = items.get(i);
            View row = inflater.inflate(R.layout.box64_rc_row, llItems, false);
            TextView tvProcessName = row.findViewById(R.id.TVProcessName);
            TextView tvVarsSummary = row.findViewById(R.id.TVVarsSummary);
            tvProcessName.setText(item.getProcessName());

            StringBuilder summary = new StringBuilder();
            for (Map.Entry<String, String> entry : item.getVarMap().entrySet()) {
                if (summary.length() > 0) summary.append(", ");
                summary.append(entry.getKey()).append('=').append(entry.getValue());
            }
            tvVarsSummary.setText(summary);

            row.setOnClickListener((v) -> new Box64RcItemDialog(context, item, (result) -> replaceItem(index, result)).show());
            row.findViewById(R.id.BTRemove).setOnClickListener((v) -> {
                items.remove(index);
                refresh();
            });
            llItems.addView(row);
        }

        boolean empty = items.isEmpty();
        svItems.setVisibility(empty ? View.GONE : View.VISIBLE);
        tvEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
    }
}