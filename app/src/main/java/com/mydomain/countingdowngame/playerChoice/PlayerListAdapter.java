package com.mydomain.countingdowngame.playerChoice;

import android.util.Base64;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.request.RequestOptions;
import com.mydomain.countingdowngame.R;
import com.mydomain.countingdowngame.playerChoice.createPlayer.CharacterClassDescriptions;
import com.mydomain.countingdowngame.player.Player;


import java.util.ArrayList;
import java.util.List;

// RecyclerView adapter for player list, followed by a tile for creating a new player
public class PlayerListAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    private static final Object SELECTION_CHANGED = new Object();
    private static final int TYPE_PLAYER = 0;
    private static final int TYPE_NEW_PLAYER = 1;
    private final PlayerChoice context;
    private final List<Player> players;
    private final ClickListener clickListener;
    private List<Player> turnOrder = new ArrayList<>();

    public PlayerListAdapter(PlayerChoice context, List<Player> players, ClickListener clickListener) {
        this.context = context;
        this.players = players;
        this.clickListener = clickListener;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(context);
        if (viewType == TYPE_NEW_PLAYER) {
            View view = inflater.inflate(R.layout.player_choice_add_player_view, parent, false);
            view.setOnClickListener(v -> clickListener.onCreatePlayerClick());
            return new RecyclerView.ViewHolder(view) {
            };
        }
        View view = inflater.inflate(R.layout.player_choice_player_view, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        if (holder instanceof ViewHolder) {
            ((ViewHolder) holder).bind(players.get(position));
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position, @NonNull List<Object> payloads) {
        if (holder instanceof ViewHolder && payloads.contains(SELECTION_CHANGED)) {
            ((ViewHolder) holder).bindSelection(players.get(position));
        } else {
            super.onBindViewHolder(holder, position, payloads);
        }
    }

    /**
     * Updates every player without reloading their photo, as one tap can change everyone's turn number.
     */
    public void setTurnOrder(List<Player> selectedPlayers) {
        turnOrder = selectedPlayers;
        notifyItemRangeChanged(0, players.size(), SELECTION_CHANGED);
    }

    @Override
    public int getItemViewType(int position) {
        return position < players.size() ? TYPE_PLAYER : TYPE_NEW_PLAYER;
    }

    @Override
    public int getItemCount() {
        return players.size() + 1;
    }

    public interface ClickListener {
        void onPlayerClick(int position);

        void onEditPlayerClick(int position);

        void onCreatePlayerClick();
    }

    public class ViewHolder extends RecyclerView.ViewHolder {
        ImageView playerPhotoImageView;
        TextView playerNameTextView;
        TextView playerClassTextView;
        TextView playerTurnTextView;
        View playerItemView;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            playerItemView = itemView;

            playerPhotoImageView = itemView.findViewById(R.id.playerPhotoImageView);
            playerNameTextView = itemView.findViewById(R.id.playerNameTextView);
            playerClassTextView = itemView.findViewById(R.id.playerClassTextView);
            playerTurnTextView = itemView.findViewById(R.id.playerTurnTextView);

            playerItemView.setOnClickListener(v -> {
                int position = getAdapterPosition();
                if (position != RecyclerView.NO_POSITION) {
                    clickListener.onPlayerClick(position);
                }
            });

            playerItemView.setOnLongClickListener(v -> {
                int position = getAdapterPosition();
                if (position != RecyclerView.NO_POSITION) {
                    clickListener.onEditPlayerClick(position);
                }
                return true;
            });
        }

        public void bind(Player player) {
            String photoString = player.getPhoto();
            byte[] decodedBytes = Base64.decode(photoString, Base64.DEFAULT);

            Glide.with(context)
                    .load(decodedBytes)
                    .apply(RequestOptions.circleCropTransform())
                    .into(playerPhotoImageView);

            playerNameTextView.setText(player.getName());
            bindSelection(player);
        }

        private void bindSelection(Player player) {
            // Lets long names scroll
            playerNameTextView.setSelected(true);
            playerClassTextView.setSelected(true);

            if (player.isSelected() && player.getClassChoice() != null && !player.getClassChoice().isEmpty()) {
                if (player.getClassChoice().equals(CharacterClassDescriptions.NO_CLASS)) {
                    playerClassTextView.setVisibility(View.INVISIBLE);
                } else {
                    playerClassTextView.setText(player.getClassChoice());
                    playerClassTextView.setVisibility(View.VISIBLE);
                }
            } else {
                playerClassTextView.setVisibility(View.INVISIBLE);
            }

            boolean selected = player.isSelected();
            playerItemView.setActivated(selected);
            playerPhotoImageView.setBackgroundResource(selected ? R.drawable.player_circle_selected : R.drawable.player_circle_outline);
            playerTurnTextView.setVisibility(selected ? View.VISIBLE : View.GONE);
            playerTurnTextView.setText(String.valueOf(turnOrder.indexOf(player) + 1));
        }
    }
}
