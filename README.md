# Polybag Counter

An open source Android app for nurseries. It counts polybag seedlings per area, records the seedlings that leave, arrive or die, and exports everything to Excel. It works offline on phones and tablets. The app itself is in Indonesian.

Made by **Mardiansyah Gunting**.

**[Download the latest APK](https://github.com/mardiansyahgunting1314/Counter/releases/latest)**

![Calculator, areas and records on a phone](docs/phone.png)

![Areas on a tablet](docs/tablet.png)

## Features

| Screen | What it does |
|---|---|
| **Hitung** | Quick calculator for beds of the same size or of different sizes. The result can be saved as an area. |
| **Area** | Each area has a name, a species, a note and its beds. The app shows how many seedlings remain in it. |
| **Catatan** | Records seedlings that went out (*Keluar*), came in (*Masuk*) or died (*Mati*), with date, destination, origin or cause, and a note. |
| **Laporan** | Totals per area, species and month, the survival rate, and the Excel export. |

- **Stock check**: a record cannot take out more seedlings than the area has.
- **Tablet layout**: a side navigation rail, two-pane screens, and lists in two or three columns.
- **Introduction**: a short guide on first launch. Open it again from *Tentang aplikasi*.
- **Offline**: the app does not ask for internet permission. Data stays on the device, apart from Android's own backup if it is turned on.

## How the numbers work

```text
Initial stock = sum of (rows × polybags per row × beds) for every bed size in the area
Remaining     = initial stock + in − out − dead
Survival rate = 1 − dead ÷ (initial stock + in)
```

## Excel export

In **Laporan**, choose *Simpan file Excel* to save the file or *Bagikan file Excel* to send it. The `.xlsx` file has six sheets:

| Sheet | Contents |
|---|---|
| Ringkasan | Nursery totals |
| Per Area | Stock of each area, with a total row |
| Bedengan | Every bed size in every area |
| Catatan Bibit | Every record |
| Per Jenis | Totals per species |
| Per Bulan | In, out and dead per month |

## Install

1. Download the APK from the [latest release](https://github.com/mardiansyahgunting1314/Counter/releases/latest).
2. Open it on the device, and allow installs from this source if Android asks.

Requires Android 5.0 or newer. Uninstalling the app deletes its data, so export to Excel first.

## Build

You need JDK 17 and Android SDK 33.

```bash
./gradlew testDebugUnitTest assembleRelease
```

The tests in `app/src/androidTest` need an emulator or a test device, because running them removes the app and its data afterwards:

```bash
./gradlew connectedDebugAndroidTest
```

The APK is written to `app/build/outputs/apk/release/`. Release builds are signed with the debug key of the computer that builds them. An APK built on another computer cannot update an installed release.

## Project structure

```text
app/src/main/java/com/arboy/counter/
  MainActivity.kt          Navigation between the four screens
  CalculatorFragment.kt    Hitung
  AreasFragment.kt         Area
  AreaEditorActivity.kt    Form for one area
  MovementsFragment.kt     Catatan
  MovementDialog.kt        Form for one record
  ReportFragment.kt        Laporan and export
  NurseryStore.kt          SQLite database and stock checks
  NurseryReport.kt         Totals per area, species and month
  NurseryExport.kt         Contents of the Excel sheets
  XlsxWriter.kt            Writes the .xlsx file
app/src/main/res/
  layout/                  Phone layouts and shared parts
  layout-sw600dp/          Tablet navigation
  layout-w720dp/           Two-pane screens
```

Built with Kotlin, Android Views and Material Components. Min SDK 21, target SDK 33.

## Contributing

Issues and pull requests are welcome. Please run the unit tests before opening a pull request.

## License

[MIT](LICENSE) © Mardiansyah Gunting
