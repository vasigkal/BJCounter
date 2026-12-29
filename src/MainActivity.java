package com.bjcounter.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.text.NumberFormat;

public final class MainActivity extends Activity {
    private static final int BACKGROUND = 0xff0a0a0a;
    private static final int PANEL = 0xff191314;
    private static final int BORDER = 0xff834049;
    private static final int INK = 0xfffff5f5;
    private static final int MUTED = 0xffd0b9bb;
    private static final int ACCENT = 0xffb83240;
    private static final int ACCENT_TEXT = 0xffd94c57;

    private final TextView[] counts = new TextView[Shoe.RANKS.length];
    private final TextView[] odds = new TextView[Shoe.RANKS.length];
    private final LinearLayout[] cards = new LinearLayout[Shoe.RANKS.length];
    private final Button[] deckButtons = new Button[6];
    private final NumberFormat percent = NumberFormat.getPercentInstance();
    private SharedPreferences preferences;
    private Shoe shoe;
    private TextView total;
    private Button undo;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        preferences = getSharedPreferences("shoe", MODE_PRIVATE);
        shoe = new Shoe(preferences.getInt("decks", 1), preferences.getString("history", ""));
        percent.setMaximumFractionDigits(2);
        getWindow().setStatusBarColor(BACKGROUND);
        getWindow().setNavigationBarColor(BACKGROUND);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(BACKGROUND);
        scroll.setFillViewport(true);
        LinearLayout content = column();
        content.setPadding(dp(16), dp(12), dp(16), dp(16));
        scroll.addView(content);
        setContentView(scroll);

        TextView title = label("BJ Counter", 30, INK, true);
        content.addView(title);
        spaceAbove(content, label("Version " + installedVersion(), 13, MUTED, false), 0);
        TextView deckLabel = label("Decks in shoe", 14, MUTED, true);
        spaceAbove(content, deckLabel, 8);
        LinearLayout decks = row();
        spaceAbove(content, decks, 4);
        for (int i = 0; i < deckButtons.length; i++) {
            int decksInShoe = i + 1;
            Button button = button(Integer.toString(decksInShoe));
            button.setOnClickListener(v -> {
                if (shoe.decks != decksInShoe) newShoe(decksInShoe);
            });
            deckButtons[i] = button;
            addCell(decks, button, i, 6);
        }

        total = label("", 24, ACCENT_TEXT, true);
        total.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        spaceAbove(content, total, 12);
        spaceAbove(content, label("Tap a card as you see it. Each tile shows how many are left and the chance of drawing one next.", 14, MUTED, false), 2);

        LinearLayout actions = row();
        spaceAbove(content, actions, 8);
        undo = button("Back");
        undo.setOnClickListener(v -> { shoe.undo(); saveAndRefresh(); });
        addCell(actions, undo, 0, 2);
        Button reset = button("New shoe");
        reset.setOnClickListener(v -> newShoe(shoe.decks));
        addCell(actions, reset, 1, 2);

        for (int start = 0; start < Shoe.RANKS.length; start += 4) {
            LinearLayout gridRow = row();
            spaceAbove(content, gridRow, 6);
            int width = Math.min(4, Shoe.RANKS.length - start);
            for (int col = 0; col < width; col++) addCell(gridRow, card(start + col), col, width);
        }

        refresh();
    }

    private String installedVersion() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (PackageManager.NameNotFoundException e) {
            throw new IllegalStateException("Installed package information is unavailable", e);
        }
    }

    private LinearLayout card(int rank) {
        LinearLayout card = column();
        card.setGravity(Gravity.CENTER);
        card.setMinimumHeight(dp(92));
        card.setPadding(dp(2), dp(3), dp(2), dp(3));
        card.setFocusable(true);
        card.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        TextView face = label(cardLabel(rank), 24, INK, true);
        counts[rank] = label("", 15, MUTED, false);
        odds[rank] = label("", 15, ACCENT_TEXT, true);
        for (TextView line : new TextView[] {face, counts[rank], odds[rank]}) {
            line.setGravity(Gravity.CENTER);
            line.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            card.addView(line);
        }
        card.setOnClickListener(v -> {
            if (shoe.record(rank)) saveAndRefresh();
        });
        cards[rank] = card;
        return card;
    }

    private void newShoe(int decks) {
        if (shoe.recorded() == 0) {
            startShoe(decks);
            return;
        }
        AlertDialog dialog = new AlertDialog.Builder(this)
            .setTitle("Start a new shoe?")
            .setMessage("This clears the recorded cards and starts with " + decks
                + (decks == 1 ? " deck." : " decks."))
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Start", (confirmation, which) -> startShoe(decks))
            .show();
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(INK);
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(ACCENT_TEXT);
    }

    private void startShoe(int decks) {
        shoe = new Shoe(decks, "");
        saveAndRefresh();
    }

    private void saveAndRefresh() {
        preferences.edit().putInt("decks", shoe.decks).putString("history", shoe.history()).apply();
        refresh();
    }

    private void refresh() {
        total.setText(shoe.total() == 0 ? "Shoe empty" : shoe.total() + " cards left");
        for (int i = 0; i < deckButtons.length; i++) {
            boolean selected = i + 1 == shoe.decks;
            deckButtons[i].setSelected(selected);
            deckButtons[i].setContentDescription((i + 1) + (i == 0 ? " deck" : " decks"));
            deckButtons[i].setBackground(tile(selected ? ACCENT : PANEL, selected ? ACCENT : BORDER));
        }
        for (int rank = 0; rank < cards.length; rank++) {
            int left = shoe.remaining(rank);
            String chance = shoe.total() == 0 ? "—" : percent.format(shoe.odds(rank));
            counts[rank].setText(left + " left");
            odds[rank].setText(chance);
            LinearLayout card = cards[rank];
            card.setEnabled(left > 0);
            card.setAlpha(left > 0 ? 1f : .65f);
            card.setBackground(tile(PANEL, shoe.recorded() > 0 && shoe.lastRank() == rank ? ACCENT : BORDER));
            card.setContentDescription(cardLabel(rank) + ", " + left + " left, "
                + (shoe.total() == 0 ? "shoe empty" : chance + " chance next"));
        }
        undo.setEnabled(shoe.recorded() > 0);
        undo.setAlpha(undo.isEnabled() ? 1f : .55f);
        undo.setContentDescription(undo.isEnabled()
            ? "Back, undo " + cardLabel(shoe.lastRank()) : "Back, no card to undo");
    }

    private String cardLabel(int rank) {
        return rank == Shoe.TEN_VALUE ? "10, J, Q, K" : Shoe.RANKS[rank];
    }

    private Button button(String text) {
        Button button = new Button(this);
        button.setText(text);
        button.setTextSize(17);
        button.setTextColor(INK);
        button.setAllCaps(false);
        button.setMinWidth(0);
        button.setMinimumWidth(0);
        button.setMinHeight(dp(60));
        button.setMinimumHeight(dp(60));
        button.setPadding(dp(2), dp(4), dp(2), dp(4));
        button.setBackground(tile(PANEL, BORDER));
        return button;
    }

    private RippleDrawable tile(int fill, int border) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(fill);
        shape.setCornerRadius(dp(10));
        shape.setStroke(dp(1), border);
        return new RippleDrawable(ColorStateList.valueOf(0x33ffffff), shape, null);
    }

    private LinearLayout column() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    private LinearLayout row() { return new LinearLayout(this); }

    private TextView label(String text, int size, int color, boolean bold) {
        TextView label = new TextView(this);
        label.setText(text);
        label.setTextSize(size);
        label.setTextColor(color);
        if (bold) label.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return label;
    }

    private void spaceAbove(LinearLayout parent, View child, int gap) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.topMargin = dp(gap);
        parent.addView(child, params);
    }

    private void addCell(LinearLayout row, View child, int index, int columns) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, -2, 1);
        if (index < columns - 1) params.setMarginEnd(dp(6));
        row.addView(child, params);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
