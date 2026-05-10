import { AppLayout } from '@/components/layout/app-layout';
import { LoadingState } from '@/components/shared/loading-state';
import { ErrorState } from '@/components/shared/error-state';
import { useDashboard } from '../hooks/use-dashboard';
import { MailboxList } from '../components/mailbox-list';
import { DashboardEmpty } from '../components/dashboard-empty';
import { PairDeviceDialog } from '../components/pair-device-dialog';

export function DashboardPage() {
  const { mailboxes, isLoading, error, isEmpty } = useDashboard();

  return (
    <AppLayout>
      <div className="mb-10 flex items-start justify-between">
        <div>
          <h1 className="font-heading text-5xl font-bold">My Mailboxes</h1>
          <p className="text-muted-foreground text-xl mt-2">
            Monitor your smart mailboxes in real-time
          </p>
        </div>
        {!isEmpty && !isLoading && !error && <PairDeviceDialog />}
      </div>

      {isLoading && <LoadingState message="Loading your mailboxes..." />}

      {error && (
        <ErrorState
          title="Failed to load mailboxes"
          message={error.message}
        />
      )}

      {!isLoading && !error && isEmpty && <DashboardEmpty />}

      {!isLoading && !error && !isEmpty && <MailboxList mailboxes={mailboxes} />}
    </AppLayout>
  );
}
