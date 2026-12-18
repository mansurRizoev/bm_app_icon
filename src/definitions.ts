/**
 * Name of the primary (default) icon. Passing it to `change()` restores the
 * standard MyBabilon icon.
 */
export const DEFAULT_ICON = 'default';

export interface ChangeIconOptions {
  /**
   * Icon name, the same on both platforms:
   * - iOS: name of the alternate `.appiconset` (e.g. `new_year`);
   * - Android: suffix of the `<activity-alias android:name=".AppIcon_<name>">`.
   * Use `'default'` for the standard icon.
   */
  name: string;

  /**
   * Android only. By default the icon is switched when the app goes to the
   * background, because some launchers close the app or briefly lose the
   * home-screen shortcut while the switch happens.
   * `true` switches right away. Ignored on iOS (always immediate).
   * @default false
   */
  immediate?: boolean;
}

export interface ResetIconOptions {
  /** See {@link ChangeIconOptions.immediate}. */
  immediate?: boolean;
}

export interface ChangeIconResult {
  /** `true` if the icon is already changed on the device. */
  applied: boolean;
  /** `true` if the change is scheduled (Android, applied on background). */
  pending: boolean;
}

export interface CurrentIconResult {
  /** Icon currently shown on the home screen (`'default'` for the standard one). */
  value: string;
  /** Android only: icon waiting to be applied when the app goes to background. */
  pending: string | null;
}

export interface BmAppIconPlugin {
  /**
   * Whether the device and the app build support changing the icon.
   * On Android it is `false` when no `AppIcon_*` aliases are declared.
   */
  isSupported(): Promise<{ value: boolean }>;

  /** Current icon name (and the pending one on Android). */
  getName(): Promise<CurrentIconResult>;

  /** All icon names bundled into the app, including `'default'`. */
  getAvailableIcons(): Promise<{ icons: string[] }>;

  /**
   * Switch the icon. Does nothing (and on iOS shows no system alert) when the
   * requested icon is already active.
   *
   * iOS: must be called while the app is in the foreground; iOS shows its own
   * "You have changed the icon" alert, this cannot be disabled.
   *
   * Rejects with codes: `UNSUPPORTED`, `UNKNOWN_ICON`, `NOT_ACTIVE` (iOS),
   * `FAILED`.
   */
  change(options: ChangeIconOptions): Promise<ChangeIconResult>;

  /** Same as `change({ name: 'default' })`. */
  reset(options?: ResetIconOptions): Promise<ChangeIconResult>;
}
