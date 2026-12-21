package com.mydomain.countingdowngame.gallery;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;

/** One button in the gallery: which screen to open, what to pretend first, and what to do once it is open. */
class GalleryScreen {
    interface SetUp {
        void run(Context context, Intent intent) throws Exception;
    }

    interface Show {
        void run(Activity activity) throws Exception;
    }

    final String category;
    final int categoryIcon;
    final String group;
    final int icon; // The picture for the whole group
    final String name;
    final Class<? extends Activity> activity;
    final SetUp setUp;
    final Show show;

    GalleryScreen(String category, int categoryIcon, String group, int icon, String name, Class<? extends Activity> activity, SetUp setUp, Show show) {
        this.category = category;
        this.categoryIcon = categoryIcon;
        this.group = group;
        this.icon = icon;
        this.name = name;
        this.activity = activity;
        this.setUp = setUp;
        this.show = show;
    }
}
