import React from 'react'

interface TableHeadCellProps extends React.HTMLAttributes<HTMLTableCellElement> {
  className?: string
}

interface TableRowProps extends React.HTMLAttributes<HTMLTableRowElement> {
  className?: string
}

interface TableCellProps extends React.HTMLAttributes<HTMLTableCellElement> {
  className?: string
}

export const TableHead: React.FC<TableHeadCellProps> = ({ className, children, ...props }) => {
  return (
    <th className={`font-medium text-sm text-gray-500 uppercase tracking-wider ${className}`} {...props}>
      {children}
    </th>
  )
}

export const TableRow: React.FC<TableRowProps> = ({ className, children, ...props }) => {
  return (
    <tr className={`hover:bg-gray-50 ${className}`} {...props}>
      {children}
    </tr>
  )
}

export const TableCell: React.FC<TableCellProps> = ({ className, children, ...props }) => {
  return (
    <td className={`py-4 text-sm text-gray-900 ${className}`} {...props}>
      {children}
    </td>
  )
}

export const TableHeader: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  return <thead>{children}</thead>
}