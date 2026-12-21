import { dateLabel, dateControl, state, money, modal, icon, escapeHtml as esc } from './shared.js';

const labels = { BOOKED: 'Запланирован', COMPLETED: 'Завершён', CANCELLED: 'Отменён' };

export function appointments(staff) {
  const heading = staff ? 'Журнал приёмов' : 'Мои записи';
  if (!staff && !state.session.patient) {
    return `<div class="panel empty"><h1>Мои записи</h1>
      <p>Войдите, чтобы посмотреть или отменить запись.</p>
      <button class="primary" data-action="login">Войти</button></div>`;
  }
  const visits = state.visits;
  const upcoming = visits.filter(v => v.status === 'BOOKED' && v.startsAt > state.schedule.now);
  const history = visits.filter(v => !upcoming.includes(v));
  return `<div class="page-title flex flex-wrap items-center justify-between gap-4">
      <h1>${heading}</h1>${staff ? dateControl(state.staffDate, true) :
        `<a class="primary" href="#book">${icon('plus')}Новая запись</a>`}
    </div>
    <div class="stack">
      ${!visits.length ? `<div class="panel empty">${icon('calendar-days')}
        <h2>${staff ? 'На эту дату записей нет' : 'У вас пока нет записей'}</h2></div>` : ''}
      ${staff ? visits.map(v => visitCard(v, true)).join('') :
        upcoming.reverse().map(v => visitCard(v, false)).join('') +
          (history.length ? '<h2>История</h2>' + history.map(v => visitCard(v, false)).join('') : '')}
    </div>`;
}

function visitCard(v, staff) {
  const past = v.startsAt <= state.schedule.now;
  const booked = v.status === 'BOOKED';
  const status = booked && past ? 'Время наступило' : labels[v.status];
  return `<article class="panel visit">
    <div>
      <div class="font-bold">${dateLabel(v.startsAt.slice(0, 10))} ${v.startsAt.slice(0, 4)}, ${v.startsAt.slice(11, 16)}</div>
      <span class="status ${v.status}">${status}</span>
    </div>
    <div class="grow">
      <h3>${esc(v.doctorName)}</h3>
      <p class="muted">${esc(v.treatmentName)} · ${money(v.fee)}</p>
      ${staff ? `<p class="mt-1">${esc(v.patient.name)} · ${esc(v.patient.phone)}</p>` : ''}
    </div>
    ${booked && staff && past ? `<button class="secondary" data-action="complete" data-id="${v.id}">Завершить</button>` : ''}
    ${booked && (staff || !past) ? `<button class="secondary danger" data-action="cancel" data-id="${v.id}">Отменить</button>` : ''}
  </article>`;
}

function assigned(id) {
  return state.schedule.doctors.map(item => item.doctor).filter(d => d.treatments.some(t => t.id === id));
}

export function catalog() {
  return `<div class="page-title flex flex-wrap items-center justify-between gap-4">
      <h1>Услуги клиники</h1>
      <button class="primary" data-action="offer">${icon('plus')}Добавить услугу</button>
    </div>
    <div class="stack">
      ${state.treatments.map(t => `<article class="panel visit">
        <div class="grow">
          <h3>${esc(t.name)} · ${money(t.fee)}</h3>
          <p class="muted">${assigned(t.id).map(d => esc(d.name)).join(', ')}</p>
        </div>
        <button class="secondary" data-action="offer" data-id="${t.id}">${icon('pencil')}Изменить</button>
        <button class="secondary danger" data-action="delete" aria-label="Удалить услугу ${esc(t.name)}" data-id="${t.id}">${icon('trash-2')}</button>
      </article>`).join('')}
    </div>`;
}

export function offer(id) {
  const t = state.treatments.find(item => item.id === id);
  const selected = assigned(id);
  modal(t ? 'Изменить услугу' : 'Новая услуга', `<form id="offer" data-id="${id || ''}" class="stack">
    <label>Название<input name="name" maxlength="80" minlength="2" required value="${esc(t?.name || '')}"></label>
    <label>Стоимость в сомах<input name="fee" required type="number" min="1" max="1000000" value="${t?.fee || ''}"></label>
    <fieldset>
      <legend>Врачи</legend>
      ${state.schedule.doctors.map(({ doctor }) => `<label class="check flex items-center gap-2 mt-2">
        <input type="checkbox" name="doctors" value="${doctor.id}" ${selected.includes(doctor) ? 'checked' : ''}>
        ${esc(doctor.name)}</label>`).join('')}
    </fieldset>
    <button class="primary">Сохранить</button>
  </form>`);
}

export function ask(action, id) {
  const title = { delete: 'Удалить услугу', cancel: 'Отменить запись', complete: 'Завершить приём' }[action];
  const item = action === 'delete' ? state.treatments.find(t => t.id === id) : state.visits.find(v => v.id === id);
  const summary = action === 'delete' ? esc(item.name) :
    `${esc(item.doctorName)}, ${dateLabel(item.startsAt.slice(0, 10))} в ${item.startsAt.slice(11, 16)}`;
  modal(title + '?', `<p>${summary}</p><p class="muted mt-2 mb-5">Это действие нельзя отменить.</p>
    <div class="flex gap-3">
      <button class="secondary" data-action="close">Назад</button>
      <button class="primary grow" data-action="apply-${action}" data-id="${id}">${title}</button>
    </div>`);
}
