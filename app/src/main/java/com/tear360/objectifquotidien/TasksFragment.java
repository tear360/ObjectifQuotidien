package com.tear360.objectifquotidien;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.List;

public class TasksFragment extends Fragment {
    private Storage storage;
    private LinearLayout container;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup containerView, @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_tasks, containerView, false);
        storage = new Storage(requireContext());
        container = v.findViewById(R.id.tasks_list_container);
        FloatingActionButton fab = v.findViewById(R.id.fab_add_task);
        fab.setOnClickListener(view -> showAddDialog());
        refresh();
        return v;
    }

    @Override
    public void onResume() {
        super.onResume();
        if (storage != null) refresh();
    }

    public void refresh() {
        if (!isAdded() || getView() == null) return;
        container.removeAllViews();
        List<Storage.Task> tasks = storage.getTasks();
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        for (Storage.Task task : tasks) {
            View row = inflater.inflate(R.layout.item_manage_task, container, false);
            TextView title = row.findViewById(R.id.manage_task_title);
            TextView freq = row.findViewById(R.id.manage_task_freq);
            ImageButton edit = row.findViewById(R.id.btn_edit_task);
            ImageButton del = row.findViewById(R.id.btn_delete_task);

            title.setText(task.title);
            freq.setText(task.frequency);

            edit.setOnClickListener(v -> showEditDialog(task));
            del.setOnClickListener(v -> new AlertDialog.Builder(requireContext())
                    .setTitle(R.string.delete)
                    .setMessage(R.string.delete_confirm)
                    .setPositiveButton(R.string.delete, (d, w) -> {
                        storage.deleteTask(task.id);
                        refresh();
                    })
                    .setNegativeButton(R.string.cancel, null)
                    .show());
            container.addView(row);
        }
    }

    private void showAddDialog() {
        LinearLayout layout = new LinearLayout(requireContext());
        layout.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(20);
        layout.setPadding(pad, dp(12), pad, 0);
        final EditText name = new EditText(requireContext());
        name.setHint(R.string.task_hint);
        name.setSingleLine(true);
        layout.addView(name);
        final EditText freq = new EditText(requireContext());
        freq.setHint(R.string.task_freq_hint);
        freq.setSingleLine(true);
        freq.setText(R.string.default_frequency);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(8);
        freq.setLayoutParams(lp);
        layout.addView(freq);

        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.add_task)
                .setView(layout)
                .setPositiveButton(R.string.add, (d, w) -> {
                    String n = name.getText().toString().trim();
                    if (!TextUtils.isEmpty(n)) {
                        String f = freq.getText().toString().trim();
                        if (f.isEmpty()) f = getString(R.string.default_frequency);
                        storage.addTask(n, f);
                        refresh();
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void showEditDialog(Storage.Task task) {
        LinearLayout layout = new LinearLayout(requireContext());
        layout.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(20);
        layout.setPadding(pad, dp(12), pad, 0);
        final EditText name = new EditText(requireContext());
        name.setHint(R.string.task_hint);
        name.setSingleLine(true);
        name.setText(task.title);
        layout.addView(name);
        final EditText freq = new EditText(requireContext());
        freq.setHint(R.string.task_freq_hint);
        freq.setSingleLine(true);
        freq.setText(task.frequency);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(8);
        freq.setLayoutParams(lp);
        layout.addView(freq);

        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.edit_task)
                .setView(layout)
                .setPositiveButton(R.string.save, (d, w) -> {
                    String n = name.getText().toString().trim();
                    if (!TextUtils.isEmpty(n)) {
                        String f = freq.getText().toString().trim();
                        if (f.isEmpty()) f = getString(R.string.default_frequency);
                        storage.updateTask(task.id, n, f);
                        refresh();
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }
}
