import { mkdir, copyFile, readFile, writeFile } from 'node:fs/promises';

const out = 'src/main/resources/static';
const licenses = 'src/main/resources/META-INF/licenses';
const font = 'node_modules/@fontsource-variable/manrope';
const lucide = 'node_modules/lucide-static';
await mkdir(out + '/fonts', { recursive: true });
for (const subset of ['latin', 'cyrillic']) {
  await copyFile(`${font}/files/manrope-${subset}-wght-normal.woff2`,
    `${out}/fonts/manrope-${subset}.woff2`);
}
await mkdir(licenses, { recursive: true });
await copyFile(font + '/LICENSE', licenses + '/manrope.txt');
await copyFile(lucide + '/LICENSE', licenses + '/lucide.txt');

const icons = [
  'calendar-days', 'calendar-check', 'calendar-plus', 'calendar-clock', 'clock', 'map-pin',
  'user-round', 'chevron-left', 'chevron-right', 'chevron-down', 'arrow-right', 'arrow-left',
  'info', 'briefcase-business', 'x', 'check', 'log-out', 'layout-grid', 'baby', 'smile',
  'scissors', 'list-filter', 'plus', 'pencil', 'trash-2', 'shield-check', 'circle-check',
  'phone', 'badge-check', 'receipt-text', 'users-round', 'lock-keyhole'
];
const symbols = await Promise.all(icons.map(async name => {
  const svg = await readFile(`${lucide}/icons/${name}.svg`, 'utf8');
  const body = svg.split(/<svg[^>]+>/)[1].split('</svg>')[0];
  return `<symbol id="${name}" viewBox="0 0 24 24">${body}</symbol>`;
}));
symbols.push(`<symbol id="tooth" viewBox="0 0 24 24">
  <path d="M12 4C9 2 6 2 4 5c-2 3 0 7 1 10s1 6 3 6 1-8 4-8 2 8 4 8 2-3 3-6 3-7 1-10c-2-3-5-3-8-1Zm0 0 2 1"/>
</symbol>`);
await writeFile(out + '/images/icons.svg',
  `<svg xmlns="http://www.w3.org/2000/svg">\n${symbols.join('\n')}\n</svg>\n`);
