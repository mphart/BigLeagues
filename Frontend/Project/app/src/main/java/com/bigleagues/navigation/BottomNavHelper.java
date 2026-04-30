package com.bigleagues.navigation;

import android.app.Activity;
import android.content.Intent;
import android.widget.Toast;

import com.bigleagues.HomeActivity;
import com.bigleagues.R;
import com.bigleagues.profile.ViewUserActivity;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public final class BottomNavHelper {
    public static final int TAB_HOME = R.id.nav_home;
    public static final int TAB_CHATS = R.id.nav_chats;
    public static final int TAB_PROFILE = R.id.nav_profile;

    private BottomNavHelper() {
    }

    public static void setup(Activity activity, int selectedItemId) {
        BottomNavigationView nav = activity.findViewById(R.id.bottomNavigation);
        if (nav == null) {
            return;
        }

        nav.setSelectedItemId(selectedItemId);
        nav.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == selectedItemId) {
                return true;
            }

            if (itemId == TAB_HOME) {
                open(activity, HomeActivity.class);
                return true;
            }

            if (itemId == TAB_PROFILE) {
                open(activity, ViewUserActivity.class);
                return true;
            }

            if (itemId == TAB_CHATS) {
                Toast.makeText(activity, "Chats coming soon", Toast.LENGTH_SHORT).show();
                nav.setSelectedItemId(selectedItemId);
                return false;
            }

            return false;
        });
    }

    private static void open(Activity activity, Class<?> target) {
        Intent intent = new Intent(activity, target);
        intent.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
        activity.startActivity(intent);
    }
}
