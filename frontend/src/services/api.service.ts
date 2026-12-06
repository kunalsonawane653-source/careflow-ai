import axios, { AxiosInstance, AxiosError } from 'axios';

const API_BASE_URL = 'http://localhost:8080';

export const api: AxiosInstance = axios.create({
  baseURL: API_BASE_URL,
  timeout: 10000,
  headers: {
    'Content-Type': 'application/json',
  },
});

// Add auth token interceptor - automatically includes JWT token
api.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem('token');
    if (token) {
      config.headers.Authorization = `Bearer ${token}`;
    }
    return config;
  },
  (error) => {
    return Promise.reject(error);
  }
);

// ==========================================
// Auth Endpoints
// ==========================================

export interface LoginResponse {
  token: string;
  refreshToken: string;
  tokenType: string;
  id: number;
  username: string;
  email: string;
  roles: string[];
  firstName: string;
  lastName: string;
}

export interface SignupResponse {
  user: {
    id: number;
    username: string;
    email: string;
    roles: string[];
    firstName: string;
    lastName: string;
  };
  message: string;
}

export interface RefreshTokenResponse {
  access_token: string;
  expires_in: number;
  token_type: string;
}

// Login user
export const login = async (username: string, password: string) => {
  const response = await api.post<{ data: LoginResponse }>('/api/v1/auth/signin', {
    username,
    password,
  });
  return response.data.data;
};

// Register new user
export const register = async (username: string, email: string, password: string, firstName: string, lastName: string) => {
  const response = await api.post<{ data: SignupResponse }>('/api/v1/auth/signup', {
    username,
    email,
    password,
    firstName,
    lastName,
  });
  return response.data.data;
};

// Refresh authentication token
export const refreshToken = async (refreshToken: string) => {
  const response = await api.post<RefreshTokenResponse>('/api/v1/auth/refresh-token', {
    refreshToken,
  });
  return response.data;
};

// Get current user profile
export const getProfile = async () => {
  const response = await api.get('/api/v1/auth/me');
  return response.data;
};

// ==========================================
// Appointment Endpoints
// ==========================================

export interface Appointment {
  id: number | string;
  patientName: string;
  doctorName: string;
  dateTime: string;
  duration: number;
  status: 'scheduled' | 'completed' | 'cancelled';
  reason?: string;
}

export interface CreateAppointmentRequest {
  patientId: number | string;
  doctorId: number | string;
  dateTime: string;
  duration?: number;
  reason?: string;
}

export interface AppointmentResponse {
  id: number | string;
  patient: {
    id: number;
    firstName: string;
    lastName: string;
  };
  doctor: {
    id: number;
    firstName: string;
    lastName: string;
    specialization: string;
  };
  dateTime: string;
  duration: number;
  status: string;
  reason?: string;
}

// Get all appointments (with optional filters)
export const getAppointments = async (params?: {
  patientId?: number | string;
  doctorId?: number | string;
  status?: string;
  dateRange?: [string, string];
}) => {
  const response = await api.get('/api/v1/appointments', { params });
  return response.data;
};

// Get appointments by patient
export const getAppointmentsByPatient = async (patientId: number | string) => {
  const response = await api.get(`/api/v1/appointments/patient/${patientId}`);
  return response.data;
};

// Get appointments by doctor
export const getAppointmentsByDoctor = async (doctorId: number | string) => {
  const response = await api.get(`/api/v1/appointments/doctor/${doctorId}`);
  return response.data;
};

// Create new appointment
export const createAppointment = async (appointment: CreateAppointmentRequest) => {
  const response = await api.post<AppointmentResponse>('/api/v1/appointments', appointment);
  return response.data;
};

// Get appointment by ID
export const getAppointmentById = async (id: number | string) => {
  const response = await api.get(`/api/v1/appointments/${id}`);
  return response.data;
};

// ==========================================
// Doctor Endpoints
// ==========================================

export interface Doctor {
  id: number;
  firstName: string;
  lastName: string;
  specialization: string;
  licenseNumber: string;
  patientNumber: string;
  consultationFee: number;
}

export interface DoctorResponse {
  id: number;
  firstName: string;
  lastName: string;
  specialization: string;
  licenseNumber: string;
  patientNumber: string;
  consultationFee: number;
  email: string;
  phone: string;
}

export interface DoctorsStats {
  totalDoctors: number;
  activeDoctors: number;
  avgRating: number;
}

// Get all doctors
export const getDoctors = async () => {
  const response = await api.get('/api/v1/doctors');
  return response.data;
};

// Get doctor by ID
export const getDoctorById = async (id: number) => {
  const response = await api.get(`/api/v1/doctors/${id}`);
  return response.data;
};

// Get available doctors (for scheduling)
export const getAvailableDoctors = async (dateTime?: string) => {
  const params = dateTime ? { dateTime } : {};
  const response = await api.get('/api/v1/doctors/available', { params });
  return response.data;
};

// ==========================================
// Patient Endpoints
// ==========================================

export interface Patient {
  id: number;
  firstName: string;
  lastName: string;
  dateOfBirth?: string;
  gender?: string;
  bloodGroup?: string;
  phone?: string;
  address?: string;
  emergencyContactName?: string;
  emergencyContactPhone?: string;
}

export interface PatientResponse {
  id: number;
  firstName: string;
  lastName: string;
  patientNumber: string;
  dateOfBirth?: string;
  gender?: string;
  bloodGroup?: string;
  phone?: string;
  address?: string;
  emergencyContactName?: string;
  emergencyContactPhone?: string;
}

// Get patient by ID
export const getPatientById = async (patientId: number) => {
  const response = await api.get(`/api/v1/patients/${patientId}`);
  return response.data;
};

// Search patients
export const searchPatients = async (keyword: string) => {
  const response = await api.get('/api/v1/patients/search', { params: { keyword } });
  return response.data;
};

// Get current patient profile (for authenticated patient user)
export const getCurrentPatient = async () => {
  const response = await api.get('/api/v1/patients/me');
  return response.data;
};

// ==========================================
// Billing/Invoice Endpoints
// ==========================================

export interface Invoice {
  id: number;
  invoiceNumber: string;
  patient: {
    id: number;
    firstName: string;
    lastName: string;
  };
  doctor?: {
    id: number;
    firstName: string;
    lastName: string;
  };
  totalAmount: number;
  taxAmount: number;
  discountAmount: number;
  grandTotal: number;
  status: 'PENDING' | 'PAID' | 'OVERDUE' | 'CANCELLED';
  issueDate: string;
  dueDate: string;
  notes?: string;
}

export interface PaymentRequest {
  invoiceId: number | string;
  patientId: number | string;
  amountPaid: number;
  paymentMethod: string;
  transactionId?: string;
}

export interface PaymentResponse {
  id: number;
  invoice: {
    id: number;
    invoiceNumber: string;
  };
  patient: {
    id: number;
    firstName: string;
    lastName: string;
  };
  amountPaid: number;
  paymentMethod: string;
  transactionId?: string;
  status: string;
  createdAt: string;
}

// Get invoices by patient
export const getInvoicesByPatient = async (patientId: number | string) => {
  const response = await api.get(`/api/v1/billing/invoices/patient/${patientId}`);
  return response.data;
};

// Get pending invoices
export const getPendingInvoices = async () => {
  const response = await api.get('/api/v1/billing/invoices/pending');
  return response.data;
};

// Get overdue invoices
export const getOverdueInvoices = async () => {
  const response = await api.get('/api/v1/billing/invoices/overdue');
  return response.data;
};

// Get invoices by date range
export const getInvoicesByDateRange = async (start: string, end: string) => {
  const response = await api.get('/api/v1/billing/invoices/date-range', {
    params: { start, end },
  });
  return response.data;
};

// Record a payment
export const recordPayment = async (payment: PaymentRequest) => {
  const response = await api.post<PaymentResponse>('/api/v1/billing/payments', payment);
  return response.data;
};

// Get revenue report
export const getRevenueReport = async (start: string, end: string) => {
  const response = await api.get('/api/v1/billing/reports/revenue', {
    params: { start, end },
  });
  return response.data;
};

// ==========================================
// AI Service Endpoints
// ==========================================

export interface NoShowPrediction {
  probability: number;
  riskCategory: 'LOW' | 'MEDIUM' | 'HIGH';
  recommendation: string;
}

export interface AppointmentData {
  leadTimeDays: number;
  dayOfWeek: number;
  appointmentType: string;
  previousCancellations?: number;
  historicalAttendanceRate?: number;
}

export interface DemandForecast {
  date: string;
  predictedAppointments: number;
  confidenceLow: number;
  confidenceHigh: number;
}

export interface AIRequest {
  model: string;
  messages: string[];
  maxTokens?: number;
  temperature?: number;
}

// Predict no-show probability
export const predictNoShow = async (appointmentData: AppointmentData) => {
  const response = await api.post<NoShowPrediction>('/ai/predict/no-show', appointmentData);
  return response.data;
};

// Forecast appointment demand
export const forecastDemand = async (daysAhead: number = 7) => {
  const response = await api.post<DemandForecast[]>('/ai/forecast/demand', { daysAhead });
  return response.data;
};

// Query AI gateway
export const queryAI = async (request: AIRequest) => {
  const response = await api.post('/ai/query', request);
  return response.data;
};

export interface AgentChatResponse {
  answer: string;
  tool_used: string | null;
  requires_confirmation: boolean;
  status: 'ok' | 'confirmation_required' | 'invalid_arguments' | 'error';
  mode: 'llm' | 'fallback';
  conversation_id: string | null;
}

export const sendAgentMessage = async (message: string, conversationId: string) => {
  const response = await api.post<AgentChatResponse>('/api/v1/agent/chat', {
    message,
    conversationId,
  });
  return response.data;
};

// List available AI models
export const listModels = async () => {
  const response = await api.get('/ai/models');
  return response.data;
};

// Get doctor workload analytics
export const getDoctorWorkload = async () => {
  const response = await api.get('/ai/analytics/workload');
  return response.data;
};

// ==========================================
// Stats Endpoints (for dashboards)
// ==========================================

export interface AppointmentStats {
  total: number;
  today: number;
  upcoming: number;
  inProgress: number;
  completed: number;
  pending?: number;
  confirmed?: number;
  cancelled?: number;
}

export interface DoctorStats {
  totalPatients: number;
  avgRating: number;
  upcomingAppointments: number;
}

export interface BillingStats {
  totalInvoices: number;
  paid: number;
  pending: number;
  overdue: number;
  totalRevenue: number;
}

// Get appointment statistics
export const getAppointmentsStats = async () => {
  const response = await api.get<AppointmentStats>('/api/v1/appointments/stats');
  return response.data;
};

// Get doctor statistics
export const getDoctorStats = async () => {
  const response = await api.get<DoctorStats>('/api/v1/doctors/stats');
  return response.data;
};

// Get billing statistics
export const getBillingStats = async () => {
  const response = await api.get<BillingStats>('/api/v1/billing/stats');
  return response.data;
};

// ==========================================
// Health Check
// ==========================================

export const checkHealth = async () => {
  const response = await api.get('/health');
  return response.data;
};

// ==========================================
// Error Handling
// ==========================================

export class APIError extends Error {
  status: number;
  response: AxiosError['response'];

  constructor(message: string, status: number, response: AxiosError['response']) {
    super(message);
    this.status = status;
    this.response = response;
  }
}

// Handle API errors uniformly
export const handleAPIError = (error: AxiosError): APIError => {
  if (error.response) {
    // The request was made and the server responded with a status code
    // that falls out of the range of 2xx
    return new APIError(
      error.response.data?.detail || error.response.data?.message || 'API Error',
      error.response.status,
      error.response
    );
  } else if (error.request) {
    // The request was made but no response was received
    return new APIError(
      'No response from server. Please check if the backend is running.',
      0,
      null
    );
  } else {
    // Something happened in setting up the request
    return new APIError(error.message, 0, null);
  }
};

export default api;
