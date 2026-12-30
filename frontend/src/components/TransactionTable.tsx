import type { TransactionEntry, TransactionParty } from '../types/api'
import { formatCurrency, formatDateTime, maskAccountNumber, partyBank, partyName, titleCase } from '../lib/format'

interface TransactionTableProps {
  entries: TransactionEntry[]
  emptyLabel?: string
}

function PartyCell({ party, fallbackName }: { party?: TransactionParty | null; fallbackName: string }) {
  if (!party) {
    return (
      <td>
        <span className="party-cell">
          <strong>{fallbackName}</strong>
          <small>—</small>
        </span>
      </td>
    )
  }
  return (
    <td>
      <span className="party-cell">
        <strong>{partyName(party, fallbackName)}</strong>
        <small>
          {party.accountNumber ? maskAccountNumber(party.accountNumber) : 'Cash / bank counter'}
        </small>
        <small>{partyBank(party)}</small>
      </span>
    </td>
  )
}

export function TransactionTable({ entries, emptyLabel = 'No transactions to show yet.' }: TransactionTableProps) {
  if (entries.length === 0) {
    return <p className="empty-copy">{emptyLabel}</p>
  }

  return (
    <div className="table-wrap">
      <table className="data-table transaction-table">
        <thead>
          <tr>
            <th scope="col">Date</th>
            <th scope="col">Transaction</th>
            <th scope="col">Sent by</th>
            <th scope="col">Received by</th>
            <th scope="col" className="numeric">
              Amount
            </th>
            <th scope="col" className="numeric">
              Balance after
            </th>
          </tr>
        </thead>
        <tbody>
          {entries.map((entry) => (
            <tr key={entry.entryId}>
              <td>
                <span className="cell-strong">{formatDateTime(entry.occurredAt)}</span>
                <small className="cell-sub">{entry.reference}</small>
              </td>
              <td>
                <span className={`txn-pill ${entry.direction === 'CREDIT' ? 'credit' : 'debit'}`}>
                  {titleCase(entry.type)}
                </span>
                <small className="cell-sub">{entry.description || '—'}</small>
              </td>
              <PartyCell party={entry.sender} fallbackName="Cash / bank counter" />
              <PartyCell party={entry.receiver} fallbackName="Cash / bank counter" />
              <td className={`numeric ${entry.direction === 'CREDIT' ? 'amount-credit' : 'amount-debit'}`}>
                {entry.direction === 'CREDIT' ? '+' : '−'}
                {formatCurrency(entry.amount)}
              </td>
              <td className="numeric">{formatCurrency(entry.balanceAfter)}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  )
}
