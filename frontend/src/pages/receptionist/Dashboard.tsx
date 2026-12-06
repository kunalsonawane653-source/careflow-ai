import React from 'react'
import { Card, CardHeader, CardTitle, CardContent, CardFooter } from '@/components/ui/card'
import { Button } from '@/components/ui/button'
import { Table, TableHeader, TableBody, TableRow, TableCell, TableHead } from '@/components/ui/table'
import { Calendar, Users, CreditCard, CalendarXCheck, TrendingUp, Shield, Settings, X, Check } from 'lucide-react'
import { getAppointmentsStats, getBillingStats, type AppointmentStats, type BillingStats } from '@/services/api.service'

export const ReceptionistDashboard: React.FC = () => {
  const [appointments, setAppointments] = useState<AppointmentStats>({
    total: 0,
    today: 0,
    pending: 0,
    confirmed: 0,
    cancelled: 0,
  })

  const [billing, setBilling] = useState<BillingStats>({
    totalInvoices: 0,
    paid: 0,
    pending: 0,
    overdue: 0,
    totalRevenue: 0,
  })

  const [loading, setLoading] = useState(true)

  useEffect(() => {
    const loadData = async () => {
      try {
        // Fetch appointment stats from API
        const appointmentsResponse = await getAppointmentsStats()
        setAppointments({
          total: appointmentsResponse.total,
          today: appointmentsResponse.today,
          pending: appointmentsResponse.pending,
          confirmed: appointmentsResponse.confirmed,
          cancelled: appointmentsResponse.cancelled,
        })

        // Fetch billing stats from API
        const billingResponse = await getBillingStats()
        setBilling({
          totalInvoices: billingResponse.totalInvoices,
          paid: billingResponse.paid,
          pending: billingResponse.pending,
          overdue: billingResponse.overdue,
          totalRevenue: billingResponse.totalRevenue,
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
      {/* Appointment Statistics Section */}
      <div className="grid grid-cols-1 gap-4 md:grid-cols-2 py-6">
        {/* Total Appointments */}
        <Card>
          <CardHeader>
            <CardTitle>Total Appointments</CardTitle>
          </CardHeader>
          <CardContent>
            <div className="flex items-baseline justify-between">
              <div>
                <p className="text-3xl font-bold">{appointments.total}</p>
                <p className="text-sm text-gray-500">total</p>
              </div>
              <Calendar className="h-5 w-5 text-receptionist" />
            </div>
          </CardContent>
        </Card>

        {/* Pending Appointments */}
        <Card>
          <CardHeader>
            <CardTitle>Pending ({appointments.pending})</CardTitle>
          </CardHeader>
          <CardContent>
            <div className="flex items-baseline justify-between">
              <div>
                <p className="text-xl font-bold">{appointments.pending}</p>
                <p className="text-sm text-gray-500">pending</p>
              </div>
              <Calendar className="h-5 w-5 text-yellow-500" />
            </div>
          </CardContent>
        </Card>

        {/* Confirmed Appointments */}
        <Card>
          <CardHeader>
            <CardTitle>Confirmed ({appointments.confirmed})</CardTitle>
          </CardHeader>
          <CardContent>
            <div className="flex items-baseline justify-between">
              <div>
                <p className="text-xl font-bold">{appointments.confirmed}</p>
                <p className="text-sm text-gray-500">confirmed</p>
              </div>
              <Check className="h-5 w-5 text-green-500" />
            </div>
          </CardContent>
        </Card>

        {/* Cancelled Appointments */}
        <Card>
          <CardHeader>
            <CardTitle>Cancelled ({appointments.cancelled})</CardTitle>
          </CardHeader>
          <CardContent>
            <div className="flex items-baseline justify-between">
              <div>
                <p className="text-xl font-bold">{appointments.cancelled}</p>
                <p className="text-sm text-gray-500">cancelled</p>
              </div>
              <X className="h-5 w-5 text-red-500" />
            </div>
          </CardContent>
        </Card>
      </div>

      {/* Billing Statistics Section */}
      <div className="grid grid-cols-1 gap-4 md:grid-cols-3 py-6">
        <div>
          <p className="text-lg text-gray-500">Total Invoices</p>
          <p className="text-3xl font-bold">{billing.totalInvoices}</p>
        </div>
        <div>
          <p className="text-lg text-gray-500">Paid</p>
          <p className="text-3xl font-bold">{billing.paid}</p>
        </div>
        <div>
          <p className="text-lg text-gray-500">Overdue</p>
          <p className="text-3xl font-bold" style={{ color: 'var(--state-overdue)' }}>{billing.overdue}</p>
        </div>
      </div>

      {/* Revenue Summary */}
      <div className="grid grid-cols-1 gap-4 md:grid-cols-3 py-6">
        <div>
          <p className="text-lg text-gray-500">Total Revenue</p>
          <p className="text-3xl font-bold">${billing.totalRevenue.toLocaleString()}</p>
        </div>
        <div>
          <p className="text-lg text-gray-500">Collection Rate</p>
          <p className="text-base text-gray-500">{billing.totalInvoices > 0 ? (billing.paid / billing.totalInvoices * 100).toFixed(1) : '0'}%</p>
        </div>
        <div>
          <p className="text-lg text-gray-500">Average Invoice</p>
          <p className="text-base text-gray-500">{billing.totalInvoices > 0 ? (billing.totalRevenue / billing.totalInvoices).toLocaleString() : '0'}</p>
        </div>
      </div>

      {/* Action Buttons */}
      <div className="grid grid-cols-1 gap-4 md:grid-cols-4 py-6">
        <Button className="btn btn-receptionist">Manage Appointments</Button>
        <Button className="btn btn-receptionist">Process Payments</Button>
        <Button className="btn btn-secondary">View Patient Records</Button>
        <Button className="btn btn-secondary">System Settings</Button>
      </div>
    </div>
  )
}