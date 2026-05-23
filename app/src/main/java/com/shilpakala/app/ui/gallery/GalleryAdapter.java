package com.shilpakala.app.ui.gallery;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.shilpakala.app.R;
import com.shilpakala.app.model.GalleryPhoto;
import com.shilpakala.app.utils.StorageUtils;

import java.util.List;

/**
 * RecyclerView Adapter for the gallery screen.
 *
 * Displays a 2-column grid of branded product photos.
 * Each item shows:
 *  - Thumbnail (loaded via Glide)
 *  - Product name
 *  - Date/time saved
 *  - Share shortcut button
 *  - Delete button
 */
public class GalleryAdapter extends RecyclerView.Adapter<GalleryAdapter.PhotoViewHolder> {

    // ── Callback interfaces ───────────────────────────────────────────────

    /** Called when the user taps anywhere on the photo card (open full view). */
    public interface OnPhotoClickListener {
        void onPhotoClick(GalleryPhoto photo, int position);
    }

    /** Called when the user taps the share icon on a photo card. */
    public interface OnShareClickListener {
        void onShareClick(GalleryPhoto photo, int position);
    }

    /** Called when the user taps the delete icon on a photo card. */
    public interface OnDeleteClickListener {
        void onDeleteClick(GalleryPhoto photo, int position);
    }

    // ── Fields ────────────────────────────────────────────────────────────

    private final Context               context;
    private final List<GalleryPhoto>    photos;
    private final OnPhotoClickListener  photoClickListener;
    private final OnShareClickListener  shareClickListener;
    private final OnDeleteClickListener deleteClickListener;

    // ─────────────────────────────────────────────────────────────────────
    // Constructor
    // ─────────────────────────────────────────────────────────────────────

    public GalleryAdapter(Context context,
                          List<GalleryPhoto> photos,
                          OnPhotoClickListener photoClickListener,
                          OnShareClickListener shareClickListener,
                          OnDeleteClickListener deleteClickListener) {
        this.context             = context;
        this.photos              = photos;
        this.photoClickListener  = photoClickListener;
        this.shareClickListener  = shareClickListener;
        this.deleteClickListener = deleteClickListener;
    }

    // ─────────────────────────────────────────────────────────────────────
    // RecyclerView.Adapter overrides
    // ─────────────────────────────────────────────────────────────────────

    @NonNull
    @Override
    public PhotoViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context)
                .inflate(R.layout.item_gallery_photo, parent, false);
        return new PhotoViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PhotoViewHolder holder, int position) {
        GalleryPhoto photo = photos.get(position);
        holder.bind(photo, position);
    }

    @Override
    public int getItemCount() {
        return photos.size();
    }

    // ─────────────────────────────────────────────────────────────────────
    // ViewHolder
    // ─────────────────────────────────────────────────────────────────────

    class PhotoViewHolder extends RecyclerView.ViewHolder {

        private final ImageView   ivThumbnail;
        private final TextView    tvPhotoName;
        private final TextView    tvPhotoDate;
        private final ImageButton btnShareItem;
        private final ImageButton btnDeleteItem;

        PhotoViewHolder(@NonNull View itemView) {
            super(itemView);
            ivThumbnail  = itemView.findViewById(R.id.ivThumbnail);
            tvPhotoName  = itemView.findViewById(R.id.tvPhotoName);
            tvPhotoDate  = itemView.findViewById(R.id.tvPhotoDate);
            btnShareItem = itemView.findViewById(R.id.btnShareItem);
            btnDeleteItem= itemView.findViewById(R.id.btnDeleteItem);
        }

        void bind(GalleryPhoto photo, int position) {
            // Photo name
            String displayName = photo.getProductName();
            if (displayName == null || displayName.trim().isEmpty()) {
                displayName = "Product Photo";
            }
            tvPhotoName.setText(displayName);

            // Date
            tvPhotoDate.setText(StorageUtils.formatDate(photo.getTimestamp()));

            // Load thumbnail with Glide (efficient, cached, rounded-aware)
            Glide.with(context)
                    .load(photo.getFilePath())
                    .diskCacheStrategy(DiskCacheStrategy.RESOURCE)
                    .placeholder(R.drawable.placeholder_image)
                    .error(R.drawable.placeholder_image)
                    .centerCrop()
                    .into(ivThumbnail);

            // Click on whole card → open full preview
            itemView.setOnClickListener(v -> {
                if (photoClickListener != null) {
                    photoClickListener.onPhotoClick(photo, getAdapterPosition());
                }
            });

            // Share button
            btnShareItem.setOnClickListener(v -> {
                if (shareClickListener != null) {
                    shareClickListener.onShareClick(photo, getAdapterPosition());
                }
            });

            // Delete button
            btnDeleteItem.setOnClickListener(v -> {
                if (deleteClickListener != null) {
                    deleteClickListener.onDeleteClick(photo, getAdapterPosition());
                }
            });
        }
    }

    // ─────────────────────────────────────────────────────────────────────
    // Data manipulation
    // ─────────────────────────────────────────────────────────────────────

    /**
     * Removes an item from the list and notifies the adapter.
     * Call this after the file has been deleted from storage.
     */
    public void removeItem(int position) {
        if (position >= 0 && position < photos.size()) {
            photos.remove(position);
            notifyItemRemoved(position);
            notifyItemRangeChanged(position, photos.size());
        }
    }
}
