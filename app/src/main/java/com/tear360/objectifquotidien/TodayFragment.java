package com.tear360.objectifquotidien;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class TodayFragment extends Fragment {
    private Storage storage;
    private String today;
    private RecyclerView recycler;
    private TextView emptyText;
    private TextView dateText;
    private TextView progressPercent;
    private TextView progressCount;
    private ProgressBar progressBar;
    private TaskAdapter adapter;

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
        recycler = v.findViewById(R.id.tasks_recycler);
        recycler.setLayoutManager(new LinearLayoutManager(requireContext()));

        dateText.setText(new SimpleDateFormat("EEEE d MMMM yyyy", Locale.FRENCH).format(new Date()));

        FloatingActionButton addButton = v.findViewById(R.id.add_button);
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
                dateText.setText(new SimpleDateFormat("EEEE d MMMM yyyy", Locale.FRENCH).format(new Date()));
            }
            refresh();
        }
    }

    public void refresh() {
        List<Storage.Task> tasks = storage.getTasks();
        int done = 0;
        for (Storage.Task t : tasks) if (t.isDone(today)) done++;
        int percent = tasks.isEmpty() ? 0 : (done * 100) / tasks.size();
        progressBar.setProgress(percent);
        progressPercent.setText(getString(R.string.percent_format, percent));
        progressCount.setText(done + " / " + tasks.size());
        emptyText.setVisibility(tasks.isEmpty() ? View.VISIBLE : View.GONE);
        recycler.setVisibility(tasks.isEmpty() ? View.GONE : View.VISIBLE);

        adapter = new TaskAdapter(tasks, today, new TaskAdapter.Listener() {
            @Override
            public void onToggle(Storage.Task task, boolean checked) {
                storage.toggleTask(task.id, today, checked);
                refresh();
            }

            @Override
            public void onDelete(Storage.Task task) {
                new AlertDialog.Builder(requireContext())
                        .setTitle(R.string.delete)
                        .setMessage(R.string.delete_confirm)
                        .setPositiveButton(R.string.delete, (d, w) -> {
                            storage.deleteTask(task.id);
                            refresh();
                        })
                        .setNegativeButton(R.string.cancel, null)
                        .show();
            }
        });
        recycler.setAdapter(adapter);
    }

    private void showAddDialog() {
        EditText input = new EditText(requireContext());
        input.setHint(R.string.task_hint);
        input.setSingleLine(true);
        input.setPadding(48, 24, 48, 24);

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
