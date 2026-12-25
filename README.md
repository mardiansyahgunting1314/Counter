# Polybag Counter

A simple, practical Android app for counting polybag seedlings in nursery beds.

The app helps farmers and nursery workers calculate how many seedlings they need by entering:
- number of rows
- number of polybags per row
- number of beds (when all beds are the same)

It also supports **custom bed sizes** when beds are different, so each bed can be calculated separately and summed into one grand total.

## Features

- **Fast calculation**: total per bed and grand total update automatically as you type.
- **Same-size beds mode**: calculate `rows × polybags per row × number of beds`.
- **Different-size beds mode**: add multiple beds with their own row/column counts.
- **Clear summary**: shows the formula and total in an easy-to-read format.
- **Reset action**: quickly clear inputs and start a new calculation.
- **Offline & lightweight**: no network access required.

## How It Works

### 1) Same-size beds
Use the main form when all beds have the same layout:
- **Jumlah baris**: how many rows in one bed
- **Polybag per baris**: how many polybags in each row
- **Jumlah bedengan (sama)**: number of beds with the same size

Formula:

```text
Total per bed = rows × polybags per row
Grand total   = total per bed × number of beds
```

### 2) Different-size beds
If beds are not the same size:
1. Tap **Tambah bedengan**
2. Fill row and column counts for each bed
3. The app sums all custom bed totals into the grand total

When custom bed values are entered, the grand total uses the custom bed list.

## Tech Stack

- **Language**: Kotlin
- **UI**: Android Views + Material Components
- **Min SDK**: 21
- **Target/Compile SDK**: 33
- **Build system**: Gradle (Android Gradle Plugin 7.3.1)

## Project Structure

```text
app/
  src/main/
    java/com/arboy/counter/
      MainActivity.kt          # Screen, input handling and state restore
      PolybagCalculator.kt     # Input parsing and totals
      BedSize.kt               # Size of one bed
      CalculationResults.kt    # Result data classes
    res/layout/activity_main.xml              # Main screen
    res/layout/item_bed.xml                   # Custom bed item row
    res/values/                               # Strings, colors, theme
```

## Getting Started

### Prerequisites
- Android Studio (latest stable recommended)
- Android SDK 33 installed
- JDK 11+ (compatible with the project's Gradle/AGP setup)

### Run locally
1. Clone this repository.
2. Open the project in Android Studio.
3. Let Gradle sync finish.
4. Run the `app` configuration on an emulator or Android device.

### Build from command line

```bash
./gradlew assembleDebug
```

The debug APK will be generated under:

```text
app/build/outputs/apk/debug/
```

## Notes

- Input values are treated as non-negative integers.
- Empty fields are counted as `0` until filled.
- This project is intentionally simple and focused on practical field use.

## License

No license file is currently included in this repository.
Add a license if you plan to distribute or open-source the project publicly.
