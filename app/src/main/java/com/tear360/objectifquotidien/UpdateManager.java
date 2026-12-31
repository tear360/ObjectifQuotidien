package com.tear360.objectifquotidien;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * Self-update system based on GitHub Releases.
 * Checks the latest release of the configured repository, compares version names
 * and downloads/installs the APK asset when a newer version is available.
 */
public class UpdateManager {
    public static final String GITHUB_REPO = "tear360/ObjectifQuotidien";
    private static final String RELEASES_API = "https://api.github.com/repos/" + GITHUB_REPO + "/releases/latest";
    private static final int CONNECT_TIMEOUT = 8000;
    private static final int READ_TIMEOUT = 15000;

    public static final int RESULT_ERROR = -1;
    public static final int RESULT_UP_TO_DATE = 0;
    public static final int RESULT_UPDATE = 1;

    public static class ReleaseInfo {
        public String version;
        public String apkUrl;
        public String notes;
    }

    public static class CheckResult {
        public final int status;
        public final ReleaseInfo release;

        CheckResult(int status, ReleaseInfo release) {
            this.status = status;
            this.release = release;
        }
    }

    public interface CheckCallback {
        void onResult(CheckResult result);
    }

    public static String currentVersion(Context ctx) {
        try {
            PackageInfo pi = ctx.getPackageManager().getPackageInfo(ctx.getPackageName(), 0);
            return pi.versionName;
        } catch (PackageManager.NameNotFoundException e) {
            return "0.0.0";
        }
    }

    /** Call from a background thread. */
    public static CheckResult checkForUpdate(Context ctx) {
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(RELEASES_API).openConnection();
            conn.setRequestProperty("Accept", "application/vnd.github+json");
            conn.setRequestProperty("User-Agent", "ObjectifQuotidien-Updater");
            conn.setConnectTimeout(CONNECT_TIMEOUT);
            conn.setReadTimeout(READ_TIMEOUT);

            int code = conn.getResponseCode();
            if (code != 200) return new CheckResult(RESULT_ERROR, null);

            InputStream in = code == 200 ? conn.getInputStream() : conn.getErrorStream();
            if (in == null) return new CheckResult(RESULT_ERROR, null);
            String body;
            try (InputStream stream = in;
                 BufferedReader r = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = r.readLine()) != null) sb.append(line);
                body = sb.toString();
            }

            JSONObject release = new JSONObject(body);
            if (release.optBoolean("draft") || release.optBoolean("prerelease")) {
                return new CheckResult(RESULT_UP_TO_DATE, null);
            }

            String tag = release.optString("tag_name", "");
            String version = tag.startsWith("v") ? tag.substring(1) : tag;
            if (version.isEmpty()) return new CheckResult(RESULT_ERROR, null);
            if (!isNewer(version, currentVersion(ctx))) {
                return new CheckResult(RESULT_UP_TO_DATE, null);
            }

            ReleaseInfo info = new ReleaseInfo();
            info.version = version;
            info.notes = release.optString("body", "");
            JSONArray assets = release.optJSONArray("assets");
            if (assets != null) {
                for (int i = 0; i < assets.length(); i++) {
                    JSONObject a = assets.getJSONObject(i);
                    String name = a.optString("name", "");
                    if (name.toLowerCase(Locale.US).endsWith(".apk")) {
                        info.apkUrl = a.optString("browser_download_url", "");
                        break;
                    }
                }
            }
            if (info.apkUrl == null || info.apkUrl.isEmpty()) {
                return new CheckResult(RESULT_ERROR, null);
            }
            return new CheckResult(RESULT_UPDATE, info);
        } catch (Exception e) {
            e.printStackTrace();
            return new CheckResult(RESULT_ERROR, null);
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    public static boolean isNewer(String remote, String local) {
        String[] r = remote.split("[.\\-]");
        String[] l = local.split("[.\\-]");
        int len = Math.max(r.length, l.length);
        for (int i = 0; i < len; i++) {
            int rv = i < r.length ? parsePart(r[i]) : 0;
            int lv = i < l.length ? parsePart(l[i]) : 0;
            if (rv != lv) return rv > lv;
        }
        return false;
    }

    private static int parsePart(String s) {
        try {
            return Integer.parseInt(s.replaceAll("[^0-9]", ""));
        } catch (Exception e) {
            return 0;
        }
    }

    /** Async check; always shows the update dialog when an update exists. */
    public static void checkAsync(Activity activity, boolean silent, CheckCallback callback) {
        new Thread(() -> {
            CheckResult result = checkForUpdate(activity.getApplicationContext());
            new Handler(Looper.getMainLooper()).post(() -> {
                if (result.status == RESULT_UPDATE) {
                    showUpdateDialog(activity, result.release);
                } else if (!silent) {
                    if (result.status == RESULT_ERROR) {
                        Toast.makeText(activity, R.string.update_check_failed, Toast.LENGTH_LONG).show();
                    } else {
                        Toast.makeText(activity, String.format(Locale.getDefault(),
                                activity.getString(R.string.already_latest), currentVersion(activity)),
                                Toast.LENGTH_SHORT).show();
                    }
                }
                if (callback != null) callback.onResult(result);
            });
        }).start();
    }

    private static void showUpdateDialog(Activity activity, ReleaseInfo info) {
        if (activity.isFinishing()) return;
        String msg = String.format(Locale.getDefault(), activity.getString(R.string.update_message),
                info.version, currentVersion(activity));
        if (info.notes != null && !info.notes.trim().isEmpty()) {
            String notes = info.notes.trim();
            if (notes.length() > 250) notes = notes.substring(0, 250) + "…";
            msg += "\n\n" + notes;
        }
        new AlertDialog.Builder(activity)
                .setTitle(R.string.update_available)
                .setMessage(msg)
                .setPositiveButton(R.string.download, (d, w) -> downloadAndInstall(activity, info.apkUrl))
                .setNegativeButton(R.string.later, null)
                .show();
    }

    private static void downloadAndInstall(Activity activity, String apkUrl) {
        Toast.makeText(activity, R.string.downloading_update, Toast.LENGTH_LONG).show();
        new Thread(() -> {
            HttpURLConnection conn = null;
            try {
                File base = activity.getExternalCacheDir();
                if (base == null) base = activity.getCacheDir();
                File dir = new File(base, "updates");
                if (!dir.exists() && !dir.mkdirs()) {
                    dir = new File(activity.getCacheDir(), "updates");
                    dir.mkdirs();
                }
                final File apk = new File(dir, "update.apk");
                if (apk.exists()) apk.delete();

                conn = (HttpURLConnection) new URL(apkUrl).openConnection();
                conn.setRequestProperty("User-Agent", "ObjectifQuotidien-Updater");
                conn.setConnectTimeout(CONNECT_TIMEOUT);
                conn.setReadTimeout(60000);
                conn.setInstanceFollowRedirects(true);

                int code = conn.getResponseCode();
                if (code != 200) throw new Exception("HTTP " + code);

                try (InputStream in = conn.getInputStream(); FileOutputStream out = new FileOutputStream(apk)) {
                    byte[] buf = new byte[8192];
                    int n;
                    while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
                }

                if (apk.length() < 10000) throw new Exception("APK too small");

                new Handler(Looper.getMainLooper()).post(() -> installApk(activity, apk));
            } catch (Exception e) {
                e.printStackTrace();
                new Handler(Looper.getMainLooper()).post(() ->
                        Toast.makeText(activity, R.string.download_failed, Toast.LENGTH_LONG).show());
            } finally {
                if (conn != null) conn.disconnect();
            }
        }).start();
    }

    private static void installApk(Activity activity, File apk) {
        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            android.net.Uri uri = FileProvider.getUriForFile(activity,
                    activity.getPackageName() + ".fileprovider", apk);
            intent.setDataAndType(uri, "application/vnd.android.package-archive");
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        } else {
            intent.setDataAndType(android.net.Uri.fromFile(apk), "application/vnd.android.package-archive");
        }
        try {
            activity.startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(activity, R.string.install_prompt, Toast.LENGTH_LONG).show();
        }
    }

    /** Check on every app launch so a new release is never missed. */
    public static void autoCheck(Activity activity) {
        checkAsync(activity, true, null);
    }
}
