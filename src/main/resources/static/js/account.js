import { api, state, modal, icon, escapeHtml as esc } from './shared.js';

export function login(mode = 'login') {
  const admin = mode === 'admin';
  const register = mode === 'register';
  const title = admin ? 'Вход для сотрудников' : register ? 'Создать аккаунт' : 'Вход для пациентов';
  modal(title, `<form id="auth" class="stack" data-mode="${mode}">
    ${register ? '<label>Имя и фамилия<input name="name" autocomplete="name" maxlength="80" required placeholder="Имя Фамилия"></label>' : ''}
    ${admin ? '<label>Логин<input name="phone" autocomplete="username" readonly value="admin"></label>' :
      '<label>Номер телефона<input name="phone" type="tel" autocomplete="username" placeholder="+996 700 000 000" required maxlength="22"></label>'}
    <label>Пароль<input name="password" type="password" autocomplete="${register ? 'new-password' : 'current-password'}"
      required ${register ? 'minlength="8" placeholder="Не менее 8 символов"' : ''}></label>
    <button class="primary">${register ? 'Зарегистрироваться' : 'Войти'}${icon('arrow-right')}</button>
    ${admin ? '' : `<button type="button" class="link" data-action="${register ? 'login' : 'register'}">
      ${register ? 'Уже есть аккаунт? Войти' : 'Впервые у нас? Создать аккаунт'}</button>`}
  </form>`);
}

export async function authenticate(form) {
  const mode = form.dataset.mode;
  const data = new FormData(form);
  const password = data.get('password');
  let phone = data.get('phone').trim();
  if (mode !== 'admin') {
    phone = phone.replace(/[\s()-]/g, '');
    if (/^0?\d{9}$/.test(phone)) phone = '+996' + phone.slice(-9);
    if (/^996\d{9}$/.test(phone)) phone = '+' + phone;
    if (!/^\+996\d{9}$/.test(phone)) throw new Error('Введите номер телефона в формате +996 700 000 000.');
  }
  if (mode === 'register') {
    await api('register', 'POST', { name: data.get('name'), phone, password });
  }
  await api('login', 'POST', new URLSearchParams({ username: phone, password }));
  state.session = await api('session');
}

export function account() {
  const patient = state.session.patient;
  modal('Мой профиль', `<div class="stack">
    <strong>${patient ? esc(patient.name) : 'Администратор'}</strong>
    ${patient ? `<span>${esc(patient.phone)}</span>` : ''}
    <button class="secondary" data-action="logout">${icon('log-out')}Выйти из аккаунта</button>
  </div>`);
}
