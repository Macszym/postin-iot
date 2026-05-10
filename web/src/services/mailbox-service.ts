import {
  collection,
  doc,
  query,
  where,
  orderBy,
  onSnapshot,
  updateDoc,
  getDoc,
  getDocs,
  setDoc,
  addDoc,
  writeBatch,
  serverTimestamp,
  DocumentData,
  Timestamp,
} from 'firebase/firestore';
import { db } from '@/lib/firebase';
import type { Mailbox, MailboxConfig, MailboxEvent, MailboxEventType } from '@/types/mailbox';

interface MailboxDocument {
  name?: string;
  ownerId?: string;
  config?: {
    interval?: number;
    led?: boolean;
  };
  status?: {
    humidity?: number;
    isBatteryLow?: boolean;
    isBoxFull?: boolean;
    lastSeen?: Timestamp;
    temperature?: number;
  };
}

interface MailboxEventDocument {
  type?: string;
  timestamp?: Timestamp;
  details?: {
    previousValue?: string | number | boolean;
    newValue?: string | number | boolean;
  };
}

function timestampToDate(timestamp: Timestamp | undefined): Date {
  if (!timestamp) return new Date();
  return new Date(timestamp.seconds * 1000 + timestamp.nanoseconds / 1000000);
}

export function documentToMailbox(id: string, data: DocumentData): Mailbox {
  const doc = data as MailboxDocument;
  return {
    id,
    name: doc.name ?? 'Unknown Mailbox',
    ownerId: doc.ownerId ?? '',
    config: {
      interval: doc.config?.interval ?? 300,
      led: doc.config?.led ?? true,
    },
    status: {
      humidity: doc.status?.humidity ?? 0,
      isBatteryLow: doc.status?.isBatteryLow ?? false,
      isBoxFull: doc.status?.isBoxFull ?? false,
      lastSeen: timestampToDate(doc.status?.lastSeen),
      temperature: doc.status?.temperature ?? 0,
    },
  };
}

export function documentToMailboxEvent(
  id: string,
  data: DocumentData
): MailboxEvent {
  const doc = data as MailboxEventDocument;
  const validTypes: MailboxEventType[] = [
    'DELIVERY',
    'EMPTIED',
    'PAIRED',
    'BATTERY_LOW',
    'NAME_CHANGED',
    'INTERVAL_CHANGED',
    'LED_CHANGED',
    'ERROR',
  ];
  const type = validTypes.includes(doc.type as MailboxEventType)
    ? (doc.type as MailboxEventType)
    : 'ERROR';

  const event: MailboxEvent = {
    id,
    type,
    timestamp: timestampToDate(doc.timestamp),
  };

  if (doc.details) {
    event.details = doc.details;
  }

  return event;
}

export function subscribeToUserMailboxes(
  userId: string,
  onMailboxes: (mailboxes: Mailbox[]) => void,
  onError: (error: Error) => void
): () => void {
  const mailboxesRef = collection(db, 'mailboxes');
  const q = query(mailboxesRef, where('ownerId', '==', userId));

  return onSnapshot(
    q,
    (snapshot) => {
      const mailboxes = snapshot.docs.map((doc) =>
        documentToMailbox(doc.id, doc.data())
      );
      onMailboxes(mailboxes);
    },
    onError
  );
}

export function subscribeToMailbox(
  mailboxId: string,
  onMailbox: (mailbox: Mailbox | null) => void,
  onError: (error: Error) => void
): () => void {
  const mailboxRef = doc(db, 'mailboxes', mailboxId);

  return onSnapshot(
    mailboxRef,
    (snapshot) => {
      if (snapshot.exists()) {
        onMailbox(documentToMailbox(snapshot.id, snapshot.data()));
      } else {
        onMailbox(null);
      }
    },
    onError
  );
}

export function subscribeToMailboxHistory(
  mailboxId: string,
  onHistory: (history: MailboxEvent[]) => void,
  onError: (error: Error) => void
): () => void {
  const historyRef = collection(db, 'mailboxes', mailboxId, 'history');
  const q = query(historyRef, orderBy('timestamp', 'desc'));

  return onSnapshot(
    q,
    (snapshot) => {
      const history = snapshot.docs.map((doc) =>
        documentToMailboxEvent(doc.id, doc.data())
      );
      onHistory(history);
    },
    onError
  );
}

export async function updateMailboxConfig(
  mailboxId: string,
  config: Partial<MailboxConfig>
): Promise<void> {
  const mailboxRef = doc(db, 'mailboxes', mailboxId);
  const updates: { 'config.interval'?: number; 'config.led'?: boolean } = {};

  if (config.interval !== undefined) {
    updates['config.interval'] = config.interval;
  }
  if (config.led !== undefined) {
    updates['config.led'] = config.led;
  }

  await updateDoc(mailboxRef, updates);
}

export async function updateMailboxName(
  mailboxId: string,
  name: string
): Promise<void> {
  const mailboxRef = doc(db, 'mailboxes', mailboxId);
  await updateDoc(mailboxRef, { name });
}

export type PairDeviceResult = 'paired_new' | 'paired_transferred' | 'already_owned' | 'limit_reached';

const MAX_MAILBOXES = 10;

export async function pairDevice(
  macAddress: string,
  userId: string
): Promise<PairDeviceResult> {
  const normalized = macAddress.toUpperCase().replace(/[^A-F0-9]/g, '');

  if (!/^[A-F0-9]{12}$/.test(normalized)) {
    throw new Error('Invalid MAC address format');
  }

  const mailboxRef = doc(db, 'mailboxes', normalized);
  const mailboxSnap = await getDoc(mailboxRef);

  if (mailboxSnap.exists()) {
    const data = mailboxSnap.data() as MailboxDocument;

    if (data.ownerId === userId) {
      return 'already_owned';
    }

    // Check mailbox limit before transferring
    const transferCountSnap = await getDocs(
      query(collection(db, 'mailboxes'), where('ownerId', '==', userId))
    );
    if (transferCountSnap.size >= MAX_MAILBOXES) {
      return 'limit_reached';
    }

    // Clear previous owner's history
    const historyRef = collection(db, 'mailboxes', normalized, 'history');
    const historySnapshot = await getDocs(historyRef);

    if (!historySnapshot.empty) {
      const batch = writeBatch(db);
      historySnapshot.docs.forEach((doc) => {
        batch.delete(doc.ref);
      });
      await batch.commit();
    }

    // Transfer ownership, reset name and config, and add PAIRED event
    await updateDoc(mailboxRef, {
      ownerId: userId,
      name: 'My Mailbox',
      'config.interval': 300,
      'config.led': true,
    });
    await addDoc(historyRef, {
      type: 'PAIRED',
      timestamp: serverTimestamp(),
    });

    return 'paired_transferred';
  }

  // Check mailbox limit before creating new
  const createCountSnap = await getDocs(
    query(collection(db, 'mailboxes'), where('ownerId', '==', userId))
  );
  if (createCountSnap.size >= MAX_MAILBOXES) {
    return 'limit_reached';
  }

  await setDoc(mailboxRef, {
    name: 'My Mailbox',
    ownerId: userId,
    config: {
      interval: 300,
      led: true,
    },
    status: {
      humidity: 0,
      isBatteryLow: false,
      isBoxFull: false,
      lastSeen: serverTimestamp(),
      temperature: 0,
    },
  });

  const historyRef = collection(db, 'mailboxes', normalized, 'history');
  await addDoc(historyRef, {
    type: 'PAIRED',
    timestamp: serverTimestamp(),
  });

  return 'paired_new';
}
