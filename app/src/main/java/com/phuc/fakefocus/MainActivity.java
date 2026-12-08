package com.phuc.fakefocus;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class MainActivity extends Activity {

    public static final String PREF_NAME = "fake_focus_apps";
    private SharedPreferences prefs;
    private final List<AppItem> allApps = new ArrayList<>();
    private final List<AppItem> filteredApps = new ArrayList<>();
    private AppAdapter adapter;
    private String currentQuery = "";
    private boolean showSystemApps = false;

    static class AppItem {
        String label;
        String packageName;
        Drawable icon;
        boolean isSystem;
        boolean enabled;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        try {
            prefs = getSharedPreferences(PREF_NAME, Context.MODE_WORLD_READABLE);
        } catch (SecurityException e) {
            Toast.makeText(this, "Vui lòng kích hoạt module trong LSPosed trước rồi mở lại app!", Toast.LENGTH_LONG).show();
            prefs = getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        }

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(32, 32, 32, 16);

        TextView header = new TextView(this);
        header.setText("Chọn ứng dụng giữ Focus (Always Focus)");
        header.setTextSize(18f);
        header.setTextColor(Color.BLACK);
        header.setPadding(0, 0, 0, 16);
        root.addView(header);

        TextView note = new TextView(this);
        note.setText("Lưu ý: Vẫn phải tích chọn app trong Scope của LSPosed Manager và Buộc dừng (Force Stop) app sau khi gạt bật.");
        note.setTextSize(12f);
        note.setTextColor(Color.DKGRAY);
        note.setPadding(0, 0, 0, 20);
        root.addView(note);

        EditText searchBox = new EditText(this);
        searchBox.setHint("Tìm tên app hoặc package (vd: terabox)...");
        searchBox.setSingleLine(true);
        root.addView(searchBox);

        CheckBox cbSystem = new CheckBox(this);
        cbSystem.setText("Hiển thị cả ứng dụng hệ thống");
        cbSystem.setOnCheckedChangeListener((buttonView, isChecked) -> {
            showSystemApps = isChecked;
            filterList();
        });
        root.addView(cbSystem);

        ListView listView = new ListView(this);
        adapter = new AppAdapter();
        listView.setAdapter(adapter);
        root.addView(listView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(root);

        searchBox.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                currentQuery = s.toString().toLowerCase().trim();
                filterList();
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        loadInstalledApps();
    }

    private void loadInstalledApps() {
        new Thread(() -> {
            PackageManager pm = getPackageManager();
            List<ApplicationInfo> packages = pm.getInstalledApplications(PackageManager.GET_META_DATA);
            List<AppItem> loaded = new ArrayList<>();

            for (ApplicationInfo appInfo : packages) {
                if (appInfo.packageName.equals(getPackageName())) continue;
                AppItem item = new AppItem();
                item.packageName = appInfo.packageName;
                item.label = pm.getApplicationLabel(appInfo).toString();
                item.icon = pm.getApplicationIcon(appInfo);
                item.isSystem = (appInfo.flags & ApplicationInfo.FLAG_SYSTEM) != 0;
                item.enabled = prefs.getBoolean(appInfo.packageName, false);
                loaded.add(item);
            }

            Collections.sort(loaded, (a, b) -> {
                if (a.enabled != b.enabled) return a.enabled ? -1 : 1;
                return a.label.compareToIgnoreCase(b.label);
            });

            runOnUiThread(() -> {
                allApps.clear();
                allApps.addAll(loaded);
                filterList();
            });
        }).start();
    }

    private void filterList() {
        filteredApps.clear();
        for (AppItem item : allApps) {
            if (!showSystemApps && item.isSystem && !item.enabled) continue;
            if (currentQuery.isEmpty()
                    || item.label.toLowerCase().contains(currentQuery)
                    || item.packageName.toLowerCase().contains(currentQuery)) {
                filteredApps.add(item);
            }
        }
        adapter.notifyDataSetChanged();
    }

    private class AppAdapter extends BaseAdapter {
        @Override public int getCount() { return filteredApps.size(); }
        @Override public Object getItem(int position) { return filteredApps.get(position); }
        @Override public long getItemId(int position) { return position; }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            AppItem item = filteredApps.get(position);

            LinearLayout row = new LinearLayout(MainActivity.this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(8, 20, 8, 20);

            ImageView iconView = new ImageView(MainActivity.this);
            iconView.setImageDrawable(item.icon);
            LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(100, 100);
            iconParams.setMargins(0, 0, 24, 0);
            row.addView(iconView, iconParams);

            LinearLayout textCol = new LinearLayout(MainActivity.this);
            textCol.setOrientation(LinearLayout.VERTICAL);
            TextView tvName = new TextView(MainActivity.this);
            tvName.setText(item.label);
            tvName.setTextSize(15f);
            tvName.setTextColor(Color.BLACK);

            TextView tvPkg = new TextView(MainActivity.this);
            tvPkg.setText(item.packageName);
            tvPkg.setTextSize(12f);
            tvPkg.setTextColor(Color.GRAY);

            textCol.addView(tvName);
            textCol.addView(tvPkg);
            row.addView(textCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            Switch sw = new Switch(MainActivity.this);
            sw.setChecked(item.enabled);
            sw.setOnCheckedChangeListener((buttonView, isChecked) -> {
                item.enabled = isChecked;
                prefs.edit().putBoolean(item.packageName, isChecked).apply();
            });
            row.addView(sw);

            row.setOnClickListener(v -> sw.toggle());
            return row;
        }
    }
}
