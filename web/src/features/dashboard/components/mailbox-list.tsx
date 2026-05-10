import { MailboxCard } from './mailbox-card';
import type { Mailbox } from '@/types/mailbox';

interface MailboxListProps {
  mailboxes: Mailbox[];
}

export function MailboxList({ mailboxes }: MailboxListProps) {
  return (
    <div className="flex flex-col gap-5">
      {mailboxes.map((mailbox) => (
        <MailboxCard key={mailbox.id} mailbox={mailbox} />
      ))}
    </div>
  );
}
