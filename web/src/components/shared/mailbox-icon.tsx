import { MailOpen, Package } from 'lucide-react';
import { cn } from '@/lib/utils';

interface MailboxIconProps {
  isFull: boolean;
  size?: 'sm' | 'md' | 'lg';
  className?: string;
}

const sizeClasses = {
  sm: 'h-8 w-8',
  md: 'h-12 w-12',
  lg: 'h-20 w-20',
};

export function MailboxIcon({
  isFull,
  size = 'md',
  className,
}: MailboxIconProps) {
  const Icon = isFull ? Package : MailOpen;

  return (
    <Icon
      className={cn(
        sizeClasses[size],
        isFull ? 'text-primary' : 'text-muted-foreground',
        className
      )}
    />
  );
}
