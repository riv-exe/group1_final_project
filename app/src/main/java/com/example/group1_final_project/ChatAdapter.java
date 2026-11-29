
package com.example.group1_final_project;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.recyclerview.widget.RecyclerView;

import io.noties.markwon.Markwon;

import java.util.ArrayList;
import java.util.List;

public class ChatAdapter
        extends RecyclerView.Adapter<ChatAdapter.MessageViewHolder> {

    private final List<Message> messages = new ArrayList<>();
    private Markwon markwon;

    public void submitMessages(List<Message> items) {
        messages.clear();
        messages.addAll(items);
        notifyDataSetChanged();
    }

    public static class MessageViewHolder extends RecyclerView.ViewHolder {

        final TextView tvMessage, tvTime;
        final ImageButton btnCopy;

        public MessageViewHolder(View view) {
            super(view);
            tvMessage = view.findViewById(R.id.tvMessage);
            tvTime = view.findViewById(R.id.tvTime);
            btnCopy = view.findViewById(R.id.btnCopy);
        }
    }

    @Override
    public int getItemViewType(int position) {
        return messages.get(position).isUser() ? 1 : 0;
    }

    @Override
    public MessageViewHolder onCreateViewHolder(
            ViewGroup parent, int viewType) {

        int layout = viewType == 1 ? R.layout.item_user_message
                : R.layout.item_bot_message;

        View view = LayoutInflater.from(parent.getContext())
                .inflate(layout, parent, false);

        return new MessageViewHolder(view);
    }

    @Override
    public void onBindViewHolder(MessageViewHolder holder,
                                 int position) {

        Message message = messages.get(position);
        String content = message.getContent();

        if (markwon == null) {
            markwon = Markwon.create(holder.itemView.getContext());
        }

        markwon.setMarkdown(holder.tvMessage, content);

        holder.tvTime.setText(message.getFormattedTime());

        if (holder.btnCopy != null) {
            holder.btnCopy.setOnClickListener(v -> {
                if (content != null && !content.isEmpty()) {
                    ClipboardManager clipboard = (ClipboardManager)
                            v.getContext().getSystemService(Context.CLIPBOARD_SERVICE);

                    if (clipboard != null) {
                        ClipData clip = ClipData.newPlainText("Message", content);
                        clipboard.setPrimaryClip(clip);

                        Toast.makeText(v.getContext(),
                                "Copied to clipboard",
                                Toast.LENGTH_SHORT).show();
                    }
                }
            });
        }
    }

    @Override
    public int getItemCount() {
        return messages.size();
    }
}
