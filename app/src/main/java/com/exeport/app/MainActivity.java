package com.exeport.app;

import android.app.Activity;
import android.app.ProgressDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.OpenableColumns;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class MainActivity extends Activity {

    private static final long MAX_BYTES = 500L * 1024 * 1024; // batas 500 MB
    private static final int REQ_PICK = 1;
    private static final int RED = Color.parseColor("#E01B24");

    private final List<File> games = new ArrayList<>();
    private final Handler ui = new Handler(Looper.getMainLooper());
    private BaseAdapter adapter;
    private TextView empty;
    private ListView list;

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(Color.BLACK);
        getWindow().setNavigationBarColor(Color.BLACK);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.BLACK);

        // Bar atas: judul + tombol plus
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackgroundColor(Color.parseColor("#0A0A0A"));
        bar.setPadding(dp(16), 0, dp(8), 0);

        TextView title = new TextView(this);
        title.setText("Exeport");
        title.setTextColor(Color.WHITE);
        title.setTextSize(20);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        bar.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        ImageButton add = new ImageButton(this);
        add.setImageResource(R.drawable.ic_add);
        add.setBackgroundColor(Color.TRANSPARENT);
        add.setOnClickListener(v -> pick());
        bar.addView(add, new LinearLayout.LayoutParams(dp(48), dp(48)));

        root.addView(bar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(56)));

        View line = new View(this);
        line.setBackgroundColor(RED);
        root.addView(line, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(2)));

        FrameLayout content = new FrameLayout(this);

        list = new ListView(this);
        list.setDivider(null);
        list.setPadding(dp(4), dp(8), dp(4), dp(8));
        list.setClipToPadding(false);
        content.addView(list, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        empty = new TextView(this);
        empty.setText("belum ada file exe yang di jadikan aplikasi disini");
        empty.setTextColor(Color.WHITE);
        empty.setTextSize(16);
        empty.setGravity(Gravity.CENTER);
        empty.setPadding(dp(32), dp(32), dp(32), dp(32));
        content.addView(empty, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        root.addView(content, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(root);

        adapter = new BaseAdapter() {
            @Override public int getCount() { return games.size(); }
            @Override public Object getItem(int i) { return games.get(i); }
            @Override public long getItemId(int i) { return i; }

            @Override
            public View getView(int i, View convert, ViewGroup parent) {
                return buildRow(games.get(i));
            }
        };
        list.setAdapter(adapter);

        // Tekan lama untuk hapus game
        list.setOnItemLongClickListener((p, v, pos, id) -> {
            File dir = games.get(pos);
            new android.app.AlertDialog.Builder(this)
                    .setTitle("Hapus " + dir.getName() + "?")
                    .setPositiveButton("Hapus", (d, w) -> {
                        deleteRecursive(dir);
                        refresh();
                    })
                    .setNegativeButton("Batal", null)
                    .show();
            return true;
        });

        refresh();
    }

    private View buildRow(File dir) {
        FrameLayout wrap = new FrameLayout(this);
        wrap.setPadding(dp(8), dp(6), dp(8), dp(6));

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(12), dp(12), dp(12), dp(12));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor("#141414"));
        bg.setCornerRadius(dp(12));
        bg.setStroke(dp(1), Color.parseColor("#333333"));
        card.setBackground(bg);

        ImageView icon = new ImageView(this);
        icon.setImageResource(R.drawable.ic_launcher_foreground);
        icon.setBackgroundColor(Color.BLACK);
        icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        card.addView(icon, new LinearLayout.LayoutParams(dp(60), dp(60)));

        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.setPadding(dp(12), 0, dp(8), 0);

        TextView name = new TextView(this);
        name.setText(dir.getName());
        name.setTextColor(Color.WHITE);
        name.setTextSize(16);
        name.setTypeface(Typeface.DEFAULT_BOLD);
        name.setSingleLine(true);
        texts.addView(name);

        TextView pkg = new TextView(this);
        pkg.setText("exeport." + dir.getName().toLowerCase().replaceAll("[^a-z0-9]", ""));
        pkg.setTextColor(Color.parseColor("#9A9A9A"));
        pkg.setTextSize(12);
        pkg.setSingleLine(true);
        texts.addView(pkg);

        card.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Button play = new Button(this);
        play.setText("MAIN");
        play.setTextColor(Color.WHITE);
        play.setFocusable(false);
        GradientDrawable pbg = new GradientDrawable();
        pbg.setColor(RED);
        pbg.setCornerRadius(dp(8));
        play.setBackground(pbg);
        play.setOnClickListener(v -> launch(dir));
        card.addView(play, new LinearLayout.LayoutParams(dp(84), dp(44)));

        wrap.addView(card, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return wrap;
    }

    private File gamesDir() {
        File d = new File(getExternalFilesDir(null), "games");
        if (!d.exists()) d.mkdirs();
        return d;
    }

    private File exeIn(File dir) {
        File[] fs = dir.listFiles();
        if (fs == null) return null;
        for (File f : fs) {
            if (f.getName().toLowerCase().endsWith(".exe")) return f;
        }
        return null;
    }

    private void refresh() {
        games.clear();
        File[] dirs = gamesDir().listFiles(File::isDirectory);
        if (dirs != null) {
            Arrays.sort(dirs);
            games.addAll(Arrays.asList(dirs));
        }
        adapter.notifyDataSetChanged();
        empty.setVisibility(games.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void pick() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        startActivityForResult(i, REQ_PICK);
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == REQ_PICK && res == RESULT_OK && data != null && data.getData() != null) {
            importExe(data.getData());
        }
    }

    private void importExe(Uri uri) {
        String name = "game.exe";
        long size = -1;
        try (Cursor c = getContentResolver().query(uri, null, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                int ni = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                int si = c.getColumnIndex(OpenableColumns.SIZE);
                if (ni >= 0) name = c.getString(ni);
                if (si >= 0 && !c.isNull(si)) size = c.getLong(si);
            }
        }

        if (name == null || !name.toLowerCase().endsWith(".exe")) {
            Toast.makeText(this, "Pilih file berekstensi .exe", Toast.LENGTH_LONG).show();
            return;
        }
        if (size > MAX_BYTES) {
            Toast.makeText(this, "File lebih dari 500 MB, tidak bisa diimpor", Toast.LENGTH_LONG).show();
            return;
        }

        final String fileName = name.replaceAll("[^A-Za-z0-9._-]", "_");
        String base = fileName.substring(0, fileName.length() - 4);
        File dir = new File(gamesDir(), base);
        if (dir.exists()) dir = new File(gamesDir(), base + "_" + System.currentTimeMillis());
        final File target = dir;

        final ProgressDialog pd = new ProgressDialog(this);
        pd.setMessage("Mengimpor " + fileName + "...");
        pd.setCancelable(false);
        pd.show();

        new Thread(() -> {
            boolean ok = false;
            boolean tooBig = false;
            target.mkdirs();
            File out = new File(target, fileName);
            try (InputStream in = getContentResolver().openInputStream(uri);
                 OutputStream os = new FileOutputStream(out)) {
                byte[] buf = new byte[256 * 1024];
                long total = 0;
                int n;
                while (in != null && (n = in.read(buf)) > 0) {
                    total += n;
                    if (total > MAX_BYTES) { tooBig = true; break; }
                    os.write(buf, 0, n);
                }
                ok = !tooBig && in != null;
            } catch (Exception e) {
                ok = false;
            }
            if (!ok) deleteRecursive(target);

            final boolean fOk = ok;
            final boolean fBig = tooBig;
            ui.post(() -> {
                pd.dismiss();
                refresh();
                String msg = fOk ? "Berhasil diimpor"
                        : (fBig ? "File lebih dari 500 MB" : "Gagal mengimpor file");
                Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
            });
        }).start();
    }

    private void launch(File dir) {
        File exe = exeIn(dir);
        if (exe == null) {
            Toast.makeText(this, "File exe tidak ditemukan", Toast.LENGTH_LONG).show();
            return;
        }
        // Salin path exe ke clipboard supaya bisa ditempel di Winlator
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        cm.setPrimaryClip(ClipData.newPlainText("exe", exe.getAbsolutePath()));

        Intent li = getPackageManager().getLaunchIntentForPackage("com.winlator");
        if (li == null) {
            Toast.makeText(this, "Winlator belum terpasang", Toast.LENGTH_LONG).show();
            return;
        }
        Toast.makeText(this, "Path exe disalin", Toast.LENGTH_SHORT).show();
        startActivity(li);
    }

    private void deleteRecursive(File f) {
        File[] kids = f.listFiles();
        if (kids != null) {
            for (File k : kids) deleteRecursive(k);
        }
        f.delete();
    }
}
