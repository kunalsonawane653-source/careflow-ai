import { describe, it, expect, beforeEach, afterEach } from 'vitest'

import api, {
  login,
  register,
  refreshToken,
  getProfile,
  getAppointments,
  getAppointmentsByPatient,
  getAppointmentsByDoctor,
  createAppointment,
  getDoctors,
  getDoctorById,
  getAvailableDoctors,
  getPatientById,
  searchPatients,
  getCurrentPatient,
  getInvoicesByPatient,
  getPendingInvoices,
  getOverdueInvoices,
  getInvoicesByDateRange,
  recordPayment,
  getRevenueReport,
  predictNoShow,
  forecastDemand,
  queryAI,
  listModels,
  getDoctorWorkload,
  checkHealth,
  APIError,
  handleAPIError,
} from '../services/api.service'

describe('API Service', () => {
  beforeEach(() => {
    // Clear localStorage before each test
    localStorage.clear()
  })

  describe('Authentication', () => {
    it('should have login function defined', () => {
      expect(typeof login).toBe('function')
    })

    it('should have register function defined', () => {
      expect(typeof register).toBe('function')
    })

    it('should have refreshToken function defined', () => {
      expect(typeof refreshToken).toBe('function')
    })

    it('should have getProfile function defined', () => {
      expect(typeof getProfile).toBe('function')
    })
  })

  describe('Appointments', () => {
    it('should have getAppointments function defined', () => {
      expect(typeof getAppointments).toBe('function')
    })

    it('should have getAppointmentsByPatient function defined', () => {
      expect(typeof getAppointmentsByPatient).toBe('function')
    })

    it('should have getAppointmentsByDoctor function defined', () => {
      expect(typeof getAppointmentsByDoctor).toBe('function')
    })

    it('should have createAppointment function defined', () => {
      expect(typeof createAppointment).toBe('function')
    })
  })

  describe('Doctors', () => {
    it('should have getDoctors function defined', () => {
      expect(typeof getDoctors).toBe('function')
    })

    it('should have getDoctorById function defined', () => {
      expect(typeof getDoctorById).toBe('function')
    })

    it('should have getAvailableDoctors function defined', () => {
      expect(typeof getAvailableDoctors).toBe('function')
    })
  })

  describe('Patients', () => {
    it('should have getPatientById function defined', () => {
      expect(typeof getPatientById).toBe('function')
    })

    it('should have searchPatients function defined', () => {
      expect(typeof searchPatients).toBe('function')
    })

    it('should have getCurrentPatient function defined', () => {
      expect(typeof getCurrentPatient).toBe('function')
    })
  })

  describe('Billing', () => {
    it('should have getInvoicesByPatient function defined', () => {
      expect(typeof getInvoicesByPatient).toBe('function')
    })

    it('should have getPendingInvoices function defined', () => {
      expect(typeof getPendingInvoices).toBe('function')
    })

    it('should have getOverdueInvoices function defined', () => {
      expect(typeof getOverdueInvoices).toBe('function')
    })

    it('should have getRevenueReport function defined', () => {
      expect(typeof getRevenueReport).toBe('function')
    })
  })

  describe('AI Service', () => {
    it('should have predictNoShow function defined', () => {
      expect(typeof predictNoShow).toBe('function')
    })

    it('should have forecastDemand function defined', () => {
      expect(typeof forecastDemand).toBe('function')
    })

    it('should have listModels function defined', () => {
      expect(typeof listModels).toBe('function')
    })

    it('should have getDoctorWorkload function defined', () => {
      expect(typeof getDoctorWorkload).toBe('function')
    })
  })

  describe('Health', () => {
    it('should have checkHealth function defined', () => {
      expect(typeof checkHealth).toBe('function')
    })
  })

  describe('Error Handling', () => {
    it('should have APIError class defined', () => {
      expect(APIError).toBeDefined()
    })

    it('should have handleAPIError function defined', () => {
      expect(typeof handleAPIError).toBe('function')
    })

    it('APIError should be an Error instance', () => {
      const error = new APIError('Test error', 404, null)
      expect(error instanceof Error).toBe(true)
    })

    it('APIError should have status property', () => {
      const error = new APIError('Test error', 404, null)
      expect(error.status).toBe(404)
    })

    it('APIError should have message property', () => {
      const error = new APIError('Test error', 404, null)
      expect(error.message).toBe('Test error')
    })
  })
})