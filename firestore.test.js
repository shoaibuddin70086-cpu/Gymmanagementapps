const test = require('node:test');
const fs = require('node:fs');
const {
  initializeTestEnvironment,
  assertSucceeds,
  assertFails,
} = require('@firebase/rules-unit-testing');

const RULES = fs.readFileSync('firestore.rules', 'utf8');
const tsNow = () => new Date(Date.now() - 1000);

async function makeEnv() {
  return await initializeTestEnvironment({
    projectId: 'demo-no-project',
    firestore: {
      rules: RULES,
      host: '127.0.0.1',
      port: 8085,
    },
  });
}

test('Unauthenticated users cannot read or write access_users or gym data', async () => {
  const env = await makeEnv();
  try {
    const db = env.unauthenticatedContext().firestore();
    await assertFails(db.doc('access_users/u1').get());
    await assertFails(db.collection('gyms/gym_a/members').get());
    await assertFails(db.doc('gyms/gym_a/settings/main').set({ gymName: 'X', city: 'Y', updatedAt: tsNow() }));
  } finally {
    await env.cleanup();
  }
});

test('Super Admin bootstrap works only for verified heyyshoaib@gmail.com', async () => {
  const env = await makeEnv();
  try {
    const adminDb = env.authenticatedContext('admin_uid', { email: 'heyyshoaib@gmail.com', email_verified: true }).firestore();
    await assertSucceeds(adminDb.doc('access_users/admin_uid').set({
      uid: 'admin_uid',
      email: 'heyyshoaib@gmail.com',
      fullName: 'Shoaib',
      role: 'super_admin',
      status: 'approved',
      tenantId: 'gym_admin_uid',
      createdAt: tsNow(),
      updatedAt: tsNow(),
    }));

    const spoofDb = env.authenticatedContext('spoof_uid', { email: 'heyyshoaib@gmail.com', email_verified: false }).firestore();
    await assertFails(spoofDb.doc('access_users/spoof_uid').set({
      uid: 'spoof_uid',
      email: 'heyyshoaib@gmail.com',
      fullName: 'Spoof',
      role: 'super_admin',
      status: 'approved',
      tenantId: 'gym_spoof_uid',
      createdAt: tsNow(),
      updatedAt: tsNow(),
    }));
  } finally {
    await env.cleanup();
  }
});

test('New gym buyer registers pending with own tenantId and cannot self-approve or hijack tenant', async () => {
  const env = await makeEnv();
  try {
    const buyerDb = env.authenticatedContext('buyer_a', { email: 'ownera@gym.in', email_verified: true }).firestore();

    await assertFails(buyerDb.doc('access_users/buyer_a').set({
      uid: 'buyer_a',
      email: 'ownera@gym.in',
      fullName: 'Owner A',
      role: 'gym_owner',
      status: 'approved',
      tenantId: 'gym_buyer_a',
      createdAt: tsNow(),
      updatedAt: tsNow(),
    }));

    await assertFails(buyerDb.doc('access_users/buyer_a').set({
      uid: 'buyer_a',
      email: 'ownera@gym.in',
      fullName: 'Owner A',
      role: 'gym_owner',
      status: 'pending',
      tenantId: 'gym_other',
      createdAt: tsNow(),
      updatedAt: tsNow(),
    }));

    await assertSucceeds(buyerDb.doc('access_users/buyer_a').set({
      uid: 'buyer_a',
      email: 'ownera@gym.in',
      fullName: 'Owner A',
      requestedGymName: 'Titan Fitness',
      role: 'gym_owner',
      status: 'pending',
      tenantId: 'gym_buyer_a',
      createdAt: tsNow(),
      updatedAt: tsNow(),
    }));

    await assertFails(buyerDb.doc('access_users/buyer_a').update({
      status: 'approved',
      updatedAt: tsNow(),
    }));

    await assertFails(buyerDb.doc('gyms/gym_buyer_a/settings/main').set({
      gymName: 'Titan Fitness',
      city: 'Delhi',
      updatedAt: tsNow(),
    }));
  } finally {
    await env.cleanup();
  }
});

test('Multi-tenant isolation: Gym A and Gym B cannot access each other data; Super Admin manages both', async () => {
  const env = await makeEnv();
  try {
    const adminDb = env.authenticatedContext('admin_uid', { email: 'heyyshoaib@gmail.com', email_verified: true }).firestore();
    const buyerADb = env.authenticatedContext('buyer_a', { email: 'ownera@gym.in', email_verified: true }).firestore();
    const buyerBDb = env.authenticatedContext('buyer_b', { email: 'ownerb@gym.in', email_verified: true }).firestore();
    const staffADb = env.authenticatedContext('staff_a', { email: 'staffa@gym.in', email_verified: true }).firestore();

    await env.withSecurityRulesDisabled(async (ctx) => {
      const db = ctx.firestore();
      await db.doc('access_users/admin_uid').set({
        uid: 'admin_uid', email: 'heyyshoaib@gmail.com', fullName: 'Shoaib',
        role: 'super_admin', status: 'approved', tenantId: 'gym_admin_uid',
        createdAt: new Date(1000), updatedAt: new Date(1000),
      });
      await db.doc('access_users/buyer_a').set({
        uid: 'buyer_a', email: 'ownera@gym.in', fullName: 'Owner A',
        role: 'gym_owner', status: 'pending', tenantId: 'gym_buyer_a',
        createdAt: new Date(1000), updatedAt: new Date(1000),
      });
      await db.doc('access_users/buyer_b').set({
        uid: 'buyer_b', email: 'ownerb@gym.in', fullName: 'Owner B',
        role: 'gym_owner', status: 'approved', tenantId: 'gym_buyer_b',
        createdAt: new Date(1000), updatedAt: new Date(1000),
      });
      await db.doc('access_users/staff_a').set({
        uid: 'staff_a', email: 'staffa@gym.in', fullName: 'Staff A',
        role: 'staff', status: 'approved', tenantId: 'gym_buyer_a',
        createdAt: new Date(1000), updatedAt: new Date(1000),
      });
    });

    await assertSucceeds(adminDb.collection('access_users').get());
    await assertSucceeds(adminDb.doc('access_users/buyer_a').update({
      status: 'approved',
      assignedGymName: 'Titan Fitness',
      updatedAt: tsNow(),
    }));

    await assertFails(buyerADb.collection('access_users').get());

    await assertSucceeds(buyerADb.doc('gyms/gym_buyer_a/settings/main').set({
      gymName: 'Titan Fitness',
      city: 'Mumbai',
      updatedAt: tsNow(),
    }));
    await assertSucceeds(buyerADb.doc('access_users/buyer_a').update({
      assignedGymName: 'Titan Fitness Pro',
      updatedAt: tsNow(),
    }));
    await assertSucceeds(buyerADb.doc('gyms/gym_buyer_a/members/m1').set({
      memberCode: 'GM-1001',
      fullName: 'Aarav',
      whatsappNumber: '919876543210',
      joinDate: '2026-01-01',
      expiryDate: '2026-02-01',
      whatsappConsent: true,
      demo: false,
      createdByUid: 'buyer_a',
      createdAt: tsNow(),
      updatedAt: tsNow(),
    }));

    // Gym B CANNOT read or write Gym A's settings or members
    await assertFails(buyerBDb.doc('gyms/gym_buyer_a/settings/main').get());
    await assertFails(buyerBDb.collection('gyms/gym_buyer_a/members').get());
    await assertFails(buyerBDb.doc('gyms/gym_buyer_a/settings/main').set({
      gymName: 'Hacked', city: 'X', updatedAt: tsNow(),
    }));

    // Staff A can read Gym A, cannot edit settings or delete members, cannot read Gym B
    await assertSucceeds(staffADb.collection('gyms/gym_buyer_a/members').get());
    await assertFails(staffADb.doc('gyms/gym_buyer_a/settings/main').set({
      gymName: 'Changed', city: 'Y', updatedAt: tsNow(),
    }));
    await assertFails(staffADb.doc('gyms/gym_buyer_a/members/m1').delete());
    await assertFails(staffADb.collection('gyms/gym_buyer_b/members').get());

    // Super Admin can suspend Gym A, immediately locking them out
    await assertSucceeds(adminDb.doc('access_users/buyer_a').update({
      status: 'blocked',
      updatedAt: tsNow(),
    }));
    await assertFails(buyerADb.collection('gyms/gym_buyer_a/members').get());
  } finally {
    await env.cleanup();
  }
});
