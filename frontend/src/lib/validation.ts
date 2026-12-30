import { z } from 'zod'
import type { FieldValues, Path, UseFormSetError } from 'react-hook-form'
import { ApiError } from '../api/client'

const phonePattern = /^[6-9]\d{9}$/

export const loginSchema = z.object({
  email: z.email('Enter a valid email address'),
  password: z.string().min(1, 'Password is required'),
})

export const registerSchema = z
  .object({
    fullName: z
      .string()
      .trim()
      .min(2, 'Enter your full name')
      .max(100, 'Full name must not exceed 100 characters'),
    email: z.email('Enter a valid email address'),
    phone: z
      .string()
      .trim()
      .refine((value) => value === '' || phonePattern.test(value), 'Enter a valid 10-digit Indian mobile number')
      .optional(),
    password: z
      .string()
      .min(8, 'Password must be at least 8 characters')
      .max(72, 'Password must not exceed 72 characters')
      .refine((value) => /[A-Za-z]/.test(value) && /\d/.test(value), 'Use at least one letter and one number'),
    confirmPassword: z.string().min(1, 'Confirm your password'),
  })
  .refine((values) => values.password === values.confirmPassword, {
    path: ['confirmPassword'],
    message: 'Passwords do not match',
  })

const minimumDepositByType = {
  SAVING: 1000,
  CURRENT: 5000,
  FIXED_DEPOSIT: 10000,
} as const

export const minimumOpeningDeposit = minimumDepositByType

export const openAccountSchema = z
  .object({
    bankId: z.number({ error: 'Select a bank branch' }).int('Select a bank branch').positive('Select a bank branch'),
    accountType: z.enum(['SAVING', 'CURRENT', 'FIXED_DEPOSIT']),
    initialDeposit: z.number({ error: 'Enter an opening deposit' }).positive('Enter an opening deposit'),
  })
  .superRefine((values, context) => {
    const minimum = minimumDepositByType[values.accountType]
    if (Number.isFinite(values.initialDeposit) && values.initialDeposit < minimum) {
      context.addIssue({
        code: 'custom',
        path: ['initialDeposit'],
        message: `Minimum opening deposit is ₹${minimum.toLocaleString('en-IN')} for this product`,
      })
    }
  })

export const transferSchema = z
  .object({
    senderAccountNumber: z
      .number({ error: 'Select your account' })
      .int('Select your account')
      .positive('Select your account'),
    receiverAccountNumber: z
      .number({ error: 'Enter the recipient account number' })
      .int('Enter the recipient account number')
      .positive('Enter the recipient account number'),
    amount: z.number({ error: 'Enter an amount' }).positive('Amount must be greater than 0'),
    description: z.string().trim().max(255, 'Description must not exceed 255 characters').optional(),
  })
  .refine((values) => values.senderAccountNumber !== values.receiverAccountNumber, {
    path: ['receiverAccountNumber'],
    message: 'Choose a different recipient account',
  })

export const moneySchema = z.object({
  accountNumber: z
    .number({ error: 'Enter an account number' })
    .int('Enter an account number')
    .positive('Enter an account number'),
  amount: z.number({ error: 'Enter an amount' }).positive('Amount must be greater than 0'),
  description: z.string().trim().max(255, 'Description must not exceed 255 characters').optional(),
})

export const amountSchema = z.object({
  amount: z.number({ error: 'Enter an amount' }).positive('Amount must be greater than 0'),
  description: z.string().trim().max(255, 'Description must not exceed 255 characters').optional(),
})

export const beneficiarySchema = z.object({
  name: z
    .string()
    .trim()
    .min(2, 'Enter the beneficiary name')
    .max(100, 'Name must not exceed 100 characters'),
  accountNumber: z
    .number({ error: 'Enter a valid account number' })
    .int('Enter a valid account number')
    .positive('Enter a valid account number'),
  bankName: z.string().trim().max(150, 'Bank name must not exceed 150 characters').optional(),
  nickname: z.string().trim().max(50, 'Nickname must not exceed 50 characters').optional(),
})

const emailPattern = /^[^\s@]+@[^\s@]+\.[^\s@]+$/

export const bankSchema = z.object({
  bankName: z
    .string()
    .trim()
    .min(2, 'Enter the bank name')
    .max(150, 'Bank name must not exceed 150 characters'),
  ifscCode: z
    .string()
    .trim()
    .regex(/^[A-Za-z]{4}0[A-Za-z0-9]{6}$/, 'IFSC must be 11 characters, for example BNKL0000001'),
  branchName: z
    .string()
    .trim()
    .min(2, 'Enter the branch name')
    .max(150, 'Branch name must not exceed 150 characters'),
  contactNumber: z
    .string()
    .trim()
    .regex(phonePattern, 'Enter a valid 10-digit Indian mobile number'),
  email: z
    .string()
    .trim()
    .refine((value) => value === '' || emailPattern.test(value), 'Enter a valid email address'),
  address: z.object({
    street: z.string().trim().min(2, 'Enter the street address').max(255, 'Street must not exceed 255 characters'),
    city: z.string().trim().min(2, 'Enter the city').max(100, 'City must not exceed 100 characters'),
    state: z.string().trim().min(2, 'Enter the state').max(100, 'State must not exceed 100 characters'),
    pincode: z.string().trim().regex(/^\d{6}$/, 'Pincode must be exactly 6 digits'),
  }),
})

export const profileSchema = z.object({
  fullName: z
    .string()
    .trim()
    .min(2, 'Enter your full name')
    .max(100, 'Full name must not exceed 100 characters'),
  phone: z
    .string()
    .trim()
    .refine((value) => value === '' || phonePattern.test(value), 'Enter a valid 10-digit Indian mobile number')
    .optional(),
})

export const changePasswordSchema = z
  .object({
    currentPassword: z.string().min(1, 'Enter your current password'),
    newPassword: z
      .string()
      .min(8, 'Password must be at least 8 characters')
      .max(72, 'Password must not exceed 72 characters')
      .refine((value) => /[A-Za-z]/.test(value) && /\d/.test(value), 'Use at least one letter and one number'),
    confirmPassword: z.string().min(1, 'Confirm the new password'),
  })
  .refine((values) => values.newPassword === values.confirmPassword, {
    path: ['confirmPassword'],
    message: 'Passwords do not match',
  })

export type LoginValues = z.infer<typeof loginSchema>
export type RegisterValues = z.infer<typeof registerSchema>
export type OpenAccountValues = z.infer<typeof openAccountSchema>
export type TransferValues = z.infer<typeof transferSchema>
export type MoneyValues = z.infer<typeof moneySchema>
export type AmountValues = z.infer<typeof amountSchema>
export type BeneficiaryValues = z.infer<typeof beneficiarySchema>
export type BankValues = z.infer<typeof bankSchema>
export type ProfileValues = z.infer<typeof profileSchema>
export type ChangePasswordValues = z.infer<typeof changePasswordSchema>

/**
 * Copies Spring's per-field validation errors onto the matching form fields and
 * returns a banner-level message for the user.
 */
export function applyServerErrors<T extends FieldValues>(
  error: unknown,
  setError: UseFormSetError<T>,
): string {
  if (error instanceof ApiError) {
    for (const [field, message] of Object.entries(error.fieldErrors)) {
      setError(field as Path<T>, { type: 'server', message })
    }
    return error.message
  }
  return error instanceof Error ? error.message : 'Something went wrong. Please try again.'
}
