# WoodSegments

Android калкулатор за сегментно струговане на дърво: пръстени от сегменти и конични плочи (tapered staves).
Вдъхновен от онлайн калкулатора на [blocklayer.com](https://www.blocklayer.com/woodturning-segments), но работи без интернет.

*English summary below.*

## Изтегляне

**[⬇ Изтегли WoodSegments.apk](https://github.com/lamilami/WoodSegments/releases/latest/download/WoodSegments.apk)** (Android 7.0+)

Отворете файла на телефона и разрешете инсталиране от непознати източници, ако бъдете попитани.
Всички версии са в [Releases](https://github.com/lamilami/WoodSegments/releases).

<p>
  <img src="docs/screenshot-1.png" width="260" alt="Входни данни и резултати">
  <img src="docs/screenshot-2.png" width="260" alt="Диаграма на пръстена">
  <img src="docs/screenshot-3.png" width="260" alt="Конична плоча и профил на стената">
</p>

## Възможности

### Сегменти (пръстен)
- **Входни данни:** брой сегменти, външен диаметър, дебелина на стената, припуск вътре и вън, паралелна фуга (фурнир/вложка), ширина на реза.
- **Резултати:** ъгъл на рязане (180/n), ъгъл на шаблона (90 − 180/n), външна и вътрешна дължина, ширина на дъската, дължина на лепената страна, обща дължина на дъската, диаметър на заготовката.
- **Диаграми:** целият пръстен (с радиални линии) и единичен сегмент с размери.

### Конични плочи
- Използва пръстена като основа на купата.
- **Входни данни:** ъгъл на стената от хоризонталата (90° = цилиндър) и височина.
- **Резултати:** наклон на ръба (накланяне на диска), стесняване на ръб, рязане на челата, дължина и дебелина на плочата, ширини горе и долу, нужна дъска, горен диаметър.
- **Диаграми:** плоча с размери и профил на стената.

### Общи
- Метрични (mm) или инчове с дроби: 1/8, 1/16, 1/32, 1/64 или десетични. Въвеждане като `5 3/4`.
- Български и английски интерфейс (според езика на телефона).

## Формули

n = брой сегменти, φ = 180°/n, α = ъгъл на стената от хоризонталата.

| Величина | Формула |
|---|---|
| Външна апотема R | D/2 + припуск вън |
| Вътрешна апотема r | D/2 − стена − припуск вътре |
| Външна / вътрешна дължина | 2·R·tan φ − g/cos φ, 2·r·tan φ − g/cos φ |
| Ширина на дъската | R − r |
| Наклон на ръба на плочата | asin(sin φ · sin α) |
| Стесняване на ръб | atan(tan φ · cos α) |
| Дължина на плочата | H / sin α |
| Дебелина на плочата | (R − r) · sin α |

Формулите са изведени от геометрията, не са копирани от blocklayer.com. Проверете размерите, преди да режете.

## Компилиране

Изисква JDK 17+ и Android SDK с платформа 37.

```bash
./gradlew testDebugUnitTest   # unit тестове
./gradlew assembleDebug       # app/build/outputs/apk/debug/app-debug.apk
```

Или отворете проекта в Android Studio.

### Подписан release

1. Копирайте `keystore.properties.example` като `keystore.properties` и попълнете пътя до ключа, паролите и alias-а. Файлът е в `.gitignore` и не се качва.
2. Изпълнете `./gradlew assembleRelease`. Резултатът е `app/build/outputs/apk/release/app-release.apk`.

Без `keystore.properties` се ползват променливите на средата `SIGNING_STORE_FILE`, `SIGNING_STORE_PASSWORD`, `SIGNING_KEY_ALIAS` и `SIGNING_KEY_PASSWORD`. Ако няма нито едното, release APK-то остава неподписано.

## Структура

```
app/src/main/java/com/lami/woodsegments/
├── SegmentCalculator.kt   # изчисления за пръстена + форматиране на инчове/дроби
├── StaveCalculator.kt     # изчисления за конични плочи
├── MainActivity.kt        # екран (Jetpack Compose) и диаграми на пръстена
└── TaperedStave.kt        # секция и диаграми за коничните плочи
```

---

## English

Offline Android calculator for segmented woodturning, inspired by blocklayer.com's segment calculator.

- **Segmented rings:** mitre angle, outer and inner segment length, board width, strip length, ring and segment diagrams.
- **Tapered staves:** edge bevel, taper, end cut, stave size and a wall profile.
- **Units:** metric or inch with fractional display.

**Download:** [WoodSegments.apk](https://github.com/lamilami/WoodSegments/releases/latest/download/WoodSegments.apk) (Android 7.0+).

Build with `./gradlew assembleDebug`, test with `./gradlew testDebugUnitTest`.

## Лиценз / License

[MIT](LICENSE)
