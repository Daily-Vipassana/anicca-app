// Tests for firestore.rules, run on the local Firestore emulator by scripts/test-rules.sh.
import { readFileSync } from 'node:fs';
import { after, before, beforeEach, describe, it } from 'node:test';
import { assertFails, assertSucceeds, initializeTestEnvironment } from '@firebase/rules-unit-testing';
import { deleteDoc, doc, getDoc, getDocs, collection, setDoc } from 'firebase/firestore';

let env;

const sitting = (overrides = {}) => ({
  startedAtMs: 1765692000000,
  timeSatSeconds: 3600,
  source: 'player',
  startWithAnapana: true,
  createdAtMs: 1765692000000,
  updatedAtMs: 1765692000000,
  ...overrides,
});

const as = (uid) => env.authenticatedContext(uid).firestore();
const signedOut = () => env.unauthenticatedContext().firestore();
const mine = (db, id = 's1') => doc(db, 'users/aman/sittings', id);

before(async () => {
  env = await initializeTestEnvironment({
    projectId: 'demo-anicca',
    firestore: { rules: readFileSync(new URL('../../firestore.rules', import.meta.url), 'utf8') },
  });
});

beforeEach(async () => env.clearFirestore());

after(async () => env.cleanup());

describe('your own sittings', () => {
  it('you can save, read, list, edit and delete them', async () => {
    const db = as('aman');
    await assertSucceeds(setDoc(mine(db), sitting()));
    await assertSucceeds(getDoc(mine(db)));
    await assertSucceeds(getDocs(collection(db, 'users/aman/sittings')));
    await assertSucceeds(setDoc(mine(db), sitting({ timeSatSeconds: 4500 })));
    await assertSucceeds(deleteDoc(mine(db)));
  });

  it('a sitting added by hand may leave out the Anapana choice or set it to null', async () => {
    const db = as('aman');
    const { startWithAnapana, ...noChoice } = sitting({ source: 'manual' });
    await assertSucceeds(setDoc(mine(db, 'a'), noChoice));
    await assertSucceeds(setDoc(mine(db, 'b'), sitting({ source: 'manual', startWithAnapana: null })));
  });

  it('a timed sitting may store the seconds sat in each part', async () => {
    const db = as('aman');
    await assertSucceeds(setDoc(mine(db, 'a'), sitting({ anapanaSeconds: 600, vipassanaSeconds: 2700, mettaSeconds: 300 })));
    await assertSucceeds(setDoc(mine(db, 'b'), sitting({ startWithAnapana: false, vipassanaSeconds: 3300, mettaSeconds: 0 })));
  });

  it('a timed sitting may store whether it had no skips', async () => {
    const db = as('aman');
    await assertSucceeds(setDoc(mine(db, 'a'), sitting({ noSkips: true })));
    await assertSucceeds(setDoc(mine(db, 'b'), sitting({ noSkips: false })));
  });

  it('a sitting may have a name and a note, or neither', async () => {
    const db = as('aman');
    await assertSucceeds(setDoc(mine(db, 'a'), sitting({ name: 'Morning by the lake', note: 'Calm' })));
    await assertSucceeds(setDoc(mine(db, 'b'), sitting({ name: 'n'.repeat(60), note: 'n'.repeat(2000) })));
    await assertSucceeds(setDoc(mine(db, 'c'), sitting()));
  });
});

describe("someone else's sittings", () => {
  beforeEach(async () => {
    await env.withSecurityRulesDisabled(async (ctx) => setDoc(doc(ctx.firestore(), 'users/aman/sittings/s1'), sitting()));
  });

  it('another account cannot read, list, change or delete them', async () => {
    const db = as('someone-else');
    await assertFails(getDoc(mine(db)));
    await assertFails(getDocs(collection(db, 'users/aman/sittings')));
    await assertFails(setDoc(mine(db), sitting()));
    await assertFails(setDoc(mine(db, 'new'), sitting()));
    await assertFails(deleteDoc(mine(db)));
  });

  it('signed out, nothing can be read or written', async () => {
    const db = signedOut();
    await assertFails(getDoc(mine(db)));
    await assertFails(setDoc(mine(db, 'new'), sitting()));
    await assertFails(deleteDoc(mine(db)));
  });
});

describe('bad sittings are refused', () => {
  const refused = {
    'an unknown field': sitting({ extra: 'x' }),
    'a missing time sat': (({ timeSatSeconds, ...rest }) => rest)(sitting()),
    'time sat as text': sitting({ timeSatSeconds: '3600' }),
    'negative time sat': sitting({ timeSatSeconds: -1 }),
    'more than a day of time sat': sitting({ timeSatSeconds: 86401 }),
    'part seconds as text': sitting({ vipassanaSeconds: '2700' }),
    'negative part seconds': sitting({ anapanaSeconds: -1 }),
    'more than a day in one part': sitting({ mettaSeconds: 86401 }),
    'an unknown source': sitting({ source: 'hacked' }),
    'an Anapana choice that is not true or false': sitting({ startWithAnapana: 'yes' }),
    'a start time of zero': sitting({ startedAtMs: 0 }),
    'no skips as text': sitting({ noSkips: 'yes' }),
    'a name of 61 characters': sitting({ name: 'n'.repeat(61) }),
    'a note of 2001 characters': sitting({ note: 'n'.repeat(2001) }),
    'a name that is a number': sitting({ name: 42 }),
    'an empty name': sitting({ name: '' }),
    'an empty note': sitting({ note: '' }),
  };
  for (const [name, data] of Object.entries(refused)) {
    it(name, async () => assertFails(setDoc(mine(as('aman')), data)));
  }
});

describe('your own settings', () => {
  const settings = (overrides = {}) => ({
    nav_tips_seen: true,
    morning_enabled: true,
    morning_minute_of_day: 360,
    evening_enabled: false,
    evening_minute_of_day: 1200,
    sit_start_with_anapana: true,
    theme_mode: 'dark',
    language: 'hi',
    ...overrides,
  });

  it('you can save, read, change and delete them', async () => {
    const db = as('aman');
    await assertSucceeds(setDoc(doc(db, 'users/aman'), settings()));
    await assertSucceeds(getDoc(doc(db, 'users/aman')));
    await assertSucceeds(setDoc(doc(db, 'users/aman'), { theme_mode: 'light' }, { merge: true }));
    await assertSucceeds(deleteDoc(doc(db, 'users/aman')));
  });

  it('the minutes of each part may be 5 to 180', async () => {
    const db = as('aman');
    await assertSucceeds(setDoc(doc(db, 'users/aman'), settings({ sit_anapana_minutes: 5, sit_vipassana_minutes: 180, sit_metta_minutes: 5 })));
    await assertSucceeds(setDoc(doc(db, 'users/aman'), settings({ sit_anapana_minutes: 180, sit_vipassana_minutes: 5, sit_metta_minutes: 180 })));
  });

  it('every setting may be left out', async () => {
    await assertSucceeds(setDoc(doc(as('aman'), 'users/aman'), {}));
  });

  it('another account cannot read, change or delete them', async () => {
    await env.withSecurityRulesDisabled(async (ctx) => setDoc(doc(ctx.firestore(), 'users/aman'), settings()));
    const db = as('someone-else');
    await assertFails(getDoc(doc(db, 'users/aman')));
    await assertFails(setDoc(doc(db, 'users/aman'), settings()));
    await assertFails(deleteDoc(doc(db, 'users/aman')));
  });

  it('signed out, nothing is allowed', async () => {
    await assertFails(getDoc(doc(signedOut(), 'users/aman')));
    await assertFails(setDoc(doc(signedOut(), 'users/aman'), settings()));
  });

  const bad = [
    ['an unknown field', { name: 'Aman' }],
    ['a switch that is not true or false', { morning_enabled: 'yes' }],
    ['a time that is not a number', { morning_minute_of_day: '6:00' }],
    ['a time past midnight', { evening_minute_of_day: 1440 }],
    ['a negative time', { morning_minute_of_day: -1 }],
    ['an unknown theme', { theme_mode: 'blue' }],
    ...['sit_anapana_minutes', 'sit_vipassana_minutes', 'sit_metta_minutes'].flatMap((name) => [
      [`${name} of 0`, { [name]: 0 }],
      [`${name} of 200`, { [name]: 200 }],
      [`${name} as text`, { [name]: '10' }],
    ]),
    ['an unknown language', { language: 'klingon' }],
  ];
  for (const [what, fields] of bad) {
    it(`refuses ${what}`, async () => {
      await assertFails(setDoc(doc(as('aman'), 'users/aman'), settings(fields)));
    });
  }
});

describe('everything else is closed', () => {
  it('other collections', async () => {
    await assertFails(setDoc(doc(as('aman'), 'anything/else'), { a: 1 }));
  });
});
