import { Inbox } from 'lucide-react';
import { EmptyState } from '@/components/shared/empty-state';
import { PairDeviceDialog } from './pair-device-dialog';

export function DashboardEmpty() {
  return (
    <EmptyState
      icon={<Inbox className="h-16 w-16 text-muted-foreground" />}
      title="No mailboxes yet"
      description="Add your first smart mailbox by entering its MAC address."
      action={<PairDeviceDialog />}
    />
  );
}
