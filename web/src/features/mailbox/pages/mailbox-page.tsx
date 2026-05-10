import { useParams, useNavigate } from 'react-router-dom';
import { AppLayout } from '@/components/layout/app-layout';
import { LoadingState } from '@/components/shared/loading-state';
import { ErrorState } from '@/components/shared/error-state';
import { Button } from '@/components/ui/button';
import { ArrowLeft } from 'lucide-react';
import { useMailboxDetail } from '../hooks/use-mailbox-detail';
import { MailboxHero } from '../components/mailbox-hero';
import { MailboxStatus } from '../components/mailbox-status';
import { MailboxConfig } from '../components/mailbox-config';
import { HistoryList } from '../components/history-list';

export function MailboxPage() {
  const { mailboxId } = useParams<{ mailboxId: string }>();
  const navigate = useNavigate();
  const { mailbox, history, isLoading, error } = useMailboxDetail(mailboxId);

  const handleBack = () => {
    navigate('/dashboard');
  };

  return (
    <AppLayout>
      <Button variant="ghost" onClick={handleBack} className="mb-6 -ml-2 text-base">
        <ArrowLeft className="h-5 w-5 mr-2" />
        Back to Dashboard
      </Button>

      {isLoading && <LoadingState message="Loading mailbox details..." />}

      {error && (
        <ErrorState
          title="Failed to load mailbox"
          message={error.message}
          onRetry={handleBack}
        />
      )}

      {!isLoading && !error && !mailbox && (
        <ErrorState
          title="Mailbox not found"
          message="The mailbox you're looking for doesn't exist or you don't have access to it."
          onRetry={handleBack}
        />
      )}

      {!isLoading && !error && mailbox && (
        <div className="space-y-8">
          <MailboxHero mailbox={mailbox} />
          <MailboxStatus status={mailbox.status} />
          <MailboxConfig mailboxId={mailbox.id} config={mailbox.config} />
          <HistoryList history={history} />
        </div>
      )}
    </AppLayout>
  );
}
