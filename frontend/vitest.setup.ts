import { vi } from 'vitest'

// Mock lucide-react icons
vi.mock('lucide-react', () => ({
  Calendar: 'calendar',
  Users: 'users',
  Stethoscope: 'stethoscope',
  Clock: 'clock',
  Shield: 'shield',
  Check: 'check',
  TrendingUp: 'trending-up',
  X: 'x',
  CalendarXCheck: 'calendar-x-check',
  XMark: 'x-mark',
  CreditCard: 'credit-card',
  Settings: 'settings',
}))

// Mock react-router-dom
vi.mock('react-router-dom', async () => {
  const actual = await vi.importActual('react-router-dom')
  return {
    ...actual,
    useNavigate: vi.fn(() => () => {}),
    useLocation: vi.fn(() => ({ pathname: '/' })),
  }
})

// Mock react-hot-toast
vi.mock('react-hot-toast', () => ({
  toast: {
    success: vi.fn(),
    error: vi.fn(),
    loading: vi.fn(),
    dismiss: vi.fn(),
    custom: vi.fn(),
  },
  Toaster: 'toaster',
}))

// Mock jwt-decode
vi.mock('jwt-decode', () => ({
  jwtDecode: (token: string) => {
    try {
      const payload = token.split('.')[1]
      return JSON.parse(atob(payload))
    } catch {
      return {}
    }
  },
}))

// Add jest-dom matchers
import '@testing-library/jest-dom'
