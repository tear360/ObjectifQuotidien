package com.tear360.objectifquotidien;

import android.graphics.Paint;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class TodayFragment extends Fragment {
    private Storage storage;
    private String today;
    private RingProgressView ring;
    private TextView ringCenter;
    private TextView dateText;
    private TextView summaryText;
    private TextView streakText;
    private LinearLayout tasksContainer;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_today, container, false);
        storage = new Storage(requireContext());
        today = Storage.today();

        ring = v.findViewById(R.id.ring_progress);
        ringCenter = v.findViewById(R.id.ring_center_text);
        dateText = v.findViewById(R.id.today_date);
        summaryText = v.findViewById(R.id.today_summary);
        streakText = v.findViewById(R.id.today_streak);
        tasksContainer = v.findViewById(R.id.today_tasks_container);

        refresh();
        return v;
    }

    @Override
    public void onResume() {
        super.onResume();
        if (storage != null) {
            today = Storage.today();
            refresh();
        }
    }

    public void refresh() {
        if (!isAdded() || getView() == null) return;
        today = Storage.today();

        // Date in French with capitalized first letter: "Vendredi 1 janvier 2027"
        String d = new SimpleDateFormat("EEEE d MMMM yyyy", Locale.FRENCH).format(new Date());
        if (d.length() > 0) d = d.substring(0, 1).toUpperCase(Locale.FRENCH) + d.substring(1);
        dateText.setText(d);

        List<Storage.Task> tasks = storage.getTasks();
        int done = 0;
        for (Storage.Task t : tasks) if (t.isDone(today)) done++;
        int total = tasks.size();
        int remaining = Math.max(0, total - done);

        ring.setProgress(done, total);
        ringCenter.setText(getString(R.string.today_done_count, done, total));
        summaryText.setText(getString(R.string.today_summary, done, total, remaining));

        int streak = currentStreak();
        if (streak <= 0) streakText.setText(R.string.today_streak_empty);
        else streakText.setText(getString(R.string.today_streak_running, streak));

        tasksContainer.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        for (Storage.Task task : tasks) {
            View row = inflater.inflate(R.layout.item_today_task, tasksContainer, false);
            CheckBox cb = row.findViewById(R.id.task_checkbox);
            TextView title = row.findViewById(R.id.task_title);
            TextView sub = row.findViewById(R.id.task_subtitle);

            title.setText(task.title);
            sub.setText(task.frequency);
            cb.setOnCheckedChangeListener(null);
            cb.setChecked(task.isDone(today));
            applyDoneStyle(title, cb.isChecked());

            cb.setOnCheckedChangeListener((button, checked) -> {
                storage.toggleTask(task.id, today, checked);
                refresh();
            });

            row.setOnClickListener(v -> cb.toggle());
            tasksContainer.addView(row);
        }
    }

    private void applyDoneStyle(TextView title, boolean done) {
        if (done) {
            title.setPaintFlags(title.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
            title.setAlpha(0.55f);
        } else {
            title.setPaintFlags(title.getPaintFlags() & (~Paint.STRIKE_THRU_TEXT_FLAG));
            title.setAlpha(1f);
        }
    }

    private int currentStreak() {
        // streak of days where all tasks were completed (perfect days)
        java.util.Map<String, Storage.DayRecord> history = storage.getHistory();
        // ensure today snapshot exists in memory for calculation
        List<Storage.Task> tasks = storage.getTasks();
        int todayDone = 0;
        for (Storage.Task t : tasks) if (t.isDone(today)) todayDone++;
        Storage.DayRecord todayRec = new Storage.DayRecord(tasks.size(), todayDone);

        int offset = 0;
        // if today not perfect, start counting from yesterday
        if (!(todayRec.total > 0 && todayRec.done >= todayRec.total)) offset = 1;
        int streak = 0;
        while (true) {
            String d = Storage.dateOffset(offset);
            Storage.DayRecord r = d.equals(today) ? todayRec : history.get(d);
            if (r == null || r.total <= 0 || r.done < r.total) break;
            streak++;
            offset++;
            if (offset > 3650) break;
        }
        return streak;
    }
}
