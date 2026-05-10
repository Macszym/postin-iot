import type { MailboxEventType } from '@/types/mailbox';

export function formatTimeAgo(date: Date): string {
  const now = new Date();
  const diffMs = now.getTime() - date.getTime();
  const diffMinutes = Math.floor(diffMs / (1000 * 60));
  const diffHours = Math.floor(diffMs / (1000 * 60 * 60));

  if (diffMinutes < 1) {
    return 'Just now';
  }

  if (diffMinutes < 60) {
    return `${diffMinutes} min ago`;
  }

  if (diffHours < 24) {
    return `${diffHours} h ago`;
  }

  return formatEventDate(date);
}

export function formatEventDate(date: Date): string {
  const options: Intl.DateTimeFormatOptions = {
    month: 'short',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
    hour12: true,
  };
  return date.toLocaleDateString('en-US', options);
}

export function formatEventType(type: MailboxEventType): string {
  switch (type) {
    case 'DELIVERY':
      return 'Package delivered';
    case 'EMPTIED':
      return 'Mailbox cleared';
    case 'PAIRED':
      return 'Device paired';
    case 'BATTERY_LOW':
      return 'Low battery warning';
    case 'NAME_CHANGED':
      return 'Name changed';
    case 'INTERVAL_CHANGED':
      return 'Update interval changed';
    case 'LED_CHANGED':
      return 'LED setting changed';
    case 'ERROR':
      return 'Error occurred';
    default:
      return type;
  }
}
