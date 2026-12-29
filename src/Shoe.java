package com.bjcounter.app;

final class Shoe {
    static final String[] RANKS = {"A", "2", "3", "4", "5", "6", "7", "8", "9", "10"};
    static final int TEN_VALUE = 9;
    final int decks;
    private final int[] seen = new int[RANKS.length];
    private final StringBuilder history = new StringBuilder();

    Shoe(int decks, String savedHistory) {
        this.decks = decks;
        for (int i = 0; i < savedHistory.length(); i++) {
            int rank = savedHistory.charAt(i) - 'a';
            // Earlier versions stored J, Q, and K as separate ranks.
            if (rank >= 0 && rank <= 12) record(Math.min(rank, TEN_VALUE));
        }
    }

    boolean record(int rank) {
        if (remaining(rank) == 0) return false;
        seen[rank]++;
        history.append((char) ('a' + rank));
        return true;
    }

    void undo() {
        if (history.length() == 0) return;
        int last = history.length() - 1;
        seen[history.charAt(last) - 'a']--;
        history.setLength(last);
    }

    int remaining(int rank) { return decks * (rank == TEN_VALUE ? 16 : 4) - seen[rank]; }
    int total() { return decks * 52 - history.length(); }
    int recorded() { return history.length(); }
    int lastRank() { return history.charAt(history.length() - 1) - 'a'; }
    double odds(int rank) { return total() == 0 ? 0 : (double) remaining(rank) / total(); }
    String history() { return history.toString(); }
}
