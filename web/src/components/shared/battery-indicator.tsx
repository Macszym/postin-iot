import { Battery, BatteryLow } from 'lucide-react';
import { cn } from '@/lib/utils';

interface BatteryIndicatorProps {
  isLow: boolean;
  className?: string;
}

export function BatteryIndicator({ isLow, className }: BatteryIndicatorProps) {
  if (isLow) {
    return (
      <div className={cn('flex items-center gap-1.5 text-destructive', className)}>
        <BatteryLow className="h-5 w-5" />
        <span className="text-sm font-medium">Low</span>
      </div>
    );
  }

  return (
    <div className={cn('flex items-center gap-1.5 text-success', className)}>
      <Battery className="h-5 w-5" />
      <span className="text-sm font-medium">OK</span>
    </div>
  );
}
