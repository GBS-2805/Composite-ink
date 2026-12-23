const { test, before, after, beforeEach } = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const {
  initializeTestEnvironment,
  assertSucceeds,
  assertFails,
} = require('/usr/local/lib/node_modules/@firebase/rules-unit-testing');

const PROJECT_ID = 'gen-lang-client-0945614323';
let testEnv;

function validBoard(overrides = {}) {
  return {
    json: JSON.stringify({ id: 'b123', name: 'Hero Board', savedAt: 1000 }),
    name: 'Hero Board',
    savedAt: 1000,
    ...overrides,
  };
}

before(async () => {
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules: fs.readFileSync('firestore.rules', 'utf8'),
      host: '127.0.0.1',
      port: 8085,
    },
  });
});

beforeEach(async () => {
  await testEnv.clearFirestore();
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

test('unauthenticated users cannot read, list, create, or delete boards', async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().doc('users/alice/boards/b1').set(validBoard());
  });

  const anonDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(anonDb.doc('users/alice/boards/b1').get());
  await assertFails(anonDb.collection('users/alice/boards').get());
  await assertFails(anonDb.doc('users/alice/boards/b2').set(validBoard()));
  await assertFails(anonDb.doc('users/alice/boards/b1').delete());
});

test('owner can create, get, update, list, and delete their own boards', async () => {
  const aliceDb = testEnv.authenticatedContext('alice').firestore();
  const ref = aliceDb.doc('users/alice/boards/board_01-a');

  await assertSucceeds(ref.set(validBoard()));
  const snap = await assertSucceeds(ref.get());
  assert.equal(snap.data().name, 'Hero Board');

  await assertSucceeds(ref.update({ name: 'Updated Board', savedAt: 2000 }));
  const listSnap = await assertSucceeds(aliceDb.collection('users/alice/boards').get());
  assert.equal(listSnap.size, 1);

  await assertSucceeds(ref.delete());
});

test('another signed-in user cannot access alice boards', async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().doc('users/alice/boards/b1').set(validBoard());
  });

  const bobDb = testEnv.authenticatedContext('bob').firestore();
  await assertFails(bobDb.doc('users/alice/boards/b1').get());
  await assertFails(bobDb.collection('users/alice/boards').get());
  await assertFails(bobDb.doc('users/alice/boards/b2').set(validBoard()));
  await assertFails(bobDb.doc('users/alice/boards/b1').update({ name: 'Hijacked' }));
  await assertFails(bobDb.doc('users/alice/boards/b1').delete());
});

test('rejects invalid fields, extra fields, negative savedAt, oversized json, and bad ids', async () => {
  const aliceDb = testEnv.authenticatedContext('alice').firestore();

  await assertFails(aliceDb.doc('users/alice/boards/b1').set(validBoard({ extra: true })));
  await assertFails(aliceDb.doc('users/alice/boards/b2').set({ json: '{}', name: 'No time' }));
  await assertFails(aliceDb.doc('users/alice/boards/b3').set(validBoard({ savedAt: -1 })));
  await assertFails(aliceDb.doc('users/alice/boards/b4').set(validBoard({ name: '' })));
  await assertFails(aliceDb.doc('users/alice/boards/b5').set(validBoard({ json: 'a'.repeat(1000001) })));
  await assertFails(aliceDb.doc('users/alice/boards/bad$id').set(validBoard()));
});

test('default deny blocks other collections', async () => {
  const aliceDb = testEnv.authenticatedContext('alice').firestore();
  await assertFails(aliceDb.doc('public/item1').set({ ok: true }));
  await assertFails(aliceDb.doc('users/alice/private/secret').get());
});
