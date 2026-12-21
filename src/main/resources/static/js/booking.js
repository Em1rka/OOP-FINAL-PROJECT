import { state, icon, modal, dateControl, dateLabel, escapeHtml as esc, money, today } from './shared.js';

const filters = [
  ['layout-grid', 'Все врачи'], ['tooth', 'Терапевт'], ['smile', 'Ортодонт'],
  ['baby', 'Детский стоматолог'], ['scissors', 'Хирург']
];

export function home() {
  return `<section class="hero">
    <div>
      <h1>Запись на приём</h1>
      <p>Выберите врача и удобное время для визита</p>
    </div>
    <svg class="waves" viewBox="0 0 820 220" preserveAspectRatio="none" aria-hidden="true">
      <path d="M0 240 Q174 205 280 93 T570 56 T850 12"/>
      <path d="M35 249 Q203 210 310 101 T600 64 T875 8"/>
      <path d="M140 260 Q290 102 500 179 T860 88"/>
    </svg>
    <img src="/images/booking.png" alt="" fetchpriority="high">
  </section>
  <div class="toolbar flex flex-wrap items-center justify-between gap-4">
    <div class="filters" role="group" aria-label="Специализация">
      ${filters.map(([symbol, title], id) => `<button data-action="filter" data-id="${id}"
        aria-pressed="${state.specialty === id}">${icon(symbol)}${title}</button>`).join('')}
    </div>
    ${dateControl(state.schedule.date)}
  </div>
  <section class="cards" aria-label="Приём у врачей" aria-live="polite">
    ${doctorCards()}
  </section>`;
}

export function doctorCards() {
  return state.schedule.doctors.filter(({ doctor }) => !state.specialty || doctor.id === state.specialty)
    .map(card).join('');
}

function card({ doctor: d, slots }) {
  const more = slots.length > 3;
  return `<article class="doctor">
    <div class="portrait p${d.id}">
      <button class="info" data-action="profile" data-id="${d.id}" aria-label="О враче - ${esc(d.name)}">${icon('info')}</button>
      <span class="experience">${icon('briefcase-business')}Стаж ${d.experience} лет</span>
    </div>
    <div class="doctor-copy">
      <h2><button data-action="profile" data-id="${d.id}">${esc(d.name)}</button></h2>
      <p class="specialty">${esc(d.specialty)}</p>
      <div class="available ${slots.length ? '' : 'full'}">${slots.length ? 'Свободное время' : 'Нет свободного времени'}</div>
      <div class="times">
        ${slots.slice(0, 3).map(time => `<button data-action="book" data-time="${time}" data-id="${d.id}">${time.slice(0, 5)}</button>`).join('')}
        ${more ? `<button class="more" data-action="book" data-id="${d.id}" aria-label="Ещё ${slots.length - 3} вариантов">+${slots.length - 3}</button>` : ''}
        ${!slots.length ? '<span class="muted text-sm">Попробуйте другую дату</span>' : ''}
      </div>
      <button class="primary w-full" data-action="book" data-id="${d.id}">
        ${slots.length ? 'Записаться' : 'Выбрать дату'}${icon('arrow-right')}
      </button>
    </div>
  </article>`;
}

export const entry = id => state.schedule.doctors.find(({ doctor }) => doctor.id === id);

export function doctorLine(d) {
  return `<div class="flex items-center gap-4">
    <div class="avatar p${d.id}"></div>
    <div><strong>${esc(d.name)}</strong><div class="muted text-sm">${esc(d.specialty)}</div></div>
  </div>`;
}

export function profile(id) {
  const { doctor: d } = entry(id);
  modal('О враче', `${doctorLine(d)}
    <p class="my-4 muted text-sm">Стаж ${d.experience} лет · Приём с ${d.firstHour}:00 до ${d.lastHour + 1}:00</p>
    <p class="leading-relaxed">${esc(d.bio)}</p>
    <div class="my-5">
    ${d.treatments.map(t => `<div class="row"><span>${esc(t.name)}</span><b>${money(t.fee)}</b></div>`).join('')}
    </div>
    <button class="primary w-full" data-action="book" data-id="${id}">Выбрать время${icon('arrow-right')}</button>`);
}

export function startBooking(id, time, treatmentId) {
  const { doctor: d } = entry(id);
  state.draft = { id, time, treatmentId: treatmentId || d.treatments[0].id };
  bookingForm();
}

export function bookingForm() {
  const draft = state.draft;
  const { doctor: d, slots } = entry(draft.id);
  const { date, lastDate } = state.schedule;
  if (!d.treatments.some(t => t.id === draft.treatmentId)) draft.treatmentId = d.treatments[0].id;
  if (!slots.includes(draft.time)) draft.time = null;
  modal('Запись на приём', `${doctorLine(d)}
    <form id="booking" class="stack mt-5">
      <label>Услуга
        <select name="treatment">${d.treatments.map(t => `<option value="${t.id}" ${draft.treatmentId === t.id ? 'selected' : ''}>${esc(t.name)} · ${money(t.fee)}</option>`).join('')}</select>
      </label>
      <label>Дата приёма<input type="date" name="date" required min="${today()}" max="${lastDate}" value="${date}"></label>
      <fieldset>
        <legend>Свободное время · Бишкек</legend>
        <div class="grid grid-cols-4 gap-2 mt-2">
          ${slots.map(time => `<label class="slot">
            <input type="radio" name="time" value="${time}" required ${time === draft.time ? 'checked' : ''}>
            <span>${time.slice(0, 5)}</span></label>`).join('')}
        </div>
        ${!slots.length ? '<p class="muted">На этот день нет мест. Выберите другую дату.</p>' : ''}
      </fieldset>
      <button class="primary" ${slots.length ? '' : 'disabled'}>Продолжить${icon('arrow-right')}</button>
    </form>`);
}

export function confirmBooking() {
  const { id, treatmentId, time } = state.draft;
  const { doctor: d, slots } = entry(id);
  const treatment = d.treatments.find(t => t.id === treatmentId);
  if (!slots.includes(time) || !treatment) {
    bookingForm();
    throw new Error('Расписание изменилось. Проверьте услугу и время.');
  }
  const patient = state.session.patient;
  modal('Проверьте запись', `${doctorLine(d)}
    <div class="my-5">
      <div class="row">Пациент<b>${esc(patient.name)}</b></div>
      <div class="row">Услуга<b>${esc(treatment.name)}</b></div>
      <div class="row">Время<b>${dateLabel(state.schedule.date)}, ${time.slice(0, 5)} · 1 час</b></div>
      <div class="row">К оплате в клинике<b>${money(treatment.fee)}</b></div>
    </div>
    <div class="flex gap-3">
      <button class="secondary" data-action="edit-booking">Изменить</button>
      <button class="primary grow" data-action="confirm">Подтвердить</button>
    </div>`);
}

export function success(doctor, date, time) {
  modal('Вы записаны!', `<div class="success">${icon('circle-check')}</div>
    <p class="my-5 text-center">${esc(doctor.name)} · ${dateLabel(date)}, ${time.slice(0, 5)}</p>
    <button class="primary w-full" data-action="visits">Мои записи${icon('arrow-right')}</button>`);
  state.draft = null;
}

export function prices() {
  const offers = new Map();
  for (const { doctor } of state.schedule.doctors) {
    for (const t of doctor.treatments) {
      if (!offers.has(t.id)) offers.set(t.id, { ...t, doctors: [] });
      offers.get(t.id).doctors.push(doctor);
    }
  }
  return `<h1 class="page-title">Услуги и цены</h1>
    <div class="stack">
      ${[...offers.values()].map(t => `<article class="panel">
        <div class="flex items-center justify-between gap-2 mb-4"><h2>${esc(t.name)}</h2><b class="whitespace-nowrap">${money(t.fee)}</b></div>
        <div class="flex flex-wrap gap-2">${t.doctors.map(d => `<button data-action="service" class="secondary" data-id="${d.id}" data-treatment="${t.id}">
          ${esc(d.name)}${icon('arrow-right')}</button>`).join('')}</div>
      </article>`).join('')}
    </div>`;
}
