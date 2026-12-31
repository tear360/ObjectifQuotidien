package com.tear360.objectifquotidien;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;

public class SettingsFragment extends Fragment {
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_settings, container, false);

        TextView version = v.findViewById(R.id.settings_version);
        version.setText("v" + UpdateManager.currentVersion(requireContext()));

        TextView repo = v.findViewById(R.id.settings_repo);
        repo.setText(UpdateManager.GITHUB_REPO);

        MaterialButton checkButton = v.findViewById(R.id.check_updates_button);
        checkButton.setOnClickListener(w -> UpdateManager.checkAsync(requireActivity(), false, null));

        return v;
    }
}
