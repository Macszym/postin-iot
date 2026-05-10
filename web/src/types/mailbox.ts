export interface MailboxConfig {
  interval: number;
  led: boolean;
}

export interface MailboxStatus {
  humidity: number;
  isBatteryLow: boolean;
  isBoxFull: boolean;
  lastSeen: Date;
  temperature: number;
}

export interface Mailbox {
  id: string;
  name: string;
  ownerId: string;
  config: MailboxConfig;
  status: MailboxStatus;
}

export type MailboxEventType =
  | 'DELIVERY'
  | 'EMPTIED'
  | 'PAIRED'
  | 'BATTERY_LOW'
  | 'NAME_CHANGED'
  | 'INTERVAL_CHANGED'
  | 'LED_CHANGED'
  | 'ERROR';

export interface EventDetails {
  previousValue?: string | number | boolean;
  newValue?: string | number | boolean;
}

export interface MailboxEvent {
  id: string;
  type: MailboxEventType;
  timestamp: Date;
  details?: EventDetails;
}
