import { useMailboxes } from '@/hooks/use-mailboxes';

export function useDashboard() {
  const { mailboxes, isLoading, error } = useMailboxes();

  return {
    mailboxes,
    isLoading,
    error,
    isEmpty: !isLoading && mailboxes.length === 0,
  };
}
