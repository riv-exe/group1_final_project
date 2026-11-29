
package com.example.group1_final_project;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class ConversationAdapter extends RecyclerView.Adapter<ConversationAdapter.ViewHolder> {

    private List<Conversation> conversations = new ArrayList<>();
    private final OnConversationClickListener listener;
    private final OnConversationLongClickListener longListener;

    public interface OnConversationClickListener {
        void onClick(Conversation conversation);
    }

    public interface OnConversationLongClickListener {
        void onLongClick(Conversation conversation);
    }

    public ConversationAdapter(OnConversationClickListener listener,
                               OnConversationLongClickListener longListener) {
        this.listener = listener;
        this.longListener = longListener;
    }

    public void setConversations(List<Conversation> conversations) {
        this.conversations = conversations;
        notifyDataSetChanged();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {

        TextView tvTitle;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tvConversationTitle);
        }
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_conversation, parent, false);

        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Conversation conversation = conversations.get(position);

        holder.tvTitle.setText(conversation.getTitle());

        holder.itemView.setOnClickListener(v -> {
            listener.onClick(conversation);
        });

        holder.itemView.setOnLongClickListener(v -> {
            longListener.onLongClick(conversation);
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return conversations.size();
    }
}
