import {
  Package,
  PackageOpen,
  Link,
  BatteryLow,
  AlertCircle,
  Pencil,
  Clock,
  Lightbulb,
  ArrowRight,
} from 'lucide-react';
import type { MailboxEvent, MailboxEventType } from '@/types/mailbox';
import { formatTimeAgo, formatEventType } from '../utils/formatters';

interface HistoryItemProps {
  event: MailboxEvent;
}

function getEventIcon(type: MailboxEventType) {
  switch (type) {
    case 'DELIVERY':
      return <Package className="h-6 w-6" />;
    case 'EMPTIED':
      return <PackageOpen className="h-6 w-6" />;
    case 'PAIRED':
      return <Link className="h-6 w-6" />;
    case 'BATTERY_LOW':
      return <BatteryLow className="h-6 w-6" />;
    case 'NAME_CHANGED':
      return <Pencil className="h-6 w-6" />;
    case 'INTERVAL_CHANGED':
      return <Clock className="h-6 w-6" />;
    case 'LED_CHANGED':
      return <Lightbulb className="h-6 w-6" />;
    case 'ERROR':
      return <AlertCircle className="h-6 w-6" />;
    default:
      return <Package className="h-6 w-6" />;
  }
}

function getEventColor(type: MailboxEventType): string {
  switch (type) {
    case 'DELIVERY':
      return 'bg-primary/20 text-primary';
    case 'EMPTIED':
      return 'bg-green-500/20 text-green-400';
    case 'PAIRED':
      return 'bg-blue-500/20 text-blue-400';
    case 'BATTERY_LOW':
      return 'bg-destructive/20 text-destructive';
    case 'NAME_CHANGED':
    case 'INTERVAL_CHANGED':
    case 'LED_CHANGED':
      return 'bg-muted text-muted-foreground';
    case 'ERROR':
      return 'bg-destructive/20 text-destructive';
    default:
      return 'bg-muted text-muted-foreground';
  }
}

function formatDetailValue(value: string | number | boolean | undefined, type: MailboxEventType): string {
  if (value === undefined) return '—';

  if (type === 'LED_CHANGED') {
    return value ? 'On' : 'Off';
  }

  if (type === 'INTERVAL_CHANGED') {
    return `${value}s`;
  }

  return String(value);
}

function getTextColor(type: MailboxEventType): string {
  switch (type) {
    case 'BATTERY_LOW':
    case 'ERROR':
      return 'text-destructive';
    default:
      return '';
  }
}

export function HistoryItem({ event }: HistoryItemProps) {
  const hasDetails = event.details && (event.details.previousValue !== undefined || event.details.newValue !== undefined);

  return (
    <div className="flex items-center gap-4 py-5">
      <div
        className={`flex items-center justify-center h-12 w-12 rounded-full flex-shrink-0 ${getEventColor(event.type)}`}
      >
        {getEventIcon(event.type)}
      </div>
      <div className="flex-1 min-w-0">
        <p className={`font-medium text-lg ${getTextColor(event.type)}`}>{formatEventType(event.type)}</p>

        {hasDetails && (
          <div className="flex items-center gap-2 mt-1 text-base flex-wrap">
            <span className="text-muted-foreground">
              {formatDetailValue(event.details!.previousValue, event.type)}
            </span>
            <ArrowRight className="h-4 w-4 text-muted-foreground flex-shrink-0" />
            <span className="font-medium">
              {formatDetailValue(event.details!.newValue, event.type)}
            </span>
          </div>
        )}
      </div>
      <p className="text-base text-muted-foreground flex-shrink-0">
        {formatTimeAgo(event.timestamp)}
      </p>
    </div>
  );
}
