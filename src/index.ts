import { registerPlugin } from '@capacitor/core';

import type { BmAppIconPlugin } from './definitions';

const BmAppIcon = registerPlugin<BmAppIconPlugin>('BmAppIcon', {
  web: () => import('./web').then((m) => new m.BmAppIconWeb()),
});

export * from './definitions';
export { BmAppIcon };
