package com.mydomain.countingdowngame.playerChoice;

import android.Manifest;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.graphics.Rect;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.InputType;
import android.util.Base64;
import android.view.ActionMode;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager.widget.ViewPager;

import com.google.gson.Gson;
import com.mydomain.countingdowngame.R;
import com.mydomain.countingdowngame.audio.AudioManager;
import com.mydomain.countingdowngame.game.Game;
import com.mydomain.countingdowngame.mainActivity.classAbilities.AbilityComplimentary;
import com.mydomain.countingdowngame.numberChoice.NumberChoice;
import com.mydomain.countingdowngame.player.Player;
import com.mydomain.countingdowngame.playerChoice.createPlayer.CharacterClassDescriptions;
import com.mydomain.countingdowngame.playerChoice.createPlayer.CharacterClassPagerAdapter;
import com.mydomain.countingdowngame.playerChoice.createPlayer.CharacterClassStore;
import com.mydomain.countingdowngame.playerChoice.createPlayer.PlayerModelLocalStore;
import com.mydomain.countingdowngame.playerChoice.drawing.DrawingPlayerModels;
import com.mydomain.countingdowngame.settings.GeneralSettingsLocalStore;
import com.mydomain.countingdowngame.statistics.Statistics;
import com.tbuonomo.viewpagerdotsindicator.DotsIndicator;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import io.github.muddz.styleabletoast.StyleableToast;


public class PlayerChoice extends playerChoiceComplimentary implements PlayerListAdapter.ClickListener {


    private static final int REQUEST_IMAGE_PICK = 1;
    private static final int REQUEST_DRAW = 2;
    private static final int PLAYERS_PER_ROW = 4;
    private static final int CAMERA_PERMISSION_REQUEST_CODE = 1;
    private List<Player> playerList;
    private PlayerListAdapter playerListAdapter;
    private RecyclerView playerRecyclerView;
    private int selectedPlayerCount;
    private Button proceedButton;
    private PlayerTableView playerTable;
    private TextView playerHintTextView;
    private Player editingPlayer;
    private AlertDialog classDialog;

    @Override
    protected void onResume() {
        super.onResume();
        boolean isMuted = getMuteSoundState();
        AudioManager.updateMuteStateWithoutButtons(isMuted);

        for (Player existingPlayer : playerList) {
            if (existingPlayer != null) {
                existingPlayer.setName(existingPlayer.getName());
                existingPlayer.setClassChoice(existingPlayer.getClassChoice());
                existingPlayer.setSelected(existingPlayer.isSelected());
            }
        }
        playerListAdapter.notifyDataSetChanged();
        proceedButton.setEnabled(true);
        updatePlayerControls();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.player_choice_main_activity);

        applyScreenInsets();
        initializeViews();
        setupPlayerRecyclerView();
        setupProceedButton();
        loadPlayerData();

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                finish();
            }
        });
    }


    public void onPlayerClick(int position) {
        Player player = playerList.get(position);

        if (player.isSelected()) {
            player.setSelected(false);
            selectedPlayerCount--;
            player.setClassChoice(null); // Clear class choice when deselecting
            refreshSelection();
            return;
        }

        Game.GameMode gameMode = Game.getInstance().getGameMode();
        if (!Game.getInstance().isPlayCards() && gameMode == Game.GameMode.CLASSIC) {
            chooseClass(position); // They join the table once they confirm a class
        } else if (gameMode == Game.GameMode.CLASS_HUNT || gameMode == Game.GameMode.QUIZ_RUN) {
            selectPlayer(player, CharacterClassDescriptions.NO_CLASS);
        } else {
            selectPlayer(player, null);
        }
    }

    private void selectPlayer(Player player, String classChoice) {
        if (player.isSelected()) return; // Ignore a double tap

        player.setSelectionOrder(getNextSelectionOrder());
        player.setSelected(true);
        selectedPlayerCount++;
        player.setClassChoice(classChoice);
        refreshSelection();
    }

    private void refreshSelection() {
        playerListAdapter.setTurnOrder(getSelectedPlayers());
        updatePlayerControls();
    }

    private List<Player> getSelectedPlayers() {
        List<Player> selectedPlayers = new ArrayList<>();
        for (Player player : playerList) {
            if (player.isSelected()) {
                selectedPlayers.add(player);
            }
        }
        selectedPlayers.sort(Comparator.comparingInt(Player::getSelectionOrder));
        return selectedPlayers;
    }

    // Keeps the panel's colour behind the navigation bar on phones that draw apps edge to edge
    private void applyScreenInsets() {
        View panel = findViewById(R.id.playerPanel);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.playerChoiceRoot), (root, windowInsets) -> {
            Insets bars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            root.setPadding(bars.left, bars.top, bars.right, 0);
            panel.setPadding(0, 0, 0, bars.bottom);
            return windowInsets;
        });
    }

    private void updatePlayerControls() {
        boolean ready = selectedPlayerCount >= 2;
        proceedButton.setActivated(ready);
        playerTable.setPlayers(getSelectedPlayers());
        playerHintTextView.setText(playerList.isEmpty()
                ? "Tap + to create your first player"
                : "Tap a player to join, hold to edit");
    }

    // Based on the highest order in use, as the player count repeats after a deselection
    private int getNextSelectionOrder() {
        int highest = 0;
        for (Player player : playerList) {
            if (player.isSelected()) highest = Math.max(highest, player.getSelectionOrder());
        }
        return highest + 1;
    }

    @Override
    public void onEditPlayerClick(int position) {
        Player player = playerList.get(position);
        showEditPlayerOptionsDialog(player);
    }

    @Override
    public void onCreatePlayerClick() {
        chooseCharacterCreation();
        btnUtils.vibrateDevice();
        btnUtils.playSoundEffects();
    }

    private void showEditPlayerOptionsDialog(Player player) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this, R.style.CustomAlertDialogTheme);
        View dialogView = getLayoutInflater().inflate(R.layout.player_choice_edit_options_dialog, null);

        Button capturePhotoButton = dialogView.findViewById(R.id.capturePhotoButton);
        Button drawPhotoButton = dialogView.findViewById(R.id.drawPhotoButton);
        Button editNameButton = dialogView.findViewById(R.id.editNameButton);
        Button deletePlayerButton = dialogView.findViewById(R.id.deletePlayerButton);

        AlertDialog dialog = builder.setView(dialogView).create();

        btnUtils.setButton(capturePhotoButton, () -> {
            editingPlayer = player;
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CAMERA}, CAMERA_PERMISSION_REQUEST_CODE);
            } else {
                captureImage();
            }
            dialog.dismiss();
        });

        btnUtils.setButton(drawPhotoButton, () -> {
            editingPlayer = player;
            startDrawingActivity();
            dialog.dismiss();
        });

        btnUtils.setButton(editNameButton, () -> {
            dialog.dismiss();
            showEditNameDialog(player);
        });

        btnUtils.setButton(deletePlayerButton, () -> {
            dialog.dismiss();
            deletePlayer(playerList.indexOf(player));
        });
        dialog.show();
    }

    private void showEditNameDialog(Player player) {
        View dialogView = LayoutInflater.from(this)
                .inflate(R.layout.player_choice_enter_name_item, null);

        EditText nameEditText = dialogView.findViewById(R.id.nameEditText);
        Button okayButton = dialogView.findViewById(R.id.okButton);

        nameEditText.setText(player.getName());
        nameEditText.setImeOptions(EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        disableSelectionMenu(nameEditText);

        AlertDialog dialog = new AlertDialog.Builder(this, R.style.CustomAlertDialogTheme)
                .setView(dialogView)
                .create();

        dialog.show();

        nameEditText.requestFocus();

        btnUtils.setButton(okayButton,() -> {
            String name = nameEditText.getText().toString().trim();
            if (!isValidPlayerName(name, player)) return;

            Statistics.renamePlayer(this, player.getName(), name);
            player.setName(name);
            playerListAdapter.notifyItemChanged(playerList.indexOf(player));
            savePlayerData();
            dialog.dismiss();
        });
    }

    /**
     * Checks a name and tells the user what is wrong with it.
     *
     * @param renamedPlayer the player being renamed, or null when creating a new player
     */
    private boolean isValidPlayerName(String name, Player renamedPlayer) {
        if (name.isEmpty()) {
            StyleableToast.makeText(this, "Please enter a name.", R.style.newToast).show();
            return false;
        }
        if (name.length() >= 20) {
            StyleableToast.makeText(this, "Name must be less than 20 characters.", R.style.newToast).show();
            return false;
        }
        for (Player player : playerList) {
            if (player != renamedPlayer && player.getName().equalsIgnoreCase(name)) {
                StyleableToast.makeText(this, "Name already exists, please choose a unique name.", R.style.newToast).show();
                return false;
            }
        }
        return true;
    }

    private void initializeViews() {
        playerRecyclerView = findViewById(R.id.playerRecyclerView);
        playerList = new ArrayList<>();
        playerListAdapter = new PlayerListAdapter(this, playerList, this);
        proceedButton = findViewById(R.id.button_done);
        playerHintTextView = findViewById(R.id.playerHintTextView);
        playerTable = findViewById(R.id.playerTable);
        playerTable.setOnSeatClickListener(player -> onPlayerClick(playerList.indexOf(player)));
        selectedPlayerCount = 0;
    }

    private List<CharacterClassStore> getSelectableClasses() {
        List<CharacterClassStore> classes = generateCharacterClasses();
        // The Quiz Magician has nothing to do without quizzes
        if (!GeneralSettingsLocalStore.fromContext(this).isQuizActivated()) {
            classes.removeIf(c -> CharacterClassDescriptions.QUIZ_MAGICIAN.equals(c.getClassName()));
        }
        return classes;
    }

    private void chooseClass(int position) {
        if (classDialog != null && classDialog.isShowing()) return; // Ignore a double tap

        AlertDialog.Builder builder = new AlertDialog.Builder(this, R.style.CustomAlertDialogTheme);
        LayoutInflater inflater = getLayoutInflater();

        View dialogView = inflater.inflate(R.layout.player_choice_characterclass_selection, null);
        Button confirmClass = dialogView.findViewById(R.id.btnConfirmClass);

        List<CharacterClassStore> characterClasses = getSelectableClasses();

        int itemsPerPage = 1;
        List<List<CharacterClassStore>> pages = new ArrayList<>();
        for (int i = 0; i < characterClasses.size(); i += itemsPerPage) {
            int endIndex = Math.min(i + itemsPerPage, characterClasses.size());
            pages.add(characterClasses.subList(i, endIndex));
        }

        ViewPager viewPager = dialogView.findViewById(R.id.classRecyclerView);
        DotsIndicator dotsIndicator = dialogView.findViewById(R.id.dots_indicator);

        CharacterClassPagerAdapter pagerAdapter = new CharacterClassPagerAdapter(pages);
        pagerAdapter.setInfinite(true);
        viewPager.setAdapter(pagerAdapter);

        // Setup a fake ViewPager to trick the DotsIndicator into only showing real pages
        ViewPager fakeViewPager = new ViewPager(this);
        CharacterClassPagerAdapter dotsAdapter = new CharacterClassPagerAdapter(pages);
        dotsAdapter.setInfinite(false);
        fakeViewPager.setAdapter(dotsAdapter);
        dotsIndicator.setViewPager(fakeViewPager);

        // Add fakeViewPager to the hierarchy so it can animate and sync the dots
        fakeViewPager.setVisibility(View.INVISIBLE);
        ViewGroup root = (ViewGroup) dialogView;
        root.addView(fakeViewPager, new ViewGroup.LayoutParams(100, 100));

        int realCount = pages.size();
        int initialPosition = (Integer.MAX_VALUE / 2) - ((Integer.MAX_VALUE / 2) % realCount);
        viewPager.setCurrentItem(initialPosition, false);
        fakeViewPager.setCurrentItem(0, false);

        viewPager.addOnPageChangeListener(new ViewPager.OnPageChangeListener() {
            @Override
            public void onPageScrolled(int position, float positionOffset, int positionOffsetPixels) {
                // Sync the fake ViewPager for the dots to show smooth movement
                // We use fake drag to trigger the indicator's scroll listeners
                if (fakeViewPager.isFakeDragging() || fakeViewPager.beginFakeDrag()) {
                    float totalScroll = (position % realCount + positionOffset);
                    float fakeViewPagerScroll = fakeViewPager.getScrollX();
                    float targetScroll = totalScroll * fakeViewPager.getWidth();
                    float delta = targetScroll - fakeViewPagerScroll;
                    fakeViewPager.fakeDragBy(-delta); // ViewPager scroll is inverted relative to drag
                }
            }

            @Override
            public void onPageSelected(int position) {
                if (fakeViewPager.isFakeDragging()) {
                    fakeViewPager.endFakeDrag();
                }
                fakeViewPager.setCurrentItem(position % realCount, true);
            }

            @Override
            public void onPageScrollStateChanged(int state) {
                if (state == ViewPager.SCROLL_STATE_IDLE && fakeViewPager.isFakeDragging()) {
                    fakeViewPager.endFakeDrag();
                }
            }
        });

        ImageView btnNext = dialogView.findViewById(R.id.btnNext);
        ImageView btnPrevious = dialogView.findViewById(R.id.btnPrevious);

        btnNext.setOnClickListener(v -> viewPager.setCurrentItem(viewPager.getCurrentItem() + 1, true));
        btnPrevious.setOnClickListener(v -> viewPager.setCurrentItem(viewPager.getCurrentItem() - 1, true));

        builder.setView(dialogView);
        AlertDialog dialog = builder.create();
        classDialog = dialog;
        dialog.show();
        btnUtils.setButton(confirmClass, () -> handleConfirmClick(position, dialog));

    }

    private void handleConfirmClick(int position, AlertDialog dialog) {
        Player selectedPlayer = playerList.get(position);
        ViewPager viewPager = dialog.findViewById(R.id.classRecyclerView);

        if (viewPager != null) {
            List<CharacterClassStore> characterClasses = getSelectableClasses();
            int realCount = characterClasses.size();
            int selectedPage = viewPager.getCurrentItem();
            int actualIndex = selectedPage % realCount;
            CharacterClassStore selectedCharacterClass = characterClasses.get(actualIndex);

            if (selectedCharacterClass != null) {
                selectPlayer(selectedPlayer, selectedCharacterClass.getClassName());
                AbilityComplimentary.assignActiveAbilityCooldown(selectedPlayer);
                dialog.dismiss();
            } else {
                selectPlayer(selectedPlayer, null);
                StyleableToast.makeText(this, selectedPlayer.getName() + " chose no class!", R.style.newToast).show();
                dialog.dismiss();
            }
        } else {
            dialog.dismiss();
        }
    }

    private void chooseCharacterCreation() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this, R.style.CustomAlertDialogTheme);
        AlertDialog dialog = builder.create();
        editingPlayer = null;
        dialog.show();
        showChooseCharacterCreationDialog(dialog);
    }

    private void showChooseCharacterCreationDialog(AlertDialog currentDialog) {
        LayoutInflater inflater = getLayoutInflater();
        View dialogView = inflater.inflate(R.layout.player_choice_camera_draw_dialog, null);

        Button capturePhotoButton = dialogView.findViewById(R.id.capturePhotoButton);
        Button drawPhotoButton = dialogView.findViewById(R.id.drawPhotoButton);

        currentDialog.setContentView(dialogView);

        btnUtils.setButton(capturePhotoButton, () -> {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CAMERA}, CAMERA_PERMISSION_REQUEST_CODE);
            } else {
                captureImage();
            }
            currentDialog.dismiss();
        });

        btnUtils.setButton(drawPhotoButton, () -> {
            startDrawingActivity();
            currentDialog.dismiss();
        });
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == CAMERA_PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                captureImage();
            }
        }
    }

    private void startDrawingActivity() {
        Intent intent = new Intent(this, DrawingPlayerModels.class);
        startActivityForResult(intent, REQUEST_DRAW);
    }

    private void setupProceedButton() {
        btnUtils.setStyledButton(proceedButton, () -> {
            if (selectedPlayerCount < 2) {
                StyleableToast.makeText(this, "Please select at least 2 players.", R.style.newToast).show();
                return;
            }

            if (selectedPlayerCount >= 100) {
                StyleableToast.makeText(this, "Too many players! Max 99.", R.style.newToast).show();
                return;
            }

            List<Player> selectedPlayers = getSelectedPlayers();

            Game.getInstance().setPlayerList(selectedPlayers);
            PlayerModelLocalStore.fromContext(this).saveSelectedPlayers(selectedPlayers);

            ArrayList<String> selectedPlayerNames = new ArrayList<>();
            for (Player player : selectedPlayers) {
                selectedPlayerNames.add(player.getName());
            }
            Intent intent = new Intent(this, NumberChoice.class);
            intent.putStringArrayListExtra("playerNames", selectedPlayerNames);
            startActivity(intent);
        });
    }

    private void captureImage() {
        Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        try {
            startActivityForResult(intent, REQUEST_IMAGE_PICK);
        } catch (ActivityNotFoundException e) {
            StyleableToast.makeText(this, "No camera app found. Try drawing instead!", R.style.newToast).show();
        }
    }

    private Bitmap flipBitmap(Bitmap bitmap) {
        Matrix matrix = new Matrix();
        matrix.setScale(-1, 1);
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), matrix, true);
    }

    private String convertBitmapToString(Bitmap bitmap) {
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, byteArrayOutputStream);
        byte[] byteArray = byteArrayOutputStream.toByteArray();
        return Base64.encodeToString(byteArray, Base64.DEFAULT);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_IMAGE_PICK && resultCode == RESULT_OK && data != null) {
            Bitmap bitmap = (Bitmap) Objects.requireNonNull(data.getExtras()).get("data");
            Bitmap rotatedBitmap = flipBitmap(bitmap);
            if (editingPlayer != null) {
                updatePlayerPhoto(editingPlayer, rotatedBitmap);
            } else {
                showNameInputDialog(rotatedBitmap);
            }
        } else if (requestCode == REQUEST_DRAW && resultCode == RESULT_OK && data != null) {
            Bitmap drawnBitmap = BitmapFactory.decodeFile(data.getStringExtra(DrawingPlayerModels.EXTRA_DRAWING_PATH));
            if (drawnBitmap == null) {
                StyleableToast.makeText(this, "Couldn't load your drawing.", R.style.newToast).show();
                return;
            }
            if (editingPlayer != null) {
                updatePlayerPhoto(editingPlayer, drawnBitmap);
            } else {
                showNameInputDialog(drawnBitmap);
            }
        }
    }

    private void updatePlayerPhoto(Player player, Bitmap bitmap) {
        String photoString = convertBitmapToString(bitmap);
        player.setPhoto(photoString);
        playerListAdapter.notifyItemChanged(playerList.indexOf(player));
        Statistics.savePlayerPhoto(this, player.getName(), photoString);
        updatePlayerControls();
        savePlayerData();
        editingPlayer = null;
    }

    private void showNameInputDialog(Bitmap bitmap) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this, R.style.CustomAlertDialogTheme);
        View dialogView = getLayoutInflater().inflate(R.layout.player_choice_enter_name_item, null);
        EditText nameEditText = dialogView.findViewById(R.id.nameEditText);
        Button okayButton = dialogView.findViewById(R.id.okButton);

        nameEditText.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        nameEditText.setImeOptions(EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        disableSelectionMenu(nameEditText);

        builder.setView(dialogView);
        AlertDialog dialog = builder.create();

        btnUtils.setButton(okayButton, () -> {
            String name = nameEditText.getText().toString().trim();
            if (!isValidPlayerName(name, null)) return;
            dialog.dismiss();
            createNewPlayer(bitmap, name);
        });

        dialog.show();

        if (dialog.getWindow() != null) {
            dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
        }

        nameEditText.requestFocus();
        nameEditText.postDelayed(() -> {
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) {
                imm.showSoftInput(nameEditText, InputMethodManager.SHOW_IMPLICIT);
            }
        }, 100);
    }

    private void disableSelectionMenu(EditText editText) {
        ActionMode.Callback callback = new ActionMode.Callback() {
            @Override
            public boolean onCreateActionMode(ActionMode mode, Menu menu) {
                return false;
            }

            @Override
            public boolean onPrepareActionMode(ActionMode mode, Menu menu) {
                return false;
            }

            @Override
            public boolean onActionItemClicked(ActionMode mode, MenuItem item) {
                return false;
            }

            @Override
            public void onDestroyActionMode(ActionMode mode) {
            }
        };

        editText.setCustomSelectionActionModeCallback(callback);
        editText.setCustomInsertionActionModeCallback(callback);
        editText.setLongClickable(false);
        editText.setTextIsSelectable(false);
    }

    private void createNewPlayer(Bitmap bitmap, String name) {
        String photoString = convertBitmapToString(bitmap);
        String playerId = UUID.randomUUID().toString();
        Player newPlayer = new Player(this, playerId, photoString, name, null);
        newPlayer.setSelected(false);
        playerList.add(newPlayer);
        playerListAdapter.notifyItemInserted(playerList.size() - 1);
        updatePlayerControls();
        Statistics.saveGlobalTotalDrinkStat(this, 0, name);
        Statistics.savePlayerPhoto(this, name, photoString);
        savePlayerData();
    }

    private void deletePlayer(int position) {
        Player player = playerList.get(position);
        if (player.isSelected()) {
            selectedPlayerCount--;
        }
        playerList.remove(position);
        playerListAdapter.notifyItemRemoved(position);
        refreshSelection();
        savePlayerData();
    }

    private void savePlayerData() {
        Gson gson = new Gson();
        String json = gson.toJson(playerList);
        PlayerModelLocalStore.fromContext(this).setPlayersJSON(json);
    }

    private void loadPlayerData() {
        playerList.clear();
        List<Player> loadedPlayerList = PlayerModelLocalStore.fromContext(this).loadPlayerData();
        playerList.addAll(loadedPlayerList);
        selectedPlayerCount = 0;
        for (Player p : playerList) {
            if (p.isSelected()) selectedPlayerCount++;
        }
        playerListAdapter.notifyDataSetChanged();
    }


    private void setupPlayerRecyclerView() {
        GridLayoutManager layoutManager = new GridLayoutManager(this, PLAYERS_PER_ROW);
        int spacing = getResources().getDimensionPixelSize(R.dimen.grid_spacing);
        playerRecyclerView.setLayoutManager(layoutManager);
        playerRecyclerView.addItemDecoration(new SpaceItemDecoration(spacing));
        playerRecyclerView.setAdapter(playerListAdapter);
    }

    public static class SpaceItemDecoration extends RecyclerView.ItemDecoration {
        private final int spacing;

        public SpaceItemDecoration(int spacing) {
            this.spacing = spacing;
        }

        @Override
        public void getItemOffsets(Rect outRect, @NonNull View view, RecyclerView parent, @NonNull RecyclerView.State state) {
            outRect.left = spacing;
            outRect.right = spacing;
            outRect.bottom = spacing;
            outRect.top = (parent.getChildAdapterPosition(view) < PLAYERS_PER_ROW) ? spacing : 0;
        }
    }
}
