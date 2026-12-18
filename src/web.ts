import { WebPlugin } from '@capacitor/core';

import { DEFAULT_ICON } from './definitions';
import type { BmAppIconPlugin, ChangeIconResult, CurrentIconResult } from './definitions';

/** Browser has no launcher icon: report "unsupported" instead of throwing. */
export class BmAppIconWeb extends WebPlugin implements BmAppIconPlugin {
  async isSupported(): Promise<{ value: boolean }> {
    return { value: false };
  }

  async getName(): Promise<CurrentIconResult> {
    return { value: DEFAULT_ICON, pending: null };
  }

  async getAvailableIcons(): Promise<{ icons: string[] }> {
    return { icons: [DEFAULT_ICON] };
  }

  async change(): Promise<ChangeIconResult> {
    throw this.unavailable('Changing the app icon is not available on web.');
  }

  async reset(): Promise<ChangeIconResult> {
    throw this.unavailable('Changing the app icon is not available on web.');
  }
}
