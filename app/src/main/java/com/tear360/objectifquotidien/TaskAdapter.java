package com.tear360.objectifquotidien;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class TaskAdapter extends RecyclerView.Adapter<TaskAdapter.ViewHolder> {
    public interface Listener {
        void onToggle(Storage.Task task, boolean done);
        void onDelete(Storage.Task task);
    }

    private final List<Storage.Task> tasks;
    private final String date;
    private final Listener listener;

    public TaskAdapter(List<Storage.Task> tasks, String date, Listener listener) {
        this.tasks = tasks;
        this.date = date;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_task, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int position) {
        Storage.Task task = tasks.get(position);
        h.checkbox.setOnCheckedChangeListener(null);
        h.checkbox.setChecked(task.isDone(date));
        h.title.setText(task.title);
        h.checkbox.setOnCheckedChangeListener((button, checked) -> listener.onToggle(task, checked));
        h.delete.setOnClickListener(v -> listener.onDelete(task));
    }

    @Override
    public int getItemCount() {
        return tasks.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final CheckBox checkbox;
        final TextView title;
        final ImageButton delete;

        ViewHolder(@NonNull View v) {
            super(v);
            checkbox = v.findViewById(R.id.task_checkbox);
            title = v.findViewById(R.id.task_title);
            delete = v.findViewById(R.id.delete_button);
        }
    }
}
