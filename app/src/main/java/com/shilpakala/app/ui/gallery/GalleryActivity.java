package com.shilpakala.app.ui.gallery;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.shilpakala.app.R;
import com.shilpakala.app.model.GalleryPhoto;
import com.shilpakala.app.ui.form.ProductFormActivity;
import com.shilpakala.app.utils.ShareUtils;
import com.shilpakala.app.utils.StorageUtils;

import java.io.File;
import java.util.List;

/**
 * Gallery screen: shows all saved branded photos in a 2-column grid.
 *
 * Features:
 *  - Load photos from app-specific external storage (persists across restarts)
 *  - Empty state when no photos exist yet
 *  - Tap photo → open share/details dialog
 *  - Share shortcut button on each card
 *  - Delete with confirmation dialog
 *  - "New Photo" button to start a fresh capture flow
 */
public class GalleryActivity extends AppCompatActivity {

    private static final String TAG = "GalleryActivity";

    // ── Views ──────────────────────────────────────────────────────────────
    private RecyclerView  recyclerView;
    private View          emptyState;
    private TextView      tvPhotoCount;
    private Button        btnTakeNewPhoto;
    private Button        btnTakeFirstPhoto;

    // ── Data ───────────────────────────────────────────────────────────────
    private GalleryAdapter    adapter;
    private List<GalleryPhoto> photos;

    // ─────────────────────────────────────────────────────────────────────
    // Lifecycle
    // ─────────────────────────────────────────────────────────────────────

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_gallery);

        setupToolbar();
        bindViews();
        setupRecyclerView();
        setupClickListeners();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Refresh gallery every time we return to this screen
        loadGallery();
    }

    // ─────────────────────────────────────────────────────────────────────
    // Setup
    // ─────────────────────────────────────────────────────────────────────

    private void setupToolbar() {
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("My Gallery");
        }
    }

    private void bindViews() {
        recyclerView     = findViewById(R.id.recyclerViewGallery);
        emptyState       = findViewById(R.id.emptyState);
        tvPhotoCount     = findViewById(R.id.tvPhotoCount);
        btnTakeNewPhoto  = findViewById(R.id.btnTakeNewPhoto);
        btnTakeFirstPhoto= findViewById(R.id.btnTakeFirstPhoto);
    }

    private void setupRecyclerView() {
        recyclerView.setLayoutManager(new GridLayoutManager(this, 2));
        recyclerView.setHasFixedSize(false);
    }

    private void setupClickListeners() {
        btnTakeNewPhoto.setOnClickListener(v -> openProductForm());
        if (btnTakeFirstPhoto != null) {
            btnTakeFirstPhoto.setOnClickListener(v -> openProductForm());
        }
    }

    // ─────────────────────────────────────────────────────────────────────
    // Load gallery from storage
    // ─────────────────────────────────────────────────────────────────────

    private void loadGallery() {
        photos = StorageUtils.loadGallery(this);

        updatePhotoCountLabel();

        if (photos.isEmpty()) {
            showEmptyState();
            return;
        }

        showGalleryGrid();

        adapter = new GalleryAdapter(
                this,
                photos,
                this::onPhotoClicked,
                this::onShareClicked,
                this::onDeleteClicked
        );
        recyclerView.setAdapter(adapter);
    }

    // ─────────────────────────────────────────────────────────────────────
    // Adapter callbacks
    // ─────────────────────────────────────────────────────────────────────

    /** Tapping a photo card shows a dialog with share/delete/cancel options. */
    private void onPhotoClicked(GalleryPhoto photo, int position) {
        String[] options = {"📤  Share", "🗑️  Delete", "✕  Close"};
        new AlertDialog.Builder(this)
                .setTitle(photo.getProductName())
                .setItems(options, (dialog, which) -> {
                    switch (which) {
                        case 0: onShareClicked(photo, position); break;
                        case 1: onDeleteClicked(photo, position); break;
                        default: break;
                    }
                })
                .show();
    }

    /** Share a photo via the Android share sheet. */
    private void onShareClicked(GalleryPhoto photo, int position) {
        File file = photo.getFile();
        if (!file.exists()) {
            Toast.makeText(this, "File not found", Toast.LENGTH_SHORT).show();
            return;
        }
        ShareUtils.shareImage(this, file);
    }

    /** Ask for confirmation before deleting a photo. */
    private void onDeleteClicked(GalleryPhoto photo, int position) {
        new AlertDialog.Builder(this)
                .setTitle("Delete Photo?")
                .setMessage("\"" + photo.getProductName() + "\" will be permanently deleted.")
                .setPositiveButton("Delete", (d, w) -> deletePhoto(photo, position))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void deletePhoto(GalleryPhoto photo, int position) {
        boolean deleted = StorageUtils.deletePhoto(photo.getFilePath());
        if (deleted) {
            adapter.removeItem(position);
            photos.remove(photo);
            updatePhotoCountLabel();
            Toast.makeText(this, "Photo deleted", Toast.LENGTH_SHORT).show();

            if (photos.isEmpty()) {
                showEmptyState();
            }
        } else {
            Toast.makeText(this, "Could not delete photo", Toast.LENGTH_SHORT).show();
        }
    }

    // ─────────────────────────────────────────────────────────────────────
    // UI state helpers
    // ─────────────────────────────────────────────────────────────────────

    private void showEmptyState() {
        emptyState.setVisibility(View.VISIBLE);
        recyclerView.setVisibility(View.GONE);
    }

    private void showGalleryGrid() {
        emptyState.setVisibility(View.GONE);
        recyclerView.setVisibility(View.VISIBLE);
    }

    private void updatePhotoCountLabel() {
        int count = (photos != null) ? photos.size() : 0;
        tvPhotoCount.setText(count + (count == 1 ? " Photo" : " Photos"));
    }

    // ─────────────────────────────────────────────────────────────────────
    // Navigation
    // ─────────────────────────────────────────────────────────────────────

    /** Start a new capture: go to ProductFormActivity. */
    private void openProductForm() {
        Intent intent = new Intent(this, ProductFormActivity.class);
        startActivity(intent);
        overridePendingTransition(android.R.anim.slide_in_left, android.R.anim.slide_out_right);
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            onBackPressed();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
