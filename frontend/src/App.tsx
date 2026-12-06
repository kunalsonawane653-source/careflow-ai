import React from 'react'
import { Routes, Route, Navigate } from 'react-router-dom'
import { Toaster } from 'react-hot-toast'

// Pages
import { AdminDashboard } from './pages/admin/Dashboard'
import { DoctorDashboard } from './pages/doctor/Dashboard'
import { ReceptionistDashboard } from './pages/receptionist/Dashboard'
import { PatientPortal } from './pages/patient/PatientPortal'
import { LoginPage } from './pages/auth/LoginPage'
import { RegisterPage } from './pages/auth/RegisterPage'

// Auth middleware

// Components
import ProtectedRoute from './components/ProtectedRoute'
import { RoleBasedRoute } from './components/RoleBasedRoute'
import { HospitalAssistant } from './components/HospitalAssistant'

function App() {
  return (
    <div className="min-h-screen bg-gray-50">
      <Routes>
        <Route path="/login" element={<LoginPage />} />
        <Route path="/register" element={<RegisterPage />} />

        <Route path="/admin/*" element={
          <ProtectedRoute>
            <RoleBasedRoute allowedRoles={['ADMIN']}>
              <AdminDashboard />
            </RoleBasedRoute>
          </ProtectedRoute>
        } />

        <Route path="/doctor/*" element={
          <ProtectedRoute>
            <RoleBasedRoute allowedRoles={['DOCTOR']}>
              <DoctorDashboard />
            </RoleBasedRoute>
          </ProtectedRoute>
        } />

        <Route path="/receptionist/*" element={
          <ProtectedRoute>
            <RoleBasedRoute allowedRoles={['RECEPTIONIST']}>
              <ReceptionistDashboard />
            </RoleBasedRoute>
          </ProtectedRoute>
        } />

        <Route path="/patient/*" element={
          <ProtectedRoute>
            <RoleBasedRoute allowedRoles={['PATIENT']}>
              <PatientPortal />
            </RoleBasedRoute>
          </ProtectedRoute>
        } />

        <Route path="/" element={<Navigate to="/login" replace />} />
      </Routes>

      <HospitalAssistant />

      <Toaster position="top-right" />
    </div>
  )
}

export default App
