import { $, api, state, dialog, icon, notify, escapeHtml as esc, shiftDate } from './shared.js';
import { login, account, authenticate } from './account.js';
import { home, doctorCards, prices, profile, entry, startBooking, bookingForm, confirmBooking, success } from './booking.js';
import { catalog, appointments, offer, ask } from './management.js';

const patientPages = { book: 'Онлайн-запись', visits: 'Мои записи', prices: 'Услуги и цены' };
const adminPages = { staff: 'Журнал приёмов', catalog: 'Услуги' };
const isAdmin = () => state.session.role === 'ADMIN';

function header() {
  const pages = isAdmin() ? adminPages : patientPages;
  $('nav').innerHTML = Object.entries(pages).map(([key, title]) =>
    `<a href="#${key}" ${state.page === key ? 'aria-current="page"' : ''}>${title}</a>`).join('');
  $('.brand').href = isAdmin() ? '#staff' : '#book';
  const name = isAdmin() ? 'Администратор' : state.session.patient?.name.split(' ')[0];
  $('.account').innerHTML = `<span class="city">${icon('map-pin')}Бишкек</span>
    <button class="user" data-action="${name ? 'account' : 'login'}">
      ${icon('user-round')}<span>${esc(name || 'Войти')}</span>
    </button>`;
  $('footer button').hidden = state.session.role !== 'GUEST';
  document.title = 'Denta - ' + pages[state.page];
}

function loadSchedule(date) {
  return api('schedule' + (date ? '?date=' + date : ''));
}

let generation = 0;
async function render({ date = state.date, staffDate = state.staffDate } = {}) {
  const current = ++generation;
  const hash = location.hash.slice(1);
  const pages = isAdmin() ? adminPages : patientPages;
  const page = Object.hasOwn(pages, hash) ? hash : Object.keys(pages)[0];
  const cards = $('.cards');
  if (cards) cards.inert = true;
  try {
    const schedule = await loadSchedule(date);
    if (current !== generation) return;
    const next = { schedule, date: schedule.date, page };
    if (page === 'staff') {
      next.staffDate = staffDate || schedule.now.slice(0, 10);
      next.visits = await api('admin/appointments?date=' + next.staffDate);
    } else if (page === 'visits') {
      next.visits = state.session.patient ? await api('appointments') : [];
    } else if (page === 'catalog') {
      next.treatments = await api('admin/treatments');
    }
    if (current !== generation) return;
    Object.assign(state, next);
    header();
    const views = { book: home, visits: () => appointments(false),
      staff: () => appointments(true), catalog, prices };
    $('#main').innerHTML = views[page]();
  } finally {
    if (cards && current === generation) cards.inert = false;
  }
}

async function navigate(page) {
  dialog.close();
  history.replaceState(null, '', '#' + page);
  await render();
}

function changeDate(date) {
  return render(isAdmin() ? { staffDate: date } : { date });
}

async function changeBookingDate(input) {
  const current = ++generation;
  const draft = state.draft;
  const form = input.form;
  const submit = form.querySelector('button');
  submit.disabled = true;
  try {
    const schedule = await loadSchedule(input.value);
    if (current !== generation || !dialog.open || draft !== state.draft || !input.isConnected) return;
    draft.treatmentId = Number(form.elements.treatment.value);
    state.schedule = schedule;
    state.date = schedule.date;
    bookingForm();
    if (state.page === 'book') $('#main').innerHTML = home();
  } catch (error) {
    if (current !== generation || !input.isConnected) return;
    input.value = state.date;
    submit.disabled = !entry(draft.id).slots.length;
    throw error;
  }
}

async function book() {
  const draft = state.draft;
  const { id, time, treatmentId } = draft;
  const { doctor } = entry(id);
  const date = state.schedule.date;
  const t = doctor.treatments.find(item => item.id === treatmentId);
  const edit = $('[data-action="edit-booking"]');
  edit.disabled = true;
  try {
    await api('appointments', 'POST', {
      doctorId: id, treatmentId, treatmentName: t.name, fee: t.fee,
      startsAt: date + 'T' + time
    });
  } catch (error) {
    edit.disabled = false;
    if (state.session.patient && dialog.open && draft === state.draft) {
      await render();
      if (dialog.open && draft === state.draft) bookingForm();
    }
    throw error;
  }
  if (dialog.open && draft === state.draft) success(doctor, date, time);
  else notify('Запись подтверждена. Подробности в разделе «Мои записи».');
  if (!state.draft || state.draft === draft) await render();
}

async function action(button) {
  const { action, time, treatment } = button.dataset;
  const id = Number(button.dataset.id);
  switch (action) {
    case 'filter':
      state.specialty = id;
      $('.filters [aria-pressed=true]').setAttribute('aria-pressed', 'false');
      button.setAttribute('aria-pressed', 'true');
      $('.cards').innerHTML = doctorCards();
      break;
    case 'prev': case 'next':
      await changeDate(shiftDate(isAdmin() ? state.staffDate : state.date, action === 'prev' ? -1 : 1));
      break;
    case 'profile': profile(id); break;
    case 'service': case 'book': startBooking(id, time, Number(treatment)); break;
    case 'edit-booking': bookingForm(); break;
    case 'confirm': await book(); break;
    case 'visits': await navigate('visits'); break;
    case 'account': account(); break;
    case 'login': case 'register': login(action); break;
    case 'staff': login('admin'); break;
    case 'logout':
      await api('logout', 'POST');
      location.replace('/');
      break;
    case 'offer': offer(id); break;
    case 'delete': case 'complete': case 'cancel': ask(action, id); break;
    case 'apply-delete':
      await api('admin/treatments/' + id, 'DELETE');
      dialog.close();
      await render();
      notify('Услуга удалена');
      break;
    case 'apply-complete': case 'apply-cancel':
      if (isAdmin()) {
        await api('admin/appointments/' + id, 'PATCH', {
          status: action === 'apply-cancel' ? 'CANCELLED' : 'COMPLETED'
        });
      } else {
        await api('appointments/' + id + '/cancel', 'POST');
      }
      dialog.close();
      await render();
      notify(action === 'apply-cancel' ? 'Запись отменена' : 'Приём завершён');
      break;
    case 'close': dialog.close(); break;
  }
}

async function submit(form) {
  const data = new FormData(form);
  if (form.id === 'auth') {
    await authenticate(form);
    if (isAdmin()) return navigate('staff');
    await render();
    if (state.draft) confirmBooking();
    else dialog.close();
  } else if (form.id === 'booking') {
    if (data.get('date') !== state.schedule.date || !data.get('time')) {
      throw new Error('Дождитесь загрузки расписания.');
    }
    state.draft.time = data.get('time');
    state.draft.treatmentId = Number(data.get('treatment'));
    if (state.session.patient) confirmBooking();
    else login('register');
  } else if (form.id === 'offer') {
    const id = form.dataset.id;
    await api('admin/treatments' + (id ? '/' + id : ''), id ? 'PUT' : 'POST', {
      name: data.get('name'), fee: Number(data.get('fee')), doctorIds: data.getAll('doctors').map(Number)
    });
    dialog.close();
    await render();
    notify('Услуга сохранена');
  }
}

async function run(task, trigger) {
  if (trigger) trigger.disabled = true;
  try {
    await task();
  } catch (error) {
    const message = error instanceof TypeError ? 'Не удалось загрузить данные. Обновите страницу.' : error.message;
    if (dialog.open) {
      $('.error').textContent = message;
      $('.error').hidden = false;
    } else {
      notify(message);
    }
    if (!state.schedule) $('#main').textContent = message;
  } finally {
    if (trigger) trigger.disabled = false;
  }
}

document.addEventListener('click', event => {
  const button = event.target.closest('button[data-action]');
  if (button) run(() => action(button), button);
  if (event.target.id === 'day' && event.target.showPicker) event.target.showPicker();
});
dialog.addEventListener('close', () => {
  state.draft = null;
  dialog.replaceChildren();
});
dialog.addEventListener('submit', event => {
  event.preventDefault();
  run(() => submit(event.target), event.submitter);
});
document.addEventListener('change', event => {
  const input = event.target;
  if (input.id === 'day' && input.value && input.validity.valid) run(() => changeDate(input.value));
  if (input.name === 'date' && input.value && input.validity.valid) {
    run(() => changeBookingDate(input));
  }
});
window.addEventListener('hashchange', () => {
  dialog.close();
  window.scrollTo(0, 0);
  run(render);
});
run(async () => {
  state.session = await api('session');
  await render();
});
