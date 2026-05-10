import { useMailbox } from '@/hooks/use-mailbox';
import { useMailboxHistory } from '@/hooks/use-mailbox-history';

export function useMailboxDetail(mailboxId: string | undefined) {
  const {
    mailbox,
    isLoading: isMailboxLoading,
    error: mailboxError,
  } = useMailbox(mailboxId);

  const {
    history,
    isLoading: isHistoryLoading,
    error: historyError,
  } = useMailboxHistory(mailboxId);

  return {
    mailbox,
    history,
    isLoading: isMailboxLoading || isHistoryLoading,
    error: mailboxError || historyError,
  };
}
