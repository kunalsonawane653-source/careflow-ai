import React, { useEffect, useState } from 'react'
import { Card, CardHeader, CardTitle, CardContent, CardFooter } from '@/components/ui/card'
import { Button } from '@/components/ui/button'
import { Table, TableHeader, TableBody, TableRow, TableCell, TableHead } from '@/components/ui/table'
import { Calendar, Stethoscope, Users, Clock, Shield, Check, TrendingUp, X } from 'lucide-react'
import { getAppointmentsStats, getDoctorStats, type AppointmentStats, type DoctorStats } from '@/services/api.service'

export const DoctorDashboard: React.FC = () => {
  const [appointments, setAppointments] = useState<{
    total: number
    today: number
    upcoming: number
    inProgress: number
    completed: number
  }>({
    total: 0,
    today: 0,
    upcoming: 0,
    inProgress: 0,
    completed: 0,
  })

  const [doctorStats, setDoctorStats] = useState<DoctorStats>({
    totalPatients: 0,
    avgRating: 0,
    upcomingAppointments: 0,
  })

  const [loading, setLoading] = useState(true)

  useEffect(() => {
    const loadData = async () => {
      try {
        // Fetch appointments stats from API
        const appointmentsResponse = await getAppointmentsStats()
        setAppointments({
          total: appointmentsResponse.total,
          today: appointmentsResponse.today,
          upcoming: appointmentsResponse.upcoming,
          inProgress: appointmentsResponse.inProgress,
          completed: appointmentsResponse.completed,
        })

        // Fetch doctor stats from API
        const doctorResponse = await getDoctorStats()
        setDoctorStats({
          totalPatients: doctorResponse.totalPatients,
          avgRating: doctorResponse.avgRating,
          upcomingAppointments: doctorResponse.upcomingAppointments,
        })
      } catch (error) {
        console.error('Failed to load dashboard data:', error)
      } finally {
        setLoading(false)
      }
    }

    loadData()
  }, [])

  if (loading) {
    return (
      <div className="flex items-center justify-center min-h-screen">
        <span className="text-gray-500">Loading...</span>
      </div>
    )
  }

  return (
    <div className="py-6">
      {/* Doctor Stats Section */}
      <div className="grid grid-cols-1 gap-3 md:grid-cols-3 py-4">
        <Card className="p-4">
          <CardHeader>
            <div className="flex items-baseline justify-between">
              <div>
                <p className="text-2xl font-bold">{doctorStats.totalPatients}</p>
                <p className="text-sm text-gray-500">Patients</p>
              </div>
              <Users className="h-5 w-5 text-doctor" />
            </div>
          </CardHeader>
        </Card>

        <Card className="p-4">
          <CardHeader>
            <div className="flex items-baseline justify-between">
              <div>
                <p className="text-2xl font-bold">{doctorStats.avgRating}</p>
                <p className="text-sm text-gray-500">Avg Rating</p>
              </div>
            </div>
          </CardHeader>
        </Card>

        <Card className="p-4">
          <CardHeader>
            <div className="flex items-baseline justify-between">
              <div>
                <p className="text-2xl font-bold">{doctorStats.upcomingAppointments}</p>
                <p className="text-sm text-gray-500">Upcoming</p>
              </div>
              <Calendar className="h-5 w-5 text-doctor" />
            </div>
          </CardHeader>
        </Card>
      </div>

      {/* Appointment Statistics Section */}
      <div className="grid grid-cols-1 gap-4 md:grid-cols-2 py-6">
        {/* Today's Appointments */}
        <Card>
          <CardHeader>
            <CardTitle>Today ({appointments.today})</CardTitle>
          </CardHeader>
          <CardContent>
            <div className="flex items-baseline justify-between">
              <div>
                <p className="text-3xl font-bold">{appointments.today}</p>
                <p className="text-sm text-gray-500">appointments</p>
              </div>
              <Calendar className="h-5 w-5 text-green-500" />
            </div>
          </CardContent>
        </Card>

        {/* In Progress */}
        <Card>
          <CardHeader>
            <CardTitle>In Progress ({appointments.inProgress})</CardTitle>
          </CardHeader>
          <CardContent>
            <div className="flex items-baseline justify-between">
              <div>
                <p className="text-xl font-bold">{appointments.inProgress}</p>
                <p className="text-sm text-gray-500">in progress</p>
              </div>
              <Check className="h-5 w-5 text-green-500" />
            </div>
          </CardContent>
        </Card>

        {/* Upcoming */}
        <Card>
          <CardHeader>
            <CardTitle>Upcoming ({appointments.upcoming})</CardTitle>
          </CardHeader>
          <CardContent>
            <div className="flex items-baseline justify-between">
              <div>
                <p className="text-3xl font-bold">{appointments.upcoming}</p>
                <p className="text-sm text-gray-500">upcoming</p>
              </div>
              <Calendar className="h-5 w-5 text-doctor" />
            </div>
          </CardContent>
        </Card>

        {/* Total */}
        <Card>
          <CardHeader>
            <CardTitle>Total ({appointments.total})</CardTitle>
          </CardHeader>
          <CardContent>
            <div className="flex items-baseline justify-between">
              <div>
                <p className="text-3xl font-bold">{appointments.total}</p>
                <p className="text-sm text-gray-500">appointments</p>
              </div>
              <Stethoscope className="h-5 w-5 text-doctor" />
            </div>
          </CardContent>
        </Card>

        {/* Completed */}
        <Card>
          <CardHeader>
            <CardTitle>Completed ({appointments.completed})</CardTitle>
          </CardHeader>
          <CardContent>
            <div className="flex items-baseline justify-between">
              <div>
                <p className="text-xl font-bold">{appointments.completed}</p>
                <p className="text-sm text-gray-500">completed</p>
              </div>
              <X className="h-5 w-5 text-gray-300" />
            </div>
          </CardContent>
        </Card>
      </div>

      {/* Key Metrics Section */}
      <div className="grid grid-cols-1 gap-4 md:grid-cols-3 py-6">
        <div>
          <p className="text-lg text-gray-500">Total Patients</p>
          <p className="text-2xl font-bold">{doctorStats.totalPatients}</p>
        </div>
        <div>
          <p className="text-lg text-gray-500">Rating</p>
          <p className="text-2xl font-bold">{doctorStats.avgRating}/5</p>
        </div>
        <div>
          <p className="text-lg text-gray-500">Next Appointment</p>
          <p className="text-base text-gray-500">in 12 min</p>
        </div>
      </div>

      {/* Quick Actions */}
      <div className="grid grid-cols-1 gap-4 md:grid-cols-4 py-6">
        <Button className="btn btn-doctor">View Patient List</Button>
        <Button className="btn btn-doctor">Schedule Appointment</Button>
        <Button className="btn btn-secondary">View Calendar</Button>
        <Button className="btn btn-secondary">Settings</Button>
      </div>
    </div>
  )
}