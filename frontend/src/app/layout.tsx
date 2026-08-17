import type { Metadata } from 'next';
import './globals.css';
import { AuthProvider } from '@/lib/auth/AuthContext';
import { WebSocketProvider } from '@/lib/websocket/WebSocketContext';
import { ThemeProvider } from '@/lib/theme/ThemeProvider';

export const metadata: Metadata = {
  title: 'Saathi | Study together. Grow together.',
  description: 'A professional study and accountability platform. Plan, schedule, focus together, track progress, and stay connected with study partners.',
  keywords: ['Study', 'Productivity', 'Accountability', 'Pomodoro', 'Timetable', 'Exam Prep', 'Focus Together'],
};

export default function RootLayout({
  children,
}: {
  children: React.ReactNode;
}) {
  return (
    <html lang="en" className="dark" suppressHydrationWarning>
      <body className="bg-[#0b0f17] dark:bg-[#0b0f17] light:bg-slate-50 text-slate-100 dark:text-slate-100 light:text-slate-900 antialiased selection:bg-indigo-500 selection:text-white transition-colors duration-200">
        <ThemeProvider>
          <AuthProvider>
            <WebSocketProvider>
              {children}
            </WebSocketProvider>
          </AuthProvider>
        </ThemeProvider>
      </body>
    </html>
  );
}
