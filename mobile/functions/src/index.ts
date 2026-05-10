import * as functions from "firebase-functions/v1";
import * as admin from "firebase-admin";

admin.initializeApp();

const db = admin.firestore();
const messaging = admin.messaging();

// Cooldown period to prevent notification spam from sensor flicker (in milliseconds)
const NOTIFICATION_COOLDOWN_MS = 60000; // 1 minute

// Event types
type MailboxEventType =
  | "DELIVERY"
  | "EMPTIED"
  | "PAIRED"
  | "BATTERY_LOW"
  | "NAME_CHANGED"
  | "INTERVAL_CHANGED"
  | "LED_CHANGED"
  | "ERROR";

// Event details for before/after tracking
interface EventDetails {
  previousValue?: string | number | boolean;
  newValue?: string | number | boolean;
}

// History event structure
interface HistoryEvent {
  type: MailboxEventType;
  timestamp: admin.firestore.FieldValue;
  details?: EventDetails;
}

/**
 * Adds an event to the mailbox history subcollection
 */
async function addHistoryEvent(
  mailboxId: string,
  type: MailboxEventType,
  details?: EventDetails
): Promise<void> {
  const event: HistoryEvent = {
    type,
    timestamp: admin.firestore.FieldValue.serverTimestamp(),
  };

  if (details) {
    event.details = details;
  }

  await db
    .collection("mailboxes")
    .doc(mailboxId)
    .collection("history")
    .add(event);

  console.log(`Added ${type} event to history`, details ? `Details: ${JSON.stringify(details)}` : "");
}

/**
 * Triggered when a mailbox document is updated.
 * Monitors various fields for changes and creates history events:
 * - status.isBoxFull: DELIVERY (false->true) or EMPTIED (true->false)
 * - status.isBatteryLow: BATTERY_LOW (false->true)
 * - name: NAME_CHANGED with previous/new values
 * - config.interval: INTERVAL_CHANGED with previous/new values
 * - config.led: LED_CHANGED with previous/new values
 */
export const onMailboxStatusChange = functions
  .region("europe-west1")
  .firestore
  .document("mailboxes/{mailboxId}")
  .onUpdate(async (change, context) => {
    const before = change.before.data();
    const after = change.after.data();
    const mailboxId = context.params.mailboxId;
    const mailboxName = after.name ?? "Your mailbox";
    const ownerId = after.ownerId;

    // Track all changes that need history events
    const historyPromises: Promise<void>[] = [];

    // Detect ownership change (transfer/re-pair) - skip config events to avoid
    // leaking the previous owner's settings (e.g. custom name) to the new owner
    const previousOwnerId = before.ownerId;
    const newOwnerId = after.ownerId;
    const ownershipChanged = previousOwnerId !== newOwnerId;

    if (ownershipChanged) {
      console.log(`Ownership changed for mailbox ${mailboxId}, skipping config change events`);
    }

    // Check for name change (skip during ownership transfer)
    if (!ownershipChanged) {
      const previousName = before.name;
      const newName = after.name;
      if (previousName !== newName && previousName !== undefined) {
        console.log(`Name changed for mailbox ${mailboxId}: "${previousName}" -> "${newName}"`);
        historyPromises.push(
          addHistoryEvent(mailboxId, "NAME_CHANGED", {
            previousValue: previousName,
            newValue: newName,
          })
        );
      }
    }

    // Check for interval change (skip during ownership transfer)
    if (!ownershipChanged) {
      const previousInterval = before.config?.interval;
      const newInterval = after.config?.interval;
      if (previousInterval !== newInterval && previousInterval !== undefined) {
        console.log(`Interval changed for mailbox ${mailboxId}: ${previousInterval} -> ${newInterval}`);
        historyPromises.push(
          addHistoryEvent(mailboxId, "INTERVAL_CHANGED", {
            previousValue: previousInterval,
            newValue: newInterval,
          })
        );
      }
    }

    // Check for LED change (skip during ownership transfer)
    if (!ownershipChanged) {
      const previousLed = before.config?.led;
      const newLed = after.config?.led;
      if (previousLed !== newLed && previousLed !== undefined) {
        console.log(`LED changed for mailbox ${mailboxId}: ${previousLed} -> ${newLed}`);
        historyPromises.push(
          addHistoryEvent(mailboxId, "LED_CHANGED", {
            previousValue: previousLed,
            newValue: newLed,
          })
        );
      }
    }

    // Check for battery low status change (only trigger event when going from OK to Low)
    const wasBatteryLow = before.status?.isBatteryLow ?? false;
    const isBatteryLow = after.status?.isBatteryLow ?? false;
    if (!wasBatteryLow && isBatteryLow) {
      console.log(`Battery low detected for mailbox ${mailboxId}`);
      historyPromises.push(addHistoryEvent(mailboxId, "BATTERY_LOW"));
    }

    // Check for box full status change
    const wasBoxFull = before.status?.isBoxFull ?? false;
    const isBoxFull = after.status?.isBoxFull ?? false;

    // Case 1: Mailbox was emptied (true -> false)
    if (wasBoxFull && !isBoxFull) {
      console.log(`Mailbox emptied: ${mailboxId}`);
      historyPromises.push(addHistoryEvent(mailboxId, "EMPTIED"));
    }

    // Wait for all non-delivery history events to be added
    if (historyPromises.length > 0) {
      await Promise.all(historyPromises);
    }

    // Case 2: No delivery detected - we're done
    if (wasBoxFull === isBoxFull || (wasBoxFull && !isBoxFull)) {
      return null;
    }

    // Case 3: New delivery detected (false -> true)
    console.log(`Delivery detected for mailbox: ${mailboxId}`);

    // Rate limiting: Check if we recently sent a notification
    const lastNotified = after.lastNotifiedAt?.toMillis() ?? 0;
    const now = Date.now();

    if (now - lastNotified < NOTIFICATION_COOLDOWN_MS) {
      console.log("Notification cooldown active, skipping notification");
      // Still add the event to history
      await addHistoryEvent(mailboxId, "DELIVERY");
      return null;
    }

    // Add DELIVERY event to history
    await addHistoryEvent(mailboxId, "DELIVERY");

    // Update last notified timestamp for rate limiting
    await change.after.ref.update({
      lastNotifiedAt: admin.firestore.FieldValue.serverTimestamp(),
    });

    // Check if there's an owner to notify
    if (!ownerId) {
      console.log("No owner for mailbox:", mailboxId);
      return null;
    }

    // Get owner's FCM tokens from users collection
    const userDoc = await db.collection("users").doc(ownerId).get();

    if (!userDoc.exists) {
      console.log("User document not found for owner:", ownerId);
      return null;
    }

    const userData = userDoc.data();
    const tokens: string[] = userData?.tokens ?? [];

    if (tokens.length === 0) {
      console.log("No FCM tokens found for user:", ownerId);
      return null;
    }

    console.log(`Sending notification to ${tokens.length} device(s)`);

    // Build the notification payload
    const payload: admin.messaging.MulticastMessage = {
      tokens: tokens,
      notification: {
        title: "New Delivery!",
        body: `${mailboxName} has a new delivery waiting for you.`,
      },
      data: {
        mailboxId: mailboxId,
        type: "DELIVERY",
        click_action: "OPEN_MAILBOX",
      },
      android: {
        priority: "high",
        notification: {
          channelId: "mailbox_events",
          icon: "ic_notification",
          color: "#4CAF50",
        },
      },
    };

    try {
      const response = await messaging.sendEachForMulticast(payload);
      console.log(`Notifications sent: ${response.successCount}/${tokens.length} successful`);

      // Clean up invalid tokens
      if (response.failureCount > 0) {
        const tokensToRemove: string[] = [];

        response.responses.forEach((resp, idx) => {
          if (!resp.success) {
            const error = resp.error;
            console.log(`Failed to send to token ${idx}:`, error?.code, error?.message);

            // Remove tokens that are no longer valid
            if (
              error?.code === "messaging/invalid-registration-token" ||
              error?.code === "messaging/registration-token-not-registered"
            ) {
              tokensToRemove.push(tokens[idx]);
            }
          }
        });

        if (tokensToRemove.length > 0) {
          console.log(`Removing ${tokensToRemove.length} invalid token(s)`);
          await db
            .collection("users")
            .doc(ownerId)
            .update({
              tokens: admin.firestore.FieldValue.arrayRemove(...tokensToRemove),
            });
        }
      }

      return response;
    } catch (error) {
      console.error("Error sending notifications:", error);
      throw error;
    }
  });
