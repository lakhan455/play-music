import {copyFile} from 'node:fs/promises';
await copyFile(new URL('../../../web/jamendo.mjs',import.meta.url),new URL('../dist/jamendo-core.mjs',import.meta.url));
