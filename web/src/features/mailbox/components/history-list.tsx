import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { HistoryItem } from './history-item';
import { EmptyState } from '@/components/shared/empty-state';
import { History } from 'lucide-react';
import type { MailboxEvent } from '@/types/mailbox';

interface HistoryListProps {
  history: MailboxEvent[];
}

export function HistoryList({ history }: HistoryListProps) {
  return (
    <Card>
      <CardHeader>
        <CardTitle className="font-heading text-xl flex items-center gap-3">
          <History className="h-6 w-6" />
          Activity History
        </CardTitle>
      </CardHeader>
      <CardContent>
        {history.length === 0 ? (
          <EmptyState
            icon={<History className="h-12 w-12 text-muted-foreground" />}
            title="No activity yet"
            description="Events will appear here as they happen"
          />
        ) : (
          <div className="divide-y divide-border/50">
            {history.map((event) => (
              <HistoryItem key={event.id} event={event} />
            ))}
          </div>
        )}
      </CardContent>
    </Card>
  );
}
