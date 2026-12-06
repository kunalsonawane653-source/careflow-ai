import React from "react"
import { describe, it, expect, beforeEach, afterEach, vi } from 'vitest'
import { render, screen, waitFor } from '@testing-library/react'
import { ReceptionistDashboard } from './ReceptionistDashboard'

// Mock the api module properly - mock the named exports that the component uses
vi.mock('@/services/api.service', () => {
  return {
    getAppointmentsStats: vi.fn(),
    getBillingStats: vi.fn(),
    AppointmentStats: {},
    BillingStats: {},
  }
})

import { getAppointmentsStats, getBillingStats } from '@/services/api.service'

describe('ReceptionistDashboard', () => {
  beforeEach(() => {
    localStorage.setItem('token', 'mock-jwt-receptionist-token')
    vi.clearAllMocks()
  })

  afterEach(() => {
    localStorage.clear()
  })

  it('renders loading state initially', () => {
    render(<ReceptionistDashboard />)

    const loadingElement = screen.getByText('Loading...')
    expect(loadingElement).toBeInTheDocument()
  })

  it('shows dashboard content after data loads', async () => {
    ;(getAppointmentsStats as any).mockResolvedValueOnce({
      total: 42,
      today: 6,
      pending: 12,
      confirmed: 24,
      cancelled: 3,
    })
    ;(getBillingStats as any).mockResolvedValueOnce({
      totalInvoices: 87,
      paid: 52,
      pending: 23,
      overdue: 8,
      totalRevenue: 45800,
    })

    render(<ReceptionistDashboard />)

    await waitFor(() => {
      expect(screen.queryByText('Loading...')).toBeNull()
    })

    // Receipts use formatted currency $25,000 format
    expect(screen.getByText('$45,800')).toBeInTheDocument()
    expect(screen.getByText('87')).toBeInTheDocument()
    expect(screen.getByText('42')).toBeInTheDocument()
  })

  it('displays key statistics correctly', async () => {
    ;(getAppointmentsStats as any).mockResolvedValueOnce({
      total: 30,
      today: 4,
      pending: 10,
      confirmed: 16,
      cancelled: 2,
    })
    ;(getBillingStats as any).mockResolvedValueOnce({
      totalInvoices: 50,
      paid: 35,
      pending: 10,
      overdue: 3,
      totalRevenue: 25000,
    })

    render(<ReceptionistDashboard />)

    await waitFor(() => {
      const loadingElements = screen.queryByText('Loading...')
      expect(loadingElements).toBeNull()
    })

    // Receipts use formatted currency $25,000 format
    expect(screen.getByText('$25,000')).toBeInTheDocument()
    expect(screen.getByText('30')).toBeInTheDocument()
    expect(screen.getByText('35')).toBeInTheDocument()
  })
})