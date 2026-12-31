package com.tear360.objectifquotidien;

import android.app.AlertDialog;
import android.graphics.Paint;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class TodayFragment extends Fragment {
    private Storage storage;
    private String today;
    private LinearLayout tasksContainer;
    private TextView emptyText;
    private TextView dateText;
    private TextView progressPercent;
    private TextView progressCount;
    private ProgressBar progressBar;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_today, container, false);
        storage = new Storage(requireContext());
        today = Storage.today();

        dateText = v.findViewById(R.id.date_text);
        progressPercent = v.findViewById(R.id.progress_percent);
        progressCount = v.findViewById(R.id.progress_count);
        progressBar = v.findViewById(R.id.progress_bar);
        emptyText = v.findViewById(R.id.empty_text);
        tasksContainer = v.findViewById(R.id.tasks_container);

        dateText.setText(new SimpleDateFormat("EEEE d MMMM yyyy", Locale.FRENCH).format(new Date()));

        MaterialButton addButton = v.findViewById(R.id.add_button);
        addButton.setOnClickListener(w -> showAddDialog());

        refresh();
        return v;
    }

    @Override
    public void onResume() {
        super.onResume();
        if (storage != null) {
            String now = Storage.today();
            if (!now.equals(today)) {
                today = now;
                if (dateText != null) {
                    dateText.setText(new SimpleDateFormat("EEEE d MMMM yyyy", Locale.FRENCH).format(new Date()));
                }
            }
            refresh();
        }
    }

    public void refresh() {
        if (getView() == null || !isAdded()) return;
        List<Storage.Task> tasks = storage.getTasks();
        int done = 0;
        for (Storage.Task t : tasks) if (t.isDone(today)) done++;
        int percent = tasks.isEmpty() ? 0 : (done * 100) / tasks.size();
        progressBar.setProgress(percent);
        progressPercent.setText(getString(R.string.percent_format, percent));
        progressCount.setText(done + " / " + tasks.size() + " objectif" + (tasks.size() > 1 ? "s" : ""));
        emptyText.setVisibility(tasks.isEmpty() ? View.VISIBLE : View.GONE);
        tasksContainer.removeAllViews();

        LayoutInflater inflater = LayoutInflater.from(requireContext());
        for (Storage.Task task : tasks) {
            View row = inflater.inflate(R.layout.item_task, tasksContainer, false);
            CheckBox checkbox = row.findViewById(R.id.task_checkbox);
            TextView title = row.findViewById(R.id.task_title);
            ImageButton delete = row.findViewById(R.id.delete_button);

            checkbox.setChecked(task.isDone(today));
            title.setText(task.title);
            applyDoneStyle(title, checkbox.isChecked());

            checkbox.setOnCheckedChangeListener((button, checked) -> {
                storage.toggleTask(task.id, today, checked);
                applyDoneStyle(title, checked);
                refresh();
            });
            delete.setOnClickListener(v -> new AlertDialog.Builder(requireContext())
                    .setTitle(R.string.delete)
                    .setMessage(R.string.delete_confirm)
                    .setPositiveButton(R.string.delete, (d, w) -> {
                        storage.deleteTask(task.id);
                        refresh();
                    })
                    .setNegativeButton(R.string.cancel, null)
                    .show());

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

    private void showAddDialog() {
        EditText input = new EditText(requireContext());
        input.setHint(R.string.task_hint);
        input.setSingleLine(true);
        input.setPadding(48, 32, 48, 16);

        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.add_task)
                .setView(input)
                .setPositiveButton(R.string.add, (d, w) -> {
                    String text = input.getText().toString().trim();
                    if (!TextUtils.isEmpty(text)) {
                        storage.addTask(text);
                        refresh();
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
        input.requestFocus();
    }
}
