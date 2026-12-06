import React from "react"
import { describe, it, expect, beforeEach, afterEach, vi } from 'vitest'
import { render, screen, waitFor } from '@testing-library/react'
import { DoctorDashboard } from './DoctorDashboard'

// Use vi.hoisted() to ensure mocks are created before vi.mock hoists
const mockedModule = vi.hoisted(() => ({
  getAppointmentsStats: vi.fn(),
  getDoctorStats: vi.fn(),
}))

vi.mock('@/services/api.service', () => mockedModule)

describe('DoctorDashboard', () => {
  beforeEach(() => {
    localStorage.setItem('token', 'mock-jwt-doctor-token')
    vi.clearAllMocks()
  })

  afterEach(() => {
    localStorage.clear()
  })

  it('renders loading state while data fetches', () => {
    render(<DoctorDashboard />)

    const loadingElement = screen.getByText('Loading...')
    expect(loadingElement).toBeInTheDocument()
  })

  it('shows dashboard content after data loads', async () => {
    mockedModule.getAppointmentsStats.mockResolvedValueOnce({
      total: 50,
      today: 5,
      upcoming: 25,
      inProgress: 2,
      completed: 18,
    })
    mockedModule.getDoctorStats.mockResolvedValueOnce({
      totalPatients: 200,
      avgRating: 4.5,
      upcomingAppointments: 30,
    })

    render(<DoctorDashboard />)

    await waitFor(() => {
      const loadingElements = screen.queryByText('Loading...')
      expect(loadingElements).toBeNull()
    }, { timeout: 5000 })

    expect(screen.getAllByText('50').length).toBeGreaterThan(0)
    expect(screen.getAllByText('200').length).toBeGreaterThan(0)
    expect(screen.getAllByText('4.5').length).toBeGreaterThan(0)
  })

  it('displays key statistics correctly', async () => {
    mockedModule.getAppointmentsStats.mockResolvedValueOnce({
      total: 34,
      today: 5,
      upcoming: 18,
      inProgress: 1,
      completed: 10,
    })
    mockedModule.getDoctorStats.mockResolvedValueOnce({
      totalPatients: 245,
      avgRating: 4.8,
      upcomingAppointments: 18,
    })

    render(<DoctorDashboard />)

    await waitFor(() => {
      const loadingElements = screen.queryByText('Loading...')
      expect(loadingElements).toBeNull()
    }, { timeout: 5000 })

    expect(screen.getAllByText('34').length).toBeGreaterThan(0)
    expect(screen.getAllByText('5').length).toBeGreaterThan(0)
    expect(screen.getAllByText('4.8').length).toBeGreaterThan(0)
  })
})
