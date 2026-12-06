import React, { createContext, useContext, useEffect, useState, ReactNode } from 'react'
import { jwtDecode } from 'jwt-decode'
import axios from 'axios'

interface User {
  id: number
  username: string
  email: string
  roles: string[]
  firstName: string
  lastName: string
}

interface AuthContextType {
  user: User | null
  token: string | null
  isAuthenticated: boolean
  loading: boolean
  login: (token: string) => void
  logout: () => void
}

const AuthContext = createContext<AuthContextType | undefined>(undefined)

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<User | null>(null)
  const [token, setToken] = useState<string | null>(localStorage.getItem('token'))
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    const initializeAuth = () => {
      const storedToken = localStorage.getItem('token')
      if (storedToken) {
        try {
          const decoded: any = jwtDecode(storedToken)
          if (decoded.exp * 1000 > Date.now()) {
            setToken(storedToken)
            setUser({
              id: decoded.id,
              username: decoded.username,
              email: decoded.email,
              roles: decoded.roles || ['PATIENT'],
              firstName: decoded.firstName,
              lastName: decoded.lastName,
            })
          } else {
            localStorage.removeItem('token')
          }
        } catch (error) {
          localStorage.removeItem('token')
        }
      }
      setLoading(false)
    }

    initializeAuth()
  }, [])

  const login = (newToken: string) => {
    localStorage.setItem('token', newToken)
    setToken(newToken)
    const decoded: any = jwtDecode(newToken)
    setUser({
      id: decoded.id,
      username: decoded.username,
      email: decoded.email,
      roles: decoded.roles || ['PATIENT'],
      firstName: decoded.firstName,
      lastName: decoded.lastName,
    })
  }

  const logout = () => {
    localStorage.removeItem('token')
    setToken(null)
    setUser(null)
  }

  return (
    <AuthContext.Provider value={{
      user,
      token,
      isAuthenticated: !!user,
      loading,
      login,
      logout
    }}>
      {children}
    </AuthContext.Provider>
  )
}

export function useAuth() {
  const context = useContext(AuthContext)
  if (!context) {
    throw new Error('useAuth must be used within an AuthProvider')
  }
  return context
}
