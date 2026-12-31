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

/** Persistent storage for tasks and daily completion history. */
public class Storage {
    private static final String PREFS = "objectif_quotidien_prefs";
    private static final String KEY_TASKS = "tasks";
    private static final String KEY_HISTORY = "history";
    private static final String KEY_LAST_UPDATE_CHECK = "last_update_check";

    public static class Task {
        public String id;
        public String title;
        public Set<String> doneDates = new HashSet<>();

        public Task(String id, String title) {
            this.id = id;
            this.title = title;
        }

        public boolean isDone(String date) {
            return doneDates.contains(date);
        }

        public void setDone(String date, boolean done) {
            if (done) doneDates.add(date);
            else doneDates.remove(date);
        }
    }

    public static class DayRecord {
        public int total;
        public int done;

        public DayRecord(int total, int done) {
            this.total = total;
            this.done = done;
        }
    }

    private final SharedPreferences prefs;

    public Storage(Context context) {
        prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static String today() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
    }

    public static String dateOffset(int daysAgo) {
        Calendar c = Calendar.getInstance();
        c.add(Calendar.DAY_OF_YEAR, -daysAgo);
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(c.getTime());
    }

    public List<Task> getTasks() {
        List<Task> list = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(prefs.getString(KEY_TASKS, "[]"));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                Task t = new Task(o.getString("id"), o.getString("title"));
                JSONArray dates = o.optJSONArray("dates");
                if (dates != null) {
                    for (int j = 0; j < dates.length(); j++) {
                        t.doneDates.add(dates.getString(j));
                    }
                }
                list.add(t);
            }
        } catch (JSONException e) {
            e.printStackTrace();
        }
        return list;
    }

    public void saveTasks(List<Task> tasks) {
        JSONArray arr = new JSONArray();
        for (Task t : tasks) {
            JSONObject o = new JSONObject();
            try {
                o.put("id", t.id);
                o.put("title", t.title);
                JSONArray dates = new JSONArray();
                for (String d : t.doneDates) dates.put(d);
                o.put("dates", dates);
                arr.put(o);
            } catch (JSONException e) {
                e.printStackTrace();
            }
        }
        prefs.edit().putString(KEY_TASKS, arr.toString()).apply();
    }

    public void addTask(String title) {
        List<Task> tasks = getTasks();
        Task t = new Task(String.valueOf(System.currentTimeMillis()), title.trim());
        tasks.add(t);
        saveTasks(tasks);
    }

    public void deleteTask(String id) {
        List<Task> tasks = getTasks();
        for (int i = 0; i < tasks.size(); i++) {
            if (tasks.get(i).id.equals(id)) {
                tasks.remove(i);
                break;
            }
        }
        saveTasks(tasks);
    }

    public void toggleTask(String id, String date, boolean done) {
        List<Task> tasks = getTasks();
        for (Task t : tasks) {
            if (t.id.equals(id)) {
                t.setDone(date, done);
                break;
            }
        }
        saveTasks(tasks);
        recordSnapshot(tasks, date);
    }

    /** Snapshot of total/done counts for a given day, used for stats even if tasks are later deleted. */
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
        } catch (Exception e) {
            e.printStackTrace();
        }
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

    public long getLastUpdateCheck() {
        return prefs.getLong(KEY_LAST_UPDATE_CHECK, 0L);
    }

    public void setLastUpdateCheck(long timestamp) {
        prefs.edit().putLong(KEY_LAST_UPDATE_CHECK, timestamp).apply();
    }
}
