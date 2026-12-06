import React, { useEffect, useState } from 'react'
import { Card, CardHeader, CardTitle, CardContent, CardFooter } from '@/components/ui/card'
import { Button } from '@/components/ui/button'
import { Table, TableHeader, TableBody, TableRow, TableCell, TableHead } from '@/components/ui/table'
import { Calendar, Shield, Users, CalendarXCheck, TrendingUp, X, Clock } from 'lucide-react'
import { api, type Appointment, type PatientStats } from '@/services/api.service'

export const PatientPortal: React.FC = () => {
  const [stats, setStats] = useState<PatientStats>({
    totalAppointments: 0,
    upcoming: 0,
    completed: 0,
    cancelled: 0,
    nextAppointment: undefined,
  })

  const [appointments, setAppointments] = useState<Appointment[]>([])

  const [loading, setLoading] = useState(true)

  useEffect(() => {
    const loadData = async () => {
      try {
        // Fetch patient stats from API
        const statsResponse = await api.getCurrentPatient()
        setStats({
          totalAppointments: statsResponse.totalAppointments,
          upcoming: statsResponse.upcoming,
          completed: statsResponse.completed,
          cancelled: statsResponse.cancelled,
          nextAppointment: statsResponse.nextAppointment,
        })

        // Fetch appointments from API
        const appointmentsResponse = await api.getAppointmentsByPatient(
          statsResponse.totalAppointments > 0 ? 1 : 0
        )
        setAppointments(appointmentsResponse)
      } catch (error) {
        console.error('Failed to load patient data:', error)
      } finally {
        setLoading(false)
      }
    }

    loadData()
  }, [])

  if (loading) {
    return <div className="flex items-center justify-center min-h-screen"><span className="text-gray-500">Loading...</span></div>
  }

  return (
    <div className="py-6">
      {/* Patient Statistics Section */}
      <div className="grid grid-cols-1 gap-4 md:grid-cols-3 py-6">
        <Card>
          <CardHeader>
            <CardTitle>Total Appointments</CardTitle>
          </CardHeader>
          <CardContent>
            <p className="text-3xl font-bold">{stats.totalAppointments}</p>
            <p className="text-sm text-gray-500">appointments</p>
          </CardContent>
        </Card>

        <Card>
          <CardHeader>
            <CardTitle>Upcoming ({stats.upcoming})</CardTitle>
          </CardHeader>
          <CardContent>
            <p className="text-3xl font-bold">{stats.upcoming}</p>
            <p className="text-sm text-gray-500">upcoming</p>
          </CardContent>
        </Card>

        <Card>
          <CardHeader>
            <CardTitle>Completed ({stats.completed})</CardTitle>
          </CardHeader>
          <CardContent>
            <p className="text-3xl font-bold">{stats.completed}</p>
            <p className="text-sm text-gray-500">completed</p>
          </CardContent>
        </Card>
      </div>

      {/* Next Appointment Banner */}
      {stats.nextAppointment && (
        <div className="bg-patient/10 border-l-4 border-patient py-4 mb-6">
          <div className="flex items-start">
            <Clock className="h-5 w-5 mr-3 mt-1 text-patient" />
            <div>
              <p className="font-medium">Next Appointment</p>
              <p className="text-sm">{stats.nextAppointment}</p>
            </div>
          </div>
        </div>
      )}

      {/* Appointment List */}
      <div className="space-y-4">
        {appointments.map((appointment) => (
          <Card key={appointment.id} className="p-4">
            <div className="flex items-start justify-between">
              <div>
                <p className="font-medium">{appointment.patientName}</p>
                <p className="text-xs text-gray-500">{appointment.doctorName}</p>
              </div>
              <span className="text-xs {appointment.status === 'scheduled' ? 'text-patient' : appointment.status === 'completed' ? 'text-green-500' : 'text-red-500'}">
                {appointment.status}
              </span>
            </div>
            <div className="mt-2 text-sm">
              <p>
                <Calendar className="mr-1 h-4 w-4" /> {appointment.dateTime}
              </p>
              {appointment.reason && (
                <p className="text-xs text-gray-400">
                  {appointment.reason}
                </p>
              )}
            </div>
          </Card>
        ))}
      </div>

      {/* Action Section */}
      <div className="grid grid-cols-1 gap-4 md:grid-cols-3 py-6">
        <Card>
          <CardHeader>
            <CardTitle>Upcoming Appointments</CardTitle>
          </CardHeader>
          <CardContent>
            <p className="text-sm text-gray-500">
              No upcoming appointments scheduled.{" "}
              <Button className="btn btn-patient text-sm">Schedule New</Button>
            </p>
          </CardContent>
        </Card>

        <Card>
          <CardHeader>
            <CardTitle>Medical Records</CardTitle>
          </CardHeader>
          <CardContent>
            <p className="text-sm text-gray-500">
              Access your medical records and test results.
              <Button className="btn btn-patient text-sm">View Records</Button>
            </p>
          </CardContent>
        </Card>

        <Card>
          <CardHeader>
            <CardTitle>Billing</CardTitle>
          </CardHeader>
          <CardContent>
            <p className="text-sm text-gray-500">
              View invoices and payment history.
              <Button className="btn btn-patient text-sm">Pay Now</Button>
            </p>
          </CardContent>
        </Card>
      </div>
    </div>
  )
}