import { useEffect, useState } from 'react';
import { subscribeToMailbox } from '@/services/mailbox-service';
import type { Mailbox } from '@/types/mailbox';

interface UseMailboxResult {
  mailbox: Mailbox | null;
  isLoading: boolean;
  error: Error | null;
}

export function useMailbox(mailboxId: string | undefined): UseMailboxResult {
  const [mailbox, setMailbox] = useState<Mailbox | null>(null);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState<Error | null>(null);

  useEffect(() => {
    if (!mailboxId) {
      setMailbox(null);
      setIsLoading(false);
      return;
    }

    setIsLoading(true);
    setError(null);

    const unsubscribe = subscribeToMailbox(
      mailboxId,
      (newMailbox) => {
        setMailbox(newMailbox);
        setIsLoading(false);
      },
      (err) => {
        setError(err);
        setIsLoading(false);
      }
    );

    return unsubscribe;
  }, [mailboxId]);

  return { mailbox, isLoading, error };
}
