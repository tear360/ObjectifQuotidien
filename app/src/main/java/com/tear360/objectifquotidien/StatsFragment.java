package com.tear360.objectifquotidien;

import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import java.util.List;
import java.util.Map;

public class StatsFragment extends Fragment {
    private Storage storage;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_stats, container, false);
        storage = new Storage(requireContext());
        refresh();
        return v;
    }

    @Override
    public void onResume() {
        super.onResume();
        if (storage != null) refresh();
    }

    public void refresh() {
        View v = getView();
        if (v == null || !isAdded()) return;

        List<Storage.Task> tasks = storage.getTasks();
        Map<String, Storage.DayRecord> history = storage.getHistory();
        String today = Storage.today();

        // Ensure today record in local calc
        int todayDone = 0;
        for (Storage.Task t : tasks) if (t.isDone(today)) todayDone++;
        Storage.DayRecord todayRec = new Storage.DayRecord(tasks.size(), todayDone);

        // top tiles
        ((TextView) v.findViewById(R.id.stat_streak_value)).setText(String.valueOf(currentStreak(history, tasks, today, todayRec)));
        ((TextView) v.findViewById(R.id.stat_record_value)).setText(String.valueOf(bestStreak(history, tasks, today, todayRec)));
        ((TextView) v.findViewById(R.id.stat_done_value)).setText(String.valueOf(totalDone(history, tasks, today, todayRec)));

        // 30 day rate
        int planned30 = 0;
        int done30 = 0;
        for (int i = 0; i < 30; i++) {
            String d = Storage.dateOffset(i);
            Storage.DayRecord r = d.equals(today) ? todayRec : history.get(d);
            if (r != null) { planned30 += r.total; done30 += r.done; }
        }
        // If no history at all, use current tasks as planned for today only
        if (planned30 == 0 && tasks.size() > 0) { planned30 = tasks.size(); done30 = todayDone; }
        int pct = planned30 == 0 ? 0 : Math.round((done30 * 100f) / planned30);
        ((TextView) v.findViewById(R.id.stat_rate_percent)).setText(pct + " %");
        ((TextView) v.findViewById(R.id.stat_rate_detail)).setText(getString(R.string.stats_rate_detail, done30, planned30));
        ((ProgressBar) v.findViewById(R.id.stat_rate_bar)).setProgress(pct);

        // 14 days bars
        LinearLayout bars = v.findViewById(R.id.last14_container);
        bars.removeAllViews();
        for (int i = 13; i >= 0; i--) {
            String d = Storage.dateOffset(i);
            Storage.DayRecord r = d.equals(today) ? todayRec : history.get(d);
            int total = r != null ? r.total : 0;
            int done = r != null ? r.done : 0;
            float ratio = total <= 0 ? 0f : (float) done / (float) total;
            bars.addView(makeDayBar(d, ratio, i == 0));
        }

        // per task
        LinearLayout perTask = v.findViewById(R.id.per_task_container);
        perTask.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        for (Storage.Task t : tasks) {
            View row = inflater.inflate(R.layout.item_task_stat, perTask, false);
            ((TextView) row.findViewById(R.id.per_task_title)).setText(t.title);

            int doneDays = 0;
            int plannedDays = 30;
            for (int i = 0; i < 30; i++) {
                if (t.isDone(Storage.dateOffset(i))) doneDays++;
            }
            // planned in last 30 days: count days since task existed approximation -> 30, but be honest:
            // use 30 as window to match UI ("30 jours"). 
            int tpct = plannedDays == 0 ? 0 : Math.round((doneDays * 100f) / plannedDays);
            ((TextView) row.findViewById(R.id.per_task_percent)).setText(tpct + " %");
            ((TextView) row.findViewById(R.id.per_task_days)).setText(getString(R.string.stats_task_days, doneDays, 7)); // show /7 like spec

            // recompute for 7-day window to match the spec text ("6/7 jours")
            int done7 = 0;
            for (int i = 0; i < 7; i++) if (t.isDone(Storage.dateOffset(i))) done7++;
            int tpct7 = Math.round((done7 * 100f) / 7f);
            ((TextView) row.findViewById(R.id.per_task_percent)).setText(tpct7 + " %");
            ((TextView) row.findViewById(R.id.per_task_days)).setText(getString(R.string.stats_task_days, done7, 7));

            int tStreak = taskStreak(t, today);
            TextView streakTv = row.findViewById(R.id.per_task_streak);
            if (tStreak > 0) {
                streakTv.setVisibility(View.VISIBLE);
                streakTv.setText(getString(R.string.stats_task_streak, tStreak));
            } else {
                streakTv.setVisibility(View.GONE);
            }

            perTask.addView(row);
        }
    }

    private View makeDayBar(String date, float ratio, boolean isToday) {
        LinearLayout col = new LinearLayout(requireContext());
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
        lp.setMarginStart(dp(3));
        lp.setMarginEnd(dp(3));
        col.setLayoutParams(lp);

        // bar
        int totalH = dp(130);
        int filledH = Math.max(ratio > 0 ? dp(6) : 0, Math.round(totalH * ratio));
        int emptyH = Math.max(0, totalH - filledH);

        View empty = new View(requireContext());
        LinearLayout.LayoutParams ep = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, emptyH);
        empty.setLayoutParams(ep);
        empty.setBackgroundColor(0xFF344150);
        col.addView(empty);

        if (filledH > 0) {
            View fill = new View(requireContext());
            LinearLayout.LayoutParams fp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, filledH);
            fill.setLayoutParams(fp);
            fill.setBackgroundColor(isToday ? 0xFF6FA8E8 : 0xFF8FC0FF);
            col.addView(fill);
        }

        TextView label = new TextView(requireContext());
        label.setText(Storage.shortDayLabel(date));
        label.setTextColor(isToday ? 0xFF8FC0FF : 0xFFA8B3C0);
        label.setTextSize(12f);
        label.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        llp.topMargin = dp(6);
        label.setLayoutParams(llp);
        col.addView(label);

        return col;
    }

    private int taskStreak(Storage.Task task, String today) {
        int offset = task.isDone(today) ? 0 : 1;
        int streak = 0;
        while (offset < 3650) {
            String d = Storage.dateOffset(offset);
            if (task.isDone(d)) { streak++; offset++; }
            else break;
        }
        return streak;
    }

    private int currentStreak(Map<String, Storage.DayRecord> history, List<Storage.Task> tasks, String today, Storage.DayRecord todayRec) {
        int offset = (todayRec.total > 0 && todayRec.done >= todayRec.total) ? 0 : 1;
        int streak = 0;
        while (offset < 3650) {
            String d = Storage.dateOffset(offset);
            Storage.DayRecord r = d.equals(today) ? todayRec : history.get(d);
            if (r != null && r.total > 0 && r.done >= r.total) { streak++; offset++; }
            else break;
        }
        return streak;
    }

    private int bestStreak(Map<String, Storage.DayRecord> history, List<Storage.Task> tasks, String today, Storage.DayRecord todayRec) {
        // scan last 365 days
        int best = 0; int run = 0;
        for (int i = 365; i >= 0; i--) {
            String d = Storage.dateOffset(i);
            Storage.DayRecord r = d.equals(today) ? todayRec : history.get(d);
            if (r != null && r.total > 0 && r.done >= r.total) { run++; if (run > best) best = run; }
            else run = 0;
        }
        return best;
    }

    private int totalDone(Map<String, Storage.DayRecord> history, List<Storage.Task> tasks, String today, Storage.DayRecord todayRec) {
        int sum = 0;
        // prefer summing from history over 30 days + today
        boolean has = false;
        for (int i = 0; i < 30; i++) {
            String d = Storage.dateOffset(i);
            Storage.DayRecord r = d.equals(today) ? todayRec : history.get(d);
            if (r != null) { sum += r.done; has = true; }
        }
        if (!has) {
            for (Storage.Task t : tasks) if (t.isDone(today)) sum++;
        }
        return sum;
    }

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }
}
