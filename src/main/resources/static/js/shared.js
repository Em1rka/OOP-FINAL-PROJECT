export const $ = selector => document.querySelector(selector);
export const dialog = $('dialog');

export const state = {
  session: null, schedule: null, specialty: 0, date: '', page: 'book',
  staffDate: '', treatments: [], visits: [], draft: null
};

export const icon = name =>
  `<svg class="icon" aria-hidden="true"><use href="/images/icons.svg#${name}"/></svg>`;
export const escapeHtml = value => String(value).replace(/[&<>"']/g, char =>
  ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' })[char]);
export const money = fee => fee.toLocaleString('ru-RU') + ' сом';
export const today = () => state.schedule.now.slice(0, 10);
export const dateLabel = date => new Date(date + 'T12:00:00').toLocaleDateString('ru-RU',
  { day: 'numeric', month: 'long' });
export function shiftDate(date, days) {
  const time = new Date(date + 'T00:00:00Z');
  time.setUTCDate(time.getUTCDate() + days);
  return time.toISOString().slice(0, 10);
}
export function dateControl(date, staff = false) {
  const min = staff ? '1900-01-01' : today();
  const max = staff ? '9999-12-31' : state.schedule.lastDate;
  const relative = date === today() ? 'Сегодня' : date === shiftDate(today(), 1) ? 'Завтра' :
    new Date(date + 'T12:00:00').toLocaleDateString('ru-RU', { weekday: 'short' });
  return `<div class="date-control">
    <button aria-label="Предыдущий день" data-action="prev" ${date <= min ? 'disabled' : ''}>${icon('chevron-left')}</button>
    <label>${icon('calendar-days')} ${relative}, ${dateLabel(date)}${staff ? ' ' + date.slice(0, 4) : ''}
      <input type="date" aria-label="Дата приёма" id="day" min="${min}" max="${max}" value="${date}">
    </label>
    <button aria-label="Следующий день" data-action="next" ${date >= max ? 'disabled' : ''}>${icon('chevron-right')}</button>
  </div>`;
}

export function modal(title, content) {
  dialog.innerHTML = `<div class="flex items-center justify-between gap-2 mb-5">
    <h2 id="dialog-title">${title}</h2>
    <button class="round" aria-label="Закрыть" data-action="close">${icon('x')}</button>
  </div>${content}<p role="alert" class="error" hidden></p>`;
  if (!dialog.open) dialog.showModal();
  dialog.scrollTop = 0;
  dialog.querySelector('input:not([type=hidden]), select, .primary')?.focus({ preventScroll: true });
}

let toastTimeout;
export function notify(message) {
  $('#toast').textContent = message;
  $('#toast').hidden = false;
  clearTimeout(toastTimeout);
  toastTimeout = setTimeout(() => $('#toast').hidden = true, 4200);
}

export async function api(path, method = 'GET', data) {
  const headers = {};
  if (method !== 'GET') headers['X-CSRF-TOKEN'] = state.session.csrf;
  let body;
  if (data instanceof URLSearchParams) {
    body = data;
  } else if (data) {
    headers['Content-Type'] = 'application/json';
    body = JSON.stringify(data);
  }
  const response = await fetch('/api/' + path, { method, body, headers });
  const result = response.headers.get('content-type')?.includes('application/json')
    ? await response.json() : null;
  if (response.ok) return result;
  if (response.status === 401 && path === 'login') throw new Error('Неверный логин или пароль.');
  if (response.status === 401 || response.status === 403) {
    state.session = await api('session');
    throw new Error('Доступ закрыт или сеанс истёк. Обновите страницу и войдите заново.');
  }
  throw new Error(result?.message || 'Не удалось выполнить запрос. Попробуйте ещё раз.');
}
