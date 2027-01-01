package com.tear360.objectifquotidien;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.google.android.material.bottomnavigation.BottomNavigationView;

public class MainActivity extends AppCompatActivity {
    private TodayFragment todayFragment;
    private TasksFragment tasksFragment;
    private StatsFragment statsFragment;
    private Fragment current;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        todayFragment = new TodayFragment();
        tasksFragment = new TasksFragment();
        statsFragment = new StatsFragment();
        current = todayFragment;
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.content_frame, todayFragment)
                .commit();

        BottomNavigationView nav = findViewById(R.id.bottom_nav);
        nav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_today) { showFragment(todayFragment); return true; }
            else if (id == R.id.nav_tasks) { showFragment(tasksFragment); return true; }
            else if (id == R.id.nav_stats) { showFragment(statsFragment); return true; }
            return false;
        });

        UpdateManager.autoCheck(this);
    }

    private void showFragment(Fragment fragment) {
        if (fragment == current) return;
        current = fragment;
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.content_frame, fragment)
                .commit();
        if (fragment instanceof TodayFragment) ((TodayFragment) fragment).refresh();
        if (fragment instanceof TasksFragment) ((TasksFragment) fragment).refresh();
        if (fragment instanceof StatsFragment) ((StatsFragment) fragment).refresh();
    }
}
