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
  };
  for (const [name, data] of Object.entries(refused)) {
    it(name, async () => assertFails(setDoc(mine(as('aman')), data)));
  }
});

describe('everything outside sittings is closed', () => {
  it('even your own user document and other collections', async () => {
    const db = as('aman');
    await assertFails(setDoc(doc(db, 'users/aman'), { name: 'Aman' }));
    await assertFails(getDoc(doc(db, 'users/aman')));
    await assertFails(setDoc(doc(db, 'anything/else'), { a: 1 }));
  });
});
