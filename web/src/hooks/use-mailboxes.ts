import { useEffect, useState } from 'react';
import { useAuth } from './use-auth';
import { subscribeToUserMailboxes } from '@/services/mailbox-service';
import type { Mailbox } from '@/types/mailbox';

interface UseMailboxesResult {
  mailboxes: Mailbox[];
  isLoading: boolean;
  error: Error | null;
}

export function useMailboxes(): UseMailboxesResult {
  const { user } = useAuth();
  const [mailboxes, setMailboxes] = useState<Mailbox[]>([]);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState<Error | null>(null);

  useEffect(() => {
    if (!user) {
      setMailboxes([]);
      setIsLoading(false);
      return;
    }

    setIsLoading(true);
    setError(null);

    const unsubscribe = subscribeToUserMailboxes(
      user.uid,
      (newMailboxes) => {
        setMailboxes(newMailboxes);
        setIsLoading(false);
      },
      (err) => {
        setError(err);
        setIsLoading(false);
      }
    );

    return unsubscribe;
  }, [user]);

  return { mailboxes, isLoading, error };
}
