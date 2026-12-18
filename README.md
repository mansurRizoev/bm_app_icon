# bm-app-icon

Capacitor 8 плагин для смены иконки приложения MyBabilon во время работы (праздничные иконки).

- **iOS**: `UIApplication.setAlternateIconName` (официальный API).
- **Android**: включение одного `<activity-alias>` и выключение остальных.
- **Web**: `isSupported()` возвращает `false`, `change()` выбрасывает `unavailable`.

> Иконки нельзя скачать с сервера. Все варианты должны быть в сборке приложения.
> Сервер или админка может только выбрать, **какая** из вшитых иконок активна.

Имена иконок одинаковые на обеих платформах: `default`, `new_year`, `february_23`,
`march_8_rose`, `navruz_sun`, `may_9`, `independence`, `ramadan`, `kurban`.

---

## Установка

```bash
# в папке плагина
cd D:/owen_project/bm_app_icon
npm install
npm pack                      # -> bm-app-icon-1.0.0.tgz (сборка dist выполнится автоматически)

# в проекте приложения
cd D:/job_repo/new_app/MyBabilonApp
npm install D:/owen_project/bm_app_icon/bm-app-icon-1.0.0.tgz --legacy-peer-deps
npx cap sync
```

Для разработки можно поставить ссылкой: `npm install D:/owen_project/bm_app_icon --legacy-peer-deps`
(тогда в плагине нужно выполнить `npm run build` после каждого изменения TS).

---

## Настройка Android

### 1. Ресурсы

Скопировать содержимое `Android/res` из архива иконок в `android/app/src/main/res`
(`mipmap-*/mb_*.png`, `mipmap-anydpi-v26/mb_*.xml`, `drawable-xxxhdpi/mb_*`).

### 2. AndroidManifest.xml

Из `MainActivity` **убрать** только intent-filter с `LAUNCHER`. Остальные intent-filter
(deep links) остаются на `MainActivity`:

```xml
<activity android:name=".MainActivity" ... android:exported="true">
    <!-- УДАЛИТЬ:
    <intent-filter>
        <action android:name="android.intent.action.MAIN" />
        <category android:name="android.intent.category.LAUNCHER" />
    </intent-filter>
    -->
    <intent-filter android:autoVerify="true"> ... deep links остаются ... </intent-filter>
</activity>
```

Внутри `<application>` после `MainActivity` добавить по одному alias на каждую иконку.
Имя обязательно в формате `.AppIcon_<имя>`. Включён (`enabled="true"`) **только** `default`:

```xml
<activity-alias
    android:name=".AppIcon_default"
    android:targetActivity=".MainActivity"
    android:enabled="true"
    android:exported="true"
    android:icon="@mipmap/ic_launcher"
    android:roundIcon="@mipmap/ic_launcher_round"
    android:label="@string/app_name">
    <intent-filter>
        <action android:name="android.intent.action.MAIN" />
        <category android:name="android.intent.category.LAUNCHER" />
    </intent-filter>
</activity-alias>

<activity-alias
    android:name=".AppIcon_new_year"
    android:targetActivity=".MainActivity"
    android:enabled="false"
    android:exported="true"
    android:icon="@mipmap/mb_new_year"
    android:roundIcon="@mipmap/mb_new_year"
    android:label="@string/app_name">
    <intent-filter>
        <action android:name="android.intent.action.MAIN" />
        <category android:name="android.intent.category.LAUNCHER" />
    </intent-filter>
</activity-alias>

<!-- так же: february_23, march_8_rose, navruz_sun, may_9, independence, ramadan, kurban -->
```

Важно:
- `.AppIcon_*` должны идти **после** `MainActivity` (alias ссылается на уже объявленную activity).
- Не переименовывайте alias после релиза: у пользователей с выключенным
  `AppIcon_default` иконка пропадёт. Новые праздники добавляйте новыми alias.

### Как работает смена на Android

По умолчанию `change()` только **запоминает** нужную иконку (`pending: true`) и применяет её,
когда всё приложение уходит в фон (`ProcessLifecycleOwner` ON_STOP). Так приложение не
закроется на глазах у пользователя. Иконка на рабочем столе обновится через 1–10 секунд
(зависит от лаунчера).

`change({ name, immediate: true })` меняет иконку сразу. На части лаунчеров (Samsung, Xiaomi)
приложение может закрыться, а ярлык на рабочем столе может пропасть.

---

## Настройка iOS

1. Скопировать папки `iOS/*.appiconset` из архива в `ios/App/App/Assets.xcassets/`
   (рядом с `AppIcon.appiconset`).
2. В Xcode → target **App** → Build Settings → *Asset Catalog Compiler*:
   - **Alternate App Icon Sets** (`ASSETCATALOG_COMPILER_ALTERNATE_APPICON_NAMES`) =
     `new_year february_23 march_8_rose navruz_sun may_9 independence ramadan kurban`
   - или **Include All App Icon Assets** = `Yes`.
   - **Primary App Icon Set Name** остаётся `AppIcon`.
3. `npx cap sync ios` (выполнит `pod install`).

Xcode при сборке сам запишет `CFBundleAlternateIcons` в Info.plist. Вручную Info.plist править не нужно.

Особенности iOS:
- После смены iOS **всегда** показывает системное окно «Вы изменили значок».
  Официально отключить его нельзя.
- Менять можно только когда приложение на экране (`applicationState == .active`),
  иначе ошибка `NOT_ACTIVE`. Вызывайте через 1–3 секунды после открытия главного экрана.
- Если запрошенная иконка уже стоит, плагин ничего не делает, и окно не появляется.

---

## API

```ts
import { BmAppIcon } from 'bm-app-icon';

const { value: supported } = await BmAppIcon.isSupported();
const { icons } = await BmAppIcon.getAvailableIcons(); // ['default', 'new_year', ...]
const { value, pending } = await BmAppIcon.getName();  // value: 'default'

await BmAppIcon.change({ name: 'new_year' });          // { applied, pending }
await BmAppIcon.reset();                                // вернуть 'default'
```

| Метод | Описание |
|---|---|
| `isSupported()` | `{ value: boolean }`. Android: `false`, если в манифесте нет `AppIcon_*` alias |
| `getName()` | `{ value: string, pending: string \| null }`. Текущая иконка; `pending` только на Android |
| `getAvailableIcons()` | `{ icons: string[] }`. Все вшитые иконки, включая `default` |
| `change({ name, immediate? })` | Сменить иконку. `{ applied, pending }` |
| `reset({ immediate? })` | То же, что `change({ name: 'default' })` |

Коды ошибок: `UNSUPPORTED`, `UNKNOWN_ICON`, `NOT_ACTIVE` (только iOS), `FAILED`.

Перед вызовом `change` проверяйте имя через `getAvailableIcons()`: если сервер пришлёт иконку,
которой нет в этой версии приложения, придёт ошибка `UNKNOWN_ICON`. В этом случае оставляйте `default`.
