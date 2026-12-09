const { test, before, after, beforeEach } = require('node:test');
const fs = require('node:fs');
const {
  initializeTestEnvironment,
  assertSucceeds,
  assertFails,
} = require('@firebase/rules-unit-testing');

const PROJECT_ID = 'demo-no-project';
const DB_ID = 'ai-studio-android-229a0676-b872-409f-90be-cd6479fc4e22';

let testEnv;

function validRoom(userId, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId,
    name: 'اتاق شوالیه ۱',
    createdAt: now,
    updatedAt: now,
    level: 1,
    exp: 0,
    statPoints: 0,
    vitalityPts: 0,
    strengthPts: 0,
    shadowPts: 0,
    soulShards: 150,
    potions: 2,
    swordUpgrade: 0,
    armorUpgrade: 0,
    shadowCapacityLevel: 0,
    shadowPowerLevel: 0,
    bestTowerFloor: 0,
    activeRelic: '',
    unlockedRelics: [],
    equippedTrinket: '',
    unlockedTrinkets: [],
    clearedStages: [],
    openedChests: [],
    claimedContracts: [],
    capturedShadows: {},
    introSeen: false,
    endingSeen: false,
    ...overrides,
  };
}

function getDb(context) {
  return context.firestore({ databaseId: DB_ID });
}

before(async () => {
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      host: '127.0.0.1',
      port: 8085,
      rules: fs.readFileSync('firestore.rules', 'utf8'),
    },
  });
});

beforeEach(async () => {
  await testEnv.clearFirestore();
});

after(async () => {
  await testEnv.cleanup();
});

test('unauthenticated users cannot read or write rooms', async () => {
  const unauth = testEnv.unauthenticatedContext();
  const db = getDb(unauth);
  await assertFails(db.doc('users/alice/rooms/room_1').get());
  await assertFails(db.collection('users/alice/rooms').get());
  await assertFails(db.doc('users/alice/rooms/room_1').set(validRoom('alice')));
});

test('owner can create, read, list, rename, update progress, and delete room', async () => {
  const alice = testEnv.authenticatedContext('alice');
  const db = getDb(alice);
  const ref = db.doc('users/alice/rooms/room_alpha1');

  await assertSucceeds(ref.set(validRoom('alice')));
  await assertSucceeds(ref.get());
  await assertSucceeds(db.collection('users/alice/rooms').get());

  await assertSucceeds(ref.update({
    name: 'نبرد پانگه‌آ',
    level: 5,
    soulShards: 820,
    unlockedTrinkets: ['IRON_WARD'],
    equippedTrinket: 'IRON_WARD',
    capturedShadows: { FOOTMAN: 3, SHAMAN: 1 },
    updatedAt: new Date(Date.now() - 500),
  }));

  await assertSucceeds(ref.delete());
});

test('cross-user read, list, create, update, and delete are denied', async () => {
  const alice = testEnv.authenticatedContext('alice');
  const bob = testEnv.authenticatedContext('bob');
  const aliceRef = getDb(alice).doc('users/alice/rooms/room_1');
  await assertSucceeds(aliceRef.set(validRoom('alice')));

  const bobDb = getDb(bob);
  await assertFails(bobDb.doc('users/alice/rooms/room_1').get());
  await assertFails(bobDb.collection('users/alice/rooms').get());
  await assertFails(bobDb.doc('users/alice/rooms/room_2').set(validRoom('bob')));
  await assertFails(bobDb.doc('users/alice/rooms/room_1').update({ name: 'hacked' }));
  await assertFails(bobDb.doc('users/alice/rooms/room_1').delete());
});

test('immutable createdAt and userId cannot be altered on update', async () => {
  const alice = testEnv.authenticatedContext('alice');
  const db = getDb(alice);
  const ref = db.doc('users/alice/rooms/room_1');
  await assertSucceeds(ref.set(validRoom('alice')));

  await assertFails(ref.update({
    userId: 'bob',
    updatedAt: new Date(Date.now() - 500),
  }));
  await assertFails(ref.update({
    createdAt: new Date(Date.now() - 999999),
    updatedAt: new Date(Date.now() - 500),
  }));
});

test('ghost fields, extra id field, future timestamps, empty/long names, negative stats, and bad IDs are denied', async () => {
  const alice = testEnv.authenticatedContext('alice');
  const db = getDb(alice);

  await assertFails(db.doc('users/alice/rooms/r1').set(validRoom('alice', { id: 'r1' })));
  await assertFails(db.doc('users/alice/rooms/r2').set(validRoom('alice', { cheat: true })));
  await assertFails(db.doc('users/alice/rooms/r3').set(validRoom('alice', { name: '' })));
  await assertFails(db.doc('users/alice/rooms/r4').set(validRoom('alice', { name: 'a'.repeat(33) })));
  await assertFails(db.doc('users/alice/rooms/r5').set(validRoom('alice', { soulShards: -10 })));
  await assertFails(db.doc('users/alice/rooms/r6').set(validRoom('alice', {
    updatedAt: new Date(Date.now() + 600000),
  })));
  await assertFails(db.doc('users/alice/rooms/room.bad').set(validRoom('alice')));
});
