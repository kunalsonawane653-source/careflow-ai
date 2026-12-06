import React from 'react'
import { useAuth } from '@/hooks/useAuth'
import { Navigate } from 'react-router-dom'

export const RoleBasedRoute: React.FC = ({ children, allowedRoles }) => {
  const { user, isAuthenticated } = useAuth()

  if (!isAuthenticated) {
    return <Navigate to="/login" replace />
  }

  if (user && !allowedRoles.some((role) => user.roles.includes(role) || user.roles.includes(`ROLE_${role}`))) {
    return <Navigate to="/login" replace />
  }

  return <>{children}</>
}
