# BJ Counter

An Android app for tracking cards in a blackjack shoe. Built with Java and AI assistance.

Choose one to six decks, then tap each card as it appears. The app shows how many cards of each rank remain and the probability of drawing that rank next. Tens, jacks, queens and kings share one category.

For example, a fresh single deck contains 16 ten-value cards out of 52. After recording a king, the app shows 15 out of 51 remaining.

- **Back** undoes the last entry.
- **New shoe** resets the count.
- The app saves the deck count and card history locally between sessions.

## Build on Windows

Install Android Studio with its bundled JDK, an Android SDK platform (API 34 or later) and SDK Build Tools. If installed outside the default locations, set ANDROID_HOME and JAVA_HOME.

Run the following command in PowerShell from the repository root.

```powershell
.\build.ps1
```

The script generates a local debug signing key, builds and verifies a debug APK, and copies it to BJCounter.apk. Android 6.0 (API 23) or later is required.

## Code

- [Shoe.java](src/Shoe.java) tracks ranks, probabilities and undo history.
- [MainActivity.java](src/MainActivity.java) builds the interface and saves state with SharedPreferences.

Probabilities assume a uniformly shuffled shoe and accurate entries. They describe the next card, not the outcome of a hand.
