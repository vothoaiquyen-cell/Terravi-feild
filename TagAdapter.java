package com.terravii.hy820scanner;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class TagAdapter extends RecyclerView.Adapter<TagAdapter.ViewHolder> {

    public interface OnTagClickListener {
        void onTagClick(TagItem item);
    }

    private final List<TagItem> items;
    private final OnTagClickListener clickListener;

    public TagAdapter(List<TagItem> items, OnTagClickListener clickListener) {
        this.items = items;
        this.clickListener = clickListener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_tag, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        TagItem item = items.get(position);
        String syncMark = item.synced ? "  ✓" : (item.syncError != null ? "  ⚠" : "");
        holder.epcText.setText(item.epc + (item.hasExtraData() ? "  •" : "") + syncMark);
        holder.countText.setText("x" + item.scanCount);
        holder.itemView.setOnClickListener(v -> {
            if (clickListener != null) clickListener.onTagClick(item);
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView epcText;
        TextView countText;

        ViewHolder(View itemView) {
            super(itemView);
            epcText = itemView.findViewById(R.id.epcText);
            countText = itemView.findViewById(R.id.countText);
        }
    }
}
