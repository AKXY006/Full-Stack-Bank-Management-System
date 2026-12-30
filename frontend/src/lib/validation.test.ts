import { describe, expect, it } from 'vitest'
import { bankSchema, openAccountSchema, registerSchema } from './validation'

describe('validation schemas', () => {
  it('requires a letter and a number in passwords', () => {
    const base = {
      fullName: 'Aanya Sharma',
      email: 'aanya@example.com',
      phone: '',
      confirmPassword: 'onlyletters',
    }
    const lettersOnly = registerSchema.safeParse({ ...base, password: 'onlyletters' })
    expect(lettersOnly.success).toBe(false)

    const valid = registerSchema.safeParse({ ...base, password: 'secret123', confirmPassword: 'secret123' })
    expect(valid.success).toBe(true)
  })

  it('enforces the minimum opening deposit for each account type', () => {
    expect(openAccountSchema.safeParse({ bankId: 1, accountType: 'SAVING', initialDeposit: 999 }).success).toBe(false)
    expect(openAccountSchema.safeParse({ bankId: 1, accountType: 'SAVING', initialDeposit: 1000 }).success).toBe(true)
    expect(openAccountSchema.safeParse({ bankId: 1, accountType: 'CURRENT', initialDeposit: 4999 }).success).toBe(false)
    expect(openAccountSchema.safeParse({ bankId: 1, accountType: 'CURRENT', initialDeposit: 5000 }).success).toBe(true)
    expect(openAccountSchema.safeParse({ bankId: 1, accountType: 'FIXED_DEPOSIT', initialDeposit: 9999 }).success).toBe(
      false,
    )
    expect(openAccountSchema.safeParse({ bankId: 1, accountType: 'FIXED_DEPOSIT', initialDeposit: 10000 }).success).toBe(
      true,
    )
  })

  it('validates bank branch details including nested address fields', () => {
    const branch = {
      bankName: 'Bankly Bank',
      ifscCode: 'BNKL0000123',
      branchName: 'Pune Camp',
      contactNumber: '9876543210',
      email: 'pune@bankly.local',
      address: { street: '12 Main Road', city: 'Pune', state: 'Maharashtra', pincode: '411001' },
    }
    expect(bankSchema.safeParse(branch).success).toBe(true)
    expect(bankSchema.safeParse({ ...branch, ifscCode: 'BAD' }).success).toBe(false)
    expect(bankSchema.safeParse({ ...branch, address: { ...branch.address, pincode: '123' } }).success).toBe(false)
  })
})
