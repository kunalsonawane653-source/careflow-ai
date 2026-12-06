import React from 'react'
import { Card, CardHeader, CardTitle, CardContent, CardFooter } from '@/components/ui/card'
import { Button } from '@/components/ui/button'
import { Table, TableHeader, TableBody, TableRow, TableCell, TableHead } from '@/components/ui/table'
import { X, Shield, Users, Calendar, Sparkles, BarChart2, Server } from 'lucide-react'

interface AppointmentStats {
  total: number
  today: number
  upcoming: number
  cancelled: number
}

interface RevenueStats {
  total: number
  today: number
  monthToDate: number
}

export const AdminDashboard: React.FC = () => {
  const stats: AppointmentStats = {
    total: 47,
    today: 8,
    upcoming: 23,
    cancelled: 5,
  }

  const revenue: RevenueStats = {
    total: 38500,
    today: 890,
    monthToDate: 12450,
  }

  return (
    <div className="py-6">
      <div className="grid grid-cols-1 gap-4 md:grid-cols-2 lg:grid-cols-3">
        {/* Total Appointments Card */}
        <Card>
          <CardHeader>
            <CardTitle>Total Appointments</CardTitle>
          </CardHeader>
          <CardContent>
            <div className="flex items-baseline justify-between">
              <div>
                <p className="text-3xl font-bold">{stats.total}</p>
                <p className="text-sm text-gray-500">Total appointments</p>
              </div>
              <BarChart2 className="h-6 w-6 text-admin" />
            </div>
          </CardContent>
        </Card>

        {/* Today's Appointments Card */}
        <Card>
          <CardHeader>
            <CardTitle>Today ({stats.today})</CardTitle>
          </CardHeader>
          <CardContent>
            <div className="flex items-baseline justify-between">
              <div>
                <p className="text-3xl font-bold">{stats.today}</p>
                <p className="text-sm text-gray-500">today</p>
              </div>
              <Calendar className="h-6 w-6 text-green-500" />
            </div>
          </CardContent>
        </Card>

        {/* Revenue Card */}
        <Card>
          <CardHeader>
            <CardTitle>Revenue</CardTitle>
          </CardHeader>
          <CardContent>
            <div className="flex items-baseline justify-between">
              <div>
                <p className="text-3xl font-bold">${revenue.total.toLocaleString()}</p>
                <p className="text-sm text-gray-500">total</p>
              </div>
              <Sparkles className="h-6 w-6 text-admin" />
            </div>
          </CardContent>
        </Card>

        {/* Cancelled Card */}
        <Card>
          <CardHeader>
            <CardTitle>Cancelled</CardTitle>
          </CardHeader>
          <CardContent>
            <div className="flex items-baseline justify-between">
              <div>
                <p className="text-xl font-bold">{stats.cancelled}</p>
                <p className="text-sm text-gray-500">cancelled</p>
              </div>
              <X className="h-6 w-6 text-red-500" />
            </div>
          </CardContent>
        </Card>
      </div>

      {/* Revenue Details Section */}
      <div class="grid grid-cols-1 gap-4 md:grid-cols-3 py-6">
        <div>
          <p className="text-lg text-gray-500">Today</p>
          <p className="text-3xl font-bold">${revenue.today.toLocaleString()}</p>
        </div>
        <div>
          <p className="text-lg text-gray-500">Month to Date</p>
          <p className="text-3xl font-bold">${revenue.monthToDate.toLocaleString()}</p>
        </div>
        <div>
          <p className="text-lg text-gray-500">Average per Appointment</p>
          <p className="text-base text-gray-500">${(revenue.today / stats.today).toLocaleString()}</p>
        </div>
      </div>

      {/* Action Buttons */}
      <div className="grid grid-cols-1 gap-4 md:grid-cols-4 py-6">
        <Button className="btn btn-admin">View All Appointments</Button>
        <Button className="btn btn-admin">Generate Report</Button>
        <Button className="btn btn-secondary">Export Data</Button>
        <Button className="btn btn-secondary">System Settings</Button>
      </div>
    </div>
  )
}