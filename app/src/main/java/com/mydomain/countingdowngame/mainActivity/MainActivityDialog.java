package com.mydomain.countingdowngame.mainActivity;

import android.app.AlertDialog;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.util.Base64;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateInterpolator;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager.widget.PagerAdapter;
import androidx.viewpager.widget.ViewPager;

import com.mydomain.countingdowngame.R;
import com.mydomain.countingdowngame.playerChoice.createPlayer.CharacterClassDescriptions;
import com.mydomain.countingdowngame.instructions.InstructionalDialogPageAdapter;
import com.mydomain.countingdowngame.player.Player;
import com.mydomain.countingdowngame.playerChoice.playerChoiceComplimentary;
import com.mydomain.countingdowngame.utils.ButtonUtils;
import com.mydomain.countingdowngame.utils.PopupFrame;
import com.tbuonomo.viewpagerdotsindicator.DotsIndicator;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class MainActivityDialog {

    private final AppCompatActivity activity;
    private final ButtonUtils btnUtils;
    private final List<AlertDialog> dialogQueue = new ArrayList<>();

    public interface NotificationProvider {
        String getTitle();
        String getMessage();
    }

    public MainActivityDialog(AppCompatActivity activity, ButtonUtils btnUtils) {
        this.activity = activity;
        this.btnUtils = btnUtils;
    }

    public void showDialog(String message, int layoutId, int textViewId) {
        showDialog(message, layoutId, textViewId, null);
    }

    public void showDialog(String message, int layoutId, int textViewId, Runnable onDismiss) {
        View dialogView = activity.getLayoutInflater().inflate(layoutId, null);
        ((TextView) dialogView.findViewById(textViewId)).setText(message);
        showTapToClose(dialogView, onDismiss);
    }

    public void showDialog(String title, CharSequence description, int layoutId,
                           int classTextViewId, int descriptionTextViewId,
                           Runnable onDismiss) {
        View dialogView = activity.getLayoutInflater().inflate(layoutId, null);
        fillEventCard((PopupFrame) dialogView, title, description, classTextViewId, descriptionTextViewId);
        showTapToClose(dialogView, onDismiss);
    }

    /**
     * Deals several events as a pile of cards. Tapping throws away the top one until none are left.
     */
    public void showNotificationStackDialog(List<? extends NotificationProvider> notifications, Runnable onDismiss) {
        FrameLayout pile = new FrameLayout(activity);
        int margin = (int) (14 * activity.getResources().getDisplayMetrics().density);
        pile.setPadding(0, margin, 0, margin); // Room for the tilted cards
        for (int i = notifications.size() - 1; i >= 0; i--) {
            NotificationProvider event = notifications.get(i);
            PopupFrame card = (PopupFrame) activity.getLayoutInflater().inflate(R.layout.game_main_dialog, pile, false);
            fillEventCard(card, event.getTitle(), event.getMessage(), R.id.class_textview, R.id.description_textview);
            if (i > 0) card.setRestingTilt(i % 2 == 0 ? -3.5f : 3.5f);
            pile.addView(card);
        }

        AlertDialog dialog = createQueuedDialog(pile, false, onDismiss);
        int[] cardsLeft = {notifications.size()};
        pile.setOnClickListener(v -> {
            cardsLeft[0]--;
            if (cardsLeft[0] == 0) {
                dialog.dismiss();
                return;
            }
            View topCard = pile.getChildAt(cardsLeft[0]);
            float direction = cardsLeft[0] % 2 == 0 ? -1 : 1;
            topCard.animate().translationX(direction * pile.getWidth() * 1.2f).rotation(direction * 25).alpha(0)
                    .setDuration(280).setInterpolator(new AccelerateInterpolator());
            ((PopupFrame) pile.getChildAt(cardsLeft[0] - 1)).straighten();
        });
        showQueued(dialog);
    }

    private void fillEventCard(PopupFrame card, String title, CharSequence description, int titleId, int descriptionId) {
        String cleanTitle = title.trim();
        if (cleanTitle.endsWith(":")) cleanTitle = cleanTitle.substring(0, cleanTitle.length() - 1);
        ((TextView) card.findViewById(titleId)).setText(cleanTitle);
        ((TextView) card.findViewById(descriptionId)).setText(description);
        card.setIcon(getEventIcon(cleanTitle, String.valueOf(description)));
    }

    private static int getEventIcon(String title, String description) {
        if (title.startsWith("Safe") || title.startsWith("Eliminated")) return R.drawable.gunicon;
        if (title.startsWith("Streak")) return R.drawable.books;
        String[] classes = {CharacterClassDescriptions.ANGRY_JIM, CharacterClassDescriptions.ARCHER,
                CharacterClassDescriptions.GAMBLER, CharacterClassDescriptions.GOBLIN,
                CharacterClassDescriptions.QUIZ_MAGICIAN, CharacterClassDescriptions.SCIENTIST,
                CharacterClassDescriptions.SOLDIER, CharacterClassDescriptions.SURVIVOR,
                CharacterClassDescriptions.TROLL, CharacterClassDescriptions.WITCH};
        for (String className : classes) {
            if (title.startsWith(className) || description.contains("the " + className + " Class")) {
                return playerChoiceComplimentary.getClassIcon(className);
            }
        }
        return R.drawable.drink;
    }

    private void showTapToClose(View dialogView, Runnable onDismiss) {
        AlertDialog dialog = createQueuedDialog(dialogView, true, onDismiss);
        dialogView.setOnClickListener(v -> dialog.dismiss());
        showQueued(dialog);
    }

    private AlertDialog createQueuedDialog(View dialogView, boolean isCancelable, Runnable onDismiss) {
        AlertDialog dialog = new AlertDialog.Builder(activity, R.style.GamePopupTheme)
                .setView(dialogView).setCancelable(isCancelable).create();
        dialog.setOnDismissListener(d -> {
            dialogQueue.remove(dialog);
            if (!dialogQueue.isEmpty()) {
                dialogQueue.get(0).show();
            }
            if (onDismiss != null) {
                onDismiss.run();
            }
        });
        return dialog;
    }

    // Popups wait for the one before them to close
    private void showQueued(AlertDialog dialog) {
        if (activity.isFinishing() || activity.isDestroyed()) return;

        dialogQueue.add(dialog);
        if (dialogQueue.size() == 1) {
            dialog.show();
        }
    }

    public void showMainDialog(String message) {
        showMainDialog(message, null);
    }

    public void showMainDialog(String message, Runnable onDismiss) {

        String title;
        String description = "";

        if (message.contains("\n\n")) {
            title = message.substring(0, message.indexOf("\n\n"));
            description = message.substring(message.indexOf("\n\n") + 2);
        } else {
            title = message;
        }

        showDialog(
                title,
                description,
                R.layout.game_main_dialog,
                R.id.class_textview,
                R.id.description_textview,
                onDismiss
        );
    }

    public void showOpponentDialog(String title, List<Player> opponents, OpponentAdapter.OnClick listener) {
        LayoutInflater inflater = activity.getLayoutInflater();
        View dialogView = inflater.inflate(R.layout.game_grid_selection_dialog, null);
        TextView titleTextView = dialogView.findViewById(R.id.title_text_view);
        titleTextView.setText(title);

        RecyclerView recyclerView = dialogView.findViewById(R.id.listViewOpponents);

        AlertDialog dialog = new AlertDialog.Builder(activity, R.style.GamePopupTheme)
                .setView(dialogView)
                .setCancelable(true)
                .create();

        recyclerView.setLayoutManager(new GridLayoutManager(activity, 3));

        OpponentAdapter adapter = new OpponentAdapter(opponents, player -> {
            dialog.dismiss();
            listener.onClick(player);
        });

        recyclerView.setAdapter(adapter);

        dialogView.setOnClickListener(v -> dialog.dismiss());

        dialog.show();
    }

    public void characterClassInformationDialog(Player player) {

        AlertDialog.Builder builder =
                new AlertDialog.Builder(activity, R.style.GamePopupTheme);

        LayoutInflater inflater = activity.getLayoutInflater();
        View dialogView = inflater.inflate(
                R.layout.game_character_ability_dialog_box,
                null
        );

        ViewPager viewPager = dialogView.findViewById(R.id.abilityViewPager);
        DotsIndicator dotsIndicator = dialogView.findViewById(R.id.dotsIndicator);

        List<String> classes = new ArrayList<>(player.getClassChoices());
        classes.remove(CharacterClassDescriptions.NO_CLASS);

        if (classes.isEmpty()) {
            classes.add(CharacterClassDescriptions.NO_CLASS);
        }

        AbilityPagerAdapter adapter = new AbilityPagerAdapter(classes, inflater);
        viewPager.setAdapter(adapter);

        PopupFrame frame = (PopupFrame) dialogView;
        frame.setIcon(playerChoiceComplimentary.getClassIcon(classes.get(0)));
        viewPager.addOnPageChangeListener(new ViewPager.SimpleOnPageChangeListener() {
            @Override
            public void onPageSelected(int position) {
                frame.setIcon(playerChoiceComplimentary.getClassIcon(classes.get(position)));
            }
        });

        if (classes.size() > 1) {
            dotsIndicator.setVisibility(View.VISIBLE);
            dotsIndicator.setViewPager(viewPager);
        } else {
            dotsIndicator.setVisibility(View.GONE);
        }

        builder.setView(dialogView);

        AlertDialog dialog = builder.create();

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }

        dialog.show();
    }

    public String getClassActiveDescription(String classChoice) {
        if (classChoice == null) return "";
        switch (classChoice) {
            case CharacterClassDescriptions.ARCHER:
                return CharacterClassDescriptions.archerActiveDescription;
            case CharacterClassDescriptions.WITCH:
                return CharacterClassDescriptions.witchActiveDescription;
            case CharacterClassDescriptions.SCIENTIST:
                return CharacterClassDescriptions.scientistActiveDescription;
            case CharacterClassDescriptions.SOLDIER:
                return CharacterClassDescriptions.soldierActiveDescription;
            case CharacterClassDescriptions.QUIZ_MAGICIAN:
                return CharacterClassDescriptions.quizMagicianActiveDescription;
            case CharacterClassDescriptions.SURVIVOR:
                return CharacterClassDescriptions.survivorActiveDescription;
            case CharacterClassDescriptions.ANGRY_JIM:
                return CharacterClassDescriptions.angryJimActiveDescription;
            case CharacterClassDescriptions.GOBLIN:
                return CharacterClassDescriptions.goblinActiveDescription;
            case CharacterClassDescriptions.GAMBLER:
                return CharacterClassDescriptions.gamblerActiveDescription;
            case CharacterClassDescriptions.TROLL:
                return CharacterClassDescriptions.trollActiveDescription;
            default:
                return CharacterClassDescriptions.noClassDescription;
        }
    }

    public String getClassPassiveDescription(String classChoice) {
        if (classChoice == null) return "";
        switch (classChoice) {
            case CharacterClassDescriptions.ARCHER:
                return CharacterClassDescriptions.archerPassiveDescription;
            case CharacterClassDescriptions.WITCH:
                return CharacterClassDescriptions.witchPassiveDescription;
            case CharacterClassDescriptions.SCIENTIST:
                return CharacterClassDescriptions.scientistPassiveDescription;
            case CharacterClassDescriptions.SOLDIER:
                return CharacterClassDescriptions.soldierPassiveDescription;
            case CharacterClassDescriptions.QUIZ_MAGICIAN:
                return CharacterClassDescriptions.quizMagicianPassiveDescription;
            case CharacterClassDescriptions.SURVIVOR:
                return CharacterClassDescriptions.survivorPassiveDescription;
            case CharacterClassDescriptions.ANGRY_JIM:
                return CharacterClassDescriptions.angryJimPassiveDescription;
            case CharacterClassDescriptions.GOBLIN:
                return CharacterClassDescriptions.goblinPassiveDescription;
            case CharacterClassDescriptions.GAMBLER:
                return CharacterClassDescriptions.gamblerPassiveDescription;
            case CharacterClassDescriptions.TROLL:
                return CharacterClassDescriptions.trollPassiveDescription;
            default:
                return "";
        }
    }

    public void showInstructionDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(activity, R.style.GamePopupTheme);
        LayoutInflater inflater = activity.getLayoutInflater();

        View dialogView = inflater.inflate(R.layout.instruction_dialog, null);
        ViewPager viewPager = dialogView.findViewById(R.id.viewpager);
        ProgressBar progressBar = dialogView.findViewById(R.id.progress_bar);
        Button btnNext = dialogView.findViewById(R.id.buttonNext);

        List<Integer> layoutResIds = new ArrayList<>();
        layoutResIds.add(R.layout.instruction_dialog_1);
        layoutResIds.add(R.layout.instruction_dialog_2);
        layoutResIds.add(R.layout.instruction_dialog_3);
        layoutResIds.add(R.layout.instruction_dialog_4);

        InstructionalDialogPageAdapter adapter = new InstructionalDialogPageAdapter(layoutResIds);
        viewPager.setAdapter(adapter);

        setupProgress(viewPager, progressBar, layoutResIds);

        builder.setView(dialogView);
        AlertDialog dialog = builder.create();

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }

        setupButtonControls(btnNext, viewPager, dialog);
        dialog.show();
    }

    private void setupProgress(ViewPager viewPager, ProgressBar progressBar, List<Integer> layoutResIds) {
        viewPager.addOnPageChangeListener(new ViewPager.SimpleOnPageChangeListener() {
            @Override
            public void onPageSelected(int position) {
                progressBar.setMax(layoutResIds.size());
                progressBar.setProgress(position + 1);
            }
        });
        progressBar.setMax(layoutResIds.size());
        progressBar.setProgress(1);
    }

    private void setupButtonControls(Button btnNext, ViewPager viewPager, AlertDialog dialog) {
        btnUtils.setButtonWithoutEffects(btnNext, () -> {
            int currentItem = viewPager.getCurrentItem();
            if (currentItem < Objects.requireNonNull(viewPager.getAdapter()).getCount() - 1) {
                viewPager.setCurrentItem(currentItem + 1, true);
            } else {
                dialog.dismiss();
            }
        });
    }

    public static class OpponentAdapter extends RecyclerView.Adapter<OpponentAdapter.VH> {
        private final List<Player> opponents;
        private final OnClick listener;

        public OpponentAdapter(List<Player> opponents, OnClick listener) {
            this.opponents = opponents;
            this.listener = listener;
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.game_gambler_player_choice_adaptor, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int position) {
            Player p = opponents.get(position);
            h.name.setText(p.getName());
            h.name.postDelayed(() -> h.name.setSelected(true), 1000);

            if (p.getClassChoices().isEmpty()) {
                h.clazz.setVisibility(View.GONE);
            } else {
                h.clazz.setText(p.getClassChoice());
            }

            if (p.getPhoto() != null && !p.getPhoto().isEmpty()) {
                byte[] decoded = Base64.decode(p.getPhoto(), Base64.DEFAULT);
                Bitmap bmp = BitmapFactory.decodeByteArray(decoded, 0, decoded.length);
                h.photo.setImageBitmap(bmp);
            } else {
                h.photo.setImageResource(R.drawable.wine);
            }
            h.itemView.setOnClickListener(v -> {
                h.itemView.setBackgroundResource(R.drawable.selectedplayer);
                h.itemView.postDelayed(() -> {
                    h.name.setSelected(false);
                    listener.onClick(p);
                }, 15);
            });
        }

        @Override
        public int getItemCount() {
            return opponents.size();
        }

        public interface OnClick {
            void onClick(Player player);
        }

        public static class VH extends RecyclerView.ViewHolder {
            public ImageView photo;
            public TextView name, clazz;

            public VH(View v) {
                super(v);
                photo = v.findViewById(R.id.playerPhotoImageView);
                name = v.findViewById(R.id.playerNameTextView);
                clazz = v.findViewById(R.id.playerClassTextView);
            }
        }
    }

    private class AbilityPagerAdapter extends PagerAdapter {
        private final List<String> classes;
        private final LayoutInflater inflater;

        public AbilityPagerAdapter(List<String> classes, LayoutInflater inflater) {
            this.classes = classes;
            this.inflater = inflater;
        }

        @Override
        public int getCount() {
            return classes.size();
        }

        @Override
        public boolean isViewFromObject(@NonNull View view, @NonNull Object object) {
            return view == object;
        }

        @NonNull
        @Override
        public Object instantiateItem(@NonNull android.view.ViewGroup container, int position) {
            View itemView = inflater.inflate(R.layout.game_character_ability_item, container, false);
            String classChoice = classes.get(position);

            TextView activeDescTv = itemView.findViewById(R.id.active_description_textview);
            TextView passiveDescTv = itemView.findViewById(R.id.passive_description_textview);
            TextView classTv = itemView.findViewById(R.id.class_textview);
            TextView activeLabelTv = itemView.findViewById(R.id.active_textview);
            TextView passiveLabelTv = itemView.findViewById(R.id.passive_textview);

            classTv.setText(classChoice);
            activeDescTv.setText(getClassActiveDescription(classChoice));
            passiveDescTv.setText(getClassPassiveDescription(classChoice));

            boolean isNoClass = CharacterClassDescriptions.NO_CLASS.equals(classChoice);
            if (isNoClass) {
                passiveDescTv.setVisibility(View.GONE);
                activeLabelTv.setVisibility(View.GONE);
                passiveLabelTv.setVisibility(View.GONE);
            }

            container.addView(itemView);
            return itemView;
        }

        @Override
        public void destroyItem(@NonNull android.view.ViewGroup container, int position, @NonNull Object object) {
            container.removeView((View) object);
        }
    }
}
