const { test, describe, before, after, beforeEach } = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const {
  initializeTestEnvironment,
  assertSucceeds,
  assertFails,
} = require('/usr/local/lib/node_modules/@firebase/rules-unit-testing');

const PROJECT_ID = 'demo-no-project';
const RULES_PATH = path.resolve(__dirname, 'firestore.rules');
const HOST = '127.0.0.1';
const PORT = 8085;

const pastTime = (offsetMs = 2000) => new Date(Date.now() - offsetMs);
const futureTime = (offsetMs = 120_000) => new Date(Date.now() + offsetMs);

function validProfile(overrides = {}) {
  return {
    displayName: 'Alice Vibe',
    email: 'alice@example.com',
    createdAt: pastTime(5000),
    updatedAt: pastTime(1000),
    ...overrides,
  };
}

function validFriend(overrides = {}) {
  return {
    displayName: 'Maya',
    handle: '@maya.raw',
    initials: 'MR',
    currentMood: 'CHILL',
    lastActiveLabel: '2m ago',
    createdAt: pastTime(5000),
    ...overrides,
  };
}

function validSquad(overrides = {}) {
  const now = Date.now();
  return {
    name: 'Midnight Crew',
    memberIds: ['user_you', 'friend_maya', 'friend_aarav'],
    snappedTodayMemberIds: ['friend_maya', 'friend_aarav'],
    streakDays: 19,
    streakExpiresAtMillis: now + 3600_000,
    freezesRemaining: 1,
    freezeActiveUntilMillis: 0,
    createdAt: pastTime(5000),
    updatedAt: pastTime(1000),
    ...overrides,
  };
}

function validMessage(overrides = {}) {
  return {
    conversationId: 'friend_maya',
    senderId: 'user_you',
    type: 'PHOTO',
    mediaKey: 'night_cafe',
    voiceDurationSec: 0,
    caption: 'Rooftop vibes',
    mood: 'HYPE',
    opened: false,
    autoDeleted: false,
    realMoment: false,
    createdAtMillis: Date.now() - 1000,
    createdAt: pastTime(5000),
    updatedAt: pastTime(1000),
    ...overrides,
  };
}

function validStory(overrides = {}) {
  const now = Date.now();
  return {
    authorId: 'user_you',
    mediaKey: 'park_sunset',
    caption: 'Golden hour',
    mood: 'HYPE',
    createdAtMillis: now - 1000,
    expiresAtMillis: now + 86_400_000,
    viewed: false,
    realMoment: true,
    createdAt: pastTime(5000),
    updatedAt: pastTime(1000),
    ...overrides,
  };
}

function validCapsule(overrides = {}) {
  const now = Date.now();
  return {
    authorId: 'user_you',
    title: 'Rooftop Throwback',
    mediaKey: 'rooftop_jam',
    mood: 'DESI_SWAG',
    createdAtMillis: now - 1000,
    unlockAtMillis: now + 7_200_000,
    unlocked: false,
    recipientSummary: 'Midnight Crew',
    createdAt: pastTime(5000),
    updatedAt: pastTime(1000),
    ...overrides,
  };
}

function validZone(overrides = {}) {
  return {
    label: 'Coffee Spot',
    zoneType: 'COFFEE',
    normX: 0.28,
    normY: 0.34,
    radiusFactor: 0.21,
    activeMood: 'CHILL',
    friendIds: ['user_you', 'friend_maya'],
    expiresAtMillis: Date.now() + 7_200_000,
    subtitle: 'Quiet corner tables',
    updatedAt: pastTime(1000),
    ...overrides,
  };
}

function validPrefs(overrides = {}) {
  return {
    activeMood: 'HYPE',
    ghostMode: false,
    blurShieldAlwaysOn: true,
    autoExpireZone: true,
    realMomentAlerts: true,
    myZoneId: 'zone_coffee',
    realMomentCompletedToday: false,
    promptIndex: 0,
    updatedAt: pastTime(1000),
    ...overrides,
  };
}

describe('VibeSnap Firestore Security Rules', () => {
  let testEnv;

  before(async () => {
    const rules = fs.readFileSync(RULES_PATH, 'utf8');
    testEnv = await initializeTestEnvironment({
      projectId: PROJECT_ID,
      firestore: { rules, host: HOST, port: PORT },
    });
  });

  after(async () => {
    if (testEnv) {
      await testEnv.cleanup();
    }
  });

  beforeEach(async () => {
    await testEnv.clearFirestore();
  });

  test('denies all unauthenticated reads and writes', async () => {
    const anonDb = testEnv.unauthenticatedContext().firestore();
    await assertFails(anonDb.doc('users/alice').get());
    await assertFails(anonDb.doc('users/alice').set(validProfile()));
    await assertFails(anonDb.collection('users/alice/friends').get());
    await assertFails(anonDb.doc('users/alice/messages/msg_1').set(validMessage()));
    await assertFails(anonDb.doc('users/alice/prefs/settings').set(validPrefs()));
    await assertFails(anonDb.doc('unknown_collection/doc_1').get());
  });

  test('enforces strict cross-user isolation between alice and bob', async () => {
    await testEnv.withSecurityRulesDisabled(async (ctx) => {
      const db = ctx.firestore();
      await db.doc('users/bob').set(validProfile({ displayName: 'Bob' }));
      await db.doc('users/bob/friends/friend_maya').set(validFriend());
      await db.doc('users/bob/messages/msg_1').set(validMessage());
      await db.doc('users/bob/squads/squad_1').set(validSquad());
      await db.doc('users/bob/stories/story_1').set(validStory());
      await db.doc('users/bob/capsules/cap_1').set(validCapsule());
      await db.doc('users/bob/zones/zone_coffee').set(validZone());
      await db.doc('users/bob/prefs/settings').set(validPrefs());
    });

    const aliceDb = testEnv.authenticatedContext('alice').firestore();
    await assertFails(aliceDb.doc('users/bob').get());
    await assertFails(aliceDb.doc('users/bob').update({ displayName: 'Hacked', updatedAt: pastTime(500) }));
    await assertFails(aliceDb.collection('users/bob/friends').get());
    await assertFails(aliceDb.collection('users/bob/messages').get());
    await assertFails(aliceDb.doc('users/bob/messages/msg_1').delete());
    await assertFails(aliceDb.doc('users/bob/squads/squad_1').get());
    await assertFails(aliceDb.doc('users/bob/stories/story_1').get());
    await assertFails(aliceDb.doc('users/bob/capsules/cap_1').get());
    await assertFails(aliceDb.doc('users/bob/zones/zone_coffee').get());
    await assertFails(aliceDb.doc('users/bob/prefs/settings').get());
    await assertFails(aliceDb.collection('users').get());
  });

  test('allows owner full CRUD across all valid VibeSnap entities', async () => {
    const aliceDb = testEnv.authenticatedContext('alice').firestore();

    // Empty collection lists succeed for owner
    await assertSucceeds(aliceDb.collection('users/alice/friends').get());
    await assertSucceeds(aliceDb.collection('users/alice/messages').get());

    // Profile
    await assertSucceeds(aliceDb.doc('users/alice').set(validProfile()));
    await assertSucceeds(aliceDb.doc('users/alice').get());
    await assertSucceeds(
      aliceDb.doc('users/alice').update({ displayName: 'Alice Updated', updatedAt: pastTime(500) })
    );

    // Friend
    await assertSucceeds(aliceDb.doc('users/alice/friends/friend_maya').set(validFriend()));
    await assertSucceeds(aliceDb.collection('users/alice/friends').get());

    // Squad
    await assertSucceeds(aliceDb.doc('users/alice/squads/squad_midnight').set(validSquad()));
    await assertSucceeds(
      aliceDb.doc('users/alice/squads/squad_midnight').update({
        freezesRemaining: 0,
        freezeActiveUntilMillis: Date.now() + 86_400_000,
        updatedAt: pastTime(500),
      })
    );

    // Message (without & with optional fields)
    await assertSucceeds(aliceDb.doc('users/alice/messages/msg_1').set(validMessage()));
    await assertSucceeds(
      aliceDb.doc('users/alice/messages/msg_2').set(
        validMessage({
          type: 'VOICE',
          voiceDurationSec: 10,
          localAudioPath: '/cache/voice_1.m4a',
          localImageUri: 'content://media/123',
        })
      )
    );
    await assertSucceeds(
      aliceDb.doc('users/alice/messages/msg_1').update({ opened: true, updatedAt: pastTime(500) })
    );
    await assertSucceeds(
      aliceDb.doc('users/alice/messages/msg_2').update({
        autoDeleted: true,
        localAudioPath: null,
        updatedAt: pastTime(500),
      })
    );

    // Story
    await assertSucceeds(aliceDb.doc('users/alice/stories/story_1').set(validStory()));
    await assertSucceeds(
      aliceDb.doc('users/alice/stories/story_1').update({ viewed: true, updatedAt: pastTime(500) })
    );

    // Capsule
    await assertSucceeds(aliceDb.doc('users/alice/capsules/cap_1').set(validCapsule()));
    await assertSucceeds(
      aliceDb.doc('users/alice/capsules/cap_1').update({ unlocked: true, updatedAt: pastTime(500) })
    );

    // Zone
    await assertSucceeds(aliceDb.doc('users/alice/zones/zone_coffee').set(validZone()));
    await assertSucceeds(
      aliceDb.doc('users/alice/zones/zone_coffee').update({
        activeMood: 'HYPE',
        friendIds: ['user_you'],
        expiresAtMillis: Date.now() + 7_200_000,
        updatedAt: pastTime(500),
      })
    );

    // Prefs (settings only)
    await assertSucceeds(aliceDb.doc('users/alice/prefs/settings').set(validPrefs()));
    await assertSucceeds(
      aliceDb.doc('users/alice/prefs/settings').update({
        activeMood: 'CHILL',
        myZoneId: null,
        updatedAt: pastTime(500),
      })
    );
    await assertFails(aliceDb.collection('users/alice/prefs').get());
    await assertFails(aliceDb.doc('users/alice/prefs/other').set(validPrefs()));

    // Delete
    await assertSucceeds(aliceDb.doc('users/alice/messages/msg_1').delete());
  });

  test('rejects invalid payloads, shadow fields, future timestamps, and immutable field changes', async () => {
    const aliceDb = testEnv.authenticatedContext('alice').firestore();

    // Future timestamp rejected
    await assertFails(
      aliceDb.doc('users/alice/messages/msg_future').set(validMessage({ createdAt: futureTime() }))
    );
    await assertFails(
      aliceDb.doc('users/alice/prefs/settings').set(validPrefs({ updatedAt: futureTime() }))
    );

    // Shadow / ghost field rejected
    await assertFails(
      aliceDb.doc('users/alice/messages/msg_shadow').set({ ...validMessage(), admin: true })
    );

    // Oversized string rejected
    await assertFails(
      aliceDb.doc('users/alice/messages/msg_big').set(validMessage({ caption: 'x'.repeat(501) }))
    );

    // Invalid enum rejected
    await assertFails(
      aliceDb.doc('users/alice/messages/msg_enum').set(validMessage({ mood: 'UNKNOWN' }))
    );

    // Invalid doc ID rejected
    await assertFails(
      aliceDb.doc('users/alice/messages/bad id!').set(validMessage())
    );

    // Immutable createdAt and disallowed update key rejected
    await assertSucceeds(aliceDb.doc('users/alice/messages/msg_immut').set(validMessage()));
    await assertFails(
      aliceDb.doc('users/alice/messages/msg_immut').update({
        createdAt: pastTime(10_000),
        updatedAt: pastTime(200),
      })
    );
    await assertFails(
      aliceDb.doc('users/alice/messages/msg_immut').update({
        caption: 'tampered',
        updatedAt: pastTime(200),
      })
    );
  });
});
