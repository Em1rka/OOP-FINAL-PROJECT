import test from 'node:test';
import assert from 'node:assert/strict';
import { randomUUID } from 'node:crypto';
import { spawn } from 'node:child_process';
import { once } from 'node:events';
import { mkdtemp, rm } from 'node:fs/promises';
import { tmpdir } from 'node:os';
import { join, resolve } from 'node:path';
import { chromium } from 'playwright';

async function clinic(t) {
  const cwd = await mkdtemp(join(tmpdir(), 'denta-'));
  const adminPassword = randomUUID();
  const app = spawn('java', ['-jar', resolve('target/denta-1.0.0.jar'),
    '--server.port=0', '--server.address=127.0.0.1', '--spring.datasource.url=jdbc:h2:mem:browser'],
  { cwd, windowsHide: true, env: { ...process.env, DENTA_ADMIN_PASSWORD: adminPassword } });
  t.after(async () => {
    if (app.exitCode === null && app.signalCode === null) {
      const closed = once(app, 'close');
      app.kill();
      await closed;
    }
    await rm(cwd, { recursive: true, force: true });
  });
  const port = await new Promise((resolvePort, reject) => {
    app.on('error', reject);
    app.on('exit', () => reject(new Error('Build the JAR with mvnw verify first.')));
    app.stdout.on('data', bytes => {
      const match = /Tomcat started on port (\d+)/.exec(bytes.toString());
      if (match) resolvePort(match[1]);
    });
  });
  return { base: 'http://127.0.0.1:' + port, adminPassword };
}

async function holdResponse(page, url) {
  const ready = Promise.withResolvers();
  const gate = Promise.withResolvers();
  const sent = Promise.withResolvers();
  await page.route(url, async route => {
    const response = await route.fetch();
    ready.resolve(response.status());
    await gate.promise;
    await route.fulfill({ response });
    sent.resolve();
  }, { times: 1 });
  return { ready: ready.promise, release: async () => { gate.resolve(); await sent.promise; } };
}

test('booking journey with out-of-order responses', { timeout: 60000 }, async t => {
  const { base, adminPassword } = await clinic(t);
  const browser = await chromium.launch();
  t.after(() => browser.close());
  const page = await browser.newPage({ viewport: { width: 390, height: 844 } });
  page.setDefaultTimeout(6000);
  const errors = [];
  page.on('pageerror', error => errors.push(error.message));
  await page.goto(base);
  await page.waitForSelector('.doctor');
  assert.equal(await page.title(), 'Denta - Онлайн-запись');
  assert.equal(await page.locator('.brand').innerText(), 'Denta');
  assert.equal(await page.locator('footer span').first().innerText(), '© Denta · Учебная клиника');
  assert.equal(await page.locator('.doctor').count(), 4);
  const dates = await page.evaluate(async () => {
    const { state, shiftDate } = await import('/js/shared.js');
    return [1, 2, 3, 4].map(n => shiftDate(state.schedule.date, n));
  });

  for (const [selector, earlier, later] of [
    ['#day', dates[0], dates[1]], ['#booking input[type=date]', dates[2], dates[3]]
  ]) {
    await t.test('newest date wins for ' + selector, async () => {
      const held = await holdResponse(page, base + '/api/schedule?date=' + earlier);
      await page.fill(selector, earlier);
      assert.equal(await held.ready, 200);
      await page.fill(selector, later);
      await page.waitForFunction(async value =>
        (await import('/js/shared.js')).state.schedule.date === value, later);
      await held.release();
      await page.waitForLoadState('networkidle');
      assert.equal(await page.inputValue(selector), later);
      assert.equal(await page.evaluate(async () => (await import('/js/shared.js')).state.schedule.date), later);
      if (selector === '#day') await page.locator('[data-time]').first().click();
    });
  }

  await t.test('closing confirmation during POST still shows the committed visit', async () => {
    await page.locator('.slot').first().click();
    await page.click('#booking button');
    await page.fill('[name=name]', 'Тестовый пациент');
    await page.fill('[name=phone]', '+996000000099');
    await page.fill('[name=password]', randomUUID());
    await page.click('#auth button');
    const held = await holdResponse(page, base + '/api/appointments');
    await page.click('[data-action=confirm]');
    assert.equal(await held.ready, 201);
    await page.keyboard.press('Escape');
    await page.waitForSelector('dialog', { state: 'hidden' });
    await held.release();
    await page.waitForSelector('#toast');
    assert.match(await page.textContent('#toast'), /подтверждена/);
    await page.click('[href="#visits"]');
    await page.waitForSelector('.BOOKED');
    assert.equal(await page.locator('.BOOKED').count(), 1);
  });

  await t.test('staff can cancel, patient sees the new status', async () => {
    const admin = await browser.newPage();
    admin.setDefaultTimeout(6000);
    await admin.goto(base);
    await admin.click('[data-action=staff]');
    await admin.fill('[name=password]', adminPassword);
    await admin.click('#auth button');
    await admin.waitForSelector('[href="#catalog"]');
    await admin.fill('#day', dates[3]);
    await admin.click('[data-action=cancel]');
    await admin.click('[data-action=apply-cancel]');
    await admin.waitForSelector('.CANCELLED');
    await page.reload();
    await page.waitForSelector('.CANCELLED');
  });
  assert.deepEqual(errors, []);
});
