package com.winlator.contentdialog;

import android.content.Context;
import android.widget.EditText;
import android.widget.Toast;

import com.winlator.R;
import com.winlator.box64.rc.RCItem;
import com.winlator.core.Callback;

import java.util.Map;
import java.util.TreeMap;

public class Box64RcItemDialog extends ContentDialog {
    public Box64RcItemDialog(final Context context, final RCItem item, final Callback<RCItem> onSave) {
        super(context, R.layout.box64_rc_item_dialog);
        final boolean isNew = item == null;
        final EditText etProcessName = findViewById(R.id.ETProcessName);
        final EditText etVars = findViewById(R.id.ETVars);
        setTitle(isNew ? R.string.box64_rc_item_title_new : R.string.box64_rc_item_title_edit);

        if (!isNew) {
            etProcessName.setText(item.getProcessName());
            StringBuilder builder = new StringBuilder();
            for (Map.Entry<String, String> entry : item.getVarMap().entrySet()) {
                if (builder.length() > 0) builder.append('\n');
                builder.append(entry.getKey()).append('=').append(entry.getValue());
            }
            etVars.setText(builder.toString());
        }

        // 校验不通过时不关闭本对话框，覆盖 ContentDialog 默认的确认行为
        findViewById(R.id.BTConfirm).setOnClickListener((v) -> {
            String processName = etProcessName.getText().toString().trim();
            if (processName.isEmpty() || processName.matches(".*[\\[\\]#=].*")) {
                Toast.makeText(context, R.string.box64_rc_invalid_name, Toast.LENGTH_SHORT).show();
                return;
            }

            TreeMap<String, String> vars = new TreeMap<>();
            String[] lines = etVars.getText().toString().split("\\r?\\n");
            for (int i = 0; i < lines.length; i++) {
                String line = lines[i].trim();
                if (line.isEmpty() || line.startsWith("#")) continue;
                int eq = line.indexOf('=');
                if (eq <= 0) {
                    Toast.makeText(context, context.getString(R.string.box64_rc_invalid_line, i + 1), Toast.LENGTH_SHORT).show();
                    return;
                }
                String key = line.substring(0, eq).trim();
                if (!key.matches("[A-Za-z_][A-Za-z0-9_]*")) {
                    Toast.makeText(context, context.getString(R.string.box64_rc_invalid_key, i + 1), Toast.LENGTH_SHORT).show();
                    return;
                }
                vars.put(key, line.substring(eq + 1).trim());
            }

            if (vars.isEmpty()) {
                Toast.makeText(context, R.string.box64_rc_empty_vars, Toast.LENGTH_SHORT).show();
                return;
            }

            RCItem result = new RCItem(processName, isNew ? "" : item.getItemDesc(), vars);
            if (onSave != null) onSave.call(result);
            dismiss();
        });
    }
}