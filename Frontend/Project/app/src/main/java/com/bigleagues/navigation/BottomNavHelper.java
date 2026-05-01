package com.bigleagues.navigation;

import android.app.Activity;
import android.content.Intent;
import android.widget.Toast;

import com.bigleagues.HomeActivity;
import com.bigleagues.R;
import com.bigleagues.ai.ui.AiChatActivity;
import com.bigleagues.profile.ViewUserActivity;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public final class BottomNavHelper {
    public static final int TAB_NONE = 0;
    public static final int TAB_HOME = R.id.nav_home;
    public static final int TAB_CHATS = R.id.nav_chats;
    public static final int TAB_AI = R.id.nav_ai;
    public static final int TAB_PROFILE = R.id.nav_profile;

    private BottomNavHelper() {
    }

    public static void setup(Activity activity, int selectedItemId) {
        BottomNavigationView nav = activity.findViewById(R.id.bottomNavigation);
        if (nav == null) {
            return;
        }

        if (selectedItemId == TAB_NONE) {
            clearSelection(nav);
        } else {
            nav.setSelectedItemId(selectedItemId);
        }

        nav.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();

            if (itemId == TAB_HOME) {
                openIfNeeded(activity, HomeActivity.class);
                return true;
            }

            if (itemId == TAB_PROFILE) {
                openIfNeeded(activity, ViewUserActivity.class);
                return true;
            }

            if (itemId == TAB_AI) {
                Intent intent = new Intent(activity, AiChatActivity.class);
                intent.putExtra("startVoice", true);
                activity.startActivity(intent);
                return false;
            }

            if (itemId == TAB_CHATS) {
                Toast.makeText(activity, "Chats coming soon", Toast.LENGTH_SHORT).show();
                nav.setSelectedItemId(selectedItemId);
                return false;
            }

            return false;
        });
    }

    private static void clearSelection(BottomNavigationView nav) {
        nav.getMenu().setGroupCheckable(0, true, false);
        for (int i = 0; i < nav.getMenu().size(); i++) {
            nav.getMenu().getItem(i).setChecked(false);
        }
        nav.getMenu().setGroupCheckable(0, true, true);
    }

    private static void openIfNeeded(Activity activity, Class<?> target) {
        if (target.isInstance(activity)) {
            return;
        }

        Intent intent = new Intent(activity, target);
        intent.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
        activity.startActivity(intent);
    }
}
