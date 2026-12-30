import { describe, expect, it } from 'vitest'
import {
  accountTypeLabel,
  formatCurrency,
  initialsOf,
  maskAccountNumber,
  partyBank,
  partyName,
  titleCase,
  transactionHeadline,
} from '../lib/format'

describe('format helpers', () => {
  it('formats INR amounts with Indian grouping', () => {
    expect(formatCurrency(1234567.5)).toContain('₹')
    expect(formatCurrency(1234567.5)).toContain('12,34,567.50')
    expect(formatCurrency(null)).toBe('₹0.00')
  })

  it('masks account numbers leaving the last four digits', () => {
    expect(maskAccountNumber(123456789012)).toBe('•••• 9012')
    expect(maskAccountNumber('42')).toBe('•••• 42')
  })

  it('derives initials from a full name', () => {
    expect(initialsOf('Aanya Sharma')).toBe('AS')
    expect(initialsOf('')).toBe('BK')
  })

  it('turns enum values into readable labels', () => {
    expect(accountTypeLabel('FIXED_DEPOSIT')).toBe('Fixed deposit')
    expect(titleCase('ACCOUNT_OPENING')).toBe('Account Opening')
  })

  it('formats sender and receiver details for transaction rows', () => {
    const sender = {
      accountNumber: 100123456789,
      name: 'Aanya Sharma',
      bankName: 'Bankly Bank',
      branchName: 'Mumbai Central',
    }
    const receiver = {
      accountNumber: 100987654321,
      name: 'Rohan Mehta',
      bankName: 'Bankly Bank',
      branchName: 'Bengaluru Tech Park',
    }

    expect(partyName(sender)).toBe('Aanya Sharma')
    expect(partyName(null, 'cash')).toBe('cash')
    expect(partyBank(sender)).toBe('Bankly Bank · Mumbai Central')
    expect(partyBank({ bankName: null, branchName: null })).toBe('—')
    expect(
      transactionHeadline({ type: 'TRANSFER', direction: 'DEBIT', sender, receiver }),
    ).toBe('Sent to Rohan Mehta')
    expect(
      transactionHeadline({ type: 'TRANSFER', direction: 'CREDIT', sender, receiver }),
    ).toBe('Received from Aanya Sharma')
    expect(
      transactionHeadline({ type: 'DEPOSIT', direction: 'CREDIT', sender: { name: 'Cash Deposit' } }),
    ).toBe('Deposited by Cash Deposit')
  })
})
