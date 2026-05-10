import { useEffect, useState } from 'react';
import { subscribeToMailboxHistory } from '@/services/mailbox-service';
import type { MailboxEvent } from '@/types/mailbox';

interface UseMailboxHistoryResult {
  history: MailboxEvent[];
  isLoading: boolean;
  error: Error | null;
}

export function useMailboxHistory(
  mailboxId: string | undefined
): UseMailboxHistoryResult {
  const [history, setHistory] = useState<MailboxEvent[]>([]);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState<Error | null>(null);

  useEffect(() => {
    if (!mailboxId) {
      setHistory([]);
      setIsLoading(false);
      return;
    }

    setIsLoading(true);
    setError(null);

    const unsubscribe = subscribeToMailboxHistory(
      mailboxId,
      (newHistory) => {
        setHistory(newHistory);
        setIsLoading(false);
      },
      (err) => {
        setError(err);
        setIsLoading(false);
      }
    );

    return unsubscribe;
  }, [mailboxId]);

  return { history, isLoading, error };
}
