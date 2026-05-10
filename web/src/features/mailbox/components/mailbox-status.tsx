import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { Thermometer, Droplets, Battery, BatteryLow, Radio } from 'lucide-react';
import { cn } from '@/lib/utils';
import { useTimeTick } from '@/hooks/use-time-tick';
import type { MailboxStatus as MailboxStatusType } from '@/types/mailbox';
import { formatTimeAgo } from '../utils/formatters';

interface MailboxStatusProps {
  status: MailboxStatusType;
}

export function MailboxStatus({ status }: MailboxStatusProps) {
  const isLowBattery = status.isBatteryLow;

  // Re-render every minute to keep "Last Seen" time accurate
  useTimeTick(60000);

  return (
    <div className="grid gap-5 sm:grid-cols-2 lg:grid-cols-4">
      <Card>
        <CardHeader className="pb-3">
          <CardTitle className="text-base font-medium flex items-center gap-2 text-muted-foreground">
            <Radio className="h-5 w-5" />
            Last Seen
          </CardTitle>
        </CardHeader>
        <CardContent>
          <div className="text-4xl font-heading font-bold">
            {formatTimeAgo(status.lastSeen)}
          </div>
        </CardContent>
      </Card>

      <Card>
        <CardHeader className="pb-3">
          <CardTitle className="text-base font-medium flex items-center gap-2 text-muted-foreground">
            <Thermometer className="h-5 w-5" />
            Temperature
          </CardTitle>
        </CardHeader>
        <CardContent>
          <div className="text-4xl font-heading font-bold">
            {status.temperature.toFixed(1)}°C
          </div>
        </CardContent>
      </Card>

      <Card>
        <CardHeader className="pb-3">
          <CardTitle className="text-base font-medium flex items-center gap-2 text-muted-foreground">
            <Droplets className="h-5 w-5" />
            Humidity
          </CardTitle>
        </CardHeader>
        <CardContent>
          <div className="text-4xl font-heading font-bold">{status.humidity.toFixed(0)}%</div>
        </CardContent>
      </Card>

      <Card>
        <CardHeader className="pb-3">
          <CardTitle className="text-base font-medium flex items-center gap-2 text-muted-foreground">
            {isLowBattery ? (
              <BatteryLow className="h-5 w-5" />
            ) : (
              <Battery className="h-5 w-5" />
            )}
            Battery
          </CardTitle>
        </CardHeader>
        <CardContent>
          <div
            className={cn(
              'text-4xl font-heading font-bold',
              isLowBattery ? 'text-destructive' : 'text-success'
            )}
          >
            {isLowBattery ? 'Low' : 'OK'}
          </div>
        </CardContent>
      </Card>
    </div>
  );
}
