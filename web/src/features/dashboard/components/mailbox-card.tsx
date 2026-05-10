import { useNavigate } from 'react-router-dom';
import { Card, CardContent } from '@/components/ui/card';
import { Package, MailOpen, Clock, Thermometer, Droplets, Battery, BatteryLow, ChevronRight } from 'lucide-react';
import { cn } from '@/lib/utils';
import type { Mailbox } from '@/types/mailbox';

interface MailboxCardProps {
  mailbox: Mailbox;
}

function formatTimeAgo(date: Date): string {
  const now = new Date();
  const diffMs = now.getTime() - date.getTime();
  const diffMinutes = Math.floor(diffMs / (1000 * 60));
  const diffHours = Math.floor(diffMs / (1000 * 60 * 60));

  if (diffMinutes < 1) return 'Just now';
  if (diffMinutes < 60) return `${diffMinutes} min ago`;
  if (diffHours < 24) return `${diffHours} h ago`;

  return date.toLocaleDateString('en-US', { month: 'short', day: '2-digit' });
}

export function MailboxCard({ mailbox }: MailboxCardProps) {
  const navigate = useNavigate();
  const hasMail = mailbox.status.isBoxFull;
  const isLowBattery = mailbox.status.isBatteryLow;

  const handleClick = () => {
    navigate(`/mailbox/${mailbox.id}`);
  };

  const pillBase = cn(
    'inline-flex items-center gap-1.5 px-3 py-1.5 rounded-full text-sm font-medium border',
    hasMail
      ? 'border-primary-foreground/50 text-primary-foreground'
      : 'border-border text-muted-foreground'
  );

  const batteryPill = cn(
    'inline-flex items-center gap-1.5 px-3 py-1.5 rounded-full text-sm font-medium border',
    hasMail
      ? isLowBattery
        ? 'border-red-700 text-red-700'
        : 'border-primary-foreground/50 text-primary-foreground'
      : isLowBattery
        ? 'border-destructive/50 text-destructive'
        : 'border-border text-muted-foreground'
  );

  return (
    <Card
      className={cn(
        'cursor-pointer transition-all duration-200',
        hasMail
          ? 'bg-primary border-primary/50 hover:shadow-lg hover:shadow-primary/20'
          : 'hover:border-primary/50 hover:shadow-lg hover:shadow-primary/5'
      )}
      onClick={handleClick}
    >
      <CardContent className="p-6">
        <div className="flex items-center gap-5">
          {/* Icon */}
          <div className="flex-shrink-0">
            {hasMail ? (
              <Package className="h-20 w-20 text-primary-foreground animate-bounce-slow" />
            ) : (
              <MailOpen className="h-20 w-20 text-muted-foreground" />
            )}
          </div>

          {/* Content */}
          <div className="flex-1 min-w-0">
            <h3
              className={cn(
                'font-heading text-3xl font-bold',
                hasMail ? 'text-primary-foreground' : 'text-foreground'
              )}
            >
              {mailbox.name}
            </h3>

            <p
              className={cn(
                'text-lg mt-1',
                hasMail ? 'text-primary-foreground' : 'text-muted-foreground'
              )}
            >
              {hasMail ? 'You have a new delivery!' : 'Mailbox is empty'}
            </p>

            {/* Pills */}
            <div className="flex flex-wrap items-center gap-2 mt-3">
              <span className={pillBase}>
                <Clock className="h-4 w-4" />
                {formatTimeAgo(mailbox.status.lastSeen)}
              </span>

              <span className={batteryPill}>
                {isLowBattery ? (
                  <BatteryLow className="h-4 w-4" />
                ) : (
                  <Battery className="h-4 w-4" />
                )}
                {isLowBattery ? 'Low' : 'OK'}
              </span>

              <span className={pillBase}>
                <Thermometer className="h-4 w-4" />
                {mailbox.status.temperature.toFixed(1)}°C
              </span>

              <span className={pillBase}>
                <Droplets className="h-4 w-4" />
                {mailbox.status.humidity.toFixed(0)}%
              </span>
            </div>
          </div>

          {/* Chevron */}
          <ChevronRight
            className={cn(
              'h-8 w-8 flex-shrink-0',
              hasMail ? 'text-primary-foreground/60' : 'text-muted-foreground'
            )}
          />
        </div>
      </CardContent>
    </Card>
  );
}
