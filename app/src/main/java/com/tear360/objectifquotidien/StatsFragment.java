package com.tear360.objectifquotidien;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class StatsFragment extends Fragment {
    private Storage storage;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_stats, container, false);
        storage = new Storage(requireContext());

        MaterialButton checkButton = v.findViewById(R.id.check_updates_button);
        checkButton.setOnClickListener(w ->
                UpdateManager.checkAsync(requireActivity(), false, null));

        TextView versionText = v.findViewById(R.id.version_text);
        versionText.setText(getString(R.string.app_name) + " v" + UpdateManager.currentVersion(requireContext())
                + " · " + UpdateManager.GITHUB_REPO);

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
        if (v == null) return;

        Map<String, Storage.DayRecord> history = storage.getHistory();
        String today = Storage.today();
        int todayDone = 0;
        int todayTotal = storage.getTasks().size();
        for (Storage.Task t : storage.getTasks()) if (t.isDone(today)) todayDone++;
        if (todayTotal > 0 && !history.containsKey(today)) {
            history.put(today, new Storage.DayRecord(todayTotal, todayDone));
        }

        TextView statToday = v.findViewById(R.id.stat_today);
        TextView stat7 = v.findViewById(R.id.stat_7days);
        TextView stat30 = v.findViewById(R.id.stat_30days);
        TextView streak = v.findViewById(R.id.stat_streak);
        TextView bestStreak = v.findViewById(R.id.stat_best_streak);
        TextView totalDone = v.findViewById(R.id.stat_total_done);
        TextView perfectDays = v.findViewById(R.id.stat_perfect_days);
        LinearLayout historyContainer = v.findViewById(R.id.history_container);

        statToday.setText(getString(R.string.stats_today) + " : "
                + percentLine(todayDone, todayTotal));
        stat7.setText(getString(R.string.stats_7days) + " : " + averagePercent(history, 7));
        stat30.setText(getString(R.string.stats_30days) + " : " + averagePercent(history, 30));

        int sumDone = 0;
        int perfect = 0;
        for (Storage.DayRecord r : history.values()) {
            sumDone += r.done;
            if (r.total > 0 && r.done >= r.total) perfect++;
        }
        totalDone.setText(String.valueOf(sumDone));
        perfectDays.setText(String.valueOf(perfect));
        streak.setText(getString(R.string.days_format, currentStreak(history)));
        bestStreak.setText(getString(R.string.days_format, bestStreak(history)));

        historyContainer.removeAllViews();
        List<String> dates = new ArrayList<>(history.keySet());
        Collections.sort(dates);
        Collections.reverse(dates);
        if (dates.isEmpty()) {
            TextView empty = new TextView(requireContext());
            empty.setText(R.string.no_stats);
            empty.setTextColor(getResources().getColor(R.color.text_secondary));
            empty.setPadding(0, 16, 0, 0);
            historyContainer.addView(empty);
            return;
        }
        int limit = Math.min(14, dates.size());
        for (int i = 0; i < limit; i++) {
            String date = dates.get(i);
            Storage.DayRecord r = history.get(date);
            int pct = r.total == 0 ? 0 : (r.done * 100) / r.total;

            TextView label = new TextView(requireContext());
            label.setText(getString(R.string.day_format, date, r.done, r.total) + " (" + pct + "%)");
            label.setTextColor(getResources().getColor(R.color.text_primary));
            label.setTextSize(14f);
            label.setPadding(0, 8, 0, 2);
            historyContainer.addView(label);

            ProgressBar bar = new ProgressBar(requireContext(), null, android.R.attr.progressBarStyleHorizontal);
            bar.setMax(100);
            bar.setProgress(pct);
            if (bar.getProgressDrawable() != null) {
                bar.getProgressDrawable().setTint(getResources().getColor(R.color.green_600));
            }
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, dp(8));
            lp.bottomMargin = dp(6);
            bar.setLayoutParams(lp);
            historyContainer.addView(bar);
        }
    }

    private String percentLine(int done, int total) {
        int pct = total == 0 ? 0 : (done * 100) / total;
        return done + "/" + total + " (" + pct + "%)";
    }

    private String averagePercent(Map<String, Storage.DayRecord> history, int days) {
        int sum = 0;
        int count = 0;
        for (int i = 0; i < days; i++) {
            Storage.DayRecord r = history.get(Storage.dateOffset(i));
            if (r != null && r.total > 0) {
                sum += (r.done * 100) / r.total;
                count++;
            }
        }
        if (count == 0) return getString(R.string.percent_format, 0);
        return getString(R.string.percent_format, sum / count);
    }

    private int currentStreak(Map<String, Storage.DayRecord> history) {
        Storage.DayRecord todayRecord = history.get(Storage.today());
        int offset = (todayRecord != null && todayRecord.total > 0 && todayRecord.done >= todayRecord.total) ? 0 : 1;
        int streak = 0;
        while (true) {
            Storage.DayRecord r = history.get(Storage.dateOffset(offset));
            if (r == null || r.total == 0 || r.done < r.total) break;
            streak++;
            offset++;
            if (offset > 3650) break;
        }
        return streak;
    }

    private int bestStreak(Map<String, Storage.DayRecord> history) {
        List<String> dates = new ArrayList<>(history.keySet());
        Collections.sort(dates);
        int best = 0;
        int run = 0;
        for (String d : dates) {
            Storage.DayRecord r = history.get(d);
            if (r != null && r.total > 0 && r.done >= r.total) {
                run++;
                best = Math.max(best, run);
            } else {
                run = 0;
            }
        }
        return best;
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }
}
