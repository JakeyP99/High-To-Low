package com.mydomain.countingdowngame.gallery;

import static android.view.ViewGroup.LayoutParams.MATCH_PARENT;
import static android.view.ViewGroup.LayoutParams.WRAP_CONTENT;
import static com.mydomain.countingdowngame.playerChoice.createPlayer.CharacterClassDescriptions.*;

import android.app.Activity;
import android.app.Application;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.os.Bundle;
import android.transition.AutoTransition;
import android.transition.TransitionManager;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.ComponentActivity;
import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.mydomain.countingdowngame.R;
import com.mydomain.countingdowngame.audio.AudioManager;
import com.mydomain.countingdowngame.game.Game;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/** Lists every screen and popup. Tap one to see it already set up; back returns here. */
public class ScreenGallery extends AppCompatActivity {
    private static final int POPUP_DELAY = 700; // Lets the screen behind settle first
    private static final Game.GameMode[] MODES = {Game.GameMode.CLASSIC, Game.GameMode.CLASS_HUNT, Game.GameMode.CRAZY, Game.GameMode.QUIZ_RUN};
    private static final String[] CLASSES = {NO_CLASS, ANGRY_JIM, ARCHER, GAMBLER, GOBLIN, QUIZ_MAGICIAN, SCIENTIST, SOLDIER, SURVIVOR, TROLL, WITCH};
    private static GalleryScreen opening;
    private static boolean watchingScreens;
    private LinearLayout openSection;
    private LinearLayout openGroup;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        watchScreens(getApplication());

        LinearLayout list = createColumn();
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(ContextCompat.getColor(this, R.color.white));
        scroll.setClipToPadding(false);
        scroll.addView(list);
        setContentView(scroll);
        ViewCompat.setOnApplyWindowInsetsListener(scroll, (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(dp(16), bars.top + dp(12), dp(16), bars.bottom + dp(16));
            return insets;
        });

        fillGameSetUp(addSection(list, "Set up a game", R.drawable.tequila));
        Map<String, Set<String>> groups = new HashMap<>();
        for (GalleryScreen screen : GalleryScreens.all()) {
            groups.computeIfAbsent(screen.category, c -> new HashSet<>()).add(screen.group);
        }
        String category = null;
        String group = null;
        LinearLayout card = null;
        LinearLayout section = null;
        for (GalleryScreen screen : GalleryScreens.all()) {
            if (!screen.category.equals(category)) {
                category = screen.category;
                group = null;
                card = addSection(list, category, screen.categoryIcon);
            }
            if (!screen.group.equals(group)) {
                group = screen.group;
                section = groups.get(category).size() == 1 ? card : addGroup(card, group, screen.icon);
            }
            section.addView(createRow(screen.name, section == card ? 66 : 76, v -> open(screen)));
        }
    }

    //-----------------------------------------------------Sections---------------------------------------------------//

    /** Adds a card that folds open when tapped, and returns the part inside it. */
    private LinearLayout addSection(LinearLayout list, String name, int icon) {
        LinearLayout card = createColumn();
        card.setBackgroundResource(R.drawable.menu_card);
        card.setPadding(0, 0, 0, 0);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT);
        params.setMargins(0, dp(5), 0, dp(5));
        list.addView(card, params);

        LinearLayout inside = addFold(card, name, icon, false);
        inside.setPadding(0, 0, 0, dp(10));
        return inside;
    }

    /** Adds a smaller heading inside a card, which folds open in the same way. */
    private LinearLayout addGroup(LinearLayout card, String name, int icon) {
        LinearLayout group = createColumn();
        card.addView(group);
        return addFold(group, name, icon, true);
    }

    private LinearLayout addFold(LinearLayout parent, String name, int icon, boolean isGroup) {
        LinearLayout heading = new LinearLayout(this);
        heading.setGravity(Gravity.CENTER_VERTICAL);
        heading.setPadding(dp(isGroup ? 34 : 18), 0, dp(20), 0);
        heading.setBackgroundResource(getPressedBackground());
        ImageView picture = new ImageView(this);
        picture.setImageResource(icon);
        heading.addView(picture, new LinearLayout.LayoutParams(dp(isGroup ? 26 : 32), dp(isGroup ? 26 : 32)));
        TextView title = createText(name, isGroup ? 18 : 20);
        title.setPadding(dp(16), 0, 0, 0);
        heading.addView(title, new LinearLayout.LayoutParams(0, WRAP_CONTENT, 1));
        ImageView arrow = new ImageView(this);
        arrow.setImageResource(R.drawable.arrow_right);
        arrow.setRotation(90);
        heading.addView(arrow, new LinearLayout.LayoutParams(dp(18), dp(18)));
        parent.addView(heading, new LinearLayout.LayoutParams(MATCH_PARENT, dp(isGroup ? 50 : 58)));

        LinearLayout inside = createColumn();
        inside.setVisibility(View.GONE);
        inside.setTag(arrow);
        parent.addView(inside);
        heading.setOnClickListener(v -> toggle(inside, isGroup));
        return inside;
    }

    // Only one card, and one group inside it, is open at a time, so the list stays short
    private void toggle(LinearLayout section, boolean isGroup) {
        TransitionManager.beginDelayedTransition(findViewById(android.R.id.content), new AutoTransition().setDuration(160));
        LinearLayout previous = isGroup ? openGroup : openSection;
        if (openGroup != null) setOpen(openGroup, false);
        openGroup = null;
        if (!isGroup) {
            if (previous != null) setOpen(previous, false);
            openSection = null;
        }
        if (previous == section) return;
        if (isGroup) {
            openGroup = section;
        } else {
            openSection = section;
        }
        setOpen(section, true);
        View card = (View) section.getParent(); // Keeps the title in view too
        card.postDelayed(() -> card.requestRectangleOnScreen(new Rect(0, 0, card.getWidth(), card.getHeight())), 200);
    }

    private void setOpen(LinearLayout section, boolean isOpen) {
        section.setVisibility(isOpen ? View.VISIBLE : View.GONE);
        ((View) section.getTag()).animate().rotation(isOpen ? 270 : 90).setDuration(160);
    }

    //-----------------------------------------------------Set Up a Game---------------------------------------------------//

    private void fillGameSetUp(LinearLayout section) {
        Spinner mode = addDropDown(section, "Mode", 0, "Standard", "Class Hunt", "Crazy", "Quiz Run");
        Spinner playerClass = addDropDown(section, "Class", 0, CLASSES);
        Spinner number = addDropDown(section, "Number", 5, "1", "2", "5", "12", "30", "100", "500", "5000", "999999999");
        Spinner drinks = addDropDown(section, "Drinks", 0, "1", "2", "3", "4", "5", "8", "15");
        Spinner players = addDropDown(section, "Players", 2, "2", "3", "4", "5", "6", "7");

        Button play = new Button(this);
        play.setText("Open game");
        play.setTextSize(20);
        play.setAllCaps(false);
        play.setBackgroundResource(R.drawable.mode_card);
        play.setStateListAnimator(null);
        useGameStyle(play);
        play.setOnClickListener(v -> open(GalleryScreens.customGame(MODES[mode.getSelectedItemPosition()],
                (String) playerClass.getSelectedItem(), getNumber(number), getNumber(drinks), getNumber(players))));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(MATCH_PARENT, dp(56));
        params.setMargins(dp(18), dp(10), dp(18), dp(8));
        section.addView(play, params);
    }

    private static int getNumber(Spinner spinner) {
        return Integer.parseInt((String) spinner.getSelectedItem());
    }

    private Spinner addDropDown(LinearLayout section, String label, int chosen, String... choices) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(22), 0, dp(12), 0);
        row.addView(createText(label, 17), new LinearLayout.LayoutParams(0, WRAP_CONTENT, 1));

        Spinner spinner = new Spinner(this);
        spinner.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(this, R.color.bluedark)));
        spinner.setPopupBackgroundResource(R.drawable.menu_card);
        spinner.setAdapter(new ArrayAdapter<String>(this, 0, choices) {
            @NonNull
            @Override
            public View getView(int position, View old, @NonNull ViewGroup parent) {
                TextView text = createText(getItem(position), 17);
                text.setGravity(Gravity.CENTER_VERTICAL | Gravity.END);
                text.setPadding(0, 0, dp(6), 0);
                return text;
            }

            @Override
            public View getDropDownView(int position, View old, @NonNull ViewGroup parent) {
                TextView text = createText(getItem(position), 18);
                text.setPadding(dp(20), dp(12), dp(20), dp(12));
                return text;
            }
        });
        spinner.setSelection(chosen);
        row.addView(spinner, new LinearLayout.LayoutParams(dp(180), dp(48)));
        section.addView(row);
        return spinner;
    }

    //-----------------------------------------------------Pieces---------------------------------------------------//

    private LinearLayout createColumn() {
        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        return column;
    }

    private TextView createRow(String name, int indent, View.OnClickListener onClick) {
        TextView row = createText(name, 17);
        row.setMinHeight(dp(48));
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(indent), 0, dp(20), 0); // Lines up with the name above
        row.setBackgroundResource(getPressedBackground());
        row.setOnClickListener(onClick);
        return row;
    }

    private TextView createText(String text, int size) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(size);
        useGameStyle(view);
        return view;
    }

    private int getPressedBackground() {
        TypedValue value = new TypedValue();
        getTheme().resolveAttribute(android.R.attr.selectableItemBackground, value, true);
        return value.resourceId;
    }

    private void useGameStyle(TextView view) {
        view.setTextColor(ContextCompat.getColor(this, R.color.bluedark));
        ResourcesCompat.getFont(this, R.font.viga, new ResourcesCompat.FontCallback() {
            @Override
            public void onFontRetrieved(@NonNull Typeface typeface) {
                view.setTypeface(typeface);
            }

            @Override
            public void onFontRetrievalFailed(int reason) {
            }
        }, null);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    void open(GalleryScreen screen) {
        if (opening != null) return; // Ignore a double tap
        try {
            Intent intent = new Intent(this, screen.activity);
            screen.setUp.run(this, intent);
            opening = screen;
            startActivity(intent);
        } catch (Exception e) {
            showProblem(this, screen, e);
        }
    }

    // Always silent, unless sound is turned on from the screen being looked at
    @Override
    protected void onStart() {
        getSharedPreferences("MyPrefs", MODE_PRIVATE).edit().putBoolean("isMuted", true).apply();
        AudioManager.updateMuteStateWithoutButtons(true); // Before the app starts its music
        super.onStart();
    }

    @Override
    protected void onResume() {
        super.onResume();
        opening = null;
    }

    private static void showProblem(Activity activity, GalleryScreen screen, Exception e) {
        Log.e("ScreenGallery", "Could not show " + screen.name, e);
        Toast.makeText(activity, "Couldn't show " + screen.name, Toast.LENGTH_LONG).show();
    }

    //-----------------------------------------------------Opened Screens---------------------------------------------------//

    private static void watchScreens(Application app) {
        if (watchingScreens) return;
        watchingScreens = true;
        Set<Activity> seen = Collections.newSetFromMap(new WeakHashMap<>());

        app.registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks() {
            @Override
            public void onActivityResumed(@NonNull Activity activity) {
                if (activity instanceof ScreenGallery || !seen.add(activity)) return;
                returnToGalleryOnBack(activity);
                GalleryScreen screen = opening;
                if (screen == null || screen.activity != activity.getClass()) return;

                opening = null;
                activity.getWindow().getDecorView().postDelayed(() -> {
                    if (activity.isFinishing() || activity.isDestroyed()) return;
                    try {
                        screen.show.run(activity);
                    } catch (Exception e) {
                        showProblem(activity, screen, e);
                    }
                }, POPUP_DELAY);
            }

            @Override
            public void onActivityCreated(@NonNull Activity activity, @Nullable Bundle state) {
            }

            @Override
            public void onActivityStarted(@NonNull Activity activity) {
            }

            @Override
            public void onActivityPaused(@NonNull Activity activity) {
            }

            @Override
            public void onActivityStopped(@NonNull Activity activity) {
            }

            @Override
            public void onActivitySaveInstanceState(@NonNull Activity activity, @NonNull Bundle state) {
            }

            @Override
            public void onActivityDestroyed(@NonNull Activity activity) {
            }
        });
    }

    private static void returnToGalleryOnBack(Activity activity) {
        if (!(activity instanceof ComponentActivity)) return;
        ((ComponentActivity) activity).getOnBackPressedDispatcher().addCallback(new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                activity.startActivity(new Intent(activity, ScreenGallery.class)
                        .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP));
            }
        });
    }
}
