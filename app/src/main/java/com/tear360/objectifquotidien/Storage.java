package com.tear360.objectifquotidien;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class Storage {
    private static final String PREFS = "objectif_quotidien_prefs";
    private static final String KEY_TASKS = "tasks";
    private static final String KEY_HISTORY = "history";
    private static final String KEY_SEEDED = "seeded_v2";

    public static class Task {
        public String id;
        public String title;
        public String frequency;
        public Set<String> doneDates = new HashSet<>();

        public Task(String id, String title, String frequency) {
            this.id = id;
            this.title = title;
            this.frequency = (frequency == null || frequency.trim().isEmpty()) ? "tous les jours" : frequency;
        }

        public boolean isDone(String date) { return doneDates.contains(date); }
        public void setDone(String date, boolean done) {
            if (done) doneDates.add(date); else doneDates.remove(date);
        }
    }

    public static class DayRecord {
        public int total;
        public int done;
        public DayRecord(int total, int done) { this.total = total; this.done = done; }
    }

    private final SharedPreferences prefs;
    private final Context context;

    public Storage(Context context) {
        this.context = context.getApplicationContext();
        prefs = this.context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        seedIfNeeded();
    }

    public static String today() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
    }

    public static String dateOffset(int daysAgo) {
        Calendar c = Calendar.getInstance();
        c.add(Calendar.DAY_OF_YEAR, -daysAgo);
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(c.getTime());
    }

    public static String shortDayLabel(String yyyyMmDd) {
        try {
            Date d = new SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(yyyyMmDd);
            Calendar c = Calendar.getInstance();
            c.setTime(d);
            int dow = c.get(Calendar.DAY_OF_WEEK); // Sun=1
            switch (dow) {
                case Calendar.MONDAY: return "L";
                case Calendar.TUESDAY: return "M";
                case Calendar.WEDNESDAY: return "M";
                case Calendar.THURSDAY: return "J";
                case Calendar.FRIDAY: return "V";
                case Calendar.SATURDAY: return "S";
                case Calendar.SUNDAY: return "D";
            }
        } catch (Exception ignored) {}
        return "?";
    }

    private void seedIfNeeded() {
        if (prefs.getBoolean(KEY_SEEDED, false)) return;
        List<Task> existing = getTasksRaw();
        if (existing.isEmpty()) {
            List<Task> tasks = new ArrayList<>();
            tasks.add(new Task(String.valueOf(System.currentTimeMillis()), "Faire du sport", "tous les jours"));
            tasks.add(new Task(String.valueOf(System.currentTimeMillis() + 1), "Lire 10 pages", "tous les jours"));
            tasks.add(new Task(String.valueOf(System.currentTimeMillis() + 2), "Méditer 10 min", "tous les jours"));
            tasks.add(new Task(String.valueOf(System.currentTimeMillis() + 3), "Pas manger hors repas", "tous les jours"));
            tasks.add(new Task(String.valueOf(System.currentTimeMillis() + 4), "15 pompes", "tous les jours"));

            // Per-task marks for last 7 days (6..1). Today left empty.
            for (Task t : tasks) {
                if ("Pas manger hors repas".equals(t.title)) {
                    for (int i = 6; i >= 1; i--) t.setDone(dateOffset(i), true); // 6/7 streak
                } else if ("15 pompes".equals(t.title)) {
                    t.setDone(dateOffset(6), true);
                    t.setDone(dateOffset(5), true);
                    t.setDone(dateOffset(3), true);
                    t.setDone(dateOffset(1), true); // 4/7 = 57%
                } else if ("Faire du sport".equals(t.title)) {
                    t.setDone(dateOffset(4), true);
                    t.setDone(dateOffset(3), true);
                } else if ("Lire 10 pages".equals(t.title)) {
                    t.setDone(dateOffset(4), true);
                    t.setDone(dateOffset(2), true);
                }
            }
            saveTasks(tasks);

            // 14-day history (13..0). First 7 empty, then rises to Tue (day 3) then falls; today empty.
            // Sums over 30 days: 14 done / 32 planned = 43%.
            Map<String, DayRecord> h = new LinkedHashMap<>();
            for (int i = 13; i >= 7; i--) h.put(dateOffset(i), new DayRecord(0, 0));
            h.put(dateOffset(6), new DayRecord(4, 1));
            h.put(dateOffset(5), new DayRecord(5, 2));
            h.put(dateOffset(4), new DayRecord(5, 3));
            h.put(dateOffset(3), new DayRecord(5, 4));
            h.put(dateOffset(2), new DayRecord(4, 2));
            h.put(dateOffset(1), new DayRecord(4, 2));
            h.put(dateOffset(0), new DayRecord(5, 0));
            saveHistory(h);
        }
        prefs.edit().putBoolean(KEY_SEEDED, true).apply();
    }

    private List<Task> getTasksRaw() {
        List<Task> list = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(prefs.getString(KEY_TASKS, "[]"));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                Task t = new Task(o.optString("id", String.valueOf(i)), o.optString("title", ""), o.optString("frequency", "tous les jours"));
                JSONArray dates = o.optJSONArray("dates");
                if (dates != null) {
                    for (int j = 0; j < dates.length(); j++) t.doneDates.add(dates.optString(j));
                }
                list.add(t);
            }
        } catch (Exception e) { e.printStackTrace(); }
        return list;
    }

    public List<Task> getTasks() { return getTasksRaw(); }

    public void saveTasks(List<Task> tasks) {
        JSONArray arr = new JSONArray();
        for (Task t : tasks) {
            JSONObject o = new JSONObject();
            try {
                o.put("id", t.id);
                o.put("title", t.title);
                o.put("frequency", t.frequency);
                JSONArray dates = new JSONArray();
                for (String d : t.doneDates) dates.put(d);
                o.put("dates", dates);
                arr.put(o);
            } catch (JSONException e) { e.printStackTrace(); }
        }
        prefs.edit().putString(KEY_TASKS, arr.toString()).apply();
    }

    public void addTask(String title, String frequency) {
        List<Task> tasks = getTasks();
        tasks.add(new Task(String.valueOf(System.currentTimeMillis()), title.trim(),
                frequency == null || frequency.trim().isEmpty() ? "tous les jours" : frequency.trim()));
        saveTasks(tasks);
    }

    public void updateTask(String id, String title, String frequency) {
        List<Task> tasks = getTasks();
        for (Task t : tasks) {
            if (t.id.equals(id)) {
                t.title = title.trim();
                t.frequency = (frequency == null || frequency.trim().isEmpty()) ? "tous les jours" : frequency.trim();
                break;
            }
        }
        saveTasks(tasks);
    }

    public void deleteTask(String id) {
        List<Task> tasks = getTasks();
        for (int i = 0; i < tasks.size(); i++) {
            if (tasks.get(i).id.equals(id)) { tasks.remove(i); break; }
        }
        saveTasks(tasks);
    }

    public void toggleTask(String id, String date, boolean done) {
        List<Task> tasks = getTasks();
        for (Task t : tasks) {
            if (t.id.equals(id)) { t.setDone(date, done); break; }
        }
        saveTasks(tasks);
        recordSnapshot(tasks, date);
    }

    public void recordSnapshot(List<Task> tasks, String date) {
        Map<String, DayRecord> history = getHistory();
        int done = 0;
        for (Task t : tasks) if (t.isDone(date)) done++;
        history.put(date, new DayRecord(tasks.size(), done));
        saveHistory(history);
    }

    public Map<String, DayRecord> getHistory() {
        Map<String, DayRecord> map = new LinkedHashMap<>();
        try {
            JSONObject obj = new JSONObject(prefs.getString(KEY_HISTORY, "{}"));
            JSONArray names = obj.names();
            if (names != null) {
                for (int i = 0; i < names.length(); i++) {
                    String key = names.getString(i);
                    JSONObject v = obj.getJSONObject(key);
                    map.put(key, new DayRecord(v.optInt("total", 0), v.optInt("done", 0)));
                }
            }
        } catch (Exception e) { e.printStackTrace(); }
        return map;
    }

    private void saveHistory(Map<String, DayRecord> history) {
        JSONObject obj = new JSONObject();
        for (Map.Entry<String, DayRecord> e : history.entrySet()) {
            JSONObject v = new JSONObject();
            try {
                v.put("total", e.getValue().total);
                v.put("done", e.getValue().done);
                obj.put(e.getKey(), v);
            } catch (JSONException ignored) {}
        }
        prefs.edit().putString(KEY_HISTORY, obj.toString()).apply();
    }
}
